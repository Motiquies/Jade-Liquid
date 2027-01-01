package com.zfwear.jadeliquid.motion;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.zfwear.jadeliquid.JadeLiquidConfig;
import com.zfwear.jadeliquid.client.ThemeHook;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import snownee.jade.Jade;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.callback.JadeAfterRenderCallback;
import snownee.jade.api.callback.JadeBeforeRenderCallback;
import snownee.jade.api.callback.JadeTooltipCollectedCallback;
import snownee.jade.api.ui.IBoxElement;
import snownee.jade.api.ui.TooltipRect;
import snownee.jade.overlay.OverlayRenderer;
import snownee.jade.overlay.WailaTickHandler;
import snownee.jade.util.ClientProxy;

/**
 * 悬浮窗的延迟与出入场动效，全部通过 Jade 官方渲染回调实现。
 *
 * <p>状态机：
 * <ul>
 *   <li>DWELL：准星刚落到新目标上，先等一小段时间再显示；等待期间什么都不画。</li>
 *   <li>HOLD：面板已经显示着，目标又换了；先继续显示旧内容，等目标稳定后再交叉淡化到新内容。</li>
 *   <li>ENTER / VISIBLE：正常显示；ENTER 带弹簧入场。</li>
 *   <li>EXIT：目标消失，淡出并微缩。</li>
 * </ul>
 * 服务端数据请求不受延迟影响，所以延迟结束时内容通常已经就绪。</p>
 */
public final class MotionController
    implements JadeBeforeRenderCallback, JadeAfterRenderCallback, JadeTooltipCollectedCallback {
    public static final MotionController INSTANCE = new MotionController();
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final float ENTER_MS = 220.0F;
    private static final float EXIT_MS = 120.0F;
    private static final float XFADE_MS = 100.0F;
    private static final float SLIDE_PX = 6.0F;

    private enum Phase {
        IDLE, DWELL, HOLD, ENTER, VISIBLE, EXIT
    }

    // 当前目标：kind 0=无 1=方块 2=实体 3=其它；A/B 一起构成目标标识
    private int curKind;
    private long curA;
    private int curB;
    private long keySince;

    // Jade 最近一次为哪个目标收集了提示框
    private IBoxElement collectedRoot;
    private int colKind;
    private long colA;
    private int colB;

    // 上一帧真正显示出来的面板
    private IBoxElement shownRoot;
    private int sx;
    private int sy;
    private int sw;
    private int sh;
    private float sScale;

    // 交叉淡化里正在淡出的旧面板
    private IBoxElement prevRoot;
    private int px;
    private int py;
    private int pw;
    private int ph;
    private float pScale;
    private long xfadeStart;

    private Phase phase = Phase.IDLE;
    private long phaseStart;
    private float delayMs;
    private boolean posePushed;
    private float savedAlpha;
    private long lastCall;
    private float frameMs = 16.0F;
    private boolean failed;

    private MotionController() {
    }

    @Override
    public void onTooltipCollected(IBoxElement box, Accessor<?> accessor) {
        collectedRoot = box;
        colKind = kindOf(accessor);
        colA = keyA(accessor);
        colB = keyB(accessor);
    }

    @Override
    public boolean beforeRender(IBoxElement root, TooltipRect rect, GuiGraphics g, Accessor<?> accessor) {
        ThemeHook.ensureStyles();
        if (failed || !JadeLiquidConfig.ENABLED.get()) {
            reset();
            return false;
        }
        try {
            return render(root, rect, g, accessor, System.nanoTime());
        } catch (Throwable t) {
            failed = true;
            LOGGER.warn("[jadeliquid] 动效异常，已停用本模组动效（不崩溃）", t);
            if (posePushed) {
                g.pose().popPose();
                posePushed = false;
                OverlayRenderer.alpha = savedAlpha;
            }
            return false;
        }
    }

    @Override
    public void afterRender(IBoxElement root, TooltipRect rect, GuiGraphics g, Accessor<?> accessor) {
        if (posePushed) {
            g.pose().popPose();
            posePushed = false;
        }
        if (phase == Phase.EXIT) {
            // 退场期间把 Jade 自己的透明度顶住，让它继续把旧面板交给回调，直到退场结束。
            OverlayRenderer.alpha = 1.0F;
            return;
        }
        OverlayRenderer.alpha = savedAlpha;
        shownRoot = root;
        sx = rect.rect.getX();
        sy = rect.rect.getY();
        sw = rect.rect.getWidth();
        sh = rect.rect.getHeight();
        sScale = rect.scale;
    }

    private boolean render(IBoxElement root, TooltipRect rect, GuiGraphics g, Accessor<?> accessor, long now) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || !Jade.CONFIG.get().getOverlay().getAnimation()) {
            // 配置界面里的预览，或用户关掉了 Jade 自带动画：不做延迟与动效。
            reset();
            return false;
        }
        if (lastCall != 0L) {
            long gap = now - lastCall;
            frameMs += (Math.min(gap / 1_000_000.0F, 100.0F) - frameMs) * 0.1F;
            if (gap > Math.max(250_000_000L, (long) (frameMs * 6.0F * 1_000_000.0F))) {
                // 中间有较长一段时间没被调用，说明悬浮窗曾被隐藏：按重新出现处理。
                reset();
            }
        }
        lastCall = now;

        // 目标消失后 Jade 还会把旧面板再渲染几帧，而回调拿到的 accessor 仍是上一个目标的，
        // 所以用 rootElement 是否为空来判断“准星已经离开目标”。
        boolean gone = WailaTickHandler.instance().rootElement == null;
        int kind = gone ? 0 : kindOf(accessor);
        long a = gone ? 0L : keyA(accessor);
        int b = gone ? 0 : keyB(accessor);
        if (kind != curKind || a != curA || b != curB) {
            onKeyChanged(kind, a, b, now);
        }
        long dwellMs = (now - keySince) / 1_000_000L;

        switch (phase) {
            case IDLE:
                return true;
            case DWELL:
                if (dwellMs < delayMs || !isFresh(root, kind, a, b)) {
                    // 延迟没到，或者新目标的数据还没回来：什么都不画。
                    return true;
                }
                phase = Phase.ENTER;
                phaseStart = now;
                // fall through
            case ENTER:
            case VISIBLE: {
                if (!isFresh(root, kind, a, b)) {
                    // 新目标的数据还没回来：继续显示旧面板。
                    if (shownRoot != null) {
                        freeze(rect);
                        drawHeld(g);
                    }
                    return true;
                }
                float alpha = 1.0F;
                float scale = 1.0F;
                float offsetY = 0.0F;
                if (phase == Phase.ENTER) {
                    float t = (now - phaseStart) / 1_000_000.0F / ENTER_MS;
                    if (t >= 1.0F) {
                        phase = Phase.VISIBLE;
                    } else {
                        alpha = Easing.easeOutCubic(t);
                        scale = Easing.springScale(t);
                        offsetY = (1.0F - Easing.easeOutCubic(t)) * SLIDE_PX;
                    }
                }
                if (prevRoot != null) {
                    float xt = (now - xfadeStart) / 1_000_000.0F / XFADE_MS;
                    if (xt >= 1.0F) {
                        prevRoot = null;
                    } else {
                        float k = Easing.smoothstep(xt);
                        drawPanel(g, prevRoot, px, py, pw, ph, pScale, 1.0F - k);
                        alpha *= k;
                    }
                }
                apply(g, rect, alpha, scale, offsetY);
                return false;
            }
            case HOLD: {
                if (dwellMs < delayMs || !isFresh(root, kind, a, b)) {
                    freeze(rect);
                    drawHeld(g);
                    return true;
                }
                prevRoot = shownRoot;
                px = sx;
                py = sy;
                pw = sw;
                ph = sh;
                pScale = sScale;
                xfadeStart = now;
                phase = Phase.VISIBLE;
                // fall through
            }
            default: {
                // VISIBLE：交叉淡化到新内容
                if (!isFresh(root, kind, a, b)) {
                    if (shownRoot != null) {
                        freeze(rect);
                        drawHeld(g);
                    }
                    return true;
                }
                float k = Easing.smoothstep((now - xfadeStart) / 1_000_000.0F / XFADE_MS);
                if (prevRoot != null) {
                    if (k >= 1.0F) {
                        prevRoot = null;
                    } else {
                        drawPanel(g, prevRoot, px, py, pw, ph, pScale, 1.0F - k);
                    }
                }
                apply(g, rect, k, 1.0F, 0.0F);
                return false;
            }
            case EXIT: {
                float t = (now - phaseStart) / 1_000_000.0F / EXIT_MS;
                if (t >= 1.0F) {
                    phase = Phase.IDLE;
                    shownRoot = null;
                    prevRoot = null;
                    OverlayRenderer.alpha = 0.0F;
                    return true;
                }
                apply(g, rect, 1.0F - Easing.smoothstep(t), 1.0F - 0.03F * t, 0.0F);
                return false;
            }
        }
    }

    private void onKeyChanged(int kind, long a, int b, long now) {
        long prevDwell = curKind != 0 ? (now - keySince) / 1_000_000L : 0L;
        boolean wasVisible = phase == Phase.HOLD || phase == Phase.ENTER || phase == Phase.VISIBLE;
        int prevKind = curKind;
        curKind = kind;
        curA = a;
        curB = b;
        keySince = now;
        prevRoot = null;

        if (kind == 0) {
            if (wasVisible && JadeLiquidConfig.EXIT.get()) {
                phase = Phase.EXIT;
                phaseStart = now;
            } else {
                phase = Phase.IDLE;
                shownRoot = null;
            }
            return;
        }

        float configured = JadeLiquidConfig.DELAY_MS.get();
        boolean adaptive = JadeLiquidConfig.ADAPTIVE_DELAY.get()
            && prevKind != 0
            && prevDwell >= JadeLiquidConfig.ADAPTIVE_THRESHOLD_MS.get();
        if (wasVisible) {
            if (prevKind == kind && JadeLiquidConfig.CROSSFADE.get()) {
                phase = Phase.HOLD;
                delayMs = adaptive ? 0.0F : configured;
            } else if (JadeLiquidConfig.ENTRANCE.get()) {
                phase = Phase.DWELL;
                delayMs = adaptive ? 0.0F : configured;
                shownRoot = null;
            } else {
                phase = Phase.VISIBLE;
            }
        } else {
            shownRoot = null;
            phase = JadeLiquidConfig.ENTRANCE.get() ? Phase.DWELL : Phase.VISIBLE;
            delayMs = configured;
        }
    }

    /** Jade 交给回调的这份提示框，是否确实属于当前目标（数据已到）。 */
    private boolean isFresh(IBoxElement root, int kind, long a, int b) {
        if (kind == 0) {
            return false;
        }
        if (collectedRoot == null) {
            // 收集回调从没触发过（理论上不会发生）：不做数据就绪判断，避免面板永远不显示。
            return true;
        }
        return root == collectedRoot && kind == colKind && a == colA && b == colB;
    }

    /** 把 Jade 的矩形追赶冻结在旧面板的位置，交叉淡化时再让它流向新尺寸。 */
    private void freeze(TooltipRect rect) {
        if (shownRoot == null || sw <= 0) {
            return;
        }
        rect.rect.setX(sx);
        rect.rect.setY(sy);
        rect.rect.setWidth(sw);
        rect.rect.setHeight(sh);
    }

    private void drawHeld(GuiGraphics g) {
        drawPanel(g, shownRoot, sx, sy, sw, sh, sScale, 1.0F);
    }

    private void drawPanel(GuiGraphics g, IBoxElement root, int x, int y, int w, int h, float scale, float alpha) {
        if (root == null || w <= 0 || h <= 0 || alpha <= 0.004F) {
            return;
        }
        if (scale <= 0.01F) {
            scale = 1.0F;
        }
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.screen;
        float z = screen == null ? 1.0F : (ClientProxy.shouldShowAfterGui(mc, screen) ? 100.0F : -999.0F);
        float prev = OverlayRenderer.alpha;
        OverlayRenderer.alpha = alpha;
        g.pose().pushPose();
        g.pose().translate(x, y, z);
        if (scale != 1.0F) {
            g.pose().scale(scale, scale, 1.0F);
        }
        RenderSystem.enableBlend();
        float maxW = w / scale;
        float maxH = h / scale;
        if (root.getStyle().hasRoundCorner()) {
            maxW -= 2.0F;
            maxH -= 2.0F;
        }
        root.render(g, 0.0F, 0.0F, maxW, maxH);
        g.pose().popPose();
        OverlayRenderer.alpha = prev;
        OverlayRenderer.shown = true;
    }

    private void apply(GuiGraphics g, TooltipRect rect, float alpha, float scale, float offsetY) {
        savedAlpha = OverlayRenderer.alpha;
        OverlayRenderer.alpha = alpha;
        if (scale != 1.0F || offsetY != 0.0F) {
            float cx = rect.rect.getX() + rect.rect.getWidth() * 0.5F;
            float cy = rect.rect.getY() + rect.rect.getHeight() * 0.5F;
            g.pose().pushPose();
            g.pose().translate(cx, cy + offsetY, 0.0F);
            g.pose().scale(scale, scale, 1.0F);
            g.pose().translate(-cx, -cy, 0.0F);
            posePushed = true;
        }
    }

    private void reset() {
        phase = Phase.IDLE;
        curKind = 0;
        curA = 0L;
        curB = 0;
        shownRoot = null;
        prevRoot = null;
        lastCall = 0L;
    }

    private static int kindOf(Accessor<?> accessor) {
        if (accessor == null) {
            return 0;
        }
        if (accessor instanceof BlockAccessor) {
            return 1;
        }
        if (accessor instanceof EntityAccessor) {
            return 2;
        }
        return 3;
    }

    private static long keyA(Accessor<?> accessor) {
        if (accessor instanceof BlockAccessor block) {
            return block.getPosition().asLong();
        }
        if (accessor instanceof EntityAccessor entityAccessor) {
            Entity entity = entityAccessor.getEntity();
            return entity == null ? 0L : entity.getId();
        }
        // 其它类型的 accessor 每个 tick 都会重建，没有稳定的标识：不去追踪它的变化。
        return 0L;
    }

    private static int keyB(Accessor<?> accessor) {
        if (accessor instanceof BlockAccessor block) {
            return System.identityHashCode(block.getBlock());
        }
        return 0;
    }
}

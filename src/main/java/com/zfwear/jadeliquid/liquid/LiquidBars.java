package com.zfwear.jadeliquid.liquid;

import com.mojang.logging.LogUtils;
import com.zfwear.jadeliquid.theme.Skin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import org.slf4j.Logger;
import snownee.jade.api.theme.IThemeHelper;
import snownee.jade.api.ui.ColorPalette;
import snownee.jade.overlay.DisplayHelper;

/**
 * 流动液面：进度条与血条。
 *
 * <p>轨道是纸感底加 1 像素细线描边；填充按 2 像素一格沿条带方向推进，每格颜色带一道行波和一道
 * 移动的亮峰，看起来就是液面在流。一根条子最多几十个四边形。</p>
 */
public final class LiquidBars {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long T0 = System.nanoTime();
    private static final float STEP = 2.0F;

    private static volatile boolean failed;

    private LiquidBars() {
    }

    public static boolean failed() {
        return failed;
    }

    public static void fail(Throwable t) {
        if (!failed) {
            failed = true;
            LOGGER.warn("[jadeliquid] 流动液面渲染异常，已回退到 Jade 原样式", t);
        }
    }

    private static float time() {
        return (float) (((System.nanoTime() - T0) / 1_000_000_000.0D) % 1000.0D);
    }

    /** 沿条带方向流动的颜色：底色 + 行波 + 一道移动的亮峰。 */
    private static int flowColor(int base, float coord, float t) {
        float wave = 0.5F + 0.5F * Mth.sin(t * 4.2F - coord * 0.42F);
        float crest = (float) Math.pow(Math.max(0.0F, Mth.sin(t * 2.6F - coord * 0.21F)), 8.0F);
        return Skin.mix(base, Skin.color(Skin.SUNLIGHT), 0.16D * wave + 0.46D * crest);
    }

    public static Vec2 healthSize(String text) {
        if (text == null) {
            return new Vec2(46.0F, 8.0F);
        }
        return new Vec2(Math.max(46.0F, DisplayHelper.font().width(text) + 14.0F), 9.0F);
    }

    public static void drawTube(GuiGraphics g, float x, float y, float w, float h, float progress,
                                int color, int color2, boolean vertical, Component text, int textColor) {
        if (w < 1.0F || h < 1.0F) {
            return;
        }
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        if (w < 6.0F || h < 5.0F) {
            // 太细，放不下描边：只画填充
            if (vertical) {
                DisplayHelper.fill(g, x, y + h * (1.0F - p), x + w, y + h, color);
            } else {
                DisplayHelper.fill(g, x, y, x + w * p, y + h, color);
            }
            drawText(g, text, x, y, w, h, textColor);
            return;
        }
        frame(g, x, y, w, h);
        float ix = x + 1.0F;
        float iy = y + 1.0F;
        float iw = w - 2.0F;
        float ih = h - 2.0F;
        float t = time();
        if (vertical) {
            float level = iy + ih * (1.0F - p);
            int rows = Math.max(1, Mth.ceil(ih / STEP));
            for (int i = 0; i < rows; i++) {
                float r0 = iy + i * STEP;
                float r1 = Math.min(r0 + STEP, iy + ih);
                if (r1 <= level) {
                    continue;
                }
                float rStart = Math.max(r0, level);
                DisplayHelper.fill(g, ix, rStart, ix + iw, r1, flowColor(color, r0 - iy, t));
            }
        } else {
            float front = ix + iw * p;
            int cols = Math.max(1, Mth.ceil(iw / STEP));
            for (int i = 0; i < cols; i++) {
                float c0 = ix + i * STEP;
                if (c0 >= front) {
                    break;
                }
                float c1 = Math.min(Math.min(c0 + STEP, ix + iw), front);
                DisplayHelper.fill(g, c0, iy, c1, iy + ih, flowColor(color, c0 - ix, t));
            }
        }
        drawText(g, text, x, y, w, h, textColor);
    }

    public static void drawHealth(GuiGraphics g, float x, float y, float w, float h, float ratio, float trail, String text) {
        if (w < 1.0F || h < 1.0F) {
            return;
        }
        float r = Mth.clamp(ratio, 0.0F, 1.0F);
        float tr = Mth.clamp(Math.max(trail, r), 0.0F, 1.0F);
        ColorPalette colors = IThemeHelper.get().theme().text.colors();
        int color = r > 0.5F ? colors.success() : (r > 0.25F ? colors.warning() : colors.danger());
        frame(g, x, y, w, h);
        float ix = x + 1.0F;
        float iy = y + 1.0F;
        float iw = w - 2.0F;
        float ih = h - 2.0F;
        if (tr > r) {
            // 掉血后留一段淡色拖尾，再被液面追上
            DisplayHelper.fill(g, ix, iy, ix + iw * tr, iy + ih, Skin.withAlpha(Skin.color(Skin.SUNLIGHT), 0.35F));
        }
        float front = ix + iw * r;
        float t = time();
        int cols = Math.max(1, Mth.ceil(iw / STEP));
        for (int i = 0; i < cols; i++) {
            float c0 = ix + i * STEP;
            if (c0 >= front) {
                break;
            }
            float c1 = Math.min(Math.min(c0 + STEP, ix + iw), front);
            DisplayHelper.fill(g, c0, iy, c1, iy + ih, flowColor(color, c0 - ix, t));
        }
        if (text != null) {
            Font font = DisplayHelper.font();
            DisplayHelper.INSTANCE.drawText(g, text, x + (w - font.width(text)) * 0.5F, y + (h - 9.0F) * 0.5F + 0.5F,
                IThemeHelper.get().getNormalColor());
        }
    }

    public static int accent() {
        return Skin.color(Skin.AQUA);
    }

    /** 纸感轨道 + 1 像素细线描边。 */
    private static void frame(GuiGraphics g, float x, float y, float w, float h) {
        DisplayHelper.fill(g, x, y, x + w, y + h, Skin.withAlpha(Skin.color(Skin.PAPER), 0.55F));
        int line = Skin.color(Skin.LINE);
        DisplayHelper.fill(g, x, y, x + w, y + 1.0F, line);
        DisplayHelper.fill(g, x, y + h - 1.0F, x + w, y + h, line);
        DisplayHelper.fill(g, x, y, x + 1.0F, y + h, line);
        DisplayHelper.fill(g, x + w - 1.0F, y, x + w, y + h, line);
    }

    private static void drawText(GuiGraphics g, Component text, float x, float y, float w, float h, int textColor) {
        if (text == null) {
            return;
        }
        Font font = DisplayHelper.font();
        int color = textColor == -1 ? IThemeHelper.get().getNormalColor() : textColor;
        DisplayHelper.INSTANCE.drawText(g, text, x + (w - font.width(text)) * 0.5F, y + (h - 9.0F) * 0.5F + 0.5F, color);
    }
}

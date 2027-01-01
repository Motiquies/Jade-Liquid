package com.zfwear.jadeliquid.liquid;

import com.mojang.logging.LogUtils;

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
 * 液态玻璃管：进度条与血条。
 * 液面用 1 像素宽的条带拼出，条带前沿按正弦轻微摆动；一根管子最多十几个四边形。
 */
public final class LiquidBars {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long T0 = System.nanoTime();

    private static final int SHELL = 0x40000000;
    private static final int RIM_HI = 0x58FFFFFF;
    private static final int RIM_LO = 0x1CFFFFFF;
    private static final int GLOSS = 0x26FFFFFF;
    private static final int TRAIL = 0x66FFFFFF;
    private static final int ACCENT = 0xFF4FD8FF;

    private static volatile boolean failed;

    private LiquidBars() {
    }

    public static boolean failed() {
        return failed;
    }

    public static void fail(Throwable t) {
        if (!failed) {
            failed = true;
            LOGGER.warn("[jadeliquid] 液态条渲染异常，已回退到 Jade 原样式", t);
        }
    }

    private static float time() {
        return (float) (((System.nanoTime() - T0) / 1_000_000_000.0D) % 1000.0D);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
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
            // 太细，放不下管壁：只画填充
            if (vertical) {
                DisplayHelper.fill(g, x, y + h * (1.0F - p), x + w, y + h, color);
            } else {
                DisplayHelper.fill(g, x, y, x + w * p, y + h, color);
            }
            drawText(g, text, x, y, w, h, textColor);
            return;
        }
        shell(g, x, y, w, h);
        float ix = x + 1.0F;
        float iy = y + 1.0F;
        float iw = w - 2.0F;
        float ih = h - 2.0F;
        float t = time();
        if (vertical) {
            float level = iy + ih * (1.0F - p);
            int strips = Math.max(1, Mth.ceil(iw));
            for (int i = 0; i < strips; i++) {
                float s0 = ix + i;
                float s1 = Math.min(s0 + 1.0F, ix + iw);
                float top = Mth.clamp(level + 0.9F * Mth.sin(t * 3.1F + s0 * 0.6F), iy, iy + ih);
                if (iy + ih - top > 0.05F) {
                    DisplayHelper.fill(g, s0, top, s1, iy + ih, color);
                }
            }
            if (color2 != color && p > 0.0F) {
                DisplayHelper.fill(g, ix, Mth.clamp(level + ih * 0.5F, iy, iy + ih), ix + iw, iy + ih, withAlpha(color2, 0x50));
            }
        } else {
            float front = ix + iw * p;
            int strips = Math.max(1, Mth.ceil(ih));
            for (int i = 0; i < strips; i++) {
                float s0 = iy + i;
                float s1 = Math.min(s0 + 1.0F, iy + ih);
                float fx = Mth.clamp(front + 0.9F * Mth.sin(t * 3.1F + s0 * 0.9F), ix, ix + iw);
                if (fx - ix > 0.05F) {
                    DisplayHelper.fill(g, ix, s0, fx, s1, color);
                }
            }
            if (color2 != color && p > 0.0F) {
                DisplayHelper.fill(g, ix, iy + ih * 0.5F, Mth.clamp(front, ix, ix + iw), iy + ih, withAlpha(color2, 0x50));
            }
        }
        DisplayHelper.fill(g, x + 1.0F, y + 1.0F, x + w - 1.0F, y + 1.0F + Math.max(1.0F, ih * 0.3F), GLOSS);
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
        shell(g, x, y, w, h);
        float ix = x + 1.0F;
        float iy = y + 1.0F;
        float iw = w - 2.0F;
        float ih = h - 2.0F;
        if (tr > r) {
            // 掉血后留一段白色拖尾，再被液面追上
            DisplayHelper.fill(g, ix, iy, ix + iw * tr, iy + ih, TRAIL);
        }
        float front = ix + iw * r;
        float t = time();
        int strips = Math.max(1, Mth.ceil(ih));
        for (int i = 0; i < strips; i++) {
            float s0 = iy + i;
            float s1 = Math.min(s0 + 1.0F, iy + ih);
            float fx = Mth.clamp(front + 0.8F * Mth.sin(t * 3.1F + s0 * 0.9F), ix, ix + iw);
            if (fx - ix > 0.05F) {
                DisplayHelper.fill(g, ix, s0, fx, s1, color);
            }
        }
        DisplayHelper.fill(g, x + 1.0F, y + 1.0F, x + w - 1.0F, y + 1.0F + Math.max(1.0F, ih * 0.3F), GLOSS);
        if (text != null) {
            Font font = DisplayHelper.font();
            DisplayHelper.INSTANCE.drawText(g, text, x + (w - font.width(text)) * 0.5F, y + (h - 9.0F) * 0.5F + 0.5F,
                IThemeHelper.get().getNormalColor());
        }
    }

    public static int accent() {
        return ACCENT;
    }

    private static void shell(GuiGraphics g, float x, float y, float w, float h) {
        DisplayHelper.fill(g, x, y, x + w, y + h, SHELL);
        DisplayHelper.fill(g, x, y, x + w, y + 1.0F, RIM_HI);
        DisplayHelper.fill(g, x, y + h - 1.0F, x + w, y + h, RIM_LO);
        DisplayHelper.fill(g, x, y, x + 1.0F, y + h, RIM_HI);
        DisplayHelper.fill(g, x + w - 1.0F, y, x + w, y + h, RIM_LO);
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

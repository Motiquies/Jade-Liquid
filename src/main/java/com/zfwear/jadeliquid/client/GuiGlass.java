package com.zfwear.jadeliquid.client;

import com.mojang.logging.LogUtils;
import com.zfwear.jadeliquid.JadeLiquidConfig;
import com.zfwear.jadeliquid.glass.GlassParams;
import com.zfwear.jadeliquid.glass.GlassRenderer;
import com.zfwear.jadeliquid.liquid.LiquidBars;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.slf4j.Logger;
import snownee.jade.gui.BaseOptionsScreen;
import snownee.jade.gui.HomeConfigScreen;

/** Jade 配置界面里的玻璃面板、玻璃按钮与设置入口。 */
public final class GuiGlass {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile boolean failed;

    private GuiGlass() {
    }

    public static void fail(Throwable t) {
        if (!failed) {
            failed = true;
            LOGGER.warn("[jadeliquid] 配置界面玻璃化异常，已回退到原样式", t);
        }
    }

    /** 当前界面是否属于要玻璃化的 Jade 配置界面（或本模组的设置界面）。 */
    public static boolean styleWidgets() {
        if (failed || !JadeLiquidConfig.ENABLED.get() || !JadeLiquidConfig.GUI_BUTTONS.get()) {
            return false;
        }
        Screen screen = Minecraft.getInstance().screen;
        return screen instanceof BaseOptionsScreen
            || screen instanceof HomeConfigScreen
            || screen instanceof JadeLiquidConfigScreen;
    }

    public static boolean drawButton(GuiGraphics g, int x, int y, int w, int h, float hover, boolean active, float alpha) {
        float a = alpha * (active ? 1.0F : 0.55F);
        if (!GlassRenderer.draw(g, x, y, w, h, a, GlassParams.BUTTON, hover)) {
            return false;
        }
        if (hover > 0.01F) {
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, ((int) (0x18 * hover) << 24) | 0xFFFFFF);
        }
        return true;
    }

    public static boolean drawSlider(GuiGraphics g, int x, int y, int w, int h, double value, float hover,
                                     boolean active, float alpha, Component message) {
        float a = alpha * (active ? 1.0F : 0.55F);
        if (!GlassRenderer.draw(g, x, y, w, h, a, GlassParams.SLIDER, hover)) {
            return false;
        }
        int ty = y + h - 6;
        int tx0 = x + 5;
        int tx1 = x + w - 5;
        int hx = tx0 + (int) ((tx1 - tx0) * Mth.clamp(value, 0.0D, 1.0D));
        g.fill(tx0, ty, tx1, ty + 2, 0x60000000);
        g.fill(tx0, ty, hx, ty + 2, LiquidBars.accent());
        g.fill(hx - 1, ty - 2, hx + 1, ty + 4, 0xFFEAF8FF);
        Font font = Minecraft.getInstance().font;
        int color = (active ? 0xFFFFFF : 0xA0A0A0) | (Mth.ceil(alpha * 255.0F) << 24);
        g.drawString(font, message, x + (w - font.width(message)) / 2, y + 5, color, true);
        return true;
    }

    /** 背景画完、控件还没画的时候，在 Jade 配置界面上铺玻璃面板。 */
    public static void onBackground(Screen screen, GuiGraphics g) {
        if (failed || !JadeLiquidConfig.ENABLED.get() || !JadeLiquidConfig.GUI_GLASS.get()) {
            return;
        }
        try {
            if (screen instanceof BaseOptionsScreen) {
                panel(g, 0.0F, 0.0F, 120.0F, screen.height);
                panel(g, 122.0F, 2.0F, screen.width - 124.0F, screen.height - 4.0F);
            } else if (screen instanceof HomeConfigScreen) {
                float top = screen.height / 4.0F - 30.0F;
                panel(g, screen.width / 2.0F - 122.0F, top, 244.0F, screen.height / 2.0F + 72.0F - top);
            } else if (screen instanceof JadeLiquidConfigScreen config) {
                panel(g, config.panelX(), config.panelY(), config.panelW(), config.panelH());
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    /** 在 Jade 的主页面上加一个进入本模组设置的按钮。 */
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!JadeLiquidConfig.ENABLED.get() || !(event.getScreen() instanceof HomeConfigScreen screen)) {
            return;
        }
        Button button = Button.builder(Component.literal("Jade Liquid 设置"),
                b -> Minecraft.getInstance().setScreen(new JadeLiquidConfigScreen(screen)))
            .bounds(screen.width / 2 - 60, screen.height / 2 + 44, 120, 20)
            .build();
        event.addListener(button);
    }

    private static void panel(GuiGraphics g, float x, float y, float w, float h) {
        if (w > 2.0F && h > 2.0F) {
            GlassRenderer.draw(g, x, y, w, h, 1.0F, GlassParams.GUI_PANEL, 0.0F);
        }
    }
}

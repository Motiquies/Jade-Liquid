package com.zfwear.jadeliquid.client;

import com.mojang.logging.LogUtils;
import com.zfwear.jadeliquid.JadeLiquidConfig;
import com.zfwear.jadeliquid.flow.FlowRenderer;
import com.zfwear.jadeliquid.theme.Skin;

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

/** Jade 配置界面里的流动面板、按钮、滑块与设置入口；配色与服务器菜单一致。 */
public final class GuiFlow {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile boolean failed;

    private GuiFlow() {
    }

    public static void fail(Throwable t) {
        if (!failed) {
            failed = true;
            LOGGER.warn("[jadeliquid] 配置界面样式异常，已回退到原样式", t);
        }
    }

    /** 当前界面是否属于要换样式的 Jade 配置界面（或本模组的设置界面）。 */
    public static boolean styleWidgets() {
        if (failed || !JadeLiquidConfig.ENABLED.get() || !JadeLiquidConfig.GUI_WIDGETS.get()) {
            return false;
        }
        Screen screen = Minecraft.getInstance().screen;
        return screen instanceof BaseOptionsScreen
            || screen instanceof HomeConfigScreen
            || screen instanceof JadeLiquidConfigScreen;
    }

    /** 按钮：竖向渐变 + 1px 描边，悬停时描边往青色走。 */
    public static boolean drawButton(GuiGraphics g, int x, int y, int w, int h, float hover, boolean active, float alpha) {
        float a = alpha * (active ? 1.0F : 0.55F);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1,
            Skin.withAlpha(Skin.color(Skin.HEADER), a), Skin.withAlpha(Skin.color(Skin.SELECTION), a));
        int edge = Skin.withAlpha(Skin.mix(Skin.color(Skin.LINE), Skin.color(Skin.AQUA), 0.2D + 0.6D * hover), a);
        g.renderOutline(x, y, w, h, edge);
        return true;
    }

    public static boolean drawSlider(GuiGraphics g, int x, int y, int w, int h, double value, float hover,
                                     boolean active, float alpha, Component message) {
        drawButton(g, x, y, w, h, hover, active, alpha);
        int ty = y + h - 5;
        int tx0 = x + 5;
        int tx1 = x + w - 5;
        int hx = tx0 + (int) ((tx1 - tx0) * Mth.clamp(value, 0.0D, 1.0D));
        g.fill(tx0, ty, tx1, ty + 1, Skin.withAlpha(Skin.color(Skin.CONTROL), alpha * 0.35F));
        if (hx > tx0) {
            g.fill(tx0, ty, hx, ty + 1, Skin.withAlpha(Skin.color(Skin.AQUA), alpha));
        }
        g.fill(hx - 2, ty - 1, hx + 2, ty + 2,
            Skin.withAlpha(active ? Skin.color(Skin.CONTROL) : Skin.color(Skin.MUTED), alpha));
        Font font = Minecraft.getInstance().font;
        int color = Skin.withAlpha(active ? Skin.color(Skin.INK) : Skin.color(Skin.MUTED), alpha);
        g.drawString(font, message, x + (w - font.width(message)) / 2, y + 5, color, false);
        return true;
    }

    /** 背景画完、控件还没画的时候，在 Jade 配置界面上铺流动面板。 */
    public static void onBackground(Screen screen, GuiGraphics g) {
        if (failed || !JadeLiquidConfig.ENABLED.get() || !JadeLiquidConfig.GUI_PANEL.get()) {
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
            FlowRenderer.draw(g, x, y, w, h, 1.0F, 0.0F, FlowRenderer.Kind.PANEL);
        }
    }
}

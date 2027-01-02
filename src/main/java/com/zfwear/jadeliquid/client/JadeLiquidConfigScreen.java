package com.zfwear.jadeliquid.client;

import com.zfwear.jadeliquid.JadeLiquidConfig;
import com.zfwear.jadeliquid.flow.FlowRenderer;
import com.zfwear.jadeliquid.theme.Skin;
import com.zfwear.jadeliquid.theme.SkinMode;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** 本模组的设置界面：两列选项，控件用服务器菜单那套皮肤。 */
public class JadeLiquidConfigScreen extends Screen {
    private static final int COL_W = 190;
    private static final int COL_GAP = 14;
    private static final int ROW_H = 19;
    private static final int ROW_STEP = 22;
    private static final int HEADER = 34;
    private static final int FOOTER = 36;
    private static final int[] DELAYS = {0, 60, 120, 150, 180, 250, 400};
    private static final int[] SPEEDS = {40, 70, 110, 160, 220};
    private static final int[] PERCENTS = {0, 25, 50, 75, 100, 150};
    private static final int[] RADII = {0, 1, 2, 3, 4, 6};
    private static final int[] OPACITIES = {20, 30, 40, 55, 70, 85, 100};
    private static final int ROWS = 9;

    private static final Component ON = Component.literal("开");
    private static final Component OFF = Component.literal("关");

    private final Screen parent;

    public JadeLiquidConfigScreen(Screen parent) {
        super(Component.literal("Jade Liquid 设置"));
        this.parent = parent;
    }

    public float panelW() {
        return COL_W * 2 + COL_GAP + 24.0F;
    }

    public float panelH() {
        return HEADER + ROWS * ROW_STEP + FOOTER;
    }

    public float panelX() {
        return this.width / 2.0F - panelW() / 2.0F;
    }

    public float panelY() {
        return Math.max(4.0F, (this.height - panelH()) / 2.0F);
    }

    private static int nearest(double value, int[] options) {
        int best = options[0];
        for (int o : options) {
            if (Math.abs(o - value) < Math.abs(best - value)) {
                best = o;
            }
        }
        return best;
    }

    private static void save() {
        JadeLiquidConfig.save();
        FlowRenderer.resetFailure();
    }

    private void toggle(int x, int y, String label,
                        java.util.function.Supplier<Boolean> getter,
                        java.util.function.Consumer<Boolean> setter) {
        this.addRenderableWidget(CycleButton.booleanBuilder(ON, OFF)
            .withInitialValue(getter.get())
            .create(x, y, COL_W, ROW_H, Component.literal(label), (button, value) -> {
                setter.accept(value);
                save();
            }));
    }

    private void number(int x, int y, String label, int[] options, String unit,
                        java.util.function.Supplier<Double> getter,
                        java.util.function.Consumer<Double> setter) {
        this.addRenderableWidget(CycleButton.<Integer>builder(v -> Component.literal(v + unit))
            .withValues(java.util.Arrays.stream(options).boxed().toList())
            .withInitialValue(nearest(getter.get(), options))
            .create(x, y, COL_W, ROW_H, Component.literal(label), (button, value) -> {
                setter.accept(value.doubleValue());
                save();
            }));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - (COL_W * 2 + COL_GAP) / 2;
        int right = left + COL_W + COL_GAP;
        int top = (int) panelY() + HEADER;

        toggle(left, top, "总开关", () -> JadeLiquidConfig.ENABLED.get(), v -> JadeLiquidConfig.ENABLED.set(v));
        int y = top + ROW_STEP;
        this.addRenderableWidget(CycleButton.<SkinMode>builder(mode -> Component.literal(mode.label))
            .withValues(SkinMode.values())
            .withInitialValue(JadeLiquidConfig.SKIN.get())
            .create(left, y, COL_W, ROW_H, Component.literal("皮肤"), (button, value) -> {
                JadeLiquidConfig.SKIN.set(value);
                save();
            }));
        y += ROW_STEP;
        number(left, y, "光带流速", SPEEDS, " 像素/秒",
            () -> JadeLiquidConfig.SPEED.get(), v -> JadeLiquidConfig.SPEED.set(v));
        y += ROW_STEP;
        number(left, y, "光带强度", PERCENTS, "%",
            () -> JadeLiquidConfig.BAND.get() * 100.0D, v -> JadeLiquidConfig.BAND.set(v / 100.0D));
        y += ROW_STEP;
        number(left, y, "描边流光", PERCENTS, "%",
            () -> JadeLiquidConfig.EDGE.get() * 100.0D, v -> JadeLiquidConfig.EDGE.set(v / 100.0D));
        y += ROW_STEP;
        number(left, y, "面板圆角", RADII, " 像素",
            () -> JadeLiquidConfig.RADIUS.get(), v -> JadeLiquidConfig.RADIUS.set(v));
        y += ROW_STEP;
        number(left, y, "面板不透明度", OPACITIES, "%",
            () -> JadeLiquidConfig.OPACITY.get() * 100.0D, v -> JadeLiquidConfig.OPACITY.set(v / 100.0D));
        y += ROW_STEP;
        toggle(left, y, "配置界面面板", () -> JadeLiquidConfig.GUI_PANEL.get(), v -> JadeLiquidConfig.GUI_PANEL.set(v));
        y += ROW_STEP;
        toggle(left, y, "配置界面控件", () -> JadeLiquidConfig.GUI_WIDGETS.get(), v -> JadeLiquidConfig.GUI_WIDGETS.set(v));

        y = top;
        number(right, y, "悬浮窗延迟", DELAYS, " 毫秒",
            () -> (double) JadeLiquidConfig.DELAY_MS.get(), v -> JadeLiquidConfig.DELAY_MS.set(v.intValue()));
        y += ROW_STEP;
        toggle(right, y, "弹簧入场", () -> JadeLiquidConfig.ENTRANCE.get(), v -> JadeLiquidConfig.ENTRANCE.set(v));
        y += ROW_STEP;
        toggle(right, y, "淡出退场", () -> JadeLiquidConfig.EXIT.get(), v -> JadeLiquidConfig.EXIT.set(v));
        y += ROW_STEP;
        toggle(right, y, "同类目标交叉淡化", () -> JadeLiquidConfig.CROSSFADE.get(), v -> JadeLiquidConfig.CROSSFADE.set(v));
        y += ROW_STEP;
        toggle(right, y, "自适应延迟", () -> JadeLiquidConfig.ADAPTIVE_DELAY.get(), v -> JadeLiquidConfig.ADAPTIVE_DELAY.set(v));
        y += ROW_STEP;
        toggle(right, y, "流动进度条", () -> JadeLiquidConfig.LIQUID_PROGRESS.get(), v -> JadeLiquidConfig.LIQUID_PROGRESS.set(v));
        y += ROW_STEP;
        toggle(right, y, "流动血条", () -> JadeLiquidConfig.LIQUID_HEALTH.get(), v -> JadeLiquidConfig.LIQUID_HEALTH.set(v));
        y += ROW_STEP;
        toggle(right, y, "文字投影", () -> JadeLiquidConfig.TEXT_SHADOW.get(), v -> JadeLiquidConfig.TEXT_SHADOW.set(v));

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
            .bounds(this.width / 2 - 50, (int) (panelY() + panelH()) - 28, 100, 20)
            .build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(this.font, this.title, (int) panelX() + 12, (int) panelY() + 12, Skin.color(Skin.INK), false);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }
}

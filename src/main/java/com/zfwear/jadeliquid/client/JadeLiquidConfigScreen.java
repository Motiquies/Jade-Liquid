package com.zfwear.jadeliquid.client;

import com.zfwear.jadeliquid.GlassTier;
import com.zfwear.jadeliquid.JadeLiquidConfig;
import com.zfwear.jadeliquid.glass.GlassRenderer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** 本模组的设置界面：两列选项，全部用玻璃按钮。 */
public class JadeLiquidConfigScreen extends Screen {
    private static final int COL_W = 190;
    private static final int COL_GAP = 14;
    private static final int ROW_H = 19;
    private static final int ROW_STEP = 22;
    private static final int HEADER = 34;
    private static final int FOOTER = 36;
    private static final int[] DELAYS = {0, 60, 120, 150, 180, 250, 400};
    private static final int[] FROSTS = {0, 10, 20, 30, 40, 50, 60};
    private static final int[] RADII = {0, 1, 2, 3, 4, 5, 6, 8};
    private static final int[] BEVELS = {3, 5, 7, 9, 12, 16};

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
        return HEADER + 9 * ROW_STEP + FOOTER;
    }

    public float panelX() {
        return this.width / 2.0F - panelW() / 2.0F;
    }

    public float panelY() {
        return Math.max(4.0F, (this.height - panelH()) / 2.0F);
    }

    private static int nearestDelay(int value) {
        int best = DELAYS[0];
        for (int d : DELAYS) {
            if (Math.abs(d - value) < Math.abs(best - value)) {
                best = d;
            }
        }
        return best;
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

    private static int nearestFrost(double value) {
        int best = FROSTS[0];
        for (int f : FROSTS) {
            if (Math.abs(f - value * 100.0D) < Math.abs(best - value * 100.0D)) {
                best = f;
            }
        }
        return best;
    }

    private static void save() {
        JadeLiquidConfig.save();
        GlassRenderer.setCeiling(GlassTier.HIGH);
        GlassRenderer.resetFailure();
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

    @Override
    protected void init() {
        int left = this.width / 2 - (COL_W * 2 + COL_GAP) / 2;
        int right = left + COL_W + COL_GAP;
        int top = (int) panelY() + HEADER;

        toggle(left, top, "总开关", () -> JadeLiquidConfig.ENABLED.get(), v -> JadeLiquidConfig.ENABLED.set(v));
        int y = top + ROW_STEP;
        this.addRenderableWidget(CycleButton.<GlassTier>builder(tier -> Component.literal(tier.label))
            .withValues(GlassTier.values())
            .withInitialValue(JadeLiquidConfig.GLASS_TIER.get())
            .create(left, y, COL_W, ROW_H, Component.literal("玻璃档位"), (button, value) -> {
                JadeLiquidConfig.GLASS_TIER.set(value);
                save();
            }));
        y += ROW_STEP;
        toggle(left, y, "卡顿自动降档", () -> JadeLiquidConfig.AUTO_DOWNGRADE.get(), v -> JadeLiquidConfig.AUTO_DOWNGRADE.set(v));
        y += ROW_STEP;
        toggle(left, y, "边缘折射", () -> JadeLiquidConfig.REFRACTION.get(), v -> JadeLiquidConfig.REFRACTION.set(v));
        y += ROW_STEP;
        toggle(left, y, "流光（高档位）", () -> JadeLiquidConfig.SHIMMER.get(), v -> JadeLiquidConfig.SHIMMER.set(v));
        y += ROW_STEP;
        toggle(left, y, "配置界面玻璃化", () -> JadeLiquidConfig.GUI_GLASS.get(), v -> JadeLiquidConfig.GUI_GLASS.set(v));
        y += ROW_STEP;
        toggle(left, y, "按钮与滑块玻璃化", () -> JadeLiquidConfig.GUI_BUTTONS.get(), v -> JadeLiquidConfig.GUI_BUTTONS.set(v));
        y += ROW_STEP;
        this.addRenderableWidget(CycleButton.<Integer>builder(v -> Component.literal(v + " 像素"))
            .withValues(java.util.Arrays.stream(RADII).boxed().toList())
            .withInitialValue(nearest(JadeLiquidConfig.CORNER_RADIUS.get(), RADII))
            .create(left, y, COL_W, ROW_H, Component.literal("面板圆角"), (button, value) -> {
                JadeLiquidConfig.CORNER_RADIUS.set(value.doubleValue());
                save();
            }));
        y += ROW_STEP;
        this.addRenderableWidget(CycleButton.<Integer>builder(v -> Component.literal(v + " 像素"))
            .withValues(java.util.Arrays.stream(BEVELS).boxed().toList())
            .withInitialValue(nearest(JadeLiquidConfig.BEVEL_WIDTH.get(), BEVELS))
            .create(left, y, COL_W, ROW_H, Component.literal("边缘斜面"), (button, value) -> {
                JadeLiquidConfig.BEVEL_WIDTH.set(value.doubleValue());
                save();
            }));

        y = top;
        this.addRenderableWidget(CycleButton.<Integer>builder(v -> Component.literal(v + " 毫秒"))
            .withValues(java.util.Arrays.stream(DELAYS).boxed().toList())
            .withInitialValue(nearestDelay(JadeLiquidConfig.DELAY_MS.get()))
            .create(right, y, COL_W, ROW_H, Component.literal("悬浮窗延迟"), (button, value) -> {
                JadeLiquidConfig.DELAY_MS.set(value);
                save();
            }));
        y += ROW_STEP;
        toggle(right, y, "弹簧入场", () -> JadeLiquidConfig.ENTRANCE.get(), v -> JadeLiquidConfig.ENTRANCE.set(v));
        y += ROW_STEP;
        toggle(right, y, "淡出退场", () -> JadeLiquidConfig.EXIT.get(), v -> JadeLiquidConfig.EXIT.set(v));
        y += ROW_STEP;
        toggle(right, y, "同类目标交叉淡化", () -> JadeLiquidConfig.CROSSFADE.get(), v -> JadeLiquidConfig.CROSSFADE.set(v));
        y += ROW_STEP;
        toggle(right, y, "自适应延迟", () -> JadeLiquidConfig.ADAPTIVE_DELAY.get(), v -> JadeLiquidConfig.ADAPTIVE_DELAY.set(v));
        y += ROW_STEP;
        toggle(right, y, "液态进度条", () -> JadeLiquidConfig.LIQUID_PROGRESS.get(), v -> JadeLiquidConfig.LIQUID_PROGRESS.set(v));
        y += ROW_STEP;
        toggle(right, y, "液态血条", () -> JadeLiquidConfig.LIQUID_HEALTH.get(), v -> JadeLiquidConfig.LIQUID_HEALTH.set(v));
        y += ROW_STEP;
        this.addRenderableWidget(CycleButton.<Integer>builder(v -> Component.literal(v + "%"))
            .withValues(java.util.Arrays.stream(FROSTS).boxed().toList())
            .withInitialValue(nearestFrost(JadeLiquidConfig.FROST.get()))
            .create(right, y, COL_W, ROW_H, Component.literal("中心磨砂"), (button, value) -> {
                JadeLiquidConfig.FROST.set(value / 100.0D);
                save();
            }));
        y += ROW_STEP;
        toggle(right, y, "ModernUI 模糊联动", () -> JadeLiquidConfig.MODERNUI_BLUR_LINK.get(), v -> JadeLiquidConfig.MODERNUI_BLUR_LINK.set(v));

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
            .bounds(this.width / 2 - 50, (int) (panelY() + panelH()) - 28, 100, 20)
            .build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(this.font, this.title, (int) panelX() + 12, (int) panelY() + 12, 0xFFFFFF, true);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }
}

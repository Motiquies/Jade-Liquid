package com.zfwear.jadeliquid;

import net.neoforged.neoforge.common.ModConfigSpec;

/** 客户端配置（config/jadeliquid-client.toml）。 */
public final class JadeLiquidConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;

    public static final ModConfigSpec.EnumValue<GlassTier> GLASS_TIER;
    public static final ModConfigSpec.BooleanValue AUTO_DOWNGRADE;
    public static final ModConfigSpec.BooleanValue REFRACTION;
    public static final ModConfigSpec.BooleanValue SHIMMER;
    public static final ModConfigSpec.DoubleValue FROST;
    public static final ModConfigSpec.DoubleValue CORNER_RADIUS;
    public static final ModConfigSpec.DoubleValue BEVEL_WIDTH;
    public static final ModConfigSpec.BooleanValue MODERNUI_BLUR_LINK;

    public static final ModConfigSpec.IntValue DELAY_MS;
    public static final ModConfigSpec.BooleanValue ENTRANCE;
    public static final ModConfigSpec.BooleanValue EXIT;
    public static final ModConfigSpec.BooleanValue CROSSFADE;
    public static final ModConfigSpec.BooleanValue ADAPTIVE_DELAY;
    public static final ModConfigSpec.IntValue ADAPTIVE_THRESHOLD_MS;

    public static final ModConfigSpec.BooleanValue LIQUID_PROGRESS;
    public static final ModConfigSpec.BooleanValue LIQUID_HEALTH;

    public static final ModConfigSpec.BooleanValue GUI_GLASS;
    public static final ModConfigSpec.BooleanValue GUI_BUTTONS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Jade Liquid Glass 客户端设置").push("general");
        ENABLED = b.comment("总开关")
            .define("enabled", true);
        b.pop();

        b.comment("液态玻璃面板").push("glass");
        GLASS_TIER = b.comment("档位：OFF / LITE / STANDARD / HIGH")
            .defineEnum("tier", GlassTier.HIGH);
        AUTO_DOWNGRADE = b.comment("帧率偏低时自动降一档，帧率恢复后再升回")
            .define("autoDowngrade", true);
        REFRACTION = b.comment("高档位下的边缘折射")
            .define("refraction", true);
        SHIMMER = b.comment("高档位下的流光")
            .define("shimmer", true);
        FROST = b.comment("中心磨砂量（0 完全通透，1 完全磨砂）；边缘始终保持通透")
            .defineInRange("frost", 0.28D, 0.0D, 1.0D);
        MODERNUI_BLUR_LINK = b.comment("界面里检测到 ModernUI 已对背景做过整屏模糊时，自动把磨砂量降到 35%")
            .define("modernUiBlurLink", true);
        CORNER_RADIUS = b.comment("面板圆角半径（GUI 像素）；调小更方正")
            .defineInRange("cornerRadius", 3.0D, 0.0D, 10.0D);
        BEVEL_WIDTH = b.comment("边缘斜面宽度（GUI 像素）：越大透镜感越强、边缘越圆润")
            .defineInRange("bevelWidth", 7.0D, 2.0D, 20.0D);
        b.pop();

        b.comment("延迟与出入场动效").push("motion");
        DELAY_MS = b.comment("准星落到新目标后，悬浮窗延迟多少毫秒才显示（建议 120~180）")
            .defineInRange("delayMs", 150, 0, 500);
        ENTRANCE = b.comment("弹簧入场动效")
            .define("entrance", true);
        EXIT = b.comment("淡出退场动效")
            .define("exit", true);
        CROSSFADE = b.comment("同类目标之间切换时做内容交叉淡化，而不是整块重播入场")
            .define("crossfade", true);
        ADAPTIVE_DELAY = b.comment("自适应延迟：盯住一个目标较久后再换目标，不再延迟")
            .define("adaptiveDelay", true);
        ADAPTIVE_THRESHOLD_MS = b.comment("“盯住较久”的判定时长（毫秒）")
            .defineInRange("adaptiveThresholdMs", 1200, 200, 5000);
        b.pop();

        b.comment("内容层").push("content");
        LIQUID_PROGRESS = b.comment("进度条改成液态玻璃管（熔炉、生长、能量、流体等）")
            .define("liquidProgress", true);
        LIQUID_HEALTH = b.comment("实体血条改成液态玻璃管")
            .define("liquidHealth", true);
        b.pop();

        b.comment("Jade 配置界面").push("gui");
        GUI_GLASS = b.comment("Jade 配置界面的面板玻璃化")
            .define("guiGlass", true);
        GUI_BUTTONS = b.comment("Jade 配置界面的按钮与滑块玻璃化，并带悬停过渡")
            .define("guiButtons", true);
        b.pop();

        SPEC = b.build();
    }

    private JadeLiquidConfig() {
    }

    public static void save() {
        SPEC.save();
    }
}

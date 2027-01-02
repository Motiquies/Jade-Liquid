package com.zfwear.jadeliquid;

import com.zfwear.jadeliquid.theme.SkinMode;

import net.neoforged.neoforge.common.ModConfigSpec;

/** 客户端配置（config/jadeliquid-client.toml）。 */
public final class JadeLiquidConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;

    public static final ModConfigSpec.EnumValue<SkinMode> SKIN;
    public static final ModConfigSpec.DoubleValue SPEED;
    public static final ModConfigSpec.DoubleValue BAND;
    public static final ModConfigSpec.DoubleValue EDGE;
    public static final ModConfigSpec.DoubleValue RADIUS;
    public static final ModConfigSpec.DoubleValue OPACITY;
    public static final ModConfigSpec.BooleanValue TEXT_SHADOW;

    public static final ModConfigSpec.IntValue DELAY_MS;
    public static final ModConfigSpec.BooleanValue ENTRANCE;
    public static final ModConfigSpec.BooleanValue EXIT;
    public static final ModConfigSpec.BooleanValue CROSSFADE;
    public static final ModConfigSpec.BooleanValue ADAPTIVE_DELAY;
    public static final ModConfigSpec.IntValue ADAPTIVE_THRESHOLD_MS;

    public static final ModConfigSpec.BooleanValue LIQUID_PROGRESS;
    public static final ModConfigSpec.BooleanValue LIQUID_HEALTH;

    public static final ModConfigSpec.BooleanValue GUI_PANEL;
    public static final ModConfigSpec.BooleanValue GUI_WIDGETS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Jade Liquid 客户端设置").push("general");
        ENABLED = b.comment("总开关")
            .define("enabled", true);
        b.pop();

        b.comment("流动面板").push("flow");
        SKIN = b.comment("皮肤：AUTO 跟随 config/motiquies-menu-theme.txt，DARK / LIGHT 强制指定")
            .defineEnum("skin", SkinMode.AUTO);
        SPEED = b.comment("光带流速（像素每秒）")
            .defineInRange("speed", 110.0D, 10.0D, 400.0D);
        BAND = b.comment("面板内斜向光带强度（1 为标准）")
            .defineInRange("band", 1.0D, 0.0D, 2.0D);
        EDGE = b.comment("描边流光强度（1 为标准）")
            .defineInRange("edge", 1.0D, 0.0D, 2.0D);
        RADIUS = b.comment("面板圆角半径（GUI 像素）")
            .defineInRange("radius", 2.0D, 0.0D, 8.0D);
        OPACITY = b.comment("面板底面不透明度（越小越透明，1 为不透明）")
            .defineInRange("opacity", 0.55D, 0.1D, 1.0D);
        TEXT_SHADOW = b.comment("文字投影：面板透明时投影会透出来看成重影，默认关")
            .define("textShadow", false);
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
        LIQUID_PROGRESS = b.comment("进度条改成流动液面（熔炉、生长、能量、流体等）")
            .define("liquidProgress", true);
        LIQUID_HEALTH = b.comment("实体血条改成流动液面")
            .define("liquidHealth", true);
        b.pop();

        b.comment("Jade 配置界面").push("gui");
        GUI_PANEL = b.comment("Jade 配置界面的面板换成流动面板")
            .define("guiPanel", true);
        GUI_WIDGETS = b.comment("Jade 配置界面的按钮与滑块换成同一套皮肤，并带悬停过渡")
            .define("guiWidgets", true);
        b.pop();

        SPEC = b.build();
    }

    private JadeLiquidConfig() {
    }

    public static void save() {
        SPEC.save();
    }
}

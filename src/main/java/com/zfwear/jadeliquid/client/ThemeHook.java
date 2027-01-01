package com.zfwear.jadeliquid.client;

import com.zfwear.jadeliquid.JadeLiquidConfig;
import com.zfwear.jadeliquid.glass.GlassRenderer;
import com.zfwear.jadeliquid.glass.GlassStyle;

import snownee.jade.api.theme.Theme;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.impl.theme.ThemeHelper;

/**
 * 把当前 Jade 主题的三个框样式换成玻璃样式；玻璃不可用或被关掉时换回原样式。
 * 每帧检查一次，所以换主题、资源重载、Jade 更新之后都会自动重新挂接。
 */
public final class ThemeHook {
    private ThemeHook() {
    }

    public static void ensureStyles() {
        Theme theme = ThemeHelper.theme.getValue();
        if (theme == null) {
            return;
        }
        boolean glass = JadeLiquidConfig.ENABLED.get() && GlassRenderer.available();
        apply(theme, 0, glass);
        apply(theme, 1, glass);
        apply(theme, 2, glass);
    }

    private static void apply(Theme theme, int slot, boolean glass) {
        BoxStyle current = slot == 0 ? theme.tooltipStyle : (slot == 1 ? theme.nestedBoxStyle : theme.viewGroupStyle);
        if (glass) {
            if (!(current instanceof GlassStyle)) {
                GlassStyle.Kind kind = switch (slot) {
                    case 0 -> GlassStyle.Kind.ROOT;
                    case 1 -> GlassStyle.Kind.NESTED;
                    default -> GlassStyle.Kind.VIEW_GROUP;
                };
                set(theme, slot, new GlassStyle(current, kind));
            }
        } else if (current instanceof GlassStyle style) {
            set(theme, slot, style.original);
        }
    }

    private static void set(Theme theme, int slot, BoxStyle style) {
        if (slot == 0) {
            theme.tooltipStyle = style;
        } else if (slot == 1) {
            theme.nestedBoxStyle = style;
        } else {
            theme.viewGroupStyle = style;
        }
    }
}

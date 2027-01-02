package com.zfwear.jadeliquid.client;

import com.zfwear.jadeliquid.JadeLiquidConfig;
import com.zfwear.jadeliquid.flow.FlowRenderer;
import com.zfwear.jadeliquid.flow.FlowStyle;

import snownee.jade.api.theme.Theme;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.impl.theme.ThemeHelper;

/**
 * 把当前 Jade 主题的三个框样式换成流动面板；着色器不可用或被关掉时换回原样式。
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
        boolean flow = JadeLiquidConfig.ENABLED.get() && FlowRenderer.available();
        apply(theme, 0, flow);
        apply(theme, 1, flow);
        apply(theme, 2, flow);
    }

    private static void apply(Theme theme, int slot, boolean flow) {
        BoxStyle current = slot == 0 ? theme.tooltipStyle : (slot == 1 ? theme.nestedBoxStyle : theme.viewGroupStyle);
        if (flow) {
            if (!(current instanceof FlowStyle)) {
                FlowStyle.Kind kind = switch (slot) {
                    case 0 -> FlowStyle.Kind.ROOT;
                    case 1 -> FlowStyle.Kind.NESTED;
                    default -> FlowStyle.Kind.VIEW_GROUP;
                };
                set(theme, slot, new FlowStyle(current, kind));
            }
        } else if (current instanceof FlowStyle style) {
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

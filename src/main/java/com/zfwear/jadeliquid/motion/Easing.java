package com.zfwear.jadeliquid.motion;

/** 入场、退场与交叉淡化用到的缓动函数。 */
public final class Easing {
    private Easing() {
    }

    public static float clamp01(float t) {
        return t < 0.0F ? 0.0F : (Math.min(t, 1.0F));
    }

    public static float easeOutCubic(float t) {
        float u = 1.0F - clamp01(t);
        return 1.0F - u * u * u;
    }

    public static float smoothstep(float t) {
        float c = clamp01(t);
        return c * c * (3.0F - 2.0F * c);
    }

    /** 从 0.94 弹到 1，中途略微过冲再回落，像液滴落定。 */
    public static float springScale(float t) {
        float c = clamp01(t);
        return 1.0F - 0.06F * (float) (Math.exp(-7.0D * c) * Math.cos(11.0D * c));
    }
}

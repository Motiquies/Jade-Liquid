package com.zfwear.jadeliquid;

/** 液态玻璃档位：越高越接近真实磨砂玻璃，越低越省。 */
public enum GlassTier {
    OFF("关（保持 Jade 原样式）"),
    LITE("轻量（着色与描边，不模糊）"),
    STANDARD("标准（区域磨砂）"),
    HIGH("高（磨砂 + 边缘折射 + 流光）");

    public final String label;

    GlassTier(String label) {
        this.label = label;
    }

    public boolean usesBlur() {
        return this == STANDARD || this == HIGH;
    }
}

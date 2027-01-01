package com.zfwear.jadeliquid.glass;

/**
 * 一块玻璃的材质参数。长度类参数（radius、bevel）以面板自身像素为单位。
 *
 * <p>折射模型：一块中间厚、边缘薄的凸透镜。bevel 是边缘斜面宽度，ior 是折射率，
 * dispersion 是三个颜色通道折射率的差值，refract 是厚度系数（0 即不做折射），
 * magnify 是中心放大程度。</p>
 *
 * <p>圆角半径与斜面宽度现在统一由配置项 {@code glass.cornerRadius} 与 {@code glass.bevelWidth}
 * 决定；这里的 radius 与 bevel 只是样式默认值，渲染时会被配置值覆盖。</p>
 */
public final class GlassParams {
    public final float radius;
    public final float bevel;
    public final float ior;
    public final float dispersion;
    public final float refract;
    public final float magnify;
    public final float specular;
    public final float shininess;
    public final float fresnel;
    public final float innerShadow;
    public final float rim;
    public final float tintR;
    public final float tintG;
    public final float tintB;
    public final float tintAmt;
    public final boolean blur;
    public final boolean shimmer;

    private GlassParams(Builder b) {
        this.radius = b.radius;
        this.bevel = b.bevel;
        this.ior = b.ior;
        this.dispersion = b.dispersion;
        this.refract = b.refract;
        this.magnify = b.magnify;
        this.specular = b.specular;
        this.shininess = b.shininess;
        this.fresnel = b.fresnel;
        this.innerShadow = b.innerShadow;
        this.rim = b.rim;
        this.tintR = b.tintR;
        this.tintG = b.tintG;
        this.tintB = b.tintB;
        this.tintAmt = b.tintAmt;
        this.blur = b.blur;
        this.shimmer = b.shimmer;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private float radius = 4.0F;
        private float bevel = 8.0F;
        private float ior = 1.5F;
        private float dispersion = 0.02F;
        private float refract = 1.0F;
        private float magnify = 0.0F;
        private float specular = 0.7F;
        private float shininess = 50.0F;
        private float fresnel = 0.45F;
        private float innerShadow = 0.2F;
        private float rim = 0.4F;
        private float tintR = 0.06F;
        private float tintG = 0.07F;
        private float tintB = 0.10F;
        private float tintAmt = 0.45F;
        private boolean blur;
        private boolean shimmer;

        public Builder radius(float v) {
            this.radius = v;
            return this;
        }

        public Builder bevel(float v) {
            this.bevel = v;
            return this;
        }

        public Builder ior(float v) {
            this.ior = v;
            return this;
        }

        public Builder dispersion(float v) {
            this.dispersion = v;
            return this;
        }

        public Builder refract(float v) {
            this.refract = v;
            return this;
        }

        public Builder magnify(float v) {
            this.magnify = v;
            return this;
        }

        public Builder specular(float v) {
            this.specular = v;
            return this;
        }

        public Builder shininess(float v) {
            this.shininess = v;
            return this;
        }

        public Builder fresnel(float v) {
            this.fresnel = v;
            return this;
        }

        public Builder innerShadow(float v) {
            this.innerShadow = v;
            return this;
        }

        public Builder rim(float v) {
            this.rim = v;
            return this;
        }

        public Builder tint(float r, float g, float b, float amount) {
            this.tintR = r;
            this.tintG = g;
            this.tintB = b;
            this.tintAmt = amount;
            return this;
        }

        public Builder blur(boolean v) {
            this.blur = v;
            return this;
        }

        public Builder shimmer(boolean v) {
            this.shimmer = v;
            return this;
        }

        public GlassParams build() {
            return new GlassParams(this);
        }
    }

    /** 悬浮窗主面板：实时区域磨砂 + 真折射。 */
    public static final GlassParams ROOT = builder()
        .radius(3.0F).bevel(7.0F).ior(1.52F).dispersion(0.035F).refract(1.0F).magnify(0.03F)
        .specular(0.90F).shininess(60.0F).fresnel(0.55F).innerShadow(0.25F).rim(0.55F)
        .tint(0.08F, 0.09F, 0.12F, 0.36F)
        .blur(true).shimmer(true)
        .build();

    /** 面板内的小框：只着色与描边，折射很弱。 */
    public static final GlassParams NESTED = builder()
        .radius(2.0F).bevel(3.0F).ior(1.45F).dispersion(0.02F).refract(0.6F).magnify(0.01F)
        .specular(0.60F).shininess(40.0F).fresnel(0.40F).innerShadow(0.18F).rim(0.35F)
        .tint(0.07F, 0.08F, 0.11F, 0.42F)
        .build();

    public static final GlassParams VIEW_GROUP = builder()
        .radius(2.0F).bevel(3.0F).ior(1.45F).dispersion(0.02F).refract(0.6F).magnify(0.01F)
        .specular(0.60F).shininess(40.0F).fresnel(0.40F).innerShadow(0.18F).rim(0.40F)
        .tint(0.06F, 0.07F, 0.10F, 0.45F)
        .build();

    /** 配置界面的大面板。 */
    public static final GlassParams GUI_PANEL = builder()
        .radius(3.0F).bevel(8.0F).ior(1.50F).dispersion(0.03F).refract(1.0F).magnify(0.02F)
        .specular(0.80F).shininess(60.0F).fresnel(0.50F).innerShadow(0.22F).rim(0.50F)
        .tint(0.09F, 0.10F, 0.13F, 0.34F)
        .blur(true)
        .build();

    public static final GlassParams BUTTON = builder()
        .radius(3.0F).bevel(4.0F).ior(1.45F).dispersion(0.02F).refract(0.6F).magnify(0.0F)
        .specular(0.70F).shininess(50.0F).fresnel(0.45F).innerShadow(0.20F).rim(0.40F)
        .tint(0.10F, 0.12F, 0.16F, 0.60F)
        .build();

    public static final GlassParams SLIDER = builder()
        .radius(2.0F).bevel(3.0F).ior(1.45F).dispersion(0.02F).refract(0.5F).magnify(0.0F)
        .specular(0.65F).shininess(45.0F).fresnel(0.40F).innerShadow(0.18F).rim(0.35F)
        .tint(0.08F, 0.09F, 0.12F, 0.62F)
        .build();
}

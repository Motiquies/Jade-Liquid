package com.zfwear.jadeliquid.glass;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import com.zfwear.jadeliquid.GlassTier;
import com.zfwear.jadeliquid.JadeLiquidConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;

/**
 * 液态玻璃绘制：只处理一块面板所在的矩形。
 *
 * <p>每帧最多：主画面该矩形降采样到半分辨率 →（标准与高档位）在四分之一分辨率上做可分离模糊 →
 * 一张四边形按凸透镜模型做斯涅尔折射、色散、菲涅尔与高光后贴回原位。不做整屏后处理；
 * 轻量档只做降采样不做模糊，玻璃更通透。</p>
 */
public final class GlassRenderer {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** 模糊采样会越过面板边缘，拷贝区域向外多取这么多帧缓冲像素。 */
    private static final float PAD_PX = 16.0F;
    private static final long T0 = System.nanoTime();
    /** 光照方向（左上前方）：高光落在受光侧边缘，背光侧留内阴影。 */
    private static final float LIGHT_X = -0.45F;
    private static final float LIGHT_Y = 0.65F;
    private static final float LIGHT_Z = 0.62F;

    private static volatile boolean failed;
    private static volatile GlassTier ceiling = GlassTier.HIGH;
    /** 最近一次真正尝试绘制玻璃的时间（纳秒），看门狗据此判断该不该累计慢帧。 */
    private static volatile long lastDraw;

    private GlassRenderer() {
    }

    public static boolean available() {
        return !failed && GlassShaders.glass() != null;
    }

    public static GlassTier effectiveTier() {
        GlassTier configured = JadeLiquidConfig.GLASS_TIER.get();
        if (!JadeLiquidConfig.AUTO_DOWNGRADE.get()) {
            return configured;
        }
        return ceiling.ordinal() < configured.ordinal() ? ceiling : configured;
    }

    /** 最近一次真正尝试绘制玻璃是否发生在给定时间窗（纳秒）内。 */
    public static boolean recentlyDrawn(long windowNanos) {
        long t = lastDraw;
        return t != 0L && System.nanoTime() - t <= windowNanos;
    }

    public static GlassTier ceiling() {
        return ceiling;
    }

    public static void setCeiling(GlassTier tier) {
        ceiling = tier;
    }

    public static void resetFailure() {
        failed = false;
    }

    /**
     * 在当前 GUI 位姿下画一块玻璃。
     *
     * @param hover 0~1 的悬停程度，用来提亮与加强描边
     * @return 是否画成功；false 时调用方应回退到原样式
     */
    public static boolean draw(GuiGraphics g, float x, float y, float w, float h, float alpha, GlassParams p, float hover) {
        if (failed || alpha <= 0.004F) {
            return false;
        }
        ShaderInstance glass = GlassShaders.glass();
        if (glass == null) {
            return false;
        }
        GlassTier configured = effectiveTier();
        if (configured == GlassTier.OFF) {
            // 档位为“关”：交给调用方回退到 Jade 原样式。
            return false;
        }
        GlassTier tier = p.blur ? configured : GlassTier.LITE;
        // 折射需要一张背景拷贝，而拷贝本身也用模糊着色器的降采样通道来做。
        ShaderInstance blur = GlassShaders.blur();
        lastDraw = System.nanoTime();
        try {
            return draw0(g, x, y, w, h, alpha, p, hover, tier, blur, glass);
        } catch (Throwable t) {
            failed = true;
            LOGGER.warn("[jadeliquid] 玻璃渲染异常，已回退到 Jade 原样式", t);
            GlassTargets.destroy();
            return false;
        }
    }

    private static boolean draw0(GuiGraphics g, float x, float y, float w, float h, float alpha, GlassParams p, float hover,
                                 GlassTier tier, ShaderInstance blur, ShaderInstance glass) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        if (main == null || w <= 0.5F || h <= 0.5F) {
            return false;
        }
        int fbW = main.width;
        int fbH = main.height;
        int mainTex = main.getColorTextureId();
        if (fbW <= 0 || fbH <= 0 || mainTex <= 0) {
            return false;
        }

        // 面板四角经当前位姿与投影变换到帧缓冲像素，缩放、位移入场都自动成立。
        Matrix4f mvp = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(g.pose().last().pose());
        Vector4f a = mvp.transform(new Vector4f(x, y, 0.0F, 1.0F));
        Vector4f b = mvp.transform(new Vector4f(x + w, y + h, 0.0F, 1.0F));
        if (a.w <= 1.0E-5F || b.w <= 1.0E-5F) {
            return false;
        }
        float ax = (a.x / a.w * 0.5F + 0.5F) * fbW;
        float ay = (a.y / a.w * 0.5F + 0.5F) * fbH;
        float bx = (b.x / b.w * 0.5F + 0.5F) * fbW;
        float by = (b.y / b.w * 0.5F + 0.5F) * fbH;
        float minX = Math.min(ax, bx);
        float maxX = Math.max(ax, bx);
        float minY = Math.min(ay, by);
        float maxY = Math.max(ay, by);
        float pxScale = (maxX - minX) / w;
        if (!(pxScale > 0.01F) || maxX - minX < 1.0F || maxY - minY < 1.0F) {
            return false;
        }

        float rMinX = Math.max(0.0F, minX - PAD_PX);
        float rMinY = Math.max(0.0F, minY - PAD_PX);
        float rMaxX = Math.min(fbW, maxX + PAD_PX);
        float rMaxY = Math.min(fbH, maxY + PAD_PX);

        int prevTex0 = RenderSystem.getShaderTexture(0);
        int prevTex1 = RenderSystem.getShaderTexture(1);
        boolean copied = false;
        boolean blurred = false;
        int sampleTex = 0;
        float texScaleX = 1.0F;
        float texScaleY = 1.0F;

        if (blur != null) {
            int hw = Math.min((int) Math.ceil((rMaxX - rMinX) * 0.5F), GlassTargets.MAX_HALF_W);
            int hh = Math.min((int) Math.ceil((rMaxY - rMinY) * 0.5F), GlassTargets.MAX_HALF_H);
            int qw = Math.min((int) Math.ceil(hw * 0.5F), GlassTargets.MAX_HALF_W / 2);
            int qh = Math.min((int) Math.ceil(hh * 0.5F), GlassTargets.MAX_HALF_H / 2);
            if (hw >= 2 && hh >= 2 && qw >= 1 && qh >= 1 && GlassTargets.ensure(hw, hh, qw, qh)) {
                // 先把已排队的绘制刷进主画面，降采样才能取到完整背景。
                g.flush();
                int prevDraw = GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
                int prevRead = GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
                int[] viewport = new int[4];
                GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
                boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
                int[] sbox = new int[4];
                if (scissor) {
                    GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, sbox);
                }
                try {
                    RenderSystem.disableScissor();
                    float u0 = rMinX / fbW;
                    float v0 = rMinY / fbH;
                    float us = (rMaxX - rMinX) / fbW;
                    float vs = (rMaxY - rMinY) / fbH;

                    bindTarget(GlassTargets.halfFbo(), hw, hh);
                    blurPass(blur, mainTex, 0.0F, u0, v0, us, vs, 1.0F / fbW, 1.0F / fbH, 1.0F, 0.0F, 1.0F);

                    float hu = hw / (float) GlassTargets.halfW();
                    float hv = hh / (float) GlassTargets.halfH();
                    copied = true;
                    sampleTex = GlassTargets.halfTex();
                    texScaleX = hu;
                    texScaleY = hv;

                    if (tier.usesBlur()) {
                        float qu = qw / (float) GlassTargets.quarterW();
                        float qv = qh / (float) GlassTargets.quarterH();
                        bindTarget(GlassTargets.quarterAFbo(), qw, qh);
                        blurPass(blur, GlassTargets.halfTex(), 1.0F, 0.0F, 0.0F, hu, hv,
                            1.0F / GlassTargets.halfW(), 1.0F / GlassTargets.halfH(), 1.0F, 0.0F, 1.0F);

                        bindTarget(GlassTargets.quarterBFbo(), qw, qh);
                        blurPass(blur, GlassTargets.quarterATex(), 1.0F, 0.0F, 0.0F, qu, qv,
                            1.0F / GlassTargets.quarterW(), 1.0F / GlassTargets.quarterH(), 0.0F, 1.0F, 1.0F);

                        if (tier == GlassTier.HIGH) {
                            bindTarget(GlassTargets.quarterAFbo(), qw, qh);
                            blurPass(blur, GlassTargets.quarterBTex(), 1.0F, 0.0F, 0.0F, qu, qv,
                                1.0F / GlassTargets.quarterW(), 1.0F / GlassTargets.quarterH(), 1.0F, 0.0F, 2.0F);
                            bindTarget(GlassTargets.quarterBFbo(), qw, qh);
                            blurPass(blur, GlassTargets.quarterATex(), 1.0F, 0.0F, 0.0F, qu, qv,
                                1.0F / GlassTargets.quarterW(), 1.0F / GlassTargets.quarterH(), 0.0F, 1.0F, 2.0F);
                        }
                        sampleTex = GlassTargets.quarterBTex();
                        texScaleX = qu;
                        texScaleY = qv;
                        blurred = true;
                    }
                } finally {
                    GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, prevRead);
                    GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, prevDraw);
                    GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, prevDraw);
                    GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
                    if (scissor) {
                        RenderSystem.enableScissor(sbox[0], sbox[1], sbox[2], sbox[3]);
                    }
                }
            }
        }

        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.colorMask(true, true, true, true);

        boolean high = tier == GlassTier.HIGH;
        float lift = hover * 0.05F;
        RenderSystem.setShader(() -> glass);
        set(glass, "InvFbX", 1.0F / fbW);
        set(glass, "InvFbY", 1.0F / fbH);
        set(glass, "PanelMinX", minX / fbW);
        set(glass, "PanelMinY", minY / fbH);
        set(glass, "PanelSizeX", (maxX - minX) / fbW);
        set(glass, "PanelSizeY", (maxY - minY) / fbH);
        set(glass, "RegionMinX", rMinX / fbW);
        set(glass, "RegionMinY", rMinY / fbH);
        set(glass, "RegionSizeX", (rMaxX - rMinX) / fbW);
        set(glass, "RegionSizeY", (rMaxY - rMinY) / fbH);
        set(glass, "TexScaleX", texScaleX);
        set(glass, "TexScaleY", texScaleY);
        set(glass, "Radius", JadeLiquidConfig.CORNER_RADIUS.get().floatValue() * pxScale);
        set(glass, "PxScale", pxScale);
        set(glass, "TexOn", copied ? 1.0F : 0.0F);
        // 磨砂量只在真的做过模糊拷贝时才有意义；界面里若 ModernUI 已模糊过背景，再降一档。
        set(glass, "Frost", blurred ? frost(mc) : 0.0F);
        set(glass, "Refract", JadeLiquidConfig.REFRACTION.get() ? p.refract : 0.0F);
        set(glass, "Bevel", JadeLiquidConfig.BEVEL_WIDTH.get().floatValue());
        set(glass, "Ior", p.ior);
        set(glass, "Dispersion", p.dispersion);
        set(glass, "Magnify", p.magnify);
        set(glass, "Specular", p.specular);
        set(glass, "Shininess", p.shininess);
        set(glass, "Fresnel", p.fresnel);
        set(glass, "InnerShadow", p.innerShadow);
        set(glass, "LightX", LIGHT_X);
        set(glass, "LightY", LIGHT_Y);
        set(glass, "LightZ", LIGHT_Z);
        set(glass, "Alpha", alpha);
        set(glass, "Time", (float) (((System.nanoTime() - T0) / 1_000_000_000.0D) % 1000.0D));
        set(glass, "Shimmer", high && p.shimmer && JadeLiquidConfig.SHIMMER.get() ? 1.0F : 0.0F);
        set(glass, "Rim", p.rim + hover * 0.30F);
        set(glass, "TintR", p.tintR + lift);
        set(glass, "TintG", p.tintG + lift);
        set(glass, "TintB", p.tintB + lift);
        set(glass, "TintAmt", p.tintAmt);
        // 没有背景拷贝时不能绑主画面：主画面正是当前的绘制目标，会形成 GL 反馈环，绑一张占位贴图。
        RenderSystem.setShaderTexture(0, copied ? sampleTex : GlassTargets.dummyTex());
        RenderSystem.setShaderTexture(1, blurred ? GlassTargets.quarterBTex() : (copied ? sampleTex : GlassTargets.dummyTex()));

        Matrix4f pose = g.pose().last().pose();
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        builder.addVertex(pose, x, y, 0.0F);
        builder.addVertex(pose, x + w, y, 0.0F);
        builder.addVertex(pose, x + w, y + h, 0.0F);
        builder.addVertex(pose, x, y + h, 0.0F);
        BufferUploader.drawWithShader(builder.buildOrThrow());
        RenderSystem.depthMask(true);

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderTexture(0, prevTex0);
        RenderSystem.setShaderTexture(1, prevTex1);
        return true;
    }

    /** 中心磨砂量：配置值 × ModernUI 已模糊背景时的折减。 */
    private static float frost(Minecraft mc) {
        float base = JadeLiquidConfig.FROST.get().floatValue();
        if (base <= 0.0F) {
            return 0.0F;
        }
        if (JadeLiquidConfig.MODERNUI_BLUR_LINK.get() && mc.screen != null && ModernUiBlur.active()) {
            return base * 0.35F;
        }
        return base;
    }

    /** 读取 ModernUI 的整屏模糊开关（可选依赖，用反射拿，缺失即视为未开启）。 */
    private static final class ModernUiBlur {
        private static final java.lang.reflect.Field EFFECT = field("sBlurEffect");

        private static java.lang.reflect.Field field(String name) {
            try {
                return Class.forName("icyllis.modernui.mc.BlurHandler").getField(name);
            } catch (Throwable ignored) {
                return null;
            }
        }

        static boolean active() {
            try {
                return EFFECT != null && EFFECT.getBoolean(null);
            } catch (Throwable ignored) {
                return false;
            }
        }
    }

    private static void bindTarget(int fbo, int w, int h) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glViewport(0, 0, w, h);
    }

    private static void blurPass(ShaderInstance blur, int srcTex, float mode, float u0, float v0, float us, float vs,
                                 float texelX, float texelY, float dirX, float dirY, float step) {
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.setShader(() -> blur);
        set(blur, "Mode", mode);
        set(blur, "UvMinX", u0);
        set(blur, "UvMinY", v0);
        set(blur, "UvSizeX", us);
        set(blur, "UvSizeY", vs);
        set(blur, "TexelX", texelX);
        set(blur, "TexelY", texelY);
        set(blur, "DirX", dirX);
        set(blur, "DirY", dirY);
        set(blur, "Step", step);
        RenderSystem.setShaderTexture(0, srcTex);
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        builder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, 0.0F);
        builder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, 0.0F);
        builder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, 1.0F);
        builder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(builder.buildOrThrow());
    }

    private static void set(ShaderInstance shader, String name, float value) {
        Uniform uniform = shader.getUniform(name);
        if (uniform != null) {
            uniform.set(value);
        }
    }
}

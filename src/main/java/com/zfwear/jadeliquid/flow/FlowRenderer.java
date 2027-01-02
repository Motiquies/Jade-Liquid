package com.zfwear.jadeliquid.flow;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import com.zfwear.jadeliquid.JadeLiquidConfig;
import com.zfwear.jadeliquid.theme.Skin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.slf4j.Logger;

/**
 * 流动面板：纸感底色 + 斜向流动光带 + 沿周长流动的描边流光。
 *
 * <p>一张四边形、一次绘制，不采样帧缓冲、不做模糊、不做离屏目标——开销远低于原来的玻璃。
 * 颜色全部来自 {@link Skin}，所以面板和服务器菜单同一套皮肤。</p>
 */
public final class FlowRenderer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long T0 = System.nanoTime();

    private static volatile boolean failed;

    private FlowRenderer() {
    }

    /** 面板类别：决定不透明度、光带与流光强度。 */
    public enum Kind {
        /** Jade 的主信息栏：效果全开。 */
        ROOT(1.0F, 1.0F, 1.0F),
        /** 嵌套框与分组框：光带减半，流光很淡。 */
        NESTED(0.95F, 0.55F, 0.30F),
        /** Jade 配置界面里的大面板。 */
        PANEL(1.0F, 0.85F, 0.70F);

        final float opacity;
        final float band;
        final float edge;

        Kind(float opacity, float band, float edge) {
            this.opacity = opacity;
            this.band = band;
            this.edge = edge;
        }
    }

    public static boolean available() {
        return !failed && FlowShaders.flow() != null;
    }

    public static void resetFailure() {
        failed = false;
    }

    /**
     * 在当前 GUI 位姿下画一块流动面板。
     *
     * @param hover 0~1 的悬停程度
     * @return 是否画成功；false 时调用方应回退到原样式
     */
    public static boolean draw(GuiGraphics g, float x, float y, float w, float h, float alpha, float hover, Kind kind) {
        if (failed || alpha <= 0.004F || w <= 0.5F || h <= 0.5F) {
            return false;
        }
        ShaderInstance shader = FlowShaders.flow();
        if (shader == null) {
            return false;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            RenderTarget main = mc.getMainRenderTarget();
            if (main == null || main.width <= 0 || main.height <= 0) {
                return false;
            }
            int fbW = main.width;
            int fbH = main.height;
            // 面板四角经当前位姿与投影变换到帧缓冲像素，缩放、位移入场都自动成立。
            Matrix4f mvp = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(g.pose().last().pose());
            Vector4f a = mvp.transform(new Vector4f(x, y, 0.0F, 1.0F));
            Vector4f b = mvp.transform(new Vector4f(x + w, y + h, 0.0F, 1.0F));
            if (a.w <= 1.0E-5F || b.w <= 1.0E-5F) {
                return false;
            }
            float ax = (a.x / a.w * 0.5F + 0.5F) * fbW;
            float bx = (b.x / b.w * 0.5F + 0.5F) * fbW;
            float pxScale = Math.abs(bx - ax) / w;
            if (!(pxScale > 0.01F)) {
                return false;
            }

            g.flush();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            RenderSystem.disableCull();
            RenderSystem.depthMask(false);
            RenderSystem.colorMask(true, true, true, true);

            RenderSystem.setShader(() -> shader);
            set(shader, "SizeX", w);
            set(shader, "SizeY", h);
            set(shader, "PxScale", pxScale);
            set(shader, "Radius", JadeLiquidConfig.RADIUS.get().floatValue() * pxScale);
            set(shader, "Time", (float) (((System.nanoTime() - T0) / 1_000_000_000.0D) % 3600.0D));
            set(shader, "Alpha", alpha * kind.opacity * JadeLiquidConfig.OPACITY.get().floatValue());
            set(shader, "Hover", hover);
            set(shader, "Band", JadeLiquidConfig.BAND.get().floatValue() * kind.band);
            set(shader, "Edge", JadeLiquidConfig.EDGE.get().floatValue() * kind.edge);
            set(shader, "Speed", JadeLiquidConfig.SPEED.get().floatValue());
            setColor(shader, "Paper", Skin.color(Skin.PAPER));
            setColor(shader, "Paper2", Skin.color(Skin.SELECTION));
            setColor(shader, "Line", Skin.color(Skin.LINE));
            setColor(shader, "Glow", Skin.color(Skin.SUNLIGHT));

            Matrix4f pose = g.pose().last().pose();
            BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            builder.addVertex(pose, x, y, 0.0F).setUv(0.0F, 0.0F);
            builder.addVertex(pose, x + w, y, 0.0F).setUv(w, 0.0F);
            builder.addVertex(pose, x + w, y + h, 0.0F).setUv(w, h);
            builder.addVertex(pose, x, y + h, 0.0F).setUv(0.0F, h);
            BufferUploader.drawWithShader(builder.buildOrThrow());
            RenderSystem.depthMask(true);

            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            return true;
        } catch (Throwable t) {
            failed = true;
            LOGGER.warn("[jadeliquid] 流动面板渲染异常，已回退到 Jade 原样式", t);
            return false;
        }
    }

    private static void setColor(ShaderInstance shader, String prefix, int argb) {
        set(shader, prefix + "R", ((argb >> 16) & 0xFF) / 255.0F);
        set(shader, prefix + "G", ((argb >> 8) & 0xFF) / 255.0F);
        set(shader, prefix + "B", (argb & 0xFF) / 255.0F);
    }

    private static void set(ShaderInstance shader, String name, float value) {
        Uniform uniform = shader.getUniform(name);
        if (uniform != null) {
            uniform.set(value);
        }
    }
}

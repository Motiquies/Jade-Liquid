package com.zfwear.jadeliquid.glass;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

/**
 * 玻璃模糊用的三个小离屏目标：半分辨率一份、四分之一分辨率两份（模糊横竖各一次）。
 * 只增不减地分配，尺寸向上取整到 32 / 16 的倍数，避免面板尺寸变化时反复重建。
 */
public final class GlassTargets {
    public static final int MAX_HALF_W = 1024;
    public static final int MAX_HALF_H = 512;

    private static int halfFbo;
    private static int halfTex;
    private static int halfW;
    private static int halfH;

    private static int qAFbo;
    private static int qATex;
    private static int qBFbo;
    private static int qBTex;
    private static int qW;
    private static int qH;

    private static int dummyTex;

    private GlassTargets() {
    }

    public static boolean ensure(int hw, int hh, int qw, int qh) {
        int a = roundUp(hw, 32);
        int b = roundUp(hh, 32);
        int c = roundUp(qw, 16);
        int d = roundUp(qh, 16);
        if (halfTex == 0 || a > halfW || b > halfH) {
            int[] created = createTarget(a, b);
            if (created == null) {
                return false;
            }
            delete(halfFbo, halfTex);
            halfFbo = created[0];
            halfTex = created[1];
            halfW = a;
            halfH = b;
        }
        if (qATex == 0 || qBTex == 0 || c > qW || d > qH) {
            int[] first = createTarget(c, d);
            int[] second = createTarget(c, d);
            if (first == null || second == null) {
                if (first != null) {
                    delete(first[0], first[1]);
                }
                if (second != null) {
                    delete(second[0], second[1]);
                }
                return false;
            }
            delete(qAFbo, qATex);
            delete(qBFbo, qBTex);
            qAFbo = first[0];
            qATex = first[1];
            qBFbo = second[0];
            qBTex = second[1];
            qW = c;
            qH = d;
        }
        return true;
    }

    public static int halfFbo() {
        return halfFbo;
    }

    public static int halfTex() {
        return halfTex;
    }

    public static int halfW() {
        return halfW;
    }

    public static int halfH() {
        return halfH;
    }

    public static int quarterAFbo() {
        return qAFbo;
    }

    public static int quarterATex() {
        return qATex;
    }

    public static int quarterBFbo() {
        return qBFbo;
    }

    public static int quarterBTex() {
        return qBTex;
    }

    public static int quarterW() {
        return qW;
    }

    public static int quarterH() {
        return qH;
    }

    /**
     * 1x1 占位贴图。不做模糊时绑在采样器上，避免“边写主画面边读主画面”的反馈环。
     *
     * @return 贴图 id；创建失败时返回 0（着色器在未模糊时不会取样，绑 0 也不会出错）
     */
    public static int dummyTex() {
        if (dummyTex != 0) {
            return dummyTex;
        }
        int tex = GL11.glGenTextures();
        if (tex == 0) {
            return 0;
        }
        int prevTex = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, 1, 1, 0,
            GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevTex);
        dummyTex = tex;
        return tex;
    }

    public static void destroy() {
        delete(halfFbo, halfTex);
        delete(qAFbo, qATex);
        delete(qBFbo, qBTex);
        if (dummyTex != 0) {
            GL11.glDeleteTextures(dummyTex);
        }
        halfFbo = halfTex = halfW = halfH = 0;
        qAFbo = qATex = qBFbo = qBTex = qW = qH = 0;
        dummyTex = 0;
    }

    private static int roundUp(int value, int step) {
        return Math.max(step, ((value + step - 1) / step) * step);
    }

    private static void delete(int fbo, int tex) {
        if (fbo != 0) {
            GL30.glDeleteFramebuffers(fbo);
        }
        if (tex != 0) {
            GL11.glDeleteTextures(tex);
        }
    }

    private static int[] createTarget(int width, int height) {
        if (width <= 0 || height <= 0) {
            return null;
        }
        int maxTex = GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE);
        if (maxTex > 0 && (width > maxTex || height > maxTex)) {
            return null;
        }
        int tex = GL11.glGenTextures();
        int fbo = GL30.glGenFramebuffers();
        if (tex == 0 || fbo == 0) {
            if (tex != 0) {
                GL11.glDeleteTextures(tex);
            }
            if (fbo != 0) {
                GL30.glDeleteFramebuffers(fbo);
            }
            return null;
        }
        int prevTex = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int prevFbo = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0,
            GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
        int status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, prevFbo);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevTex);
        if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(tex);
            return null;
        }
        return new int[]{fbo, tex};
    }
}

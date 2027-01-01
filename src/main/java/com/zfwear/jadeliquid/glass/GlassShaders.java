package com.zfwear.jadeliquid.glass;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;

import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.slf4j.Logger;

/** 模糊与玻璃合成两个着色器的加载。任一加载失败都只会让对应效果回退，不影响游戏。 */
public final class GlassShaders {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static volatile ShaderInstance blur;
    private static volatile ShaderInstance glass;

    private GlassShaders() {
    }

    public static ShaderInstance blur() {
        return blur;
    }

    public static ShaderInstance glass() {
        return glass;
    }

    public static void register(RegisterShadersEvent event) {
        try {
            event.registerShader(
                new ShaderInstance(event.getResourceProvider(), "jadeliquid_blur", DefaultVertexFormat.POSITION_TEX),
                loaded -> blur = loaded);
        } catch (Throwable t) {
            LOGGER.warn("[jadeliquid] 模糊着色器加载失败，玻璃将降为轻量档", t);
        }
        try {
            event.registerShader(
                new ShaderInstance(event.getResourceProvider(), "jadeliquid_glass", DefaultVertexFormat.POSITION),
                loaded -> glass = loaded);
        } catch (Throwable t) {
            LOGGER.warn("[jadeliquid] 玻璃着色器加载失败，面板将保持 Jade 原样式", t);
        }
    }
}

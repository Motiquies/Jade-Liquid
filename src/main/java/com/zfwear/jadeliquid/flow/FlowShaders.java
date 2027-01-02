package com.zfwear.jadeliquid.flow;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;

import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.slf4j.Logger;

/** 流动面板着色器的加载。加载失败只会让面板退回 Jade 原样式，不影响游戏。 */
public final class FlowShaders {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static volatile ShaderInstance flow;

    private FlowShaders() {
    }

    public static ShaderInstance flow() {
        return flow;
    }

    public static void register(RegisterShadersEvent event) {
        try {
            event.registerShader(
                new ShaderInstance(event.getResourceProvider(), "jadeliquid_flow", DefaultVertexFormat.POSITION_TEX),
                loaded -> flow = loaded);
        } catch (Throwable t) {
            LOGGER.warn("[jadeliquid] 流动面板着色器加载失败，面板将保持 Jade 原样式", t);
        }
    }
}

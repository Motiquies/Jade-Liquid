package com.zfwear.jadeliquid.client;

import com.zfwear.jadeliquid.JadeLiquidMod;
import com.zfwear.jadeliquid.flow.FlowShaders;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** 模组总线：加载流动面板着色器。 */
@EventBusSubscriber(modid = JadeLiquidMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) {
        FlowShaders.register(event);
    }
}

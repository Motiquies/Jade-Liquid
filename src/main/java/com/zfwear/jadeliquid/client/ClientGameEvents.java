package com.zfwear.jadeliquid.client;

import com.zfwear.jadeliquid.JadeLiquidMod;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** 游戏总线：配置界面的流动面板与设置入口按钮。 */
@EventBusSubscriber(modid = JadeLiquidMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
public final class ClientGameEvents {
    private ClientGameEvents() {
    }

    @SubscribeEvent
    public static void onBackground(ScreenEvent.BackgroundRendered event) {
        GuiFlow.onBackground(event.getScreen(), event.getGuiGraphics());
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        GuiFlow.onInit(event);
    }
}

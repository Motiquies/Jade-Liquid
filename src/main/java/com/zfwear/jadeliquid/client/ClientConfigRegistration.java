package com.zfwear.jadeliquid.client;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** 把设置界面挂到“模组”菜单的“配置”按钮上。 */
public final class ClientConfigRegistration {
    private ClientConfigRegistration() {
    }

    public static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
            (IConfigScreenFactory) (modContainer, parent) -> new JadeLiquidConfigScreen(parent));
    }
}

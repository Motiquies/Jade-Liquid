package com.zfwear.jadeliquid;

import com.mojang.logging.LogUtils;
import com.zfwear.jadeliquid.client.ClientConfigRegistration;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Jade Liquid 模组入口（仅客户端）。
 *
 * <p>定位是 Jade 的补丁模组：启动时先检索本机是否装有 Jade，没有就什么都不注册。
 * mods.toml 里同时把 Jade 声明为必需前置，所以正常情况下 FML 会先拦下缺失前置的启动。</p>
 */
@Mod(JadeLiquidMod.MODID)
public class JadeLiquidMod {
    public static final String MODID = "jadeliquid";

    private static final Logger LOGGER = LogUtils.getLogger();

    public JadeLiquidMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, JadeLiquidConfig.SPEC);
        if (!ModList.get().isLoaded("jade")) {
            LOGGER.warn("[jadeliquid] 未检索到 Jade，Jade Liquid 不注册任何内容。");
            return;
        }
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientConfigRegistration.register(modContainer);
        }
    }
}

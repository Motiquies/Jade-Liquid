package com.zfwear.jadeliquid.plugin;

import com.zfwear.jadeliquid.motion.MotionController;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Jade 插件入口：只挂官方回调，不改 Jade 的数据流程。 */
@WailaPlugin
public class JadeLiquidPlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        MotionController controller = MotionController.INSTANCE;
        registration.addBeforeRenderCallback(0, controller);
        registration.addAfterRenderCallback(0, controller);
        registration.addTooltipCollectedCallback(0, controller);
    }
}

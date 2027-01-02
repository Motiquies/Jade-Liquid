package com.zfwear.jadeliquid.mixin;

import com.zfwear.jadeliquid.JadeLiquidConfig;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snownee.jade.api.config.IWailaConfig;
import snownee.jade.overlay.DisplayHelper;

/**
 * 面板改成透明之后，Jade 文字自带的投影会从底面透出来，看起来就是重影。
 * 这里在开着流动面板时把投影去掉（flow.textShadow 可以再打开），其余绘制与 Jade 一致。
 */
@Mixin(DisplayHelper.class)
public abstract class DisplayHelperMixin {
    @Inject(method = "drawText(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/util/FormattedCharSequence;FFI)V",
        at = @At("HEAD"), cancellable = true)
    private void jl$drawText(GuiGraphics g, FormattedCharSequence text, float x, float y, int color, CallbackInfo ci) {
        if (!JadeLiquidConfig.ENABLED.get() || JadeLiquidConfig.TEXT_SHADOW.get()) {
            return;
        }
        try {
            float opacity = ((DisplayHelper) (Object) this).opacity();
            int c = opacity == 1.0F ? color : IWailaConfig.IConfigOverlay.applyAlpha(color, opacity);
            g.drawString(DisplayHelper.font(), text, (int) x, (int) y, c, false);
            ci.cancel();
        } catch (Throwable ignored) {
            // 出错就交回 Jade 自己画
        }
    }
}

package com.zfwear.jadeliquid.mixin;

import com.zfwear.jadeliquid.client.GuiFlow;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Jade 配置界面里的滑块：同一套渐变底 + 细线轨道 + 青色填充。 */
@Mixin(AbstractSliderButton.class)
public abstract class AbstractSliderButtonMixin extends AbstractWidget {
    @Shadow
    protected double value;

    private AbstractSliderButtonMixin() {
        super(0, 0, 0, 0, Component.empty());
    }

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void jl$renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!GuiFlow.styleWidgets()) {
            return;
        }
        try {
            float hover = isHoveredOrFocused() ? 1.0F : 0.0F;
            if (GuiFlow.drawSlider(g, getX(), getY(), getWidth(), getHeight(), value, hover, active, alpha, getMessage())) {
                ci.cancel();
            }
        } catch (Throwable t) {
            GuiFlow.fail(t);
        }
    }
}

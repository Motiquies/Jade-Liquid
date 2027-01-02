package com.zfwear.jadeliquid.mixin;

import com.zfwear.jadeliquid.client.GuiFlow;
import com.zfwear.jadeliquid.theme.Skin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Jade 配置界面里的按钮与循环按钮：服务器菜单那套渐变与描边，悬停平滑过渡。其它界面的按钮不受影响。 */
@Mixin(AbstractButton.class)
public abstract class AbstractButtonMixin extends AbstractWidget {
    @Unique
    private float jl$hover;
    @Unique
    private long jl$last;

    private AbstractButtonMixin() {
        super(0, 0, 0, 0, Component.empty());
    }

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void jl$renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!GuiFlow.styleWidgets()) {
            return;
        }
        try {
            long now = System.nanoTime();
            float dt = jl$last == 0L ? 0.05F : Math.min(0.1F, (now - jl$last) / 1_000_000_000.0F);
            jl$last = now;
            float target = isHoveredOrFocused() ? 1.0F : 0.0F;
            jl$hover += (target - jl$hover) * (1.0F - (float) Math.exp(-dt * 16.0D));
            if (GuiFlow.drawButton(g, getX(), getY(), getWidth(), getHeight(), jl$hover, active, alpha)) {
                int color = Skin.withAlpha(active ? Skin.color(Skin.INK) : Skin.color(Skin.MUTED), alpha);
                ((AbstractButton) (Object) this).renderString(g, Minecraft.getInstance().font, color);
                ci.cancel();
            }
        } catch (Throwable t) {
            GuiFlow.fail(t);
        }
    }
}

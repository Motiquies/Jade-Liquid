package com.zfwear.jadeliquid.mixin;

import com.zfwear.jadeliquid.JadeLiquidConfig;
import com.zfwear.jadeliquid.liquid.LiquidBars;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snownee.jade.api.ui.Element;
import snownee.jade.impl.ui.HealthElement;
import snownee.jade.overlay.WailaTickHandler;
import snownee.jade.track.HealthTrackInfo;

/** 把 Jade 的爱心血条换成液态玻璃管：掉血时留白色拖尾，液面按主题配色。 */
@Mixin(HealthElement.class)
public abstract class HealthElementMixin extends Element {
    @Shadow
    @Final
    private float health;
    @Shadow
    private String text;
    @Shadow
    private int iconCount;
    @Shadow
    private HealthTrackInfo track;

    private HealthElementMixin() {
        super();
    }

    private boolean jl$enabled() {
        return !LiquidBars.failed() && JadeLiquidConfig.ENABLED.get() && JadeLiquidConfig.LIQUID_HEALTH.get();
    }

    @Inject(method = "getSize", at = @At("HEAD"), cancellable = true)
    private void jl$getSize(CallbackInfoReturnable<Vec2> cir) {
        if (jl$enabled()) {
            cir.setReturnValue(LiquidBars.healthSize(text));
        }
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void jl$render(GuiGraphics g, float x, float y, float maxX, float maxY, CallbackInfo ci) {
        if (!jl$enabled()) {
            return;
        }
        try {
            float maxHealth = jl$maxHealth();
            float ratio = Mth.clamp(health / maxHealth, 0.0F, 1.0F);
            float trail = ratio;
            if (track == null && getTag() != null) {
                track = WailaTickHandler.instance().progressTracker.getOrCreate(getTag(), HealthTrackInfo.class,
                    () -> new HealthTrackInfo(health));
            }
            if (track != null) {
                track.setHealth(health);
                track.update(Minecraft.getInstance().getTimer().getRealtimeDeltaTicks());
                trail = Mth.clamp(track.getLastHealth() / maxHealth, 0.0F, 1.0F);
            }
            Vec2 size = getCachedSize();
            LiquidBars.drawHealth(g, x, y, size.x, size.y, ratio, trail, text);
            ci.cancel();
        } catch (Throwable t) {
            LiquidBars.fail(t);
        }
    }

    private float jl$maxHealth() {
        if (text != null) {
            int slash = text.indexOf('/');
            if (slash > 0) {
                try {
                    float max = Float.parseFloat(text.substring(slash + 1).replace(",", "").trim());
                    if (max > 0.0F) {
                        return max;
                    }
                } catch (NumberFormatException ignored) {
                    // 解析不了就按爱心数量估算
                }
            }
        }
        return Math.max(1.0F, iconCount * 2.0F);
    }
}

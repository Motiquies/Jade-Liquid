package com.zfwear.jadeliquid.mixin;

import com.zfwear.jadeliquid.JadeLiquidConfig;
import com.zfwear.jadeliquid.liquid.LiquidBars;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.ProgressStyle;
import snownee.jade.impl.ui.ProgressElement;
import snownee.jade.impl.ui.SimpleProgressStyle;
import snownee.jade.impl.ui.SlimProgressStyle;
import snownee.jade.overlay.WailaTickHandler;
import snownee.jade.track.ProgressTrackInfo;

/** 把 Jade 的纯色进度条换成液态玻璃管；贴图式进度条（例如熔炉箭头）保持原样。 */
@Mixin(ProgressElement.class)
public abstract class ProgressElementMixin extends Element {
    @Shadow
    @Final
    private float progress;
    @Shadow
    @Final
    private Component text;
    @Shadow
    @Final
    private ProgressStyle style;
    @Shadow
    @Final
    private BoxStyle boxStyle;
    @Shadow
    private ProgressTrackInfo track;
    @Shadow
    private boolean canDecrease;

    private ProgressElementMixin() {
        super();
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void jl$render(GuiGraphics g, float x, float y, float maxX, float maxY, CallbackInfo ci) {
        if (LiquidBars.failed() || !JadeLiquidConfig.ENABLED.get() || !JadeLiquidConfig.LIQUID_PROGRESS.get()) {
            return;
        }
        try {
            if (boxStyle instanceof BoxStyle.SpriteBase) {
                return;
            }
            int color;
            int color2;
            int textColor;
            boolean vertical;
            if (style instanceof SimpleProgressStyle simple) {
                color = simple.color;
                color2 = simple.color2;
                textColor = simple.textColor;
                vertical = simple.vertical;
            } else if (style instanceof SlimProgressStyle slim) {
                color = slim.color;
                color2 = slim.color;
                textColor = -1;
                vertical = false;
            } else {
                return;
            }
            if (((ProgressStyleAccessor) style).jl$overlay() != null) {
                return;
            }

            boolean horizontal = style.direction().isHorizontal();
            float width = horizontal && style.fitContentX() ? maxX - x : getCachedSize().x;
            float height = !horizontal && style.fitContentY() ? maxY - y : getCachedSize().y;
            float px = horizontal ? x : x + (maxX - x - width) * 0.5F;
            float py = horizontal ? y + (maxY - y - height) * 0.5F : y;

            float p = progress;
            if (track == null && getTag() != null) {
                track = WailaTickHandler.instance().progressTracker.getOrCreate(getTag(), ProgressTrackInfo.class,
                    () -> new ProgressTrackInfo(canDecrease, progress, width));
            }
            if (track != null) {
                track.setProgress(p);
                track.update(Minecraft.getInstance().getTimer().getRealtimeDeltaTicks());
                p = track.getSmoothProgress();
            }

            LiquidBars.drawTube(g, px, py, width, height, p, color, color2, vertical, text, textColor);
            ci.cancel();
        } catch (Throwable t) {
            LiquidBars.fail(t);
        }
    }
}

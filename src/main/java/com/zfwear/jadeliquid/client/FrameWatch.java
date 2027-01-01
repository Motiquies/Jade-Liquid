package com.zfwear.jadeliquid.client;

import com.mojang.logging.LogUtils;
import com.zfwear.jadeliquid.GlassTier;
import com.zfwear.jadeliquid.JadeLiquidConfig;
import com.zfwear.jadeliquid.glass.GlassRenderer;

import org.slf4j.Logger;

/**
 * 帧耗时看门狗：持续偏慢就把玻璃降一档，持续流畅再升回去（不超过用户选的档位）。
 * 只调档位，不改别的；关闭自动降档后立即失效。
 */
public final class FrameWatch {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final float SLOW_MS = 24.0F;
    private static final float FAST_MS = 13.5F;
    private static final float SLOW_FOR_MS = 2500.0F;
    private static final float FAST_FOR_MS = 20000.0F;

    private static long last;
    private static float ema = 16.0F;
    private static float slowFor;
    private static float fastFor;

    private FrameWatch() {
    }

    public static void onFrame() {
        long now = System.nanoTime();
        if (last == 0L) {
            last = now;
            return;
        }
        float ms = Math.min((now - last) / 1_000_000.0F, 100.0F);
        last = now;
        ema += (ms - ema) * 0.05F;
        if (!JadeLiquidConfig.ENABLED.get() || !JadeLiquidConfig.AUTO_DOWNGRADE.get()) {
            slowFor = 0.0F;
            fastFor = 0.0F;
            return;
        }
        if (ema > SLOW_MS) {
            fastFor = 0.0F;
            slowFor += ms;
            if (slowFor > SLOW_FOR_MS) {
                slowFor = 0.0F;
                step(false);
            }
        } else if (ema < FAST_MS) {
            slowFor = 0.0F;
            fastFor += ms;
            if (fastFor > FAST_FOR_MS) {
                fastFor = 0.0F;
                step(true);
            }
        } else {
            slowFor = Math.max(0.0F, slowFor - ms);
            fastFor = 0.0F;
        }
    }

    private static void step(boolean up) {
        GlassTier configured = JadeLiquidConfig.GLASS_TIER.get();
        GlassTier ceiling = GlassRenderer.ceiling();
        GlassTier next;
        if (up) {
            if (ceiling.ordinal() >= configured.ordinal()) {
                return;
            }
            next = GlassTier.values()[ceiling.ordinal() + 1];
        } else {
            if (ceiling.ordinal() <= GlassTier.LITE.ordinal()) {
                return;
            }
            next = ceiling.ordinal() > configured.ordinal()
                ? configured
                : GlassTier.values()[ceiling.ordinal() - 1];
        }
        GlassRenderer.setCeiling(next);
        LOGGER.info("[jadeliquid] 帧耗时约 {} ms，玻璃档位上限 {} -> {}",
            String.format("%.1f", ema), ceiling, next);
    }
}

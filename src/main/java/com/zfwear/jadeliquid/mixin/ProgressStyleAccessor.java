package com.zfwear.jadeliquid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import snownee.jade.api.ui.IElement;
import snownee.jade.api.ui.ProgressStyle;

/** 读取 Jade 进度样式里受保护的 overlay 字段：带贴图的进度条保持原样，不改成液态。 */
@Mixin(ProgressStyle.class)
public interface ProgressStyleAccessor {
    @Accessor("overlay")
    IElement jl$overlay();
}

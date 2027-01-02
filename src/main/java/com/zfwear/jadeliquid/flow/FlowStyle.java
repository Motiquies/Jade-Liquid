package com.zfwear.jadeliquid.flow;

import java.util.Optional;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.impl.ui.StyledElement;

/**
 * 装进 Jade 主题里的流动面板样式：渲染时画纸感卡片与流动光带，着色器不可用时原样交给被替换的样式。
 * 内边距、边框宽度、进度条偏移等全部沿用原样式，布局不变。
 */
public final class FlowStyle extends BoxStyle {
    public enum Kind {
        ROOT, NESTED, VIEW_GROUP
    }

    public final BoxStyle original;
    private final Kind kind;

    public FlowStyle(BoxStyle original, Kind kind) {
        super(Optional.ofNullable(original.boxProgressOffset), original.boxProgressColors, Optional.ofNullable(original.padding));
        this.original = original;
        this.kind = kind;
    }

    @Override
    public void render(GuiGraphics guiGraphics, StyledElement element, float x, float y, float w, float h, float alpha) {
        RenderSystem.enableBlend();
        FlowRenderer.Kind renderKind = kind == Kind.ROOT ? FlowRenderer.Kind.ROOT : FlowRenderer.Kind.NESTED;
        if (FlowRenderer.draw(guiGraphics, x, y, w, h, alpha, 0.0F, renderKind)) {
            return;
        }
        original.render(guiGraphics, element, x, y, w, h, alpha);
    }

    @Override
    public float borderWidth() {
        return original.borderWidth();
    }

    @Override
    public FlowStyle clone() {
        return new FlowStyle(original, kind);
    }

    @Override
    public boolean hasRoundCorner() {
        return original.hasRoundCorner();
    }
}

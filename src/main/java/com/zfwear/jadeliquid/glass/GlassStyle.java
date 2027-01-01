package com.zfwear.jadeliquid.glass;

import java.util.Optional;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.impl.ui.StyledElement;

/**
 * 装进 Jade 主题里的玻璃样式：渲染时画玻璃，玻璃不可用时原样交给被替换的样式。
 * 内边距、边框宽度、进度条偏移等全部沿用原样式，布局不变。
 */
public final class GlassStyle extends BoxStyle {
    public enum Kind {
        ROOT, NESTED, VIEW_GROUP
    }

    public final BoxStyle original;
    private final Kind kind;

    public GlassStyle(BoxStyle original, Kind kind) {
        super(Optional.ofNullable(original.boxProgressOffset), original.boxProgressColors, Optional.ofNullable(original.padding));
        this.original = original;
        this.kind = kind;
    }

    @Override
    public void render(GuiGraphics guiGraphics, StyledElement element, float x, float y, float w, float h, float alpha) {
        RenderSystem.enableBlend();
        GlassParams params = switch (kind) {
            case ROOT -> GlassParams.ROOT;
            case NESTED -> GlassParams.NESTED;
            case VIEW_GROUP -> GlassParams.VIEW_GROUP;
        };
        if (GlassRenderer.draw(guiGraphics, x, y, w, h, alpha, params, 0.0F)) {
            return;
        }
        original.render(guiGraphics, element, x, y, w, h, alpha);
    }

    @Override
    public float borderWidth() {
        return original.borderWidth();
    }

    @Override
    public GlassStyle clone() {
        return new GlassStyle(original, kind);
    }

    @Override
    public boolean hasRoundCorner() {
        return original.hasRoundCorner();
    }
}

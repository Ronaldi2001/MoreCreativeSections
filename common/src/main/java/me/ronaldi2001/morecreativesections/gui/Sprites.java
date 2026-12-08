package me.ronaldi2001.morecreativesections.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

// Draws interface sprites by the ids later versions of the game give them, as this version has no sprites of its own.
// Vanilla's are cut from its texture sheets, and this mod's are read from textures/gui/sprites.
public final class Sprites {

    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");
    private static final ResourceLocation CREATIVE_TABS =
            new ResourceLocation("textures/gui/container/creative_inventory/tabs.png");
    // The size of this mod's nine sliced sprites, and how wide the border of each is.
    private static final int SLICED_SIZE = 16;
    private static final Map<String, Integer> BORDERS = Map.of(
            "config/content", 1,
            "config/panel", 5,
            "config/tab_list", 1,
            "config/title_plate", 3);

    private Sprites() {
    }

    public static void draw(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height) {

        RenderSystem.enableBlend();
        switch (sprite.getPath()) {
            case "widget/button" -> button(graphics, x, y, width, height, 66);
            case "widget/button_highlighted" -> button(graphics, x, y, width, height, 86);
            case "widget/button_disabled" -> button(graphics, x, y, width, height, 46);
            case "container/creative_inventory/scroller" -> graphics.blit(CREATIVE_TABS, x, y, 232, 0, width, height);
            case "container/creative_inventory/scroller_disabled" ->
                    graphics.blit(CREATIVE_TABS, x, y, 244, 0, width, height);
            default -> {
                final ResourceLocation texture = new ResourceLocation(sprite.getNamespace(),
                        "textures/gui/sprites/" + sprite.getPath() + ".png");
                final Integer border = BORDERS.get(sprite.getPath());
                if (border == null) {
                    graphics.blit(texture, x, y, 0, 0, width, height, width, height);
                } else {
                    nineSlice(graphics, texture, x, y, width, height, border);
                }
            }
        }
    }

    private static void button(GuiGraphics graphics, int x, int y, int width, int height, int v) {

        graphics.blitNineSliced(WIDGETS, x, y, width, height, 20, 4, 200, 20, 0, v);
    }

    // The corners are drawn as they are, and the edges and middle are repeated to fill what is between them.
    private static void nineSlice(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height,
                                  int border) {

        final int middle = SLICED_SIZE - border * 2;
        for (int top = 0; top < height; ) {
            final int v;
            final int tall;
            if (top < border) {
                v = top;
                tall = Math.min(border, height) - top;
            } else if (top >= height - border) {
                v = SLICED_SIZE - (height - top);
                tall = height - top;
            } else {
                v = border;
                tall = Math.min(middle, height - border - top);
            }
            for (int left = 0; left < width; ) {
                final int u;
                final int wide;
                if (left < border) {
                    u = left;
                    wide = Math.min(border, width) - left;
                } else if (left >= width - border) {
                    u = SLICED_SIZE - (width - left);
                    wide = width - left;
                } else {
                    u = border;
                    wide = Math.min(middle, width - border - left);
                }
                graphics.blit(texture, x + left, y + top, u, v, wide, tall, SLICED_SIZE, SLICED_SIZE);
                left += wide;
            }
            top += tall;
        }
    }
}

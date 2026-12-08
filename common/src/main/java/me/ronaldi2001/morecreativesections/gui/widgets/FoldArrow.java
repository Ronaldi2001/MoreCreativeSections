package me.ronaldi2001.morecreativesections.gui.widgets;

import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;

// The arrow of the things which fold away: up while open, down while closed. It flips over when that changes. Each
// arrow on screen needs one of these, which remembers how far over it is. The artwork is that of the arrows in
// vanilla's resource pack screen, so it follows resource packs.
public class FoldArrow {

    private static final long FLIP_MILLIS = 200;
    // An arrow not drawn for this long has been out of sight, so it shows how things are without flipping there.
    private static final long STALE_MILLIS = 500;

    // The size vanilla draws these sprites at.
    private static final int SPRITE_SIZE = 32;
    private static final ResourceLocation UP = sprite("move_up");
    private static final ResourceLocation UP_HIGHLIGHTED = sprite("move_up_highlighted");
    private static final ResourceLocation DOWN = sprite("move_down");
    private static final ResourceLocation DOWN_HIGHLIGHTED = sprite("move_down_highlighted");

    // Where the visible part of each sprite has its middle. Forgotten along with the sprites when resources reload.
    private static final Map<SpriteContents, Middle> MIDDLES = new WeakHashMap<>();

    private boolean target;
    // How far over the arrow was, from closed at zero to open at one, when it last set off.
    private float from;
    private long changedAt;
    private long drawnAt;

    // Draws the arrow with the middle of what can be seen of it at this point.
    public void draw(GuiGraphics graphics, float centerX, float centerY, boolean open, boolean highlighted) {
        draw(graphics, centerX, centerY, open, highlighted, 1);
    }

    // The same, with the arrow drawn at this fraction of its usual size.
    public void draw(GuiGraphics graphics, float centerX, float centerY, boolean open, boolean highlighted, float scale) {

        final long now = Util.getMillis();
        if (drawnAt == 0 || now - drawnAt > STALE_MILLIS) {
            target = open;
            from = open ? 1 : 0;
        } else if (open != target) {
            // Starting from where it is now, so changing back part way does not make it jump.
            from = position(now);
            target = open;
            changedAt = now;
        }
        drawnAt = now;

        final float position = position(now);
        final ResourceLocation sprite = position >= 0.5F
                ? highlighted ? UP_HIGHLIGHTED : UP
                : highlighted ? DOWN_HIGHLIGHTED : DOWN;
        final Middle middle = MIDDLES.computeIfAbsent(Minecraft.getInstance().getGuiSprites().getSprite(sprite).contents(),
                FoldArrow::measure);

        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0);
        // It flattens until it is edge on, then opens out again pointing the other way.
        graphics.pose().scale(scale, scale * Math.abs(position * 2 - 1), 1);
        graphics.pose().translate(-middle.x(), -middle.y(), 0);
        // Only the part with the arrow in it, so the edges of the picture, which are scaled to between pixels, do not
        // pick up bits of the sprite next to it in the atlas.
        graphics.blitSprite(RenderType::guiTextured, sprite, SPRITE_SIZE, SPRITE_SIZE, middle.u(), middle.v(), middle.u(), middle.v(),
                middle.width(), middle.height());
        graphics.pose().popPose();
    }

    private float position(long now) {

        final float time = Mth.clamp((now - changedAt) / (float) FLIP_MILLIS, 0, 1);
        // Eased, so it starts and stops gently.
        return Mth.lerp(time * time * (3 - 2 * time), from, target ? 1 : 0);
    }

    // The arrow takes up only a corner of its sprite, and resource packs put it in different spots. So the part that
    // can be seen is measured, and that is what gets centred.
    private static Middle measure(SpriteContents contents) {

        int minX = contents.width();
        int minY = contents.height();
        int maxX = -1;
        int maxY = -1;
        for (int x = 0; x < contents.width(); x++) {
            for (int y = 0; y < contents.height(); y++) {
                if (!contents.isTransparent(0, x, y)) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            return new Middle(SPRITE_SIZE / 2.0F, SPRITE_SIZE / 2.0F, 0, 0, SPRITE_SIZE, SPRITE_SIZE);
        }
        // The visible part in the sprite's 32 units, grown to whole units.
        final int u = Mth.clamp((int) Math.floor(minX * (double) SPRITE_SIZE / contents.width()), 0, SPRITE_SIZE - 1);
        final int v = Mth.clamp((int) Math.floor(minY * (double) SPRITE_SIZE / contents.height()), 0, SPRITE_SIZE - 1);
        final int right = Mth.clamp((int) Math.ceil((maxX + 1) * (double) SPRITE_SIZE / contents.width()), u + 1, SPRITE_SIZE);
        final int bottom = Mth.clamp((int) Math.ceil((maxY + 1) * (double) SPRITE_SIZE / contents.height()), v + 1, SPRITE_SIZE);
        return new Middle((minX + maxX + 1) / 2.0F * SPRITE_SIZE / contents.width(),
                (minY + maxY + 1) / 2.0F * SPRITE_SIZE / contents.height(), u, v, right - u, bottom - v);
    }

    private static ResourceLocation sprite(String name) {

        return ResourceLocation.withDefaultNamespace("transferable_list/" + name);
    }

    // Where the middle of the arrow is, and the box of whole units around it.
    private record Middle(float x, float y, int u, int v, int width, int height) {
    }
}

package me.ronaldi2001.morecreativesections.gui.widgets;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

// The arrow of the things which fold away: up while open, down while closed. It flips over when that changes. Each
// arrow on screen needs one of these, which remembers how far over it is. The artwork is that of the arrows in
// vanilla's resource pack screen, so it follows resource packs.
public class FoldArrow {

    private static final long FLIP_MILLIS = 200;
    // An arrow not drawn for this long has been out of sight, so it shows how things are without flipping there.
    private static final long STALE_MILLIS = 500;

    // The size vanilla draws each arrow at, within the sheet of the resource pack screen.
    private static final int SPRITE_SIZE = 32;
    private static final int SHEET_SIZE = 256;
    private static final ResourceLocation SHEET = new ResourceLocation("textures/gui/resource_packs.png");
    private static final Arrow UP = new Arrow(96, 0);
    private static final Arrow UP_HIGHLIGHTED = new Arrow(96, SPRITE_SIZE);
    private static final Arrow DOWN = new Arrow(64, 0);
    private static final Arrow DOWN_HIGHLIGHTED = new Arrow(64, SPRITE_SIZE);

    // Where the visible part of each arrow has its middle.
    private static final Map<Arrow, Middle> MIDDLES = new HashMap<>();

    private boolean target;
    // How far over the arrow was, from closed at zero to open at one, when it last set off.
    private float from;
    private long changedAt;
    private long drawnAt;

    // Forgets what was measured, as resource packs may have changed.
    public static void clear() {

        MIDDLES.clear();
    }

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
        final Arrow arrow = position >= 0.5F
                ? highlighted ? UP_HIGHLIGHTED : UP
                : highlighted ? DOWN_HIGHLIGHTED : DOWN;
        final Middle middle = MIDDLES.computeIfAbsent(arrow, FoldArrow::measure);

        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0);
        // It flattens until it is edge on, then opens out again pointing the other way.
        graphics.pose().scale(scale, scale * Math.abs(position * 2 - 1), 1);
        graphics.pose().translate(-middle.x(), -middle.y(), 0);
        // Only the part with the arrow in it, so the edges of the picture, which are scaled to between pixels, do not
        // pick up bits of what is next to it on the sheet.
        graphics.blit(SHEET, middle.u(), middle.v(), arrow.u() + middle.u(), arrow.v() + middle.v(),
                middle.width(), middle.height());
        graphics.pose().popPose();
    }

    private float position(long now) {

        final float time = Mth.clamp((now - changedAt) / (float) FLIP_MILLIS, 0, 1);
        // Eased, so it starts and stops gently.
        return Mth.lerp(time * time * (3 - 2 * time), from, target ? 1 : 0);
    }

    // The arrow takes up only a corner of its square, and resource packs put it in different spots. So the part that
    // can be seen is measured, and that is what gets centred.
    private static Middle measure(Arrow arrow) {

        final Middle whole = new Middle(SPRITE_SIZE / 2.0F, SPRITE_SIZE / 2.0F, 0, 0, SPRITE_SIZE, SPRITE_SIZE);
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(SHEET);
             NativeImage image = NativeImage.read(stream)) {
            // How many pixels of the picture make one of the sheet's units, which packs may raise.
            final double scale = image.getWidth() / (double) SHEET_SIZE;
            final int size = (int) (SPRITE_SIZE * scale);
            final int startX = (int) (arrow.u() * scale);
            final int startY = (int) (arrow.v() * scale);
            int minX = size;
            int minY = size;
            int maxX = -1;
            int maxY = -1;
            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) {
                    // The top byte is how solid the pixel is.
                    if ((image.getPixelRGBA(startX + x, startY + y) >>> 24) != 0) {
                        minX = Math.min(minX, x);
                        minY = Math.min(minY, y);
                        maxX = Math.max(maxX, x);
                        maxY = Math.max(maxY, y);
                    }
                }
            }
            if (maxX < 0) {
                return whole;
            }
            // The visible part in the sheet's units, grown to whole units.
            final int u = Mth.clamp((int) Math.floor(minX / scale), 0, SPRITE_SIZE - 1);
            final int v = Mth.clamp((int) Math.floor(minY / scale), 0, SPRITE_SIZE - 1);
            final int right = Mth.clamp((int) Math.ceil((maxX + 1) / scale), u + 1, SPRITE_SIZE);
            final int bottom = Mth.clamp((int) Math.ceil((maxY + 1) / scale), v + 1, SPRITE_SIZE);
            return new Middle((float) ((minX + maxX + 1) / 2.0 / scale), (float) ((minY + maxY + 1) / 2.0 / scale),
                    u, v, right - u, bottom - v);
        } catch (IOException e) {
            return whole;
        }
    }

    // Where an arrow is on the sheet.
    private record Arrow(int u, int v) {
    }

    // Where the middle of the arrow is, and the box of whole units around it.
    private record Middle(float x, float y, int u, int v, int width, int height) {
    }
}

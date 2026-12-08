package me.ronaldi2001.morecreativesections.gui.widgets;

import net.minecraft.util.ARGB;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.systems.RenderSystem;
import me.ronaldi2001.morecreativesections.Constants;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

// The on and off switch of the config screen. Its knob slides across when it changes. Each
// switch on screen needs one of these, which remembers where its knob is. The artwork is found in
// textures/gui/sprites/toggle so resource packs can replace it.
public class ToggleSwitch {

    public static final int WIDTH = 20;
    public static final int HEIGHT = 10;

    private static final int KNOB_WIDTH = 10;
    private static final long SLIDE_MILLIS = 160;
    // A switch not drawn for this long has been out of sight, so it shows how things are without sliding there.
    private static final long STALE_MILLIS = 500;

    private static final ResourceLocation OFF = sprite("off");
    private static final ResourceLocation ON = sprite("on");
    private static final ResourceLocation KNOB = sprite("knob");

    private boolean target;
    // Where the knob was, from off at zero to on at one, when it last set off.
    private float from;
    private long changedAt;
    private long drawnAt;

    public void draw(GuiGraphics graphics, int x, int y, boolean on) {

        final long now = Util.getMillis();
        if (drawnAt == 0 || now - drawnAt > STALE_MILLIS) {
            target = on;
            from = on ? 1 : 0;
        } else if (on != target) {
            // Starting from where it is now, so changing back part way does not make it jump.
            from = position(now);
            target = on;
            changedAt = now;
        }
        drawnAt = now;

        final float position = position(now);
        RenderSystem.enableBlend();
        graphics.blitSprite(RenderType::guiTextured, OFF, x, y, WIDTH, HEIGHT);
        if (position > 0) {
            // The colors fade over as the knob moves.
            graphics.blitSprite(RenderType::guiTextured, ON, x, y, WIDTH, HEIGHT, ARGB.white(position));
        }
        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        // Moved this way so it can rest between pixels of the interface while sliding.
        graphics.pose().translate(x + position * (WIDTH - KNOB_WIDTH), y, 0);
        graphics.blitSprite(RenderType::guiTextured, KNOB, 0, 0, KNOB_WIDTH, HEIGHT);
        graphics.pose().popPose();
    }

    private float position(long now) {

        final float time = Mth.clamp((now - changedAt) / (float) SLIDE_MILLIS, 0, 1);
        // Eased, so it starts and stops gently.
        return Mth.lerp(time * time * (3 - 2 * time), from, target ? 1 : 0);
    }

    private static ResourceLocation sprite(String name) {

        return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "toggle/" + name);
    }
}

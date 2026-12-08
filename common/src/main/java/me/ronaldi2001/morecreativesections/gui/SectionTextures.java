package me.ronaldi2001.morecreativesections.gui;

import net.minecraft.util.ARGB;
import net.minecraft.client.renderer.RenderType;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import me.ronaldi2001.morecreativesections.Constants;
import me.ronaldi2001.morecreativesections.config.AnimationMode;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.PngInfo;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Draws the textures of sections, animating those with an "animation" in their .mcmeta file. Vanilla only does that for
// textures in its atlases, which these are not, so that they can be anywhere. The file is written as vanilla's are,
// except that frames are taken to have the shape of what they are drawn as, rather than to be square, and that a
// "still_frame" can name the frame to show while there is no animation.
public final class SectionTextures {

    private static final int TICK_MILLIS = 50;
    // Something not drawn for this long was not being pointed at in between.
    private static final long HOVER_GAP_MILLIS = 250;

    private static final Map<Key, Optional<Animation>> ANIMATIONS = new HashMap<>();
    // How far the animations which wait to be pointed at have got.
    private static final Map<Object, Playback> PLAYBACKS = new HashMap<>();

    private SectionTextures() {
    }

    // Forgets what was read, as resource packs may have changed.
    public static void clear() {

        ANIMATIONS.clear();
        PLAYBACKS.clear();
    }

    // Fills the box with the texture, which keeps moving if it is animated.
    public static void draw(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height) {

        draw(graphics, texture, x, y, width, height, Util.getMillis());
    }

    // Draws a section's texture as far as it should be moving, going by whether the section has it wait to be pointed at
    // and by what the player wants.
    public static void draw(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height,
                            AnimationMode mode, boolean waitsForHover, boolean pointed, Object key) {

        if (mode == AnimationMode.OFF) {
            drawStill(graphics, texture, x, y, width, height);
        } else if (mode != AnimationMode.ON && (waitsForHover || mode == AnimationMode.ON_HOVER)) {
            drawOnHover(graphics, texture, x, y, width, height, pointed, key);
        } else {
            draw(graphics, texture, x, y, width, height);
        }
    }

    // The same, but an animation only moves while pointed at, and otherwise stays where it got to. Until it is first
    // pointed at it shows its still frame, and it plays on from there. The key says which thing on screen this is, so
    // that each keeps its own place, however it is scrolled about.
    public static void drawOnHover(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height,
                                   boolean pointed, Object key) {

        final Playback playback = PLAYBACKS.computeIfAbsent(key, unused -> new Playback());
        if (!playback.started) {
            if (!pointed) {
                drawStill(graphics, texture, x, y, width, height);
                return;
            }
            final Animation animation = animation(texture, width, height);
            playback.played = animation != null ? animation.stillMillis() : 0;
            playback.started = true;
        }
        if (pointed) {
            final long now = Util.getMillis();
            if (playback.pointedAt != 0 && now - playback.pointedAt <= HOVER_GAP_MILLIS) {
                playback.played += now - playback.pointedAt;
            }
            playback.pointedAt = now;
        } else {
            playback.pointedAt = 0;
        }
        draw(graphics, texture, x, y, width, height, playback.played);
    }

    // Fills the box with the texture as it looks without animation.
    private static void drawStill(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height) {

        final Animation animation = animation(texture, width, height);
        if (animation == null) {
            graphics.blit(RenderType::guiTextured, texture, x, y, 0, 0, width, height, width, height);
        } else {
            drawFrame(graphics, texture, animation, animation.stillIndex(), x, y, width, height);
        }
    }

    // Null for a texture which is not animated.
    private static Animation animation(ResourceLocation texture, int width, int height) {

        return ANIMATIONS.computeIfAbsent(new Key(texture, width, height), SectionTextures::read).orElse(null);
    }

    private static void draw(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height,
                             long millis) {

        final Animation animation = animation(texture, width, height);
        if (animation == null) {
            graphics.blit(RenderType::guiTextured, texture, x, y, 0, 0, width, height, width, height);
            return;
        }

        long into = millis % ((long) animation.length() * TICK_MILLIS);
        int current = 0;
        while (into >= (long) animation.frames().get(current).time() * TICK_MILLIS) {
            into -= (long) animation.frames().get(current).time() * TICK_MILLIS;
            current++;
        }
        final Frame frame = animation.frames().get(current);
        drawFrame(graphics, texture, animation, frame.index(), x, y, width, height);

        if (animation.interpolate()) {
            // The next frame is laid over this one, growing more solid until it takes over.
            final Frame next = animation.frames().get((current + 1) % animation.frames().size());
            if (next.index() != frame.index()) {
                RenderSystem.enableBlend();
                drawFrame(graphics, texture, animation, next.index(), x, y, width, height,
                        ARGB.white(into / (float) (frame.time() * TICK_MILLIS)));
            }
        }
    }

    private static void drawFrame(GuiGraphics graphics, ResourceLocation texture, Animation animation, int index, int x,
                                  int y, int width, int height) {

        drawFrame(graphics, texture, animation, index, x, y, width, height, -1);
    }

    // The same, tinted by this color, whose top byte is how solid it is.
    private static void drawFrame(GuiGraphics graphics, ResourceLocation texture, Animation animation, int index, int x,
                                  int y, int width, int height, int color) {

        final int columns = animation.imageWidth() / animation.frameWidth();
        // Whole frames across and down, so the division is meant to round down.
        final int frameX = index % columns * animation.frameWidth();
        final int frameY = index / columns * animation.frameHeight();
        graphics.blit(RenderType::guiTextured, texture, x, y, frameX, frameY, width, height, animation.frameWidth(), animation.frameHeight(), animation.imageWidth(), animation.imageHeight(), color);
    }

    // Empty for a texture which is not animated, or whose animation makes no sense.
    private static Optional<Animation> read(Key key) {

        final Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(key.texture());
        if (resource.isEmpty()) {
            return Optional.empty();
        }
        try (InputStream stream = resource.get().open()) {
            final Optional<Meta> meta = resource.get().metadata().getSection(Serializer.INSTANCE);
            if (meta.isEmpty()) {
                return Optional.empty();
            }
            final PngInfo image = PngInfo.fromStream(stream);
            final int frameWidth = meta.get().width() > 0 ? meta.get().width() : image.width();
            final int frameHeight = meta.get().height() > 0 ? meta.get().height() : frameWidth * key.height() / key.width();
            if (frameWidth > image.width() || frameHeight <= 0 || frameHeight > image.height()) {
                throw new IOException("A frame of " + frameWidth + "x" + frameHeight + " does not fit the image");
            }
            final int count = (image.width() / frameWidth) * (image.height() / frameHeight);

            final List<Frame> frames = new ArrayList<>();
            if (meta.get().frames().isEmpty()) {
                for (int index = 0; index < count; index++) {
                    frames.add(new Frame(index, meta.get().frameTime()));
                }
            } else {
                meta.get().frames().stream()
                        .filter(frame -> frame.index() >= 0 && frame.index() < count && frame.time() > 0)
                        .forEach(frames::add);
            }
            if (frames.isEmpty()) {
                throw new IOException("There are no frames to show");
            }
            // The first frame of the animation stands in where no usable still frame is named.
            int stillIndex = meta.get().stillFrame().orElse(frames.getFirst().index());
            if (stillIndex < 0 || stillIndex >= count) {
                Constants.LOG.warn("The still_frame {} of {} is not one of its {} frames", stillIndex, key.texture(), count);
                stillIndex = frames.getFirst().index();
            }
            return Optional.of(new Animation(image.width(), image.height(), frameWidth, frameHeight, List.copyOf(frames),
                    frames.stream().mapToInt(Frame::time).sum(), meta.get().interpolate(), stillIndex,
                    millisUntil(frames, stillIndex)));
        } catch (IOException | RuntimeException e) {
            Constants.LOG.error("Could not read the animation of {}: {}", key.texture(), e.getMessage());
            return Optional.empty();
        }
    }

    // How far into the animation a frame first comes up, or its start for a frame it never shows.
    private static long millisUntil(List<Frame> frames, int index) {

        long ticks = 0;
        for (Frame frame : frames) {
            if (frame.index() == index) {
                return ticks * TICK_MILLIS;
            }
            ticks += frame.time();
        }
        return 0;
    }

    private record Key(ResourceLocation texture, int width, int height) {
    }

    private static final class Playback {

        // Whether it has been pointed at yet.
        private boolean started;
        // How long it has played, and when it was last drawn while pointed at, or zero if it was not.
        private long played;
        private long pointedAt;
    }

    private record Frame(int index, int time) {
    }

    private record Animation(int imageWidth, int imageHeight, int frameWidth, int frameHeight, List<Frame> frames,
                             int length, boolean interpolate, int stillIndex, long stillMillis) {
    }

    // What the .mcmeta file asks for. A width or height of zero was not given.
    private record Meta(int width, int height, int frameTime, boolean interpolate, List<Frame> frames,
                        Optional<Integer> stillFrame) {
    }

    private enum Serializer implements MetadataSectionSerializer<Meta> {
        INSTANCE;

        @Override
        public @NotNull String getMetadataSectionName() {

            return "animation";
        }

        @Override
        public @NotNull Meta fromJson(@NotNull JsonObject json) {

            final int frameTime = Math.max(1, GsonHelper.getAsInt(json, "frametime", 1));
            final List<Frame> frames = new ArrayList<>();
            if (json.has("frames")) {
                for (JsonElement element : GsonHelper.getAsJsonArray(json, "frames")) {
                    if (element.isJsonObject()) {
                        final JsonObject frame = element.getAsJsonObject();
                        frames.add(new Frame(GsonHelper.getAsInt(frame, "index"), GsonHelper.getAsInt(frame, "time", frameTime)));
                    } else {
                        frames.add(new Frame(GsonHelper.convertToInt(element, "frame"), frameTime));
                    }
                }
            }
            // Anything but a number is passed over, so a mistake here does not cost the whole animation.
            final Optional<Integer> stillFrame = GsonHelper.isNumberValue(json, "still_frame")
                    ? Optional.of(GsonHelper.getAsInt(json, "still_frame"))
                    : Optional.empty();
            return new Meta(GsonHelper.getAsInt(json, "width", 0), GsonHelper.getAsInt(json, "height", 0), frameTime,
                    GsonHelper.getAsBoolean(json, "interpolate", false), frames, stillFrame);
        }
    }
}

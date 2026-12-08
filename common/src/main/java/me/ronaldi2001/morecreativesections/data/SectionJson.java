package me.ronaldi2001.morecreativesections.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.JsonOps;
import me.ronaldi2001.morecreativesections.api.CreativeSection;
import me.ronaldi2001.morecreativesections.api.SectionEntry;
import net.minecraft.Util;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.Locale;
import java.util.Optional;

// The format of a section file.
public final class SectionJson {

    public static final String DIRECTORY = "creative_sections";
    private static final String TINTED = "tinted";

    private SectionJson() {
    }

    // Empty when the file switches a section off, which is how a resource pack removes one.
    public static Optional<CreativeSection> read(ResourceLocation id, JsonElement element) {

        final JsonObject json = GsonHelper.convertToJsonObject(element, "section");
        if (!GsonHelper.getAsBoolean(json, "enabled", true)) {
            return Optional.empty();
        }

        final CreativeSection.Builder builder = CreativeSection.builder(location(GsonHelper.getAsString(json, "tab")), id);
        if (json.has("title")) {
            builder.title(readTitle(json.get("title")));
        }
        if (json.has("header")) {
            builder.header(location(GsonHelper.getAsString(json, "header")));
        }
        if (json.has("slot_texture") && json.has("row_texture")) {
            throw new JsonParseException("A section can have a slot_texture or a row_texture, not both");
        }
        if (json.has("slot_texture")) {
            builder.slotTexture(location(GsonHelper.getAsString(json, "slot_texture")));
        }
        if (json.has("row_texture")) {
            builder.rowTexture(location(GsonHelper.getAsString(json, "row_texture")));
        }
        if (json.has("text_color")) {
            builder.textColor(readColor(json.get("text_color")));
        }
        if (json.has("title_background")) {
            final JsonElement background = json.get("title_background");
            if (background.isJsonPrimitive() && TINTED.equals(background.getAsString())) {
                builder.tintedTitleBackground();
            } else {
                builder.titleBackground(readColor(background));
            }
        }
        if (GsonHelper.getAsBoolean(json, "animate_on_hover", false)) {
            builder.animateOnHover();
        }
        if (GsonHelper.getAsBoolean(json, "animate_background_on_hover", false)) {
            builder.animateBackgroundOnHover();
        }
        builder.foldable(GsonHelper.getAsBoolean(json, "foldable", true));
        builder.sticky(GsonHelper.getAsBoolean(json, "sticky", true));
        builder.order(GsonHelper.getAsInt(json, "order", CreativeSection.DEFAULT_ORDER));

        for (JsonElement item : GsonHelper.getAsJsonArray(json, "items")) {
            if (item.isJsonObject()) {
                final JsonObject object = item.getAsJsonObject();
                final ResourceLocation itemId = location(GsonHelper.getAsString(object, "id"));
                if (object.has("nbt")) {
                    builder.item(itemId, readNbt(GsonHelper.getAsString(object, "nbt")));
                } else if (object.has("components")) {
                    // Components are from 1.20.5 on, and ignoring them would claim every variant of the item
                    builder.unsupported(itemId);
                } else {
                    builder.item(itemId);
                }
            } else {
                final String name = GsonHelper.convertToString(item, "item");
                if (name.startsWith("#")) {
                    builder.tag(location(name.substring(1)));
                } else {
                    builder.item(location(name));
                }
            }
        }
        return Optional.of(builder.build());
    }

    public static JsonObject write(CreativeSection section, HolderLookup.Provider registries) {

        final JsonObject json = new JsonObject();
        json.addProperty("tab", section.tab().toString());
        json.add("title", writeTitle(section.title()));
        json.addProperty("header", section.header().toString());
        if (section.slotTexture() != null) {
            json.addProperty("slot_texture", section.slotTexture().toString());
        }
        if (section.rowTexture() != null) {
            json.addProperty("row_texture", section.rowTexture().toString());
        }
        json.addProperty("text_color", String.format(Locale.ROOT, "#%06X", section.textColor()));
        if (section.hasTintedTitleBackground()) {
            json.addProperty("title_background", TINTED);
        } else if (section.titleBackground() != CreativeSection.DEFAULT_TITLE_BACKGROUND) {
            json.addProperty("title_background", String.format(Locale.ROOT, "#%08X", section.titleBackground()));
        }
        if (section.animatesOnHover()) {
            json.addProperty("animate_on_hover", true);
        }
        if (section.animatesBackgroundOnHover()) {
            json.addProperty("animate_background_on_hover", true);
        }
        if (!section.isFoldable()) {
            json.addProperty("foldable", false);
        }
        if (!section.isSticky()) {
            json.addProperty("sticky", false);
        }
        json.addProperty("order", section.order());

        final JsonArray items = new JsonArray();
        for (SectionEntry entry : section.entries()) {
            if (entry.isTag()) {
                items.add("#" + entry.id());
            } else if (entry.nbt() == null) {
                items.add(entry.id().toString());
            } else {
                final JsonObject object = new JsonObject();
                object.addProperty("id", entry.id().toString());
                // Written as SNBT, as plain JSON cannot say which kind of number a value is
                object.addProperty("nbt", entry.nbt().toString());
                items.add(object);
            }
        }
        json.add("items", items);
        return json;
    }

    // A plain string is a translation key, which shows as it is if nothing translates it. Anything else is a text
    // component.
    static Component readTitle(JsonElement title) {

        if (title.isJsonPrimitive()) {
            return Component.translatable(title.getAsString());
        }
        return Util.getOrThrow(ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, title), JsonParseException::new);
    }

    static JsonElement writeTitle(Component title) {

        if (title.getContents() instanceof TranslatableContents contents && contents.getArgs().length == 0
                && contents.getFallback() == null && title.getStyle().isEmpty() && title.getSiblings().isEmpty()) {
            return new JsonPrimitive(contents.getKey());
        }
        final JsonElement json = Util.getOrThrow(ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, title),
                IllegalStateException::new);
        if (json.isJsonPrimitive()) {
            final JsonObject literal = new JsonObject();
            literal.add("text", json);
            return literal;
        }
        return json;
    }

    // Either a number or a string such as "#F2C47E", with two more digits in front for how solid a background is.
    private static int readColor(JsonElement color) {

        if (color.isJsonPrimitive() && color.getAsJsonPrimitive().isNumber()) {
            return color.getAsInt();
        }
        final String text = GsonHelper.convertToString(color, "color");
        if (!text.matches("#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})")) {
            throw new JsonParseException("Not a color: " + text);
        }
        return (int) Long.parseLong(text.substring(1), 16);
    }

    private static CompoundTag readNbt(String text) {

        try {
            return TagParser.parseTag(text);
        } catch (CommandSyntaxException e) {
            throw new JsonParseException("Not NBT: " + text, e);
        }
    }

    static ResourceLocation location(String text) {

        final ResourceLocation location = ResourceLocation.tryParse(text);
        if (location == null) {
            throw new JsonParseException("Not an id: " + text);
        }
        return location;
    }
}

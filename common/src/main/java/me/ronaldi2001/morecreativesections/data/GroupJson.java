package me.ronaldi2001.morecreativesections.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.ronaldi2001.morecreativesections.api.CreativeGroup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.Optional;

// The format of a group file.
public final class GroupJson {

    public static final String DIRECTORY = "creative_groups";

    private GroupJson() {
    }

    // Empty when the file switches a group off, which is how a resource pack removes one.
    public static Optional<CreativeGroup> read(ResourceLocation id, JsonElement element) {

        final JsonObject json = GsonHelper.convertToJsonObject(element, "group");
        if (!GsonHelper.getAsBoolean(json, "enabled", true)) {
            return Optional.empty();
        }

        final CreativeGroup.Builder builder = CreativeGroup.builder(id);
        if (json.has("title")) {
            builder.title(SectionJson.readTitle(json.get("title")));
        }
        builder.order(GsonHelper.getAsInt(json, "order", CreativeGroup.DEFAULT_ORDER));
        for (JsonElement tab : GsonHelper.getAsJsonArray(json, "tabs")) {
            builder.tab(SectionJson.location(GsonHelper.convertToString(tab, "tab")));
        }
        return Optional.of(builder.build());
    }

    public static JsonObject write(CreativeGroup group) {

        final JsonObject json = new JsonObject();
        json.add("title", SectionJson.writeTitle(group.title()));
        json.addProperty("order", group.order());
        final JsonArray tabs = new JsonArray();
        group.tabs().forEach(tab -> tabs.add(tab.toString()));
        json.add("tabs", tabs);
        return json;
    }
}

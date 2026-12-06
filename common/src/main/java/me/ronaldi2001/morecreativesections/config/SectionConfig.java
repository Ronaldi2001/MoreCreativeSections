package me.ronaldi2001.morecreativesections.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import me.ronaldi2001.morecreativesections.Constants;
import me.ronaldi2001.morecreativesections.api.CreativeSection;
import me.ronaldi2001.morecreativesections.platform.Services;
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

// Which tabs and sections are switched on, how each tab is sorted and which headers are folded up, saved as
// config/morecreativesections.json. Every tab and section which is installed gets a line when the sections are loaded,
// so the file shows what can be changed and picks up the sections of new mods. Anything not listed is on, unfolded and
// in its default order. In the file, a tab or section is nested under its namespace and then its path:
//
//   "sections": { "minecraft": { "building_blocks": { "morecreativesections:woods": true } } }
//
// In memory it is kept as ids, so asking about a section is two map lookups and builds no strings.
public class SectionConfig {

    // Vanilla shows 5 rows. More can be asked for, but not fewer.
    public static final int MIN_ROWS = 5;
    public static final int MAX_ROWS = 20;
    public static final int DEFAULT_ROWS = 9;
    // Which row of pixels of the creative inventory's background picture is copied to make the rows added. A resource
    // pack with a different background may need another.
    public static final int MIN_ROW_COPY = 18;
    public static final int MAX_ROW_COPY = 100;
    public static final int DEFAULT_ROW_COPY = 53;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Data data;
    private static boolean dirty;

    public static boolean isTabEnabled(ResourceLocation tab) {

        return get().tabs.getOrDefault(tab, true);
    }

    public static void setTabEnabled(ResourceLocation tab, boolean enabled) {

        get().tabs.put(tab, enabled);
    }

    public static boolean isSectionEnabled(CreativeSection section) {

        final Map<ResourceLocation, Boolean> sections = get().sections.get(section.tab());
        return sections == null || sections.getOrDefault(section.id(), true);
    }

    public static void setSectionEnabled(CreativeSection section, boolean enabled) {

        get().sections.computeIfAbsent(section.tab(), unused -> new HashMap<>()).put(section.id(), enabled);
    }

    /**
     * @return True if both the section and its tab are switched on.
     */
    public static boolean isShown(CreativeSection section) {

        return isTabEnabled(section.tab()) && isSectionEnabled(section);
    }

    /**
     * @return True if the items under a section's header in the creative inventory are folded away.
     */
    public static boolean isCollapsed(ResourceLocation tab, ResourceLocation section) {

        return contains(get().collapsed, tab, section);
    }

    public static void setCollapsed(ResourceLocation tab, ResourceLocation section, boolean collapsed) {

        set(get().collapsed, tab, section, collapsed);
    }

    /**
     * @return How many rows of items the creative inventory is asked to show, from {@link #MIN_ROWS} to
     * {@link #MAX_ROWS}.
     */
    public static int getRows() {

        return get().rows;
    }

    public static void setRows(int rows) {

        get().rows = Mth.clamp(rows, MIN_ROWS, MAX_ROWS);
    }

    /**
     * @return The row of pixels of the background picture the rows added are copies of.
     */
    public static int getRowCopy() {

        return get().rowCopy;
    }

    public static void setRowCopy(int rowCopy) {

        get().rowCopy = Mth.clamp(rowCopy, MIN_ROW_COPY, MAX_ROW_COPY);
    }

    public static AnimationMode getAnimation() {

        return get().animation;
    }

    public static void setAnimation(AnimationMode animation) {

        get().animation = animation;
    }

    /**
     * @return Whether headers stay at the top of the list while their section is scrolled through, over what the
     * sections ask for.
     */
    public static StickyMode getSticky() {

        return get().sticky;
    }

    public static void setSticky(StickyMode sticky) {

        get().sticky = sticky;
    }

    public static TabOrder getOrder(ResourceLocation tab) {

        return get().sorting.getOrDefault(tab, TabOrder.DEFAULT);
    }

    public static void setOrder(ResourceLocation tab, TabOrder order) {

        if (order.equals(TabOrder.DEFAULT)) {
            get().sorting.remove(tab);
        } else {
            get().sorting.put(tab, order);
        }
    }

    /**
     * Gives every installed tab and section a line in the file, and writes it if that added any or there is no file yet.
     * Called when the sections have been loaded, so the file follows the mods which are installed.
     *
     * @param sections Every section which is installed.
     */
    public static void sync(Collection<CreativeSection> sections) {

        final Data current = get();
        boolean changed = !Files.exists(file());
        for (CreativeSection section : sections) {
            changed |= current.tabs.putIfAbsent(section.tab(), true) == null;
            changed |= current.sections.computeIfAbsent(section.tab(), unused -> new HashMap<>())
                    .putIfAbsent(section.id(), true) == null;
        }
        if (changed) {
            save();
        }
    }

    /**
     * Notes that something was changed which is to be written, by the next call to {@link #saveIfDirty()}. For changes
     * made while the player is busy, such as folding a header, so that not every press has to write the file.
     */
    public static void markDirty() {

        dirty = true;
    }

    public static void saveIfDirty() {

        if (dirty) {
            save();
        }
    }

    public static void save() {

        dirty = false;

        try (Writer writer = Files.newBufferedWriter(file())) {
            GSON.toJson(write(get()), writer);
        } catch (IOException e) {
            Constants.LOG.error("Could not save the config", e);
        }
    }

    private static Data get() {

        if (data == null) {
            data = load();
        }
        return data;
    }

    private static Data load() {

        if (Files.exists(file())) {
            try (Reader reader = Files.newBufferedReader(file())) {
                return read(JsonParser.parseReader(reader));
            } catch (IOException | JsonParseException e) {
                Constants.LOG.error("Could not read the config, using the defaults", e);
            }
        }
        return new Data();
    }

    private static Path file() {

        return Services.PLATFORM.getConfigDirectory().resolve(Constants.MOD_ID + ".json");
    }

    // Whether a tab has the section in one of the sets of sections which are kept for each tab.
    private static boolean contains(Map<ResourceLocation, Set<ResourceLocation>> byTab, ResourceLocation tab,
                                    ResourceLocation section) {

        final Set<ResourceLocation> sections = byTab.get(tab);
        return sections != null && sections.contains(section);
    }

    private static void set(Map<ResourceLocation, Set<ResourceLocation>> byTab, ResourceLocation tab,
                            ResourceLocation section, boolean present) {

        if (present) {
            byTab.computeIfAbsent(tab, unused -> new HashSet<>()).add(section);
            return;
        }
        final Set<ResourceLocation> sections = byTab.get(tab);
        if (sections != null) {
            sections.remove(section);
            if (sections.isEmpty()) {
                byTab.remove(tab);
            }
        }
    }

    // Reads the file. Whatever is not in the shape written here, which includes files from before the nesting, is
    // skipped, so a file which cannot be understood leaves the defaults.
    private static Data read(JsonElement root) {

        final Data result = new Data();
        if (!root.isJsonObject()) {
            return result;
        }
        final JsonObject object = root.getAsJsonObject();

        if (object.get("animation") instanceof JsonPrimitive primitive && primitive.isString()) {
            for (AnimationMode mode : AnimationMode.values()) {
                if (mode.name().equals(primitive.getAsString())) {
                    result.animation = mode;
                }
            }
        }

        if (object.get("rows") instanceof JsonPrimitive primitive && primitive.isNumber()) {
            result.rows = Mth.clamp(primitive.getAsInt(), MIN_ROWS, MAX_ROWS);
        }

        if (object.get("row_copy") instanceof JsonPrimitive primitive && primitive.isNumber()) {
            result.rowCopy = Mth.clamp(primitive.getAsInt(), MIN_ROW_COPY, MAX_ROW_COPY);
        }

        if (object.get("sticky") instanceof JsonPrimitive primitive) {
            if (primitive.isString()) {
                for (StickyMode mode : StickyMode.values()) {
                    if (mode.name().equals(primitive.getAsString())) {
                        result.sticky = mode;
                    }
                }
            } else if (primitive.isBoolean()) {
                // How a file said it before there were three choices.
                result.sticky = primitive.getAsBoolean() ? StickyMode.DEFAULT : StickyMode.OFF;
            }
        }

        eachTab(object.get("tabs"), (tab, value) -> {
            if (isBoolean(value)) {
                result.tabs.put(tab, value.getAsBoolean());
            }
        });
        eachTab(object.get("sections"), (tab, value) -> eachSection(value,
                (section, state) -> result.sections.computeIfAbsent(tab, unused -> new HashMap<>()).put(section, state)));
        eachTab(object.get("collapsed"), (tab, value) -> eachSection(value, (section, state) -> {
            if (state) {
                set(result.collapsed, tab, section, true);
            }
        }));
        eachTab(object.get("sorting"), (tab, value) -> {
            if (!(value instanceof JsonObject sorting)) {
                return;
            }
            SortMode mode = null;
            if (sorting.get("mode") instanceof JsonPrimitive primitive && primitive.isString()) {
                for (SortMode candidate : SortMode.values()) {
                    if (candidate.name().equals(primitive.getAsString())) {
                        mode = candidate;
                    }
                }
            }
            final List<ResourceLocation> custom = new ArrayList<>();
            if (sorting.get("order") instanceof JsonArray order) {
                for (JsonElement element : order) {
                    final ResourceLocation id = element instanceof JsonPrimitive primitive && primitive.isString()
                            ? ResourceLocation.tryParse(primitive.getAsString()) : null;
                    if (id != null) {
                        custom.add(id);
                    }
                }
            }
            if (mode != null) {
                result.sorting.put(tab, new TabOrder(mode, custom));
            }
        });
        return result;
    }

    // Writes the tabs and sections, and the folds and sort orders which are not the defaults, in an order which does
    // not change from one save to the next.
    private static JsonObject write(Data source) {

        final JsonObject root = new JsonObject();
        root.addProperty("animation", source.animation.name());
        root.addProperty("sticky", source.sticky.name());
        root.addProperty("rows", source.rows);
        root.addProperty("row_copy", source.rowCopy);

        final JsonObject tabs = new JsonObject();
        for (ResourceLocation tab : sorted(source.tabs.keySet())) {
            nest(tabs, tab).addProperty(tab.getPath(), source.tabs.get(tab));
        }
        root.add("tabs", tabs);

        root.add("sections", writeSections(source.sections));

        final JsonObject sorting = new JsonObject();
        for (ResourceLocation tab : sorted(source.sorting.keySet())) {
            final TabOrder order = source.sorting.get(tab);
            final JsonObject entry = new JsonObject();
            entry.addProperty("mode", order.mode().name());
            final JsonArray custom = new JsonArray();
            order.custom().forEach(section -> custom.add(section.toString()));
            entry.add("order", custom);
            nest(sorting, tab).add(tab.getPath(), entry);
        }
        root.add("sorting", sorting);

        final Map<ResourceLocation, Map<ResourceLocation, Boolean>> folded = new HashMap<>();
        source.collapsed.forEach((tab, sections) -> {
            final Map<ResourceLocation, Boolean> states = new HashMap<>();
            sections.forEach(section -> states.put(section, true));
            folded.put(tab, states);
        });
        root.add("collapsed", writeSections(folded));
        return root;
    }

    private static JsonObject writeSections(Map<ResourceLocation, Map<ResourceLocation, Boolean>> byTab) {

        final JsonObject result = new JsonObject();
        for (ResourceLocation tab : sorted(byTab.keySet())) {
            final JsonObject sections = new JsonObject();
            for (ResourceLocation section : sorted(byTab.get(tab).keySet())) {
                sections.addProperty(section.toString(), byTab.get(tab).get(section));
            }
            nest(result, tab).add(tab.getPath(), sections);
        }
        return result;
    }

    // The object for a tab's namespace, made if it is not there yet.
    private static JsonObject nest(JsonObject parent, ResourceLocation tab) {

        if (parent.get(tab.getNamespace()) instanceof JsonObject existing) {
            return existing;
        }
        final JsonObject created = new JsonObject();
        parent.add(tab.getNamespace(), created);
        return created;
    }

    private static List<ResourceLocation> sorted(Collection<ResourceLocation> ids) {

        return ids.stream().sorted().toList();
    }

    // Goes through an object of namespaces holding objects of paths, which is how the file names a tab.
    private static void eachTab(JsonElement element, BiConsumer<ResourceLocation, JsonElement> action) {

        if (!(element instanceof JsonObject byNamespace)) {
            return;
        }
        byNamespace.entrySet().forEach(namespace -> {
            if (namespace.getValue() instanceof JsonObject byPath) {
                byPath.entrySet().forEach(path -> {
                    final ResourceLocation tab = ResourceLocation.tryBuild(namespace.getKey(), path.getKey());
                    if (tab != null) {
                        action.accept(tab, path.getValue());
                    }
                });
            }
        });
    }

    // Goes through the sections of a tab, which the file names by their whole id, with a state each.
    private static void eachSection(JsonElement element, BiConsumer<ResourceLocation, Boolean> action) {

        if (!(element instanceof JsonObject sections)) {
            return;
        }
        sections.entrySet().forEach(entry -> {
            final ResourceLocation section = ResourceLocation.tryParse(entry.getKey());
            if (section != null && isBoolean(entry.getValue())) {
                action.accept(section, entry.getValue().getAsBoolean());
            }
        });
    }

    private static boolean isBoolean(JsonElement element) {

        return element instanceof JsonPrimitive primitive && primitive.isBoolean();
    }

    private static class Data {

        private AnimationMode animation = AnimationMode.DEFAULT;
        private StickyMode sticky = StickyMode.DEFAULT;
        private int rows = DEFAULT_ROWS;
        private int rowCopy = DEFAULT_ROW_COPY;
        private final Map<ResourceLocation, Boolean> tabs = new HashMap<>();
        private final Map<ResourceLocation, Map<ResourceLocation, Boolean>> sections = new HashMap<>();
        private final Map<ResourceLocation, TabOrder> sorting = new HashMap<>();
        private final Map<ResourceLocation, Set<ResourceLocation>> collapsed = new HashMap<>();
    }
}

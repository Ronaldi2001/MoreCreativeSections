package me.ronaldi2001.morecreativesections.api;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import me.ronaldi2001.morecreativesections.Constants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * One line of a section's item list: an item, an item with certain components, or an item tag. Entries are made with
 * the factories here, or more usually through the builder of {@link CreativeSection}.
 * <p>
 * An entry may name an item, tag or component of a mod which is not installed. It then matches nothing and is skipped
 * without a warning, so a section can list the items of mods it only sometimes meets.
 */
public final class SectionEntry {

    private final ResourceLocation id;
    private final boolean tag;
    @Nullable
    private final DataComponentExactPredicate expected;
    @Nullable
    private final JsonElement components;

    private SectionEntry(ResourceLocation id, boolean tag, @Nullable DataComponentExactPredicate expected,
                         @Nullable JsonElement components) {

        this.id = Objects.requireNonNull(id, "id");
        this.tag = tag;
        this.expected = expected;
        this.components = components;
    }

    /**
     * Every variant of an item which no entry with components claimed.
     *
     * @param id The id of the item, which need not be installed.
     */
    public static SectionEntry item(ResourceLocation id) {

        return new SectionEntry(id, false, null, null);
    }

    /**
     * Only the variants of an item which have exactly these components.
     *
     * @param id The id of the item, which need not be installed.
     */
    public static SectionEntry item(ResourceLocation id, DataComponentExactPredicate components) {

        return new SectionEntry(id, false, Objects.requireNonNull(components, "components"), null);
    }

    /**
     * Every item in a tag.
     *
     * @param id The id of the item tag, which need not exist.
     */
    public static SectionEntry tag(ResourceLocation id) {

        return new SectionEntry(id, true, null, null);
    }

    /**
     * An item with components as they were written in a section file. They can only be understood once in a world, so
     * this is for the file reader. Mods should use {@link #item(ResourceLocation, DataComponentExactPredicate)}.
     */
    @ApiStatus.Internal
    public static SectionEntry fromFile(ResourceLocation id, JsonElement components) {

        return new SectionEntry(id, false, null, Objects.requireNonNull(components, "components"));
    }

    /**
     * @return The id of the item or tag.
     */
    public ResourceLocation id() {

        return id;
    }

    /**
     * @return Whether the id is that of a tag.
     */
    public boolean isTag() {

        return tag;
    }

    /**
     * @return The components an item must have, as given to a factory, or null.
     */
    @Nullable
    public DataComponentExactPredicate expected() {

        return expected;
    }

    /**
     * @return The components an item must have, as read from a section file, or null.
     */
    @ApiStatus.Internal
    @Nullable
    public JsonElement components() {

        return components;
    }

    /**
     * @return How exact the entry is, lowest first. Exact entries are given their items before broad ones.
     */
    public int priority() {

        if (tag) {
            return 2;
        }
        return expected == null && components == null ? 1 : 0;
    }

    /**
     * @return The item the entry names, or null if it is a tag or the item does not exist, such as one of a mod which is
     * not installed.
     */
    @Nullable
    public Item item() {

        return tag ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
    }

    /**
     * @return A test for the stacks the entry asks for, or null if it names an item or component that does not exist,
     * such as one of a mod which is not installed.
     */
    @Nullable
    public Predicate<ItemStack> matcher(HolderLookup.Provider registries) {

        if (tag) {
            final TagKey<Item> key = TagKey.create(Registries.ITEM, id);
            return stack -> stack.is(key);
        }
        final Optional<Item> item = BuiltInRegistries.ITEM.getOptional(id);
        if (item.isEmpty()) {
            return null;
        }
        DataComponentExactPredicate required = expected;
        if (components != null) {
            // Only a result with nothing wrong will do, as a partial one would ask for less than was written.
            final DataResult<DataComponentExactPredicate> parsed = DataComponentExactPredicate.CODEC
                    .parse(registries.createSerializationContext(JsonOps.INSTANCE), components);
            if (parsed.isError()) {
                Constants.LOG.debug("Skipping a section entry for {}, as its components are not understood", id);
                return null;
            }
            required = parsed.getOrThrow();
        }
        final DataComponentExactPredicate predicate = required;
        return stack -> stack.is(item.get()) && (predicate == null || predicate.test(stack));
    }

    @Override
    public boolean equals(Object other) {

        return other instanceof SectionEntry entry && tag == entry.tag && id.equals(entry.id)
                && Objects.equals(expected, entry.expected) && Objects.equals(components, entry.components);
    }

    @Override
    public int hashCode() {

        return Objects.hash(id, tag, expected, components);
    }

    @Override
    public String toString() {

        return (tag ? "#" : "") + id + (expected != null ? " " + expected : "") + (components != null ? " " + components : "");
    }
}

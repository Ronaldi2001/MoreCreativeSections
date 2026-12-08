package me.ronaldi2001.morecreativesections.api;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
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
 * One line of a section's item list: an item, an item with certain NBT, or an item tag. Entries are made with
 * the factories here, or more usually through the builder of {@link CreativeSection}.
 * <p>
 * An entry may name an item, tag or component of a mod which is not installed. It then matches nothing and is skipped
 * without a warning, so a section can list the items of mods it only sometimes meets.
 */
public final class SectionEntry {

    private final ResourceLocation id;
    private final boolean tag;
    @Nullable
    private final CompoundTag nbt;
    // Set for an entry this version cannot understand, which must not be widened to the whole item
    private final boolean unsupported;

    private SectionEntry(ResourceLocation id, boolean tag, @Nullable CompoundTag nbt, boolean unsupported) {

        this.id = id;
        this.tag = tag;
        this.nbt = nbt;
        this.unsupported = unsupported;
    }

    /**
     * Every variant of an item which no entry with NBT claimed.
     *
     * @param id The id of the item, which need not be installed.
     */
    public static SectionEntry item(ResourceLocation id) {

        return new SectionEntry(id, false, null, false);
    }

    /**
     * Only the variants of an item whose NBT has all of these keys, with exactly these values.
     *
     * @param id The id of the item, which need not be installed.
     */
    public static SectionEntry item(ResourceLocation id, CompoundTag nbt) {

        return new SectionEntry(id, false, Objects.requireNonNull(nbt, "nbt").copy(), false);
    }

    /**
     * Every item in a tag.
     *
     * @param id The id of the item tag, which need not exist.
     */
    public static SectionEntry tag(ResourceLocation id) {

        return new SectionEntry(id, true, null, false);
    }

    /**
     * An item asking for something this version does not have, such as the data components of 1.20.5. It matches
     * nothing. For the file reader only.
     */
    @ApiStatus.Internal
    public static SectionEntry unsupported(ResourceLocation id) {

        return new SectionEntry(id, false, null, true);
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
     * @return A copy of the NBT an item must have, or null.
     */
    @Nullable
    public CompoundTag nbt() {

        return nbt == null ? null : nbt.copy();
    }

    /**
     * @return How exact the entry is, lowest first. Exact entries are given their items before broad ones.
     */
    public int priority() {

        if (tag) {
            return 2;
        }
        return nbt == null && !unsupported ? 1 : 0;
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
     * @return A test for the stacks the entry asks for, or null if it names an item that does not exist,
     * such as one of a mod which is not installed.
     */
    @Nullable
    public Predicate<ItemStack> matcher(HolderLookup.Provider registries) {

        if (tag) {
            final TagKey<Item> key = TagKey.create(Registries.ITEM, id);
            return stack -> stack.is(key);
        }
        final Optional<Item> item = BuiltInRegistries.ITEM.getOptional(id);
        if (item.isEmpty() || unsupported) {
            return null;
        }
        final CompoundTag required = nbt;
        return stack -> stack.is(item.get()) && (required == null || has(stack.getTag(), required));
    }

    private static boolean has(@Nullable CompoundTag actual, CompoundTag required) {

        return required.getAllKeys().stream()
                .allMatch(key -> actual != null && Objects.equals(required.get(key), actual.get(key)));
    }

    @Override
    public boolean equals(Object other) {

        return other instanceof SectionEntry entry && tag == entry.tag && id.equals(entry.id)
                && Objects.equals(nbt, entry.nbt) && unsupported == entry.unsupported;
    }

    @Override
    public int hashCode() {

        return Objects.hash(id, tag, nbt, unsupported);
    }

    @Override
    public String toString() {

        return (tag ? "#" : "") + id + (nbt != null ? " " + nbt : "");
    }
}

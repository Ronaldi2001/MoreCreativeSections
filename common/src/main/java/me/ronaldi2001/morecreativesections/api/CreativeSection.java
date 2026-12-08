package me.ronaldi2001.morecreativesections.api;

import com.google.gson.JsonElement;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A titled group of items shown under its own section header inside a creative tab. The game reads sections from
 * resource files, {@code assets/<namespace>/creative_sections/<path>.json}. Mods can write those by hand, or build them
 * here and have a {@link CreativeSectionProvider} generate them.
 * <p>
 * How sections behave:
 * <ul>
 *     <li>A section's id is its file's namespace and path, so give it your own mod id as the namespace. Ids only have to
 *     be unique, whichever tab the sections are in, and a resource pack replaces a section by using the same id.</li>
 *     <li>An item goes to one section of a tab only. Entries with components are served first, then plain item ids, then
 *     tags, and among equals the section with the lower {@link #order()} comes first, then the lower id.</li>
 *     <li>Entries naming an item, tag or component which does not exist, such as those of a mod which is not installed,
 *     are skipped without a warning. A section which ends up with no items is not shown.</li>
 *     <li>Only the items the tab already contains are shown. Sections never add items to a tab.</li>
 * </ul>
 */
public final class CreativeSection {

    /**
     * The title background used unless another is chosen: translucent black.
     */
    public static final int DEFAULT_TITLE_BACKGROUND = 0xA0000000;

    /**
     * The place a section has among those of its tab unless it asks for another.
     */
    public static final int DEFAULT_ORDER = 1000;

    private final ResourceLocation tab;
    private final ResourceLocation id;
    private final Component title;
    private final ResourceLocation header;
    private final ResourceLocation slotTexture;
    private final ResourceLocation rowTexture;
    private final int textColor;
    private final int titleBackground;
    private final boolean tinted;
    private final int order;
    private final boolean animateOnHover;
    private final boolean animateBackgroundOnHover;
    private final boolean foldable;
    private final boolean sticky;
    private final List<SectionEntry> entries;

    private CreativeSection(Builder builder, int titleBackground) {

        this.tab = builder.tab;
        this.id = builder.id;
        this.title = builder.title;
        this.header = builder.header;
        this.slotTexture = builder.slotTexture;
        this.rowTexture = builder.rowTexture;
        this.textColor = builder.textColor;
        this.titleBackground = titleBackground;
        this.tinted = builder.tinted;
        this.order = builder.order;
        this.animateOnHover = builder.animateOnHover;
        this.animateBackgroundOnHover = builder.animateBackgroundOnHover;
        this.foldable = builder.foldable;
        this.sticky = builder.sticky;
        this.entries = List.copyOf(builder.entries);
    }

    /**
     * @param tab The id of the creative tab the section appears in.
     * @param id  The id of the section, namespaced with your mod id.
     */
    public static Builder builder(ResourceLocation tab, ResourceLocation id) {

        return new Builder(tab, id);
    }

    public ResourceLocation tab() {

        return tab;
    }

    public ResourceLocation id() {

        return id;
    }

    public Component title() {

        return title;
    }

    public ResourceLocation header() {

        return header;
    }

    /**
     * @return The texture drawn behind each slot in the section's rows, or null if it has none.
     */
    @Nullable
    public ResourceLocation slotTexture() {

        return slotTexture;
    }

    /**
     * @return The texture drawn behind each of the section's rows of items, or null to keep the slots the tab has.
     */
    @Nullable
    public ResourceLocation rowTexture() {

        return rowTexture;
    }

    /**
     * @return The RGB color of the title.
     */
    public int textColor() {

        return textColor;
    }

    /**
     * @return The ARGB color drawn behind the title.
     */
    public int titleBackground() {

        return titleBackground;
    }

    /**
     * @return Whether the title background is a dark shade of the text color.
     */
    public boolean hasTintedTitleBackground() {

        return tinted;
    }

    /**
     * @return Whether an animated header only plays while it is pointed at.
     */
    public boolean animatesOnHover() {

        return animateOnHover;
    }

    /**
     * @return Whether an animated slot or row texture only plays while it is pointed at.
     */
    public boolean animatesBackgroundOnHover() {

        return animateBackgroundOnHover;
    }

    /**
     * @return Whether the player can fold the section's items away by pressing its header.
     */
    public boolean isFoldable() {

        return foldable;
    }

    /**
     * @return Whether the header stays at the top of the list while the player scrolls through the section, unless the
     * player has switched that off for every section.
     */
    public boolean isSticky() {

        return sticky;
    }

    /**
     * @return Where the section goes among those of its tab, lowest first.
     */
    public int order() {

        return order;
    }

    /**
     * @return What the section asks for, in display order.
     */
    public List<SectionEntry> entries() {

        return entries;
    }

    @SuppressWarnings("UnusedReturnValue")
    public static final class Builder {

        private final ResourceLocation tab;
        private final ResourceLocation id;
        private final List<SectionEntry> entries = new ArrayList<>();
        private Component title;
        private ResourceLocation header;
        private ResourceLocation slotTexture;
        private ResourceLocation rowTexture;
        private int textColor = 0xFFFFFF;
        private int titleBackground = DEFAULT_TITLE_BACKGROUND;
        private boolean tinted = false;
        private int order = DEFAULT_ORDER;
        private boolean animateOnHover = false;
        private boolean animateBackgroundOnHover = false;
        private boolean foldable = true;
        private boolean sticky = true;

        private Builder(ResourceLocation tab, ResourceLocation id) {

            this.tab = Objects.requireNonNull(tab, "tab");
            this.id = Objects.requireNonNull(id, "id");
            this.title = Component.translatable("section." + id.getNamespace() + "." + id.getPath());
            this.header = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "textures/gui/creative_sections/" + id.getPath() + ".png");
        }

        /**
         * Defaults to the translation key {@code section.<namespace>.<path>}.
         */
        public Builder title(Component title) {

            this.title = Objects.requireNonNull(title, "title");
            return this;
        }

        /**
         * The full path of a 162x18 texture, which resource packs can replace.
         * Defaults to {@code <namespace>:textures/gui/creative_sections/<path>.png}.
         */
        public Builder header(ResourceLocation header) {

            this.header = Objects.requireNonNull(header, "header");
            return this;
        }

        /**
         * The full path of a square texture drawn behind each slot in the section's rows, covering the 18x18 slot of
         * the tab's background, so every slot looks the same. It may be any multiple of that size, and resource packs
         * can replace it. By default the tab's own slots show. Replaces {@link #rowTexture}.
         */
        public Builder slotTexture(ResourceLocation slotTexture) {

            this.slotTexture = Objects.requireNonNull(slotTexture, "slotTexture");
            this.rowTexture = null;
            return this;
        }

        /**
         * The full path of a texture drawn behind each of the section's rows of items, covering the nine slots of the
         * tab's background, so a design can run across them. It is repeated down the section, once a row. It has the
         * shape of a header, 162x18, and may be any multiple of that size. Resource packs can replace it. By default
         * the tab's own slots show. Replaces {@link #slotTexture}.
         */
        public Builder rowTexture(ResourceLocation rowTexture) {

            this.rowTexture = Objects.requireNonNull(rowTexture, "rowTexture");
            this.slotTexture = null;
            return this;
        }

        /**
         * Makes an animated header play only while it is pointed at, pausing where it is otherwise. By default it plays
         * all the time. A header is animated by an {@code animation} in its .mcmeta file.
         */
        public Builder animateOnHover() {

            this.animateOnHover = true;
            return this;
        }

        /**
         * The same for an animated slot or row texture. Each slot plays while that slot is pointed at, and each row of a
         * row texture while anywhere along it is.
         */
        public Builder animateBackgroundOnHover() {

            this.animateBackgroundOnHover = true;
            return this;
        }

        /**
         * Whether the player can fold the section's items away by pressing its header. By default they can. A section
         * which cannot be folded has no arrow, and is left as it is when the player folds every section of the tab at
         * once.
         */
        public Builder foldable(boolean foldable) {

            this.foldable = foldable;
            return this;
        }

        /**
         * Whether the header stays at the top of the list while the player scrolls through the section's items. By
         * default it does. The player can switch this off for every section in the config screen.
         */
        public Builder sticky(boolean sticky) {

            this.sticky = sticky;
            return this;
        }

        /**
         * The RGB color of the title, such as {@code 0xF2C47E}. Defaults to white.
         *
         * @throws IllegalArgumentException if the color is more than 24 bits, such as an ARGB value by mistake.
         */
        public Builder textColor(int rgb) {

            if ((rgb & 0xFF000000) != 0) {
                throw new IllegalArgumentException("The text color " + String.format("0x%08X", rgb) + " of the section " + id
                        + " is not an RGB color, and should have nothing in its top 8 bits");
            }
            this.textColor = rgb;
            return this;
        }

        /**
         * The ARGB color drawn behind the title. Use 0 for no background.
         */
        public Builder titleBackground(int argb) {

            this.titleBackground = argb;
            this.tinted = false;
            return this;
        }

        /**
         * Draws a dark shade of the text color behind the title.
         */
        public Builder tintedTitleBackground() {

            this.tinted = true;
            return this;
        }

        /**
         * Where the section goes among those of its tab, lowest first. Sections with the same number are placed by id.
         */
        public Builder order(int order) {

            this.order = order;
            return this;
        }

        /**
         * Adds items to the section, with every variant of them the tab has. Items the tab does not contain are skipped.
         */
        public Builder items(ItemLike... items) {

            return items(List.of(items));
        }

        public Builder items(Collection<? extends ItemLike> items) {

            items.forEach(item -> item(idOf(item)));
            return this;
        }

        /**
         * Adds an item by id, which need not be installed.
         */
        public Builder item(ResourceLocation item) {

            entries.add(SectionEntry.item(Objects.requireNonNull(item, "item")));
            return this;
        }

        /**
         * Adds only the variants of an item which have exactly these components. They are claimed ahead of sections
         * asking for the item as a whole.
         */
        public Builder item(ItemLike item, DataComponentExactPredicate components) {

            entries.add(SectionEntry.item(idOf(item), Objects.requireNonNull(components, "components")));
            return this;
        }

        /**
         * Adds the variant of an item which this stack is, going by every component changed from the item's defaults.
         * A stack with none changed adds the item as a whole.
         */
        public Builder item(ItemStack stack) {

            final DataComponentExactPredicate.Builder components = DataComponentExactPredicate.builder();
            boolean changed = false;
            for (Map.Entry<DataComponentType<?>, Optional<?>> entry : stack.getComponentsPatch().entrySet()) {
                if (entry.getValue().isPresent()) {
                    expect(components, entry.getKey(), entry.getValue().get());
                    changed = true;
                }
            }
            return changed ? item(stack.getItem(), components.build()) : item(idOf(stack.getItem()));
        }

        /**
         * Adds every item in a tag.
         */
        public Builder tag(TagKey<Item> tag) {

            return tag(tag.location());
        }

        public Builder tag(ResourceLocation tag) {

            entries.add(SectionEntry.tag(Objects.requireNonNull(tag, "tag")));
            return this;
        }

        /**
         * Adds an entry as it was read from a section file. For the file reader only.
         */
        @ApiStatus.Internal
        public Builder entry(ResourceLocation item, JsonElement components) {

            entries.add(SectionEntry.fromFile(Objects.requireNonNull(item, "item"), components));
            return this;
        }

        @SuppressWarnings("unchecked")
        private static <T> void expect(DataComponentExactPredicate.Builder builder, DataComponentType<T> type, Object value) {

            builder.expect(type, (T) value);
        }

        private static ResourceLocation idOf(ItemLike item) {

            return BuiltInRegistries.ITEM.getKey(item.asItem());
        }

        /**
         * @throws IllegalStateException if the section asks for no items, as it could never be shown.
         */
        public CreativeSection build() {

            if (entries.isEmpty()) {
                throw new IllegalStateException("The section " + id + " asks for no items");
            }
            return new CreativeSection(this, tinted ? darken(textColor) : titleBackground);
        }

        private static int darken(int rgb) {

            final int red = ((rgb >> 16) & 0xFF) / 4;
            final int green = ((rgb >> 8) & 0xFF) / 4;
            final int blue = (rgb & 0xFF) / 4;
            return 0xC0000000 | (red << 16) | (green << 8) | blue;
        }
    }
}

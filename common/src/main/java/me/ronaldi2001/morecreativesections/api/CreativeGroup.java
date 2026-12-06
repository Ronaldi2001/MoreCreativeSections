package me.ronaldi2001.morecreativesections.api;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A group of creative tabs in the list of the config screen, with a button which folds them away, as vanilla's tabs
 * have. It does nothing to the creative inventory. The game reads groups from resource files,
 * {@code assets/<namespace>/creative_groups/<path>.json}. Mods can write those by hand, or build them here and have a
 * {@link CreativeGroupProvider} generate them.
 */
public final class CreativeGroup {

    /**
     * The place a group has among the others unless it asks for another.
     */
    public static final int DEFAULT_ORDER = 1000;

    private final ResourceLocation id;
    private final Component title;
    private final int order;
    private final List<ResourceLocation> tabs;

    private CreativeGroup(Builder builder) {

        this.id = builder.id;
        this.title = builder.title;
        this.order = builder.order;
        this.tabs = List.copyOf(builder.tabs);
    }

    /**
     * @param id The id of the group, namespaced with your mod id.
     */
    public static Builder builder(ResourceLocation id) {

        return new Builder(id);
    }

    public ResourceLocation id() {

        return id;
    }

    public Component title() {

        return title;
    }

    /**
     * @return Where the group goes among the others, lowest first.
     */
    public int order() {

        return order;
    }

    /**
     * @return The ids of the group's tabs, in the order they are listed.
     */
    public List<ResourceLocation> tabs() {

        return tabs;
    }

    @SuppressWarnings("UnusedReturnValue")
    public static final class Builder {

        private final ResourceLocation id;
        private final List<ResourceLocation> tabs = new ArrayList<>();
        private Component title;
        private int order = DEFAULT_ORDER;

        private Builder(ResourceLocation id) {

            this.id = Objects.requireNonNull(id, "id");
            this.title = Component.translatable("group." + id.getNamespace() + "." + id.getPath());
        }

        /**
         * Defaults to the translation key {@code group.<namespace>.<path>}.
         */
        public Builder title(Component title) {

            this.title = Objects.requireNonNull(title, "title");
            return this;
        }

        /**
         * Where the group goes among the others, lowest first. Groups with the same number are placed by id. If two
         * groups ask for the same tab, the first of them gets it.
         */
        public Builder order(int order) {

            this.order = order;
            return this;
        }

        /**
         * Adds a tab by id, which need not be installed.
         */
        public Builder tab(ResourceLocation tab) {

            tabs.add(Objects.requireNonNull(tab, "tab"));
            return this;
        }

        public Builder tab(ResourceKey<CreativeModeTab> tab) {

            return tab(tab.location());
        }

        /**
         * Adds a registered tab.
         */
        public Builder tab(CreativeModeTab tab) {

            return tab(Objects.requireNonNull(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab), "unregistered tab"));
        }

        public CreativeGroup build() {

            return new CreativeGroup(this);
        }
    }
}

package example.mod;

import example.mod.tabs.EnergyTab;
import example.mod.tabs.GadgetsTab;
import example.mod.tabs.TagTab;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

// A pretend mod with creative tabs of its own, to try the sections out on. It is part of the development client only and
// never goes into a built jar. Each tab is a class in the tabs package, holding the tab and the sections datagen writes
// for it. To add one, write the class, then list it here and in the Fabric project's ExampleDatagen. This is what every
// loader shares; each has a small class of its own which registers it.
public final class ExampleMod {

    public static final String ID = "example_mod";

    public static ResourceLocation id(String path) {

        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    // A texture of this mod's own.
    public static ResourceLocation texture(String path) {

        return id("textures/gui/" + path + ".png");
    }

    // One of the headers More Creative Sections comes with.
    public static ResourceLocation header(String name) {

        return ResourceLocation.fromNamespaceAndPath("morecreativesections", "textures/gui/creative_sections/" + name + ".png");
    }

    // One of the row textures More Creative Sections comes with.
    public static ResourceLocation row(String name) {

        return ResourceLocation.fromNamespaceAndPath("morecreativesections", "textures/gui/creative_rows/" + name + ".png");
    }

    // One of the slot textures More Creative Sections comes with.
    public static ResourceLocation slot(String name) {

        return ResourceLocation.fromNamespaceAndPath("morecreativesections", "textures/gui/creative_slots/" + name + ".png");
    }

    public static void registerComponents(BiConsumer<ResourceLocation, DataComponentType<?>> registry) {

        EnergyTab.registerComponents(registry);
    }

    // Loaders make their tab builders differently, so they hand them in: a plain one, and one for a tab with a search bar.
    public static void registerTabs(BiConsumer<ResourceLocation, CreativeModeTab> registry,
                                    Supplier<CreativeModeTab.Builder> builder,
                                    Supplier<CreativeModeTab.Builder> searchBuilder) {

        GadgetsTab.register(registry, searchBuilder);
        TagTab.register(registry, builder);
        EnergyTab.register(registry, builder);
    }
}

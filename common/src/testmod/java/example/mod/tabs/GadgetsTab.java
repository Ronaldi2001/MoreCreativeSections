package example.mod.tabs;

import example.mod.ExampleMod;
import me.ronaldi2001.morecreativesections.api.CreativeSection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

// Tries a search bar, a background of the tab's own, and header, row and slot textures of this mod's own, each as an
// example1 which stays still and an example2 which moves. The gems use the still headers and rows, and the snacks
// headers and rows and the gizmos slots the moving ones, which wait to be pointed at.
public final class GadgetsTab {

    private static final ResourceLocation TAB = ExampleMod.id("gadgets");

    private static final List<ItemLike> GEMS = List.of(Items.DIAMOND, Items.EMERALD, Items.AMETHYST_SHARD, Items.LAPIS_LAZULI,
            Items.QUARTZ);
    private static final List<ItemLike> TOOLS = List.of(Items.COMPASS, Items.CLOCK, Items.SPYGLASS, Items.RECOVERY_COMPASS);
    private static final List<ItemLike> SNACKS = List.of(Items.COOKIE, Items.CAKE, Items.PUMPKIN_PIE, Items.BREAD);
    // In no section, so they show under Misc.
    private static final List<ItemLike> OTHERS = List.of(Items.STICK, Items.BONE);

    public static void register(BiConsumer<ResourceLocation, CreativeModeTab> registry,
                                Supplier<CreativeModeTab.Builder> searchBuilder) {

        // The title is kept short, as the search bar takes the right half of the top of the tab.
        registry.accept(TAB, searchBuilder.get()
                .title(Component.literal("Gadgets"))
                .icon(() -> new ItemStack(Items.SPYGLASS))
                .displayItems((parameters, output) -> List.of(GEMS, TOOLS, SNACKS, OTHERS)
                        .forEach(items -> items.forEach(output::accept)))
                // Before 1.21 a tab's background is looked up in the vanilla folder, as tab_<suffix>, so the test mod ships it there.
                .backgroundSuffix("example_tab.png")
                .build());
    }

    public static void sections(Consumer<CreativeSection> output) {

        output.accept(section("gems", "Gems", 0x8CF0F0, 100, GEMS)
                .header(ExampleMod.texture("creative_sections/example1"))
                .rowTexture(ExampleMod.texture("creative_rows/example1"))
                .build());
        output.accept(section("gizmos", "Gizmos", 0xB9F27C, 200, TOOLS)
                .header(ExampleMod.texture("creative_sections/example1"))
                .slotTexture(ExampleMod.texture("creative_slots/example2"))
                .animateBackgroundOnHover()
                // To try a section which cannot be folded away.
                .foldable(false)
                .build());
        output.accept(section("snacks", "Snacks", 0xFFE6B0, 300, SNACKS)
                .header(ExampleMod.texture("creative_sections/example2"))
                .animateOnHover()
                .rowTexture(ExampleMod.texture("creative_rows/example2"))
                .animateBackgroundOnHover()
                // To try a section whose header does not stay at the top.
                .sticky(false)
                .build());
    }

    private static CreativeSection.Builder section(String id, String title, int color, int order,
                                                   List<ItemLike> items) {

        return CreativeSection.builder(TAB, ExampleMod.id(id))
                .title(Component.literal(title))
                .textColor(color)
                .order(order)
                .items(items);
    }
}

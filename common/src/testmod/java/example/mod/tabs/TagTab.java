package example.mod.tabs;

import example.mod.ExampleMod;
import me.ronaldi2001.morecreativesections.api.CreativeSection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

// Tries sections filled by tags, on a tab which keeps vanilla's looks, with slot and row textures from More Creative
// Sections on top. The single cherry planks entry is more exact than
// the planks tag, so that one block lands in the pink section.
public final class TagTab {

    private static final ResourceLocation TAB = ExampleMod.id("tags");

    public static void register(BiConsumer<ResourceLocation, CreativeModeTab> registry, Supplier<CreativeModeTab.Builder> builder) {

        registry.accept(TAB, builder.get()
                .title(Component.literal("Example Tags"))
                .icon(() -> new ItemStack(Items.NAME_TAG))
                .displayItems((parameters, output) -> List.of(Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.CHERRY_PLANKS,
                        Items.BIRCH_PLANKS, Items.WHITE_WOOL, Items.RED_WOOL, Items.BLUE_WOOL, Items.FLINT)
                        .forEach(output::accept))
                .build());
    }

    public static void sections(Consumer<CreativeSection> output) {

        output.accept(CreativeSection.builder(TAB, ExampleMod.id("planks"))
                .title(Component.literal("Planks Tag"))
                .header(ExampleMod.header("woods"))
                .order(100)
                .slotTexture(ExampleMod.slot("woods"))
                .tag(ItemTags.PLANKS)
                .build());
        output.accept(CreativeSection.builder(TAB, ExampleMod.id("wool"))
                .title(Component.literal("Wool Tag"))
                .header(ExampleMod.header("wool"))
                .order(200)
                .rowTexture(ExampleMod.row("wool"))
                .tag(ItemTags.WOOL)
                .build());
        output.accept(CreativeSection.builder(TAB, ExampleMod.id("pink"))
                .title(Component.literal("Just Cherry"))
                .header(ExampleMod.header("decoration"))
                .order(300)
                .rowTexture(ExampleMod.row("decoration"))
                .items(Items.CHERRY_PLANKS)
                .build());
    }
}

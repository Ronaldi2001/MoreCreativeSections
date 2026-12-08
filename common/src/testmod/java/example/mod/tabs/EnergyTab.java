package example.mod.tabs;

import com.mojang.serialization.Codec;
import example.mod.ExampleMod;
import me.ronaldi2001.morecreativesections.api.CreativeSection;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

// Tries telling variants of one item apart by their components: batteries of different charge, and potions.
public final class EnergyTab {

    private static final ResourceLocation TAB = ExampleMod.id("energy");
    private static final int FULL = 100000;

    // Stands in for the energy a real mod would store on its items.
    private static final DataComponentType<Integer> ENERGY = DataComponentType.<Integer>builder()
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .build();

    public static void registerComponents(BiConsumer<ResourceLocation, DataComponentType<?>> registry) {

        registry.accept(ExampleMod.id("energy"), ENERGY);
    }

    public static void register(BiConsumer<ResourceLocation, CreativeModeTab> registry, Supplier<CreativeModeTab.Builder> builder) {

        registry.accept(TAB, builder.get()
                .title(Component.literal("Example Energy"))
                .icon(() -> new ItemStack(Items.REDSTONE_BLOCK))
                .displayItems((parameters, output) -> {
                    for (Item battery : new Item[]{Items.REDSTONE_BLOCK, Items.COPPER_BLOCK}) {
                        output.accept(battery(battery, 0, "Empty"));
                        output.accept(battery(battery, FULL, "Full"));
                    }
                    output.accept(potion());
                    output.accept(PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS));
                })
                .build());
    }

    public static void sections(Consumer<CreativeSection> output) {

        // Listed first, yet the full batteries still go to the section naming their charge.
        output.accept(CreativeSection.builder(TAB, ExampleMod.id("batteries"))
                .title(Component.literal("Other Batteries"))
                .header(ExampleMod.header("mechanisms"))
                .order(100)
                .slotTexture(ExampleMod.texture("creative_slots/example1"))
                .items(Items.REDSTONE_BLOCK, Items.COPPER_BLOCK)
                .build());
        final DataComponentExactPredicate full = DataComponentExactPredicate.builder().expect(ENERGY, FULL).build();
        output.accept(CreativeSection.builder(TAB, ExampleMod.id("charged"))
                .title(Component.literal("Charged"))
                .header(ExampleMod.header("lighting"))
                .order(200)
                .slotTexture(ExampleMod.slot("redstone"))
                .item(Items.REDSTONE_BLOCK, full)
                .item(Items.COPPER_BLOCK, full)
                .build());
        // Taken from a stack, as a mod would with one of its own.
        output.accept(CreativeSection.builder(TAB, ExampleMod.id("healing"))
                .title(Component.literal("Healing Only"))
                .header(ExampleMod.header("brewing"))
                .order(300)
                .slotTexture(ExampleMod.slot("brewing"))
                .item(potion())
                .build());
    }

    private static ItemStack potion() {

        return PotionContents.createItemStack(Items.POTION, Potions.HEALING);
    }

    private static ItemStack battery(Item item, int energy, String name) {

        final ItemStack stack = new ItemStack(item);
        stack.set(ENERGY, energy);
        stack.set(DataComponents.ITEM_NAME, Component.literal(name + " Battery"));
        return stack;
    }
}

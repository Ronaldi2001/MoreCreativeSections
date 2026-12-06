package example.mod;

import me.ronaldi2001.morecreativesections.api.CreativeGroup;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

// Tries a group in the config screen's list. The tags tab is left out of it, to see a tab on its own too.
public final class ExampleGroups {

    public static void groups(Consumer<CreativeGroup> output) {

        output.accept(CreativeGroup.builder(ExampleMod.id("examples"))
                .title(Component.literal("Examples"))
                .tab(ExampleMod.id("gadgets"))
                .tab(ExampleMod.id("energy"))
                .build());
    }
}

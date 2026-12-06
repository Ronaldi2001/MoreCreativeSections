package example.mod.fabric;

import example.mod.ExampleMod;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;

public class ExampleFabric implements ModInitializer {

    @Override
    public void onInitialize() {

        ExampleMod.registerComponents((id, type) -> Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id, type));
        ExampleMod.registerTabs((id, tab) -> Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, tab),
                FabricItemGroup::builder, SearchTabBuilder::new);
    }

    // Vanilla keeps the search bar to its own search tab, and Fabric adds no way to ask for one, so this reaches the
    // protected setting. Typing searches every item, as there is no search of a single tab here. Where the tab sits is
    // decided by Fabric, whatever is given here.
    private static final class SearchTabBuilder extends CreativeModeTab.Builder {

        private SearchTabBuilder() {

            super(CreativeModeTab.Row.TOP, 0);
            type(CreativeModeTab.Type.SEARCH);
        }
    }
}

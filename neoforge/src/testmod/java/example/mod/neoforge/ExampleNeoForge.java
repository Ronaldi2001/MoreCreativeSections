package example.mod.neoforge;

import example.mod.ExampleMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(ExampleMod.ID)
public class ExampleNeoForge {

    public ExampleNeoForge(IEventBus eventBus) {

        eventBus.addListener(RegisterEvent.class, event -> {
            event.register(Registries.DATA_COMPONENT_TYPE, helper -> ExampleMod.registerComponents(helper::register));
            event.register(Registries.CREATIVE_MODE_TAB, helper -> ExampleMod.registerTabs(helper::register,
                    CreativeModeTab::builder, () -> CreativeModeTab.builder().withSearchBar()));
        });
    }
}

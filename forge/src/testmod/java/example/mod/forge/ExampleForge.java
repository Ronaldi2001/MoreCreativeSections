package example.mod.forge;

import example.mod.ExampleMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;

@Mod(ExampleMod.ID)
public class ExampleForge {

    public ExampleForge(FMLJavaModLoadingContext context) {

        context.getModEventBus().addListener((RegisterEvent event) -> {
            event.register(Registries.DATA_COMPONENT_TYPE, helper -> ExampleMod.registerComponents(helper::register));
            event.register(Registries.CREATIVE_MODE_TAB, helper -> ExampleMod.registerTabs(helper::register,
                    CreativeModeTab::builder, () -> CreativeModeTab.builder().withSearchBar()));
        });
    }
}

package me.ronaldi2001.morecreativesections;

import me.ronaldi2001.morecreativesections.gui.screens.SectionConfigScreen;
import me.ronaldi2001.morecreativesections.data.DataReloadListener;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

// Client only. Reads the section files, and makes the Config button in the mod list open the config screen.
class MoreCreativeSectionsClient {

    static void register() {

        FMLJavaModLoadingContext.get().getModEventBus().addListener(
                (RegisterClientReloadListenersEvent event) -> event.registerReloadListener(new DataReloadListener(ClientHooks::sectionsLoaded)));
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new SectionConfigScreen(parent)));
    }
}

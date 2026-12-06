package me.ronaldi2001.morecreativesections;

import me.ronaldi2001.morecreativesections.gui.screens.SectionConfigScreen;
import me.ronaldi2001.morecreativesections.data.DataReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

// Client only. Reads the section files, and makes the Config button in the mod list open the config screen.
@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public class MoreCreativeSectionsClient {

    public MoreCreativeSectionsClient(IEventBus eventBus, ModContainer container) {

        eventBus.addListener(RegisterClientReloadListenersEvent.class,
                event -> event.registerReloadListener(new DataReloadListener(ClientHooks::sectionsLoaded)));
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new SectionConfigScreen(parent));
    }
}

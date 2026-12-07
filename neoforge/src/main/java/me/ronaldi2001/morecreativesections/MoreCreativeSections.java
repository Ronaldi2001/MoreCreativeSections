package me.ronaldi2001.morecreativesections;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(Constants.MOD_ID)
public class MoreCreativeSections {

    public MoreCreativeSections(IEventBus eventBus, ModContainer container) {

        // The mod only does anything on a client, and the client class must not load on a server
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MoreCreativeSectionsClient.init(eventBus, container);
        }
    }
}

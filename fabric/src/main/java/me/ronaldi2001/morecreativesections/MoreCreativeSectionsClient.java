package me.ronaldi2001.morecreativesections;

import me.ronaldi2001.morecreativesections.gui.screens.SectionConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import me.ronaldi2001.morecreativesections.data.DataReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;

public class MoreCreativeSectionsClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new FabricDataReloadListener());

        // Mod Menu opens the config screen when it is installed. Without it, a command does.
        if (!FabricLoader.getInstance().isModLoaded("modmenu")) {
            ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                    dispatcher.register(ClientCommandManager.literal(Constants.MOD_ID).executes(context -> {
                        // The chat screen closes itself once the command has run, so the screen is opened after that.
                        final Minecraft minecraft = Minecraft.getInstance();
                        minecraft.schedule(() -> minecraft.setScreen(new SectionConfigScreen(null)));
                        return 1;
                    })));
        }
    }

    // Fabric wants reload listeners to have a name.
    private static final class FabricDataReloadListener extends DataReloadListener
            implements IdentifiableResourceReloadListener {

        private FabricDataReloadListener() {

            super(ClientHooks::sectionsLoaded);
        }

        @Override
        public ResourceLocation getFabricId() {

            return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "sections");
        }
    }
}

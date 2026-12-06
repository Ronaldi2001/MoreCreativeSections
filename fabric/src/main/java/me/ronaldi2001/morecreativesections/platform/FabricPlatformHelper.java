package me.ronaldi2001.morecreativesections.platform;

import me.ronaldi2001.morecreativesections.platform.services.IPlatformHelper;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

public class FabricPlatformHelper implements IPlatformHelper {

    @Override
    public Path getConfigDirectory() {

        return FabricLoader.getInstance().getConfigDir();
    }

    // Fabric lays its creative screen out well as it is, so it is left as vanilla has it.
    @Override
    public int getCreativeScreenTopMargin() {

        return 0;
    }
}

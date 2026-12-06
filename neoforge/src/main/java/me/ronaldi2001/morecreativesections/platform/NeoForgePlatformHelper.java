package me.ronaldi2001.morecreativesections.platform;

import me.ronaldi2001.morecreativesections.platform.services.IPlatformHelper;
import net.neoforged.fml.loading.FMLPaths;

import net.minecraft.core.registries.BuiltInRegistries;

import java.nio.file.Path;

public class NeoForgePlatformHelper implements IPlatformHelper {

    @Override
    public Path getConfigDirectory() {

        return FMLPaths.CONFIGDIR.get();
    }

    // NeoForge pages the tabs with arrows 50 pixels above the window once there are more than vanilla's 14. Vanilla's row of tabs leaves 28.
    @Override
    public int getCreativeScreenTopMargin() {

        return BuiltInRegistries.CREATIVE_MODE_TAB.size() > 14 ? 22 : 0;
    }
}

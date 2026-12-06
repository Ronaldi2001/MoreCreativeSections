package me.ronaldi2001.morecreativesections.platform;

import me.ronaldi2001.morecreativesections.platform.services.IPlatformHelper;

import java.util.ServiceLoader;

public class Services {

    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);

    // Finds the implementation named in the META-INF/services folder of the loader that is running.
    public static <T> T load(Class<T> clazz) {

			return ServiceLoader.load(clazz)
							.findFirst()
							.orElseThrow(() -> new NullPointerException("Failed to load service for " + clazz.getName()));
    }
}
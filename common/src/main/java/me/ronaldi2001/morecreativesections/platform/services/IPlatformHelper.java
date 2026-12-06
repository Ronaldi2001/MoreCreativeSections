package me.ronaldi2001.morecreativesections.platform.services;

import java.nio.file.Path;

// What the common code needs from the loader. Each loader provides its own implementation.
public interface IPlatformHelper {

    /**
     * Gets the folder config files are stored in.
     *
     * @return The config directory.
     */
    Path getConfigDirectory();

    /**
     * How much more room the loader's creative screen needs above the window than vanilla's row of tabs does, in
     * pixels: the buttons which page through the tabs once there are more than fit. The rows asked for are fewer by
     * this, and the screen is moved down by half of it, so that the buttons and tabs together stay in the middle.
     *
     * @return The extra height above the tabs, or zero if the loader adds nothing there at the moment.
     */
    int getCreativeScreenTopMargin();

}

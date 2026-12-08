package me.ronaldi2001.morecreativesections;

import me.ronaldi2001.morecreativesections.gui.widgets.FoldArrow;
import me.ronaldi2001.morecreativesections.config.SectionConfig;
import me.ronaldi2001.morecreativesections.data.LoadedSections;
import me.ronaldi2001.morecreativesections.gui.SectionTextures;

// What the rest of the mod does once the section files have been read, which the loaders hand to the listener which reads
// them. It is here, above the other packages, so that reading the files does not depend on the config or on drawing.
public final class ClientHooks {

    private ClientHooks() {
    }

    public static void sectionsLoaded() {

        // Gives the config a line for every section which is installed.
        SectionConfig.sync(LoadedSections.all());
        // The textures may have been replaced.
        SectionTextures.clear();
        FoldArrow.clear();
    }
}

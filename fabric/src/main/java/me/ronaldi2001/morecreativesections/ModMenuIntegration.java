package me.ronaldi2001.morecreativesections;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.ronaldi2001.morecreativesections.gui.screens.SectionConfigScreen;

// Only loaded when Mod Menu is installed.
public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {

        return SectionConfigScreen::new;
    }
}

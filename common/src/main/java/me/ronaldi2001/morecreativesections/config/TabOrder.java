package me.ronaldi2001.morecreativesections.config;

import me.ronaldi2001.morecreativesections.api.CreativeSection;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// How one creative tab's sections are ordered. The custom order is kept while another mode is picked, so going back to
// it brings the player's arrangement with it.
public record TabOrder(SortMode mode, List<ResourceLocation> custom) {

    public static final TabOrder DEFAULT = new TabOrder(SortMode.DEFAULT, List.of());

    public TabOrder {

        custom = List.copyOf(custom);
    }

    public TabOrder withMode(SortMode newMode) {

        return new TabOrder(newMode, custom);
    }

    /**
     * @param sections The sections of one tab, in the order they were registered.
     * @return The same sections in this order.
     */
    public List<CreativeSection> sort(List<CreativeSection> sections) {

        final List<CreativeSection> sorted = new ArrayList<>(sections);
        switch (mode) {
            case A_TO_Z, Z_TO_A -> {
                // Each title is worked out once, not each time two are compared.
                final Map<CreativeSection, String> titles = new HashMap<>();
                sorted.forEach(section -> titles.put(section, section.title().getString()));
                final Comparator<CreativeSection> byTitle = Comparator.comparing(titles::get, String.CASE_INSENSITIVE_ORDER);
                sorted.sort(mode == SortMode.A_TO_Z ? byTitle : byTitle.reversed());
            }
            // Sections added since the player arranged the tab go at the end.
            case CUSTOM -> {
                final Map<ResourceLocation, Integer> positions = new HashMap<>();
                for (int i = 0; i < custom.size(); i++) {
                    positions.putIfAbsent(custom.get(i), i);
                }
                sorted.sort(Comparator.comparingInt(section -> positions.getOrDefault(section.id(), Integer.MAX_VALUE)));
            }
            case DEFAULT -> {
            }
        }
        return sorted;
    }
}

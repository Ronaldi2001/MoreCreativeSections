package me.ronaldi2001.morecreativesections.data;

import me.ronaldi2001.morecreativesections.api.CreativeGroup;
import me.ronaldi2001.morecreativesections.api.CreativeSection;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// The sections and groups read from the resource packs in use.
public final class LoadedSections {

    private static volatile List<CreativeSection> sections = List.of();

    private static volatile List<CreativeGroup> groups = List.of();

    // The same sections by tab, so a tab does not have to go through all of them.
    private static volatile Map<ResourceLocation, List<CreativeSection>> byTab = Map.of();

    private LoadedSections() {
    }

    // In the order sections of a tab are shown unless the player sorts them.
    public static List<CreativeSection> all() {

        return sections;
    }

    // The sections of a tab, in the order sections of a tab are shown unless the player sorts them.
    public static List<CreativeSection> forTab(ResourceLocation tab) {

        return byTab.getOrDefault(tab, List.of());
    }

    // In the order groups are listed, which is also the order they get to claim tabs in.
    public static List<CreativeGroup> groups() {

        return groups;
    }

    public static void replace(List<CreativeSection> loaded, List<CreativeGroup> loadedGroups) {

        sections = List.copyOf(loaded);
        byTab = sections.stream().collect(Collectors.groupingBy(CreativeSection::tab, HashMap::new, Collectors.toUnmodifiableList()));
        groups = List.copyOf(loadedGroups);
    }
}

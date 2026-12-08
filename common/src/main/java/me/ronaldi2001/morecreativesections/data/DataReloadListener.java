package me.ronaldi2001.morecreativesections.data;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import me.ronaldi2001.morecreativesections.Constants;
import me.ronaldi2001.morecreativesections.api.CreativeGroup;
import me.ronaldi2001.morecreativesections.api.CreativeSection;
import me.ronaldi2001.morecreativesections.api.CreativeSections;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Reads the section and group files each time resources are loaded. Where packs hold the same file the top one wins, as with any
// resource. Each loader registers this, and says what is to be done once the files are read.
public class DataReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {

    private final Runnable afterLoad;

    public DataReloadListener(Runnable afterLoad) {

        super(ExtraCodecs.JSON, FileToIdConverter.json(SectionJson.DIRECTORY));
        this.afterLoad = afterLoad;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, @NotNull ResourceManager resources, @NotNull ProfilerFiller profiler) {

        // Sections made in code are the bottom layer, and a file with the same id replaces one, or removes it, as a file
        // of a pack on top replaces a file below.
        final Map<ResourceLocation, CreativeSection> byId = CreativeSections.collect();
        files.forEach((id, json) -> {
            try {
                final Optional<CreativeSection> section = SectionJson.read(id, json);
                if (section.isPresent()) {
                    byId.put(id, section.get());
                } else {
                    byId.remove(id);
                }
            } catch (RuntimeException e) {
                Constants.LOG.error("Could not read the section {}: {}", id, e.getMessage());
            }
        });
        final List<CreativeSection> sections = new ArrayList<>(byId.values());
        sections.sort(Comparator.comparingInt(CreativeSection::order).thenComparing(section -> section.id().toString()));
        final List<CreativeGroup> groups = readGroups(resources);
        LoadedSections.replace(sections, groups);
        afterLoad.run();
        Constants.LOG.info("Loaded {} creative sections and {} groups", sections.size(), groups.size());
    }

    // There are few of these, so they are read here and the loaders have only the one listener to register.
    private static List<CreativeGroup> readGroups(ResourceManager resources) {

        final Map<ResourceLocation, JsonElement> files = new HashMap<>();
        scanDirectory(resources, FileToIdConverter.json(GroupJson.DIRECTORY), JsonOps.INSTANCE, ExtraCodecs.JSON, files);
        // As with sections, groups made in code are the bottom layer, and a file with the same id replaces or removes one.
        final Map<ResourceLocation, CreativeGroup> byId = CreativeSections.collectGroups();
        files.forEach((id, json) -> {
            try {
                final Optional<CreativeGroup> group = GroupJson.read(id, json);
                if (group.isPresent()) {
                    byId.put(id, group.get());
                } else {
                    byId.remove(id);
                }
            } catch (RuntimeException e) {
                Constants.LOG.error("Could not read the group {}: {}", id, e.getMessage());
            }
        });
        final List<CreativeGroup> groups = new ArrayList<>(byId.values());
        groups.sort(Comparator.comparingInt(CreativeGroup::order).thenComparing(group -> group.id().toString()));
        return groups;
    }
}

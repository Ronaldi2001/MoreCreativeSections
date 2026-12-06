package me.ronaldi2001.morecreativesections.api;

import me.ronaldi2001.morecreativesections.data.SectionJson;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Generates section files during datagen. Extend it and add it to your loader's data generator.
 */
public abstract class CreativeSectionProvider implements DataProvider {

    // Which provider wrote each file, so two providers asked for the same section can be told apart from one.
    private static final Map<Path, String> WRITTEN = new ConcurrentHashMap<>();

    private final PackOutput.PathProvider paths;
    private final CompletableFuture<HolderLookup.Provider> registries;

    protected CreativeSectionProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {

        this.paths = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, SectionJson.DIRECTORY);
        this.registries = registries;
    }

    /**
     * Hand every section to the output.
     */
    protected abstract void addSections(HolderLookup.Provider registries, Consumer<CreativeSection> output);

    @Override
    public @NotNull CompletableFuture<?> run(@NotNull CachedOutput cache) {

        return registries.thenCompose(lookup -> {
            final List<CreativeSection> sections = new ArrayList<>();
            addSections(lookup, sections::add);

            final Set<Object> ids = new HashSet<>();
            return CompletableFuture.allOf(sections.stream().map(section -> {
                if (!ids.add(section.id())) {
                    throw new IllegalStateException("There are two sections with the id " + section.id());
                }
                final Path path = paths.json(section.id());
                // Providers run one after another into the same folder, and the later would overwrite the earlier. The
                // same provider class running again is let through, as that is a second run and not a clash.
                final String owner = WRITTEN.computeIfAbsent(path.toAbsolutePath().normalize(), unused -> getClass().getName());
                if (!owner.equals(getClass().getName())) {
                    throw new IllegalStateException("The section " + section.id() + " is written by both " + owner + " and "
                            + getClass().getName());
                }
                return DataProvider.saveStable(cache, SectionJson.write(section, lookup), path);
            }).toArray(CompletableFuture[]::new));
        });
    }

    @Override
    public @NotNull String getName() {

        return "Creative Sections: " + getClass().getSimpleName();
    }
}

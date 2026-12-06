package me.ronaldi2001.morecreativesections.api;

import me.ronaldi2001.morecreativesections.data.GroupJson;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Generates group files during datagen. Extend it and add it to your loader's data generator.
 */
public abstract class CreativeGroupProvider implements DataProvider {

    private final PackOutput.PathProvider paths;

    protected CreativeGroupProvider(PackOutput output) {

        this.paths = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, GroupJson.DIRECTORY);
    }

    /**
     * Hand every group to the output.
     */
    protected abstract void addGroups(Consumer<CreativeGroup> output);

    @Override
    public @NotNull CompletableFuture<?> run(@NotNull CachedOutput cache) {

        final List<CreativeGroup> groups = new ArrayList<>();
        addGroups(groups::add);

        final Set<Object> ids = new HashSet<>();
        return CompletableFuture.allOf(groups.stream().map(group -> {
            if (!ids.add(group.id())) {
                throw new IllegalStateException("There are two groups with the id " + group.id());
            }
            return DataProvider.saveStable(cache, GroupJson.write(group), paths.json(group.id()));
        }).toArray(CompletableFuture[]::new));
    }

    @Override
    public @NotNull String getName() {

        return "Creative Groups: " + getClass().getSimpleName();
    }
}

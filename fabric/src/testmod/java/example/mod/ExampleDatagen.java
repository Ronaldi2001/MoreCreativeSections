package example.mod;

import example.mod.tabs.EnergyTab;
import example.mod.tabs.GadgetsTab;
import example.mod.tabs.TagTab;
import me.ronaldi2001.morecreativesections.api.CreativeGroup;
import me.ronaldi2001.morecreativesections.api.CreativeGroupProvider;
import me.ronaldi2001.morecreativesections.api.CreativeSection;
import me.ronaldi2001.morecreativesections.api.CreativeSectionProvider;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

// Writes the test mod's section and group files. Run "gradlew testmodDatagen".
public class ExampleDatagen implements DataGeneratorEntrypoint {

    @Override
    public void onInitializeDataGenerator(FabricDataGenerator generator) {

        final FabricDataGenerator.Pack pack = generator.createPack();
        pack.addProvider(Sections::new);
        pack.addProvider(Groups::new);
    }

    private static final class Groups extends CreativeGroupProvider {

        private Groups(FabricDataOutput output) {

            super(output);
        }

        @Override
        protected void addGroups(Consumer<CreativeGroup> output) {

            ExampleGroups.groups(output);
        }
    }

    private static final class Sections extends CreativeSectionProvider {

        private Sections(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {

            super(output, registries);
        }

        @Override
        protected void addSections(HolderLookup.Provider registries, Consumer<CreativeSection> output) {

            GadgetsTab.sections(output);
            TagTab.sections(output);
            EnergyTab.sections(output);
        }
    }
}

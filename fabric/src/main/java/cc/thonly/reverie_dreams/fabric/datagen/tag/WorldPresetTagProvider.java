package cc.thonly.reverie_dreams.fabric.datagen.tag;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinWorldPresets;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.WorldPresetTags;
import net.minecraft.world.level.levelgen.presets.WorldPreset;

import java.util.concurrent.CompletableFuture;

public final class WorldPresetTagProvider extends FabricTagsProvider<WorldPreset> {
    public WorldPresetTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, Registries.WORLD_PRESET, registries);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        builder(WorldPresetTags.NORMAL).add(RDBuiltinWorldPresets.GENSOKYO);
    }
}

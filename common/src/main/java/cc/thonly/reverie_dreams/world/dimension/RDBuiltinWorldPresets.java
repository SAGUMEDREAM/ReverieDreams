package cc.thonly.reverie_dreams.world.dimension;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.biome.TheEndBiomeSource;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPreset;

import java.util.LinkedHashMap;

/** Datagen definitions; runtime loading is handled by the vanilla dynamic registry on both loaders. */
public final class RDBuiltinWorldPresets {
    public static final ResourceKey<WorldPreset> GENSOKYO = ResourceKey.create(Registries.WORLD_PRESET, ReverieDreams.id("gensokyo"));

    private RDBuiltinWorldPresets() {}

    public static void bootstrap(BootstrapContext<WorldPreset> context) {
        var types = context.lookup(Registries.DIMENSION_TYPE);
        var biomes = context.lookup(Registries.BIOME);
        var noise = context.lookup(Registries.NOISE_SETTINGS);
        var dimensions = new LinkedHashMap<ResourceKey<LevelStem>, LevelStem>();
        dimensions.put(LevelStem.OVERWORLD, RDBuiltInDimensions.gensokyo(
                types, biomes, RDBuiltInDimensionTypes.GENSOKYO_OVERWORLD));
        // Vanilla Nether/End factories; sibling world presets are not bound during this bootstrap.
        dimensions.put(LevelStem.NETHER, new LevelStem(types.getOrThrow(BuiltinDimensionTypes.NETHER),
                new NoiseBasedChunkGenerator(MultiNoiseBiomeSource.createFromPreset(
                        context.lookup(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                                .getOrThrow(MultiNoiseBiomeSourceParameterLists.NETHER)),
                        noise.getOrThrow(NoiseGeneratorSettings.NETHER))));
        dimensions.put(LevelStem.END, new LevelStem(types.getOrThrow(BuiltinDimensionTypes.END),
                new NoiseBasedChunkGenerator(TheEndBiomeSource.create(biomes),
                        noise.getOrThrow(NoiseGeneratorSettings.END))));
        context.register(GENSOKYO, new WorldPreset(dimensions));
    }
}

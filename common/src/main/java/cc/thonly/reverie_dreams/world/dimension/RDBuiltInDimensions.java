package cc.thonly.reverie_dreams.world.dimension;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.dream.DreamBiomeSource;
import cc.thonly.reverie_dreams.world.dream.DreamChunkGenerator;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinBiomes;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinChunkGeneratorSettings;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapLoader;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoBiomeSource;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.heaven.HeavenBiomeSource;
import cc.thonly.reverie_dreams.world.heaven.HeavenChunkGenerator;
import cc.thonly.reverie_dreams.world.moon.MoonBiomeSource;
import cc.thonly.reverie_dreams.world.moon.MoonBiomes;
import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldBiomeSource;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldChunkGenerator;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RDBuiltInDimensions {
    public static final ResourceKey<LevelStem> DREAM_WORLD = getOrCreateRegistryKey("dream_world");
    public static final ResourceKey<LevelStem> THE_MOON = getOrCreateRegistryKey("the_moon");
    public static final ResourceKey<LevelStem> NETHERWORLD = getOrCreateRegistryKey("netherworld");
    public static final ResourceKey<LevelStem> HEAVEN = getOrCreateRegistryKey("heaven");
    public static final ResourceKey<LevelStem> GENSOKYO = getOrCreateRegistryKey("gensokyo");
    public static final ResourceKey<LevelStem> NPC_PROTOTYPE_ARENA = getOrCreateRegistryKey("npc_prototype_arena");

    public static void bootstrap(BootstrapContext<LevelStem> context) {
        var dimensionTypeLookup = context.lookup(Registries.DIMENSION_TYPE);
        var biomeLookup = context.lookup(Registries.BIOME);
        var chunkGeneratorSettingsLookup = context.lookup(Registries.NOISE_SETTINGS);

        var arenaConfig = new FlatLevelGeneratorSettings(
                Optional.empty(), biomeLookup.getOrThrow(Biomes.THE_VOID), List.of());
        context.register(NPC_PROTOTYPE_ARENA, new LevelStem(
                dimensionTypeLookup.getOrThrow(BuiltinDimensionTypes.OVERWORLD), new FlatLevelSource(arenaConfig)));

        var dreamWorldConfig = new FlatLevelGeneratorSettings(
                Optional.empty(),
                biomeLookup.getOrThrow(RDBuiltinBiomes.DREAM),
                new ArrayList<>()
        );
        dreamWorldConfig.setDecoration();
        dreamWorldConfig.setAddLakes();
        dreamWorldConfig.getLayersInfo().add(new FlatLayerInfo(4, Blocks.BARRIER.defaultBlockState().getBlock()));
        dreamWorldConfig.updateLayers();

        context.register(DREAM_WORLD, new LevelStem(
                dimensionTypeLookup.getOrThrow(RDBuiltInDimensionTypes.DREAM_WORLD),
                new DreamChunkGenerator(new DreamBiomeSource(biomeLookup.getOrThrow(RDBuiltinBiomes.DREAM),
                        biomeLookup.getOrThrow(RDBuiltinBiomes.NIGHTMARE)), dreamWorldConfig)
        ));

        context.register(THE_MOON, new LevelStem(
                dimensionTypeLookup.getOrThrow(RDBuiltInDimensionTypes.THE_MOON),
                new MoonChunkGenerator(
                        new MoonBiomeSource(biomeLookup.getOrThrow(RDBuiltinBiomes.THE_MOON),
                                biomeLookup.getOrThrow(MoonBiomes.BASALT_MARE),
                                biomeLookup.getOrThrow(MoonBiomes.SHADOW_ICE_CRATER),
                                biomeLookup.getOrThrow(RDBuiltinBiomes.MOON_SEA),
                                Optional.of(biomeLookup.getOrThrow(MoonBiomes.LUNAR_OCEAN))),
                        chunkGeneratorSettingsLookup.getOrThrow(RDBuiltinChunkGeneratorSettings.MOON)
                )
        ));

        context.register(NETHERWORLD, new LevelStem(dimensionTypeLookup.getOrThrow(RDBuiltInDimensionTypes.NETHERWORLD),
                new NetherworldChunkGenerator(new NetherworldBiomeSource(biomeLookup))));
        context.register(HEAVEN, new LevelStem(dimensionTypeLookup.getOrThrow(RDBuiltInDimensionTypes.HEAVEN),
                new HeavenChunkGenerator(new HeavenBiomeSource(biomeLookup))));
        context.register(GENSOKYO, gensokyo(dimensionTypeLookup, biomeLookup, RDBuiltInDimensionTypes.GENSOKYO));
    }

    static LevelStem gensokyo(HolderGetter<DimensionType> types, HolderGetter<Biome> biomes,
                              ResourceKey<DimensionType> type) {
        var map = GensokyoMapLoader.get(GensokyoChunkGenerator.DEFAULT_MAP);
        return new LevelStem(types.getOrThrow(type), new GensokyoChunkGenerator(
                new GensokyoBiomeSource(map.id(), map.biomePalette().stream()
                        .map(id -> biomes.getOrThrow(ResourceKey.create(Registries.BIOME, id)))
                        .map(holder -> (Holder<Biome>) holder).toList()), map.id()));
    }

    public static void init() {
    }

    public static ResourceKey<LevelStem> getOrCreateRegistryKey(String name) {
        return ResourceKey.create(Registries.LEVEL_STEM, Identifier.fromNamespaceAndPath(ReverieDreams.MOD_ID, name));
    }

}

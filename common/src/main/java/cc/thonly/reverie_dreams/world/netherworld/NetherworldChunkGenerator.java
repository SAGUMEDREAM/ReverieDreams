package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.Column;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.Strategy;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.BLEND;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.CORE_RADIUS;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.Column;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.GARDEN_SEED;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.HEIGHT;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.LANDING;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.MIN_Y;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.SEA;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.distance;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.hash;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.sample;

public final class NetherworldChunkGenerator extends ChunkGenerator {
    public static final BlockPos ESTATE_ORIGIN = new BlockPos(-94, 140, -82);
    public static final MapCodec<NetherworldChunkGenerator> CODEC = NetherworldBiomeSource.CODEC
            .fieldOf("biome_source").xmap(NetherworldChunkGenerator::new, generator -> generator.source);

    private final NetherworldBiomeSource source;
    private final NetherworldGardens gardens = new NetherworldGardens();
    private volatile long seed;

    public NetherworldChunkGenerator(NetherworldBiomeSource source) {
        super(source);
        this.source = source;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        this.seed = seed;
        source.bindSeed(seed);
        return ChunkGeneratorStructureState.createForFlat(random, seed, source, Stream.empty());
    }

    @Override
    public CompletableFuture<ChunkAccess> createBiomes(RandomState random, Blender blender,
                                                         StructureManager structures, ChunkAccess chunk) {
        // Exactly sixteen horizontal quart columns per chunk. Do not share a cache between worlds or workers.
        List<Holder<Biome>> biomes = new ArrayList<>(Collections.nCopies(16, null));
        chunk.fillBiomesFromNoise((x, y, z, sampler) -> {
            int slot = (x & 3) * 4 + (z & 3);
            var biome = biomes.get(slot);
            if (biome == null) {
                biome = source.getNoiseBiome(x, y, z, sampler);
                biomes.set(slot, biome);
            }
            return biome;
        }, random.sampler());
        return CompletableFuture.completedFuture(chunk);
    }

    private static final int STONE_START = 32;
    private static final int TOP_DEPTH = 4;

    private record Ground(Column column, BlockState crust, BlockState soil) {
        static Ground at(long seed, int x, int z) {
            var c = sample(seed, x, z);
            int mix = (int) hash(distance(x, z) <= CORE_RADIUS ? GARDEN_SEED : seed, x, z) & 15;
            var crust = switch (c.region()) {
                case LAKE -> mix < 5 ? Blocks.CLAY : mix < 12 ? Blocks.GRAVEL : Blocks.SAND;
                case MIST -> c.floor() >= 174 ? (mix < 4 ? Blocks.ANDESITE : Blocks.STONE)
                        : mix < 4 ? Blocks.PODZOL : Blocks.GRASS_BLOCK;
                case GRAVES -> mix < 3 ? Blocks.COARSE_DIRT : mix == 4 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                case BAMBOO -> mix < 5 ? Blocks.PODZOL : Blocks.GRASS_BLOCK;
                case MAPLE -> mix < 2 ? Blocks.ROOTED_DIRT : Blocks.GRASS_BLOCK;
                case BUTTERFLY -> mix < 4 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                default -> Blocks.GRASS_BLOCK;
            };
            if (!c.wet() && c.floor() <= SEA + 1 && distance(x, z) > CORE_RADIUS + BLEND / 2) {
                crust = mix < 4 ? Blocks.GRAVEL : Blocks.SAND;
            }
            return new Ground(c, crust.defaultBlockState(),
                    (crust == Blocks.STONE || crust == Blocks.ANDESITE ? Blocks.STONE : Blocks.DIRT).defaultBlockState());
        }

        BlockState state(int y) {
            if (y > column.surface()) return Blocks.AIR.defaultBlockState();
            if (y > column.floor()) return Blocks.WATER.defaultBlockState();
            if (y == column.floor()) return crust;
            if (y > column.floor() - TOP_DEPTH) return soil;
            if (y == MIN_Y) return Blocks.BEDROCK.defaultBlockState();
            return y < STONE_START ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        }
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random,
                                                         StructureManager structures, ChunkAccess chunk) {
        var pos = chunk.getPos();
        var floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        var top = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        Ground[] groundByColumn = new Ground[256];
        int solidEnd = Integer.MAX_VALUE;
        long worldSeed = seed;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                var ground = Ground.at(worldSeed, pos.getMinBlockX() + x, pos.getMinBlockZ() + z);
                groundByColumn[x * 16 + z] = ground;
                solidEnd = Math.min(solidEnd, ground.column().floor() - TOP_DEPTH + 1);
            }
        }
        int firstY = fillRock(chunk, solidEnd);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                var ground = groundByColumn[x * 16 + z];
                var col = ground.column();
                for (int y = firstY; y <= col.surface(); y++) {
                    chunk.getSection(chunk.getSectionIndex(y)).setBlockState(x, y & 15, z, ground.state(y), false);
                }
                floor.update(x, col.floor(), z, ground.crust());
                top.update(x, col.surface(), z, ground.state(col.surface()));
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    // Preserve the biome containers from BIOMES. Stop at the first mixed or pre-populated section.
    private static int fillRock(ChunkAccess chunk, int endExclusive) {
        var sections = chunk.getSections();
        Strategy<BlockState> strategy = Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY);
        int y = MIN_Y;
        while (y + 16 <= endExclusive) {
            int index = chunk.getSectionIndex(y);
            var prior = sections[index];
            if (!prior.hasOnlyAir()) break;
            var rock = (y < STONE_START ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState();
            var section = new LevelChunkSection(new PalettedContainer<>(rock, strategy), prior.getBiomes());
            if (y == MIN_Y) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        section.setBlockState(x, 0, z, Blocks.BEDROCK.defaultBlockState(), false);
                    }
                }
            }
            sections[index] = section;
            y += 16;
        }
        return y;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        var col = sample(seed, x, z);
        return 1 + (type.isOpaque().test(Blocks.WATER.defaultBlockState()) ? col.surface() : col.floor());
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        var ground = Ground.at(seed, x, z);
        BlockState[] states = new BlockState[HEIGHT];
        Arrays.setAll(states, index -> ground.state(index + MIN_Y));
        return new NoiseColumn(MIN_Y, states);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        gardens.place(level.getLevel(), seed, chunk);
    }

    // Topsoil is already in the terrain column. No vanilla caves, villages or spawn packs under the estate.
    @Override public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {}
    @Override public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes,
                                       StructureManager structures, ChunkAccess chunk) {}
    @Override public void spawnOriginalMobs(WorldGenRegion level) {}
    @Override public int getSpawnHeight(LevelHeightAccessor level) { return LANDING + 1; }
    @Override public int getGenDepth() { return HEIGHT; }
    @Override public int getMinY() { return MIN_Y; }
    @Override public int getSeaLevel() { return SEA; }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        var column = sample(seed, pos.getX(), pos.getZ());
        info.add("Netherworld " + column.region() + " | ground " + column.floor()
                + " | surface " + column.surface());
    }
}

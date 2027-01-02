package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.Column;
import cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.Region;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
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

import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.CLEAR_SKY;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.HEIGHT;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.LANDING;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.MIN_Y;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.SEA;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.sample;
import static cc.thonly.reverie_dreams.world.moon.MoonTerrain.noise;

/** Suspended rock shelves. The height queries and the actual fill share a single ground profile. */
public final class HeavenChunkGenerator extends ChunkGenerator {
    public static final MapCodec<HeavenChunkGenerator> CODEC = HeavenBiomeSource.CODEC
            .fieldOf("biome_source").xmap(HeavenChunkGenerator::new, generator -> generator.source);

    private final HeavenBiomeSource source;
    private volatile long seed;

    public HeavenChunkGenerator(HeavenBiomeSource source) {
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
        // Keep separate samples for the fog layer and clear air above it.
        List<Holder<Biome>> palette = new ArrayList<>(Collections.nCopies(32, null));
        chunk.fillBiomesFromNoise((x, y, z, sampler) -> {
            int index = (x & 3) * 4 + (z & 3) + (QuartPos.toBlock(y) >= CLEAR_SKY ? 16 : 0);
            var biome = palette.get(index);
            if (biome == null) {
                biome = source.getNoiseBiome(x, y, z, sampler);
                palette.set(index, biome);
            }
            return biome;
        }, random.sampler());
        return CompletableFuture.completedFuture(chunk);
    }

    private record Ground(Column column, BlockState top, BlockState subsoil, int seam, int cloudstoneTop) {
        static Ground at(long seed, int x, int z) {
            var c = sample(seed, x, z);
            double vein = noise(0x27c5L, x + .46 * z, z, 11);
            var top = switch (c.region()) {
                case CLOUD_SEA, THUNDERHEAD -> vein > .17 ? Blocks.TUFF : Blocks.DEEPSLATE;
                case FLOATING_ROCKS -> vein > .35 ? Blocks.ANDESITE : Blocks.STONE;
                case PEAKS -> vein > .54 && c.floor() > 175 ? Blocks.DIORITE
                        : vein < -.22 ? Blocks.STONE : Blocks.ANDESITE;
                case MIRROR_LAKE -> vein < -.17 ? Blocks.CLAY : Blocks.GRAVEL;
                case PEACH_GROVE, FLOWER_MEADOW -> c.floor() <= SEA + 1
                        ? (vein < -.18 ? Blocks.GRAVEL : Blocks.SAND) : Blocks.GRASS_BLOCK;
            };
            var subsoil = top == Blocks.GRASS_BLOCK ? Blocks.DIRT
                    : c.region() == Region.CLOUD_SEA ? Blocks.DEEPSLATE : Blocks.STONE;
            double fold = noise(0x43baL, x, z, 41);
            int seam = (int) Math.round(92 + 11 * fold + vein * 2);
            // Follow the existing strata for a two-block vein below the meadow and grove topsoil.
            int cloudstoneTop = top == Blocks.GRASS_BLOCK && Math.abs(vein) < .18
                    ? c.floor() - 6 + (int) Math.round(2 * fold) : MIN_Y - 1;
            return new Ground(c, top.defaultBlockState(), subsoil.defaultBlockState(), seam, cloudstoneTop);
        }

        BlockState block(int y) {
            if (y < column.bottom() || y > column.surface()) return Blocks.AIR.defaultBlockState();
            if (y > column.floor()) return Blocks.WATER.defaultBlockState();
            if (y == column.floor()) return top;
            if (y > column.floor() - 4) return subsoil;
            if (y < column.bottom() + 4 || Math.abs(y - seam) < 3) return Blocks.TUFF.defaultBlockState();
            if (y == cloudstoneTop || y == cloudstoneTop - 1) return RDBlocks.CLOUDSTONE.defaultBlockState();
            return y < column.floor() - 11 ? Blocks.GRANITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        }
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random,
                                                         StructureManager structures, ChunkAccess chunk) {
        var pos = chunk.getPos();
        var floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        var surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        long worldSeed = seed;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                var ground = Ground.at(worldSeed, pos.getMinBlockX() + x, pos.getMinBlockZ() + z);
                var col = ground.column();
                if (!col.solid()) continue;
                for (int y = col.bottom(); y <= col.surface(); y++) {
                    chunk.getSection(chunk.getSectionIndex(y)).setBlockState(x, y & 15, z, ground.block(y), false);
                }
                floor.update(x, col.floor(), z, ground.top());
                surface.update(x, col.surface(), z, ground.block(col.surface()));
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        var col = sample(seed, x, z);
        return 1 + (type.isOpaque().test(Blocks.WATER.defaultBlockState()) ? col.surface() : col.floor());
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        var ground = Ground.at(seed, x, z);
        BlockState[] blocks = new BlockState[HEIGHT];
        Arrays.setAll(blocks, i -> ground.block(MIN_Y + i));
        return new NoiseColumn(MIN_Y, blocks);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        HeavenVegetation.place(seed, chunk);
        HeavenSites.place(chunk);
    }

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
        var c = sample(seed, pos.getX(), pos.getZ());
        info.add("Heaven " + c.region() + (c.solid() ? " | rock " + c.bottom() + ".." + c.floor()
                + " | surface " + c.surface() : " | open sky"));
    }
}

package cc.thonly.reverie_dreams.world.moon;

import cc.thonly.reverie_dreams.world.gen.RDBuiltinStructureSets;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinStructures;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarCapital;
import cc.thonly.reverie_dreams.world.moon.field.LunarFoundations;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarCity;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarCitySiteState;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarCoast;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.ToDoubleBiFunction;

/**
 * Retains the previous noise surface as a ceiling, then cuts seeded basins into it.
 */
public final class MoonChunkGenerator extends ChunkGenerator {
    public static final MapCodec<MoonChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            MoonBiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.source),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(MoonChunkGenerator::settings)
    ).apply(i, MoonChunkGenerator::new));
    private final MoonBiomeSource source;
    private final Holder<NoiseGeneratorSettings> settings;
    private final NoiseBasedChunkGenerator baseline;
    private Path worldRoot;
    public void bindWorldRoot(Path root) { worldRoot = root; }

    private volatile LunarCoast coast;
    /** Layouts two to four, kept for the worlds that already hold them. */
    private volatile LunarCity city;
    private volatile LunarCapital capital;
    public LunarCoast lunarCoast() { return coast; }

    @Override
    public Pair<BlockPos, Holder<Structure>> findNearestMapStructure(
            ServerLevel level, HolderSet<Structure> targets,
            BlockPos origin, int radius, boolean skipReferenced) {
        var key = RDBuiltinStructures.LUNAR_CITY;
        var cityTarget = targets.stream().filter(holder -> holder.is(key)).findFirst();
        if (coast == null || cityTarget.isEmpty()) {
            return super.findNearestMapStructure(level, targets, origin, radius, skipReferenced);
        }
        var landmark = Pair.of(coast.arrival(), cityTarget.get());
        if (targets.size() == 1) return landmark;
        var other = super.findNearestMapStructure(level, targets, origin, radius, skipReferenced);
        return other == null || origin.distSqr(landmark.getFirst()) < origin.distSqr(other.getFirst()) ? landmark : other;
    }

    private volatile long seed;
    private volatile ToDoubleBiFunction<Integer, Integer> reliefStrength = (x, z) -> 1;

    public MoonChunkGenerator(MoonBiomeSource source, Holder<NoiseGeneratorSettings> settings) {
        super(source);
        this.source = source;
        this.settings = settings;
        this.baseline = new NoiseBasedChunkGenerator(source, settings);
    }

    public Holder<NoiseGeneratorSettings> settings() {
        return settings;
    }

    /**
     * Installed per-world by the migration layer before any new chunks are generated.
     */
    public void setReliefStrength(ToDoubleBiFunction<Integer, Integer> strength) {
        this.reliefStrength = strength;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structures, RandomState random, long seed) {
        this.seed = seed;
        source.bindSeed(seed);
        if (source.coastalGeneration() && structures.get(RDBuiltinStructureSets.MOON_STRUCTURES).isPresent()
                && structures.getOrThrow(RDBuiltinStructureSets.MOON_STRUCTURES).value().placement() instanceof RandomSpreadStructurePlacement spread) {
            try {
                coast = worldRoot == null ? LunarCoast.select(seed, spread)
                        : LunarCitySiteState.reserve(worldRoot, seed, LunarCoast.candidates(seed, spread));
            } catch (IOException failure) {
                LoggerFactory.getLogger(MoonChunkGenerator.class).error("Could not preflight lunar city site", failure);
                coast = null;
            }
            source.bindCoast(coast);
            boolean planned = coast != null && coast.layoutVersion() >= 5;
            capital = planned ? new LunarCapital(coast) : null;
            city = coast == null || planned ? null : new LunarCity(coast);
            if (coast == null) LoggerFactory.getLogger(MoonChunkGenerator.class).warn("No compatible lunar coast candidate");
        }
        return super.createState(structures, random, seed);
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        return baseline.fillFromNoise(blender, random, structures, chunk).thenApply(filled -> {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = 0; x < 16; x++)
                for (int z = 0; z < 16; z++) {
                    int wx = chunk.getPos().getMinBlockX() + x, wz = chunk.getPos().getMinBlockZ() + z;
                    int oldTop = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                    MoonTerrain.Sample sample = MoonTerrain.sample(seed, wx, wz);
                    double strength = reliefStrength.applyAsDouble(wx, wz);
                    int floor = floorAt(wx, wz, oldTop, sample, strength), water = waterAt(wx, wz, oldTop, floor, sample, strength);
                    var caves = new MoonTerrain.CaveColumn(seed, wx, wz);
                    for (int y = MoonTerrain.MIN_Y; y <= Math.max(floor, Math.max(oldTop, water)); y++) {
                        BlockState original = chunk.getBlockState(pos.set(wx, y, wz));
                        BlockState state = stateAt(y > oldTop ? settings.value().defaultBlock() : original, wx, y, wz, floor, water, sample, strength, caves);
                        if (state != original) chunk.setBlockState(pos, state, Block.UPDATE_NONE);
                    }
                }
            Heightmap.primeHeightmaps(chunk, Set.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
            return filled;
        });
    }

    private int floorAt(int x, int z, int oldTop, MoonTerrain.Sample sample, double strength) {
        int floor = sample.floor(oldTop, strength);
        return coast == null ? floor : coast.floor(x,z,floor,sample,strength);
    }

    private int waterAt(int x, int z, int oldTop, int floor, MoonTerrain.Sample sample, double strength) {
        if (coast != null && strength == 1 && sample.iceWeight() == 0 && sample.seaWeight() == 0
                && floor < MoonTerrain.SEA_LEVEL && coast.ocean(x,z,sample)) return MoonTerrain.SEA_LEVEL;
        return sample.waterTop(oldTop,floor,strength);
    }

    private BlockState stateAt(BlockState original, int x, int y, int z, int floor, int water, MoonTerrain.Sample sample, double strength, MoonTerrain.CaveColumn caves) {
        if (y == MoonTerrain.MIN_Y)
            return Blocks.BEDROCK.defaultBlockState();
        if (y > floor)
            return y <= water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        if (coast != null && strength == 1 && sample.seaWeight() == 0 && sample.iceWeight() == 0
                && y >= floor - 1 && coast.isQuayBank(x,z)) {
            int u = coast.localX(x,z), v = coast.localZ(x,z);
            double seam = MoonTerrain.noise(seed + 907, u, v, 17);
            if (floor <= MoonTerrain.SEA_LEVEL + 3 + seam * 2) return Blocks.CALCITE.defaultBlockState();
            if (floor > 9 + seam * 4 && seam > -.32) return Blocks.MOSS_BLOCK.defaultBlockState();
            return (seam < -.36 ? Blocks.TUFF : Blocks.ANDESITE).defaultBlockState();
        }
        if (strength > 0 && y > floor - MoonTerrain.SURFACE_DEPTH) {
            return switch (sample.region()) {
                case BASALT_MARE -> (y == floor ? Blocks.SMOOTH_BASALT : Blocks.BASALT).defaultBlockState();
                case SHADOW_ICE_CRATER ->
                        (sample.iceWeight() > 0.30 ? (y == floor ? Blocks.PACKED_ICE : Blocks.BLUE_ICE) : Blocks.SMOOTH_BASALT).defaultBlockState();
                case SEA_BOUNDARY -> (y >= floor - 1 && floor >= MoonTerrain.SEA_LEVEL - 2
                        && floor <= MoonTerrain.SEA_LEVEL + 1 && MoonTerrain.gentleShore(seed, x, z)
                        ? Blocks.CALCITE : Blocks.SMOOTH_BASALT).defaultBlockState();
                default -> settings.value().defaultBlock();
            };
        }
        if (y < MoonTerrain.LEGACY_MIN_Y)
            return caves.cave(y, floor) ? Blocks.AIR.defaultBlockState() : settings.value().defaultBlock();
        return original.is(Blocks.BEDROCK) ? settings.value().defaultBlock() : original;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        int oldTop = baseline.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random) - 1;
        MoonTerrain.Sample sample = MoonTerrain.sample(seed, x, z);
        double strength = reliefStrength.applyAsDouble(x, z);
        int floor = floorAt(x, z, oldTop, sample, strength), water = waterAt(x, z, oldTop, floor, sample, strength);
        return (type.isOpaque().test(Blocks.WATER.defaultBlockState()) ? water : floor) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        NoiseColumn original = baseline.getBaseColumn(x, z, level, random);
        int oldTop = baseline.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random) - 1;
        MoonTerrain.Sample sample = MoonTerrain.sample(seed, x, z);
        double strength = reliefStrength.applyAsDouble(x, z);
        int floor = floorAt(x, z, oldTop, sample, strength), water = waterAt(x, z, oldTop, floor, sample, strength);
        BlockState[] states = new BlockState[MoonTerrain.HEIGHT];
        var caves = new MoonTerrain.CaveColumn(seed, x, z);
        Arrays.fill(states, Blocks.AIR.defaultBlockState());
        for (int y = MoonTerrain.MIN_Y; y <= Math.max(floor, Math.max(oldTop, water)); y++)
            states[y - MoonTerrain.MIN_Y] = stateAt(y > oldTop ? settings.value().defaultBlock() : original.getBlock(y), x, y, z, floor, water, sample, strength, caves);
        return new NoiseColumn(MoonTerrain.MIN_Y, states);
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {
        // Surface materials and the new basal bedrock are already applied in fillFromNoise.
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk) {
        // The legacy aquifer would fill new deep caves with lava. Carve dry lunar
        // passages here, before decoration, so their walls can receive ore veins.
        var passages = MoonCaves.passages(seed, chunk.getPos().x(), chunk.getPos().z(), (x, z) -> {
            int oldTop = baseline.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random) - 1;
            return floorAt(x,z,oldTop,MoonTerrain.sample(seed,x,z),reliefStrength.applyAsDouble(x,z));
        });
        var pos = new BlockPos.MutableBlockPos();
        Block rock = settings.value().defaultBlock().getBlock();
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                int wx = chunk.getPos().getMinBlockX() + x, wz = chunk.getPos().getMinBlockZ() + z;
                int floor = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                boolean surveyedRavine = city != null && city.crossing() != null && city.crossing().opens(coast.localX(wx,wz),coast.localZ(wx,wz));
                boolean open = !passages.isEmpty() && (surveyedRavine || coast == null || !coast.near(wx,wz) || coast.floor(wx,wz,MoonTerrain.MAX_Y,MoonTerrain.sample(seed,wx,wz),1)==MoonTerrain.MAX_Y) && reliefStrength.applyAsDouble(wx, wz) >= 0.999 && MoonCaves.canOpenSurface(seed, wx, wz);
                var cuts = passages.stream().map(p -> p.cut(wx, wz, floor, open)).filter(Objects::nonNull).toList();
                var caves = new MoonTerrain.CaveColumn(seed, wx, wz);
                for (int y = MoonTerrain.MIN_Y + 11; y <= floor; y++) {
                    boolean carve = caves.cave(y, floor);
                    if (!carve)
                        for (var cut : cuts)
                            if (cut.contains(y)) {
                                carve = true;
                                break;
                            }
                    if (carve) {
                        var original = chunk.getBlockState(pos.set(wx, y, wz));
                        if (original.is(rock) || original.is(Blocks.BASALT) || original.is(Blocks.SMOOTH_BASALT)
                                || original.is(Blocks.CALCITE))
                            chunk.setBlockState(pos, Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_NONE);
                    }
                }
            }
        Heightmap.primeHeightmaps(chunk, Set.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        LunarFoundations.prepare(chunk, structures);
        super.applyBiomeDecoration(level,chunk,structures);
        if (city != null) city.place(level,chunk);
        if (capital != null) capital.place(level,chunk);
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
        baseline.spawnOriginalMobs(level);
        if (capital != null) capital.populate(level);
    }

    @Override
    public int getMinY() {
        return MoonTerrain.MIN_Y;
    }

    @Override
    public int getGenDepth() {
        return MoonTerrain.HEIGHT;
    }

    @Override
    public int getSeaLevel() {
        return MoonTerrain.SEA_LEVEL;
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("Moon: " + MoonTerrain.sample(seed, pos.getX(), pos.getZ()).region());
    }
}

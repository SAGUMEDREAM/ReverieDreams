package cc.thonly.reverie_dreams.world.moon.field;

import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinStructureTypes;
import cc.thonly.reverie_dreams.world.moon.MoonCaves;
import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import cc.thonly.reverie_dreams.world.moon.MoonTerrain;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;

/** A single authored pool piece. Vanilla persists the selected template, its rotation and its floor level. */
public final class LunarFieldStructure extends Structure {
    public static final MapCodec<LunarFieldStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i), LunarSite.CODEC.fieldOf("site").forGetter(s -> s.site),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.pool)
    ).apply(i, LunarFieldStructure::new));

    private final LunarSite site;
    private final Holder<StructureTemplatePool> pool;

    public LunarFieldStructure(StructureSettings settings, LunarSite site, Holder<StructureTemplatePool> pool) {
        super(settings);
        this.site = site;
        this.pool = pool;
    }

    @Override public StructureType<?> type() { return RDBuiltinStructureTypes.LUNAR_FIELD; }

    @Override public BoundingBox adjustBoundingBox(BoundingBox box) {
        return box.inflatedBy(site.spread.apron(), 0, site.spread.apron());
    }

    public LunarSite site() { return site; }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        if (!(c.chunkGenerator() instanceof MoonChunkGenerator moon)) return Optional.empty();
        int x = c.chunkPos().getMiddleBlockX(), z = c.chunkPos().getMiddleBlockZ();
        var coast = moon.lunarCoast();
        if (coast != null && Math.max(Math.abs(x - coast.x()), Math.abs(z - coast.z())) < 416)
            return Optional.empty();
        if (site.spread.reserved(c.registryAccess(), c.seed(), c.chunkPos())) return Optional.empty();

        var manager = c.structureTemplateManager();
        var templates = pool.value();
        var element = templates.getRandomTemplate(templateRandom(c.random(), templates.size()));
        var rotation = Rotation.getRandom(c.random());
        var shape = element.getBoundingBox(manager, BlockPos.ZERO, rotation);
        int rx = shape.getXSpan() / 2, rz = shape.getZSpan() / 2;
        int y = floor(c, x, z);
        boolean sea = site == LunarSite.SEA;
        if (y - site.floor < MoonTerrain.MIN_Y + 6 || y + shape.getYSpan() >= MoonTerrain.MAX_Y
                || sea && y + shape.getYSpan() > MoonTerrain.SEA_LEVEL) return Optional.empty();
        // Test the actual footprint. Avoid cutting a new channel between a dry site and a basin.
        for (int dx : new int[]{-rx, 0, rx}) for (int dz : new int[]{-rz, 0, rz}) {
            int ground = floor(c, x + dx, z + dz);
            if (Math.abs(ground - y) > (site == LunarSite.ICE || sea ? 20 : 8)) return Optional.empty();
            int surface = moon.getBaseHeight(x + dx, z + dz, Heightmap.Types.WORLD_SURFACE_WG, c.heightAccessor(), c.randomState()) - 1;
            if (sea ? surface - ground < 3 : surface > ground) return Optional.empty();
        }
        if (site.spread != LunarSpread.BASINS && !dryApproach(c, x, y, z, rx, rz, rotation))
            return Optional.empty();
        BlockPos origin = new BlockPos(x - rx - shape.minX(), y - site.floor, z - rz - shape.minZ());
        BoundingBox box = element.getBoundingBox(manager, origin, rotation);
        var liquid = sea ? LiquidSettings.APPLY_WATERLOGGING : LiquidSettings.IGNORE_WATERLOGGING;
        return Optional.of(new GenerationStub(new BlockPos(x, y, z), pieces ->
                pieces.addPiece(new PoolElementStructurePiece(manager, element, origin, site.floor, rotation, box, liquid))));
    }

    // The structure set and generation context start with the same chunk seed. Reusing its
    // first draw for a three-way variant after a three-way site choice locks every tree to slot 0.
    static RandomSource templateRandom(RandomSource chunkRandom, int count) {
        return count > 1 ? chunkRandom.fork() : chunkRandom;
    }

    /** Reject cliffs at the outer edge of the fill and open ravines across the approach.
     * Base height alone cannot see the ravines carved later. This only queries terrain functions. */
    private boolean dryApproach(GenerationContext c, int x, int y, int z, int rx, int rz, Rotation rotation) {
        int apron = site.spread.apron();
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            if (i == 0 && j == 0) continue;
            int ground = floor(c, x + i * (rx + apron), z + j * (rz + apron));
            if (Math.abs(ground - y) > apron - 3) return false;
        }
        var front = rotation.rotate(Direction.NORTH);
        var edge = new BlockPos(x, y, z).relative(front, front.getAxis() == Direction.Axis.X ? rx : rz);
        var cuts = new HashMap<ChunkPos, List<MoonCaves.Passage>>();
        for (int offset = -1; offset <= 1; offset++) {
            var lane = edge.relative(front.getClockWise(), offset);
            int previous = y;
            for (int d = 4; d <= apron; d++) {
                var point = lane.relative(front, d);
                int px = point.getX(), pz = point.getZ();
                int top = floor(c, px, pz);
                int grade = LunarFoundations.grade(y, top, d);
                if (Math.abs(grade - previous) > 1 || (d == apron && grade != top)) return false;
                previous = grade;
                var passages = cuts.computeIfAbsent(new ChunkPos(px >> 4, pz >> 4),
                        cp -> MoonCaves.passages(c.seed(), cp.x(), cp.z(), (a, b) -> floor(c, a, b)));
                for (var passage : passages) {
                    var cut = passage.cut(px, pz, top, true);
                    if (cut != null && cut.contains(top) && MoonCaves.canOpenSurface(c.seed(), px, pz)) return false;
                }
            }
        }
        return true;
    }

    private static int floor(GenerationContext c, int x, int z) {
        return c.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState()) - 1;
    }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                           BoundingBox clip, ChunkPos pos, PiecesContainer pieces) {
        if (pieces.pieces().isEmpty() || !(pieces.pieces().getFirst() instanceof PoolElementStructurePiece piece)) return;
        if (site == LunarSite.GARRISON) {
            station(level, clip, piece, 26, 8, LunarRabbit.Duty.GUARD);
            station(level, clip, piece, 32, 8, LunarRabbit.Duty.GUARD);
            station(level, clip, piece, 13, 32, LunarRabbit.Duty.VENDOR);
            station(level, clip, piece, 29, 46, LunarRabbit.Duty.HONOUR_GUARD);
        } else if (site == LunarSite.POST) station(level, clip, piece, 6, 4, LunarRabbit.Duty.GUARD);
    }

    private static void station(WorldGenLevel level, BoundingBox clip, PoolElementStructurePiece piece, int x, int z,
                                LunarRabbit.Duty duty) {
        BlockPos feet = piece.getPosition().offset(new BlockPos(x, 1, z).rotate(piece.getRotation()));
        if (!clip.isInside(feet)) return;
        var rabbit = RDEntityTypes.LUNAR_RABBIT.value().create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
        if (rabbit == null) return;
        rabbit.station(duty, feet, piece.getRotation().rotate(Direction.NORTH).toYRot());
        level.addFreshEntity(rabbit);
    }
}

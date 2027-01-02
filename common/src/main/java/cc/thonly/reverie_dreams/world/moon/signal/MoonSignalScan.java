package cc.thonly.reverie_dreams.world.moon.signal;

import cc.thonly.reverie_dreams.world.gen.RDBuiltinStructures;
import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import cc.thonly.reverie_dreams.world.moon.MoonTerrain;
import cc.thonly.reverie_dreams.world.moon.field.LunarSite;
import cc.thonly.reverie_dreams.world.moon.field.LunarSpread;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Bounded, incremental structure-start lookup. Never generates full chunks just to locate a site.
 */
public final class MoonSignalScan {
    public static final int RANGE = 4096;
    private final BlockPos origin;
    private final Iterator<ChunkPos> candidates;
    private final Map<Structure, String> kinds = new LinkedHashMap<>();
    private final Map<String, MoonSignalData.Target> nearest = new LinkedHashMap<>();

    public MoonSignalScan(ServerLevel level, BlockPos origin) {
        this(level, origin, false);
    }

    public MoonSignalScan(ServerLevel level, BlockPos origin, boolean towersOnly) {
        this.origin = origin.immutable();
        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        if (towersOnly) kinds.put(structures.getOrThrow(RDBuiltinStructures.SIGNAL_TOWER).value(), "tower");
        else for (var site : LunarSite.values()) {
            if (site.signal != null) kinds.put(structures.getOrThrow(site.key).value(), site.signal);
        }
        var sets = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        var starts = new LinkedHashSet<ChunkPos>();
        for (var group : LunarSpread.values()) {
            if (group == LunarSpread.REMNANTS || towersOnly && group != LunarSpread.STATIONS) continue;
            var set = sets.get(group.key);
            if (set.isEmpty() || !(set.get().value().placement() instanceof RandomSpreadStructurePlacement grid)) continue;
            for (var pos : candidates(grid, level.getSeed(), origin)) {
                if (group == LunarSpread.BASINS && !basin(level, pos)) continue;
                starts.add(pos);
            }
        }
        candidates = starts.stream().sorted(Comparator.comparingLong(p ->
                horizontalDistanceSquared(origin, p.getMiddleBlockPosition(0)))).iterator();
    }

    private static boolean basin(ServerLevel level, ChunkPos pos) {
        if (!(level.getChunkSource().getGenerator() instanceof MoonChunkGenerator moon)) return true;
        int x = pos.getMiddleBlockX(), z = pos.getMiddleBlockZ();
        var sample = MoonTerrain.sample(level.getSeed(), x, z);
        return sample.region() == MoonTerrain.Region.SHADOW_ICE_CRATER || sample.region() == MoonTerrain.Region.SEA_BOUNDARY
                || moon.lunarCoast() != null && moon.lunarCoast().ocean(x, z, sample);
    }

    public static List<ChunkPos> candidates(RandomSpreadStructurePlacement placement, long seed, BlockPos origin) {
        int spacing = placement.spacing();
        int regionX = Math.floorDiv(origin.getX() >> 4, spacing), regionZ = Math.floorDiv(origin.getZ() >> 4, spacing);
        int reach = (RANGE / 16 + spacing - 1) / spacing + 1;
        var positions = new ArrayList<ChunkPos>();
        for (int x = regionX - reach; x <= regionX + reach; x++)
            for (int z = regionZ - reach; z <= regionZ + reach; z++) {
                ChunkPos candidate = placement.getPotentialStructureChunk(seed, x * spacing, z * spacing);
                if (horizontalDistanceSquared(origin, candidate.getMiddleBlockPosition(0)) <= (long) (RANGE + 256) * (RANGE + 256))
                    positions.add(candidate);
            }
        positions.sort(Comparator.comparingLong(p -> horizontalDistanceSquared(origin, p.getMiddleBlockPosition(0))));
        return List.copyOf(positions);
    }

    /**
     * At most one structure-start request; caller enforces a global per-tick budget.
     */
    public boolean step(ServerLevel level) {
        if (nearest.size() == kinds.size()) return true;
        if (!candidates.hasNext())
            return true;
        var chunkPos = candidates.next();
        var chunk = level.getChunkSource().getChunk(chunkPos.x(), chunkPos.z(), ChunkStatus.STRUCTURE_STARTS, true);
        if (chunk != null)
            for (var entry : kinds.entrySet()) {
                var start = chunk.getStartForStructure(entry.getKey());
                if (start == null || !start.isValid())
                    continue;
                BlockPos pos = start.getBoundingBox().getCenter();
                long distance = horizontalDistanceSquared(origin, pos);
                var old = nearest.get(entry.getValue());
                if (distance <= (long) RANGE * RANGE && (old == null || distance < horizontalDistanceSquared(origin, old.pos())))
                    nearest.put(entry.getValue(), new MoonSignalData.Target(entry.getValue(), pos));
            }
        return !candidates.hasNext();
    }

    public List<MoonSignalData.Target> targets() {
        return List.copyOf(nearest.values());
    }

    public static long horizontalDistanceSquared(BlockPos a, BlockPos b) {
        long x = (long) a.getX() - b.getX(), z = (long) a.getZ() - b.getZ();
        return x * x + z * z;
    }
}

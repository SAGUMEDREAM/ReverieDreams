package cc.thonly.reverie_dreams.world.gensokyo.tree;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;

import java.util.Random;

/** Adds autumn trees on the waterfall's stone shelves, including its stony-peaks patches. */
public final class GensokyoWaterfallTrees {
    private static final Identifier MAP = Identifier.fromNamespaceAndPath("reverie_dreams", "gensokyo");
    // Nine Heaven Waterfall (5382, 4978), its enclosing slopes and the lower gorge.
    private static final int CENTER_X = 5490, CENTER_Z = 5100, RADIUS = 650;
    // Offset the groves on opposite walls. Leave bare rock between them and keep the lip clear.
    private static final Grove[] GROVES = {
            new Grove(5323, 5012, 23, 14), new Grove(5329, 5045, 18, 13),
            new Grove(5347, 5088, 27, 17),
            new Grove(5460, 5016, 21, 16), new Grove(5481, 5053, 18, 15),
            new Grove(5494, 5096, 19, 14)
    };

    private record Grove(int x, int z, int radiusX, int radiusZ) {
        boolean contains(int px, int pz) {
            double dx = (double) (px - x) / radiusX, dz = (double) (pz - z) / radiusZ;
            return dx * dx + dz * dz <= 1;
        }
    }

    private static final GensokyoTreeProfile[] PROFILES = {
            GensokyoTreeProfile.YOUNG_IROHA_MAPLE,
            GensokyoTreeProfile.YOUNG_ITAYA_MAPLE,
            GensokyoTreeProfile.YOUNG_HAUCHIWA_MAPLE,
            GensokyoTreeProfile.AUTUMN_YOUNG_IROHA_MAPLE,
            GensokyoTreeProfile.AUTUMN_YOUNG_ITAYA_MAPLE,
            GensokyoTreeProfile.AUTUMN_YOUNG_HAUCHIWA_MAPLE,
            GensokyoTreeProfile.IROHA_MAPLE,
            GensokyoTreeProfile.HAUCHIWA_MAPLE
    };

    private GensokyoWaterfallTrees() {}

    public static int place(WorldGenLevel level, ChunkPos chunk, GensokyoMapData map) {
        int minX = chunk.getMinBlockX(), minZ = chunk.getMinBlockZ();
        if (!map.id().equals(MAP) || minX + 15 < CENTER_X - RADIUS || minX > CENTER_X + RADIUS
                || minZ + 15 < CENTER_Z - RADIUS || minZ > CENTER_Z + RADIUS)
            return 0;
        WaterfallRocks.placeShoulders(level, chunk, map);
        int occupied = plantShelves(level, chunk, map);
        int placed = Integer.bitCount(occupied);
        if (placed >= 3 || minZ + 15 < 4998 || minZ > 5110 || minX + 15 < 5300 || minX > 5513)
            return placed;
        // A second, independent draw in vacant cells only. Keep at least one cell open per chunk.
        for (int cell = 0; cell < 4 && placed < 3; cell++) {
            if ((occupied & (1 << cell)) != 0) continue;
            int x0 = minX + (cell >> 1) * 8, z0 = minZ + (cell & 1) * 8;
            var random = new Random(level.getSeed() ^ x0 * 341873128712L ^ z0 * 132897987541L ^ 0x434C494646L);
            int x = x0 + 2 + random.nextInt(4), z = z0 + 2 + random.nextInt(4);
            if (!inGrove(x, z) || !map.contains(x, z) || !map.surfaceStateAt(x, z).is(Blocks.STONE)) continue;
            int y = WaterfallRocks.cliffY(map, x, z);
            if (y < map.seaLevel() + 54 || y > map.seaLevel() + 122) continue;
            var soil = new BlockPos(x, y, z);
            var direction = downhill(map, soil);
            if (direction != null && level.getBlockState(soil).is(Blocks.STONE)
                    && plantCliff(level, map, soil, direction, random)) placed++;
        }
        return placed;
    }

    static boolean inGrove(int x, int z) {
        for (var grove : GROVES) if (grove.contains(x, z)) return true;
        return false;
    }

    // Preserve the original regional pass and its random sequence. Each bit represents one 8x8 cell.
    static int plantShelves(WorldGenLevel level, ChunkPos chunk, GensokyoMapData map) {
        int minX = chunk.getMinBlockX(), minZ = chunk.getMinBlockZ();
        var random = new Random(level.getSeed() ^ chunk.pack() * 0x4F9939F508L ^ 0x574154455246414CL);
        int occupied = 0;
        // Jittered cells avoid both straight planting rows and overlapping random attempts.
        for (int dx = 0; dx < 16; dx += 8) {
            for (int dz = 0; dz < 16; dz += 8) {
                int cell = (dx / 8) * 2 + dz / 8;
                int x = minX + dx + random.nextInt(8), z = minZ + dz + random.nextInt(8);
                double distance = Math.hypot(x - CENTER_X, z - CENTER_Z) / RADIUS;
                var patch = new Random(level.getSeed() ^ (x >> 6) * 341873128712L ^ (z >> 6) * 132897987541L);
                double coverage = (0.30 + patch.nextDouble() * 0.45) * Math.min(1, (1 - distance) * 5);
                if (random.nextDouble() >= coverage || !map.contains(x, z)
                        || !map.surfaceStateAt(x, z).is(Blocks.STONE))
                    continue;
                int y = WaterfallRocks.cliffY(map, x, z);
                var soil = new BlockPos(x, y, z);
                if (y < map.seaLevel() || !level.getBlockState(soil).is(Blocks.STONE))
                    continue;
                Direction downhill = downhill(map, soil);
                if (downhill != null) {
                    // Give the longer crowns breathing room on steep rock.
                    if (random.nextInt(4) == 0) continue;
                    if (plantCliff(level, map, soil, downhill, random)) occupied |= 1 << cell;
                    continue;
                }
                // The existing full-tree collision, fluid, road and write-boundary checks apply.
                // Try small existing maple shapes first; never carve the cliff to fit a tree.
                for (int attempt = 0; attempt < 3; attempt++) {
                    var profile = PROFILES[random.nextInt(attempt == 0 ? PROFILES.length : 6)];
                    if (GensokyoTreeFeature.placeOnRock(level, soil.above(),
                            GensokyoForestBootstrap.configuration(profile), random.nextLong())) {
                        occupied |= 1 << cell;
                        break;
                    }
                }
            }
        }
        return occupied;
    }

    private static boolean plantCliff(WorldGenLevel level, GensokyoMapData map, BlockPos soil,
                                      Direction downhill, Random random) {
        int drop = drop(map, soil, downhill);
        for (int attempt = 0; attempt < 2; attempt++) {
            var config = GensokyoForestBootstrap.configuration(PROFILES[random.nextInt(6)]);
            if (GensokyoTreeFeature.placeCliff(level, soil.above(), config, random.nextLong(),
                    downhill.getStepX(), downhill.getStepZ(), drop)) return true;
        }
        return false;
    }

    public static void placeRocks(WorldGenLevel level, ChunkPos chunk, GensokyoMapData map) {
        if (map.id().equals(MAP)) WaterfallRocks.place(level, chunk, map);
    }

    static Direction downhill(GensokyoMapData map, BlockPos soil) {
        int x = soil.getX(), z = soil.getZ();
        if (z < 4940 || z > 5264 || Math.abs(x - (5380 + (z - 4970) * 0.5)) > 145)
            return null;
        Direction best = null;
        int steepest = 2;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            int descent = drop(map, soil, dir);
            if (descent > steepest) {
                steepest = descent;
                best = dir;
            }
        }
        return best;
    }

    private static int drop(GensokyoMapData map, BlockPos soil, Direction dir) {
        BlockPos end = soil.relative(dir, 4);
        return map.contains(end.getX(), end.getZ()) ? soil.getY() - WaterfallRocks.cliffY(map, end.getX(), end.getZ()) : 0;
    }
}

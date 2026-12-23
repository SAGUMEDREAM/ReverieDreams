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
        var random = new Random(level.getSeed() ^ chunk.pack() * 0x4F9939F508L ^ 0x574154455246414CL);
        int placed = 0;
        // Jittered cells avoid both straight planting rows and overlapping random attempts.
        for (int dx = 0; dx < 16; dx += 8) {
            for (int dz = 0; dz < 16; dz += 8) {
                int x = minX + dx + random.nextInt(8), z = minZ + dz + random.nextInt(8);
                double distance = Math.hypot(x - CENTER_X, z - CENTER_Z) / RADIUS;
                var patch = new Random(level.getSeed() ^ (x >> 6) * 341873128712L ^ (z >> 6) * 132897987541L);
                double coverage = (0.30 + patch.nextDouble() * 0.45) * Math.min(1, (1 - distance) * 5);
                if (random.nextDouble() >= coverage || !map.contains(x, z)
                        || !map.surfaceStateAt(x, z).is(Blocks.STONE))
                    continue;
                int y = map.heightAt(x, z);
                var soil = new BlockPos(x, y, z);
                if (y < map.seaLevel() || !level.getBlockState(soil).is(Blocks.STONE))
                    continue;
                Direction downhill = downhill(map, soil);
                if (downhill != null) {
                    // Give the longer crowns breathing room on steep rock.
                    if (random.nextInt(4) == 0) continue;
                    int drop = drop(map, soil, downhill);
                    for (int attempt = 0; attempt < 2; attempt++) {
                        var config = GensokyoForestBootstrap.configuration(PROFILES[random.nextInt(6)]);
                        if (GensokyoTreeFeature.placeCliff(level, soil.above(), config, random.nextLong(),
                                downhill.getStepX(), downhill.getStepZ(), drop)) {
                            placed++;
                            break;
                        }
                    }
                    continue;
                }
                // The existing full-tree collision, fluid, road and write-boundary checks apply.
                // Try small existing maple shapes first; never carve the cliff to fit a tree.
                for (int attempt = 0; attempt < 3; attempt++) {
                    var profile = PROFILES[random.nextInt(attempt == 0 ? PROFILES.length : 6)];
                    if (GensokyoTreeFeature.placeOnRock(level, soil.above(),
                            GensokyoForestBootstrap.configuration(profile), random.nextLong())) {
                        placed++;
                        break;
                    }
                }
            }
        }
        return placed;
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
        return map.contains(end.getX(), end.getZ()) ? soil.getY() - map.heightAt(end.getX(), end.getZ()) : 0;
    }
}

package cc.thonly.reverie_dreams.world.gensokyo.tree;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.road.GensokyoRoadProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Outcrops in the lower plunge pool. Each chunk owns only its own columns. */
final class WaterfallRocks {
    // Map 61 overrides reach Y668 under the Y683 pool, deeper than the procedural riverbed.
    private static final int LOWEST_BED = 668;

    private record Crag(int x, int z, int width, int depth, int rise, double shear) {}

    // Half-extents and signed shear follow the bends of the two banks on the authored map.
    private static final Crag ISLET = new Crag(5394, 5055, 7, 5, 4, -.6);
    private static final Crag[] CRAGS = {
            new Crag(5360, 5002, 5, 4, 3, -.4),
            new Crag(5366, 5006, 3, 2, 1, .2),
            new Crag(5424, 4998, 7, 4, 4, .6),
            new Crag(5432, 5001, 4, 3, 2, -.3),
            new Crag(5447, 5024, 6, 9, 5, .2),
            new Crag(5442, 5029, 4, 4, 2, -.5),
            new Crag(5436, 5034, 2, 2, 1, .3),
            new Crag(5359, 5037, 7, 5, 4, -.5),
            new Crag(5367, 5036, 4, 3, 2, .4),
            new Crag(5373, 5033, 2, 2, 1, -.4),
            ISLET,
            new Crag(5401, 5052, 4, 3, 2, .4),
            new Crag(5391, 5061, 3, 2, 1, -.2),
            new Crag(5463, 5074, 6, 5, 3, .5),
            new Crag(5457, 5078, 3, 3, 1, -.2),
            new Crag(5378, 5092, 6, 8, 4, .4),
            new Crag(5386, 5096, 4, 3, 2, -.4),
            new Crag(5390, 5100, 2, 2, 1, .3),
            new Crag(5453, 5117, 5, 3, 2, .5),
            new Crag(5448, 5114, 2, 2, 1, -.3),
            new Crag(5416, 5139, 4, 5, 2, .7),
            new Crag(5498, 5154, 4, 4, 2, -.3),
            new Crag(5493, 5158, 2, 2, 1, .4),
            new Crag(5457, 5188, 3, 3, 1, .5),
            new Crag(5522, 5201, 3, 2, 1, -.5)
    };

    private WaterfallRocks() {}

    static void place(WorldGenLevel level, ChunkPos chunk, GensokyoMapData map) {
        int x0 = chunk.getMinBlockX(), z0 = chunk.getMinBlockZ();
        if (x0 > 5530 || x0 + 15 < 5344 || z0 > 5210 || z0 + 15 < 4990) return;
        for (int x = x0; x <= x0 + 15; x++) {
            for (int z = z0; z <= z0 + 15; z++) {
                int rise = relief(x, z);
                if (rise < -1 || !map.contains(x, z) || !map.surfaceStateAt(x, z).is(Blocks.WATER)) continue;
                int water = map.heightAt(x, z);
                if (water < 678 || water > 683) continue;
                column(level, x, z, water, rise);
            }
        }
        // One small maple on the sheltered shoulder of the isolated mid-pool rock.
        if ((ISLET.x >> 4) == chunk.x() && (ISLET.z >> 4) == chunk.z() && map.contains(ISLET.x, ISLET.z)) {
            var root = new BlockPos(ISLET.x, 683 + ISLET.rise + 1, ISLET.z);
            if (level.getBlockState(root.below()).is(Blocks.STONE) && map.heightAt(ISLET.x, ISLET.z) == 683
                    && map.surfaceStateAt(ISLET.x, ISLET.z).is(Blocks.WATER)) {
                GensokyoTreeFeature.placeCliff(level, root,
                        GensokyoForestBootstrap.configuration(GensokyoTreeProfile.YOUNG_IROHA_MAPLE),
                        5055L, 1, 0, 3);
            }
        }
    }

    // Intersect slanted planes for a broken ridge and a steeper lee face. The skirt is submerged.
    static int relief(int x, int z) {
        int top = -2;
        for (Crag rock : CRAGS) {
            double v = (double) (z - rock.z) / rock.depth;
            if (Math.abs(v) > 1.2) continue;
            double u = (x - rock.x - rock.shear * (z - rock.z)) / rock.width;
            if (Math.abs(u) > 1.2) continue;
            // Vary the broken corners and ridge direction between neighbouring slabs.
            if ((rock.z & 1) == 0) u = -u;
            if ((rock.x & 1) == 0) v = -v;
            double edge = Math.max(Math.max(u + .22 * v, -u + .12 * v),
                    Math.max(Math.max(v - .28 * u, -v - .13 * u), Math.abs(u + v) * .73));
            double face = Math.max(edge * 1.65 - .65, .51 * u - .32 * v);
            if (rock.rise <= 2) face = Math.max(face, .82 * Math.abs(v + .5 * u) - .15);
            if (rock.rise == 1 && u < 0 && v >= 0 && edge < .8) face = Math.min(face, .2);
            // A cleft across one shoulder leaves an offset ledge below the summit.
            double cleft = u > .1 && Math.abs(v + .4 * u - .34) < .22 ? 1.3 : 0;
            int peak = (int) Math.round(rock.rise - (rock.rise + 1) * face - cleft);
            top = Math.max(top, Math.min(rock.rise, peak));
        }
        return top;
    }

    private static void column(WorldGenLevel level, int x, int z, int water, int rise) {
        int bed = water;
        for (; bed >= LOWEST_BED; bed--) {
            var state = level.getBlockState(new BlockPos(x, bed, z));
            if (state.is(Blocks.WATER) || state.is(Blocks.SEAGRASS)) continue;
            if (!state.is(Blocks.GRAVEL) && !state.is(Blocks.SAND) && !state.is(Blocks.CLAY)
                    && !state.is(Blocks.STONE)) return;
            break;
        }
        if (bed < LOWEST_BED || bed == water) return;
        for (int y = bed + 1; y <= water + rise; y++) {
            var pos = new BlockPos(x, y, z);
            if (!level.ensureCanWrite(pos) || GensokyoRoadProtection.reserved(level, pos)
                    || level.getBlockEntity(pos) != null || y > water && !level.getBlockState(pos).isAir()) return;
        }
        for (int y = bed + 1; y <= water + rise; y++) {
            int seam = Math.floorMod(x + 2 * z - 3 * y + Math.floorDiv(x - z, 3) * 5, 17);
            Block material = seam < 5 ? Blocks.ANDESITE : Blocks.STONE;
            if (y < water && seam >= 12) material = Blocks.TUFF;
            if (Math.abs(y - water) <= 1 && seam < 3)
                material = y == water ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE;
            if (x == ISLET.x && z == ISLET.z && y == water + rise) material = Blocks.STONE;
            level.setBlock(new BlockPos(x, y, z), material.defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }
}

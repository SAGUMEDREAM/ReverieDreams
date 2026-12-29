package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoForestBootstrap;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeProfile;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeShape;
import cc.thonly.reverie_dreams.world.gensokyo.understory.GensokyoUnderstoryDistribution;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.BitSet;
import java.util.Random;
import java.util.function.IntUnaryOperator;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoFarmlands.mix;

/** Read-only view of the survey after roads and authored structures have been excluded. */
record GensokyoFarmMargins(int width, byte[] kinds, short[] grades) {
    private static final int FIELD = 1, WATER = 2, PATH = 3, GRASS = 5;

    record Tree(int x, int y, int z, GensokyoTreeProfile profile, GensokyoTreeShape.Tree shape) {}

    static boolean isGapSurface(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.RED_SAND);
    }

    // Treat mixed stone and red sand as one patch under the same size limit. Keep this mask
    // separate: filling a hole must not move a tree, regrade a bank or create a work site.
    BitSet surfaceGaps(IntUnaryOperator surfaceY) {
        BitSet result = new BitSet();
        int[] gap = new int[3];
        for (int i = width; i < kinds.length - width; i++) {
            if (kinds[i] != 0 || result.get(i)) continue;
            if (kinds[i - 1] == 0 && kinds[i + 1] == 0 && kinds[i - width] == 0 && kinds[i + width] == 0)
                continue;
            int size = enclosedGap(i, gap, surfaceY);
            for (int j = 0; j < size; j++) result.set(gap[j]);
        }
        return result;
    }

    // Bound the entire eight-connected component, including across chunk borders.
    private int enclosedGap(int start, int[] gap, IntUnaryOperator surfaceY) {
        gap[0] = start;
        int size = 1;
        boolean farmland = false;
        for (int n = 0; n < size; n++) {
            int i = gap[n];
            if (i < width || i >= kinds.length - width || i % width == 0 || i % width == width - 1) return 0;
            int y = surfaceY.applyAsInt(i);
            if (y == GensokyoMapData.NO_SURFACE) return 0;
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int j = i + dx + dz * width;
                    int kind = kinds[j];
                    if (kind == 0) {
                        int k = 0;
                        while (k < size && gap[k] != j) k++;
                        if (k < size) continue;
                        if (size == gap.length) return 0;
                        gap[size++] = j;
                    } else if (kind == FIELD || kind == GRASS || kind == PATH) {
                        if (Math.abs(grades[j] - y) > 1) return 0;
                        farmland |= kind != PATH;
                    } else if (kind != WATER) {
                        return 0; // Bridge, farmstead, culvert or unknown survey type.
                    }
                }
            }
        }
        if (!farmland) return 0;
        for (int n = 0; n < size; n++)
            if (crossesPathOrCanal(gap[n], 1) || crossesPathOrCanal(gap[n], width)) return 0;
        return size;
    }

    // Only called for an enclosed component, so the scan stops within three blocks.
    private boolean crossesPathOrCanal(int i, int step) {
        int kind = kinds[i - step];
        if (kind != PATH && kind != WATER) return false;
        do i += step; while (kinds[i] == 0);
        return kinds[i] == kind;
    }

    boolean grassOverGap(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int i, BlockState surveyed) {
        if (!chunk.getBlockState(pos).is(surveyed.getBlock())) return false;
        // Do not turn falling sand into a floating grass block over a cavity.
        if (surveyed.is(Blocks.RED_SAND)) {
            var below = pos.below();
            if (!chunk.getBlockState(below).isFaceSturdy(chunk, below, Direction.UP)) return false;
        }
        // Vanilla mushrooms may still be here until the first light update. Keep them
        // undisturbed without leaving a bare patch when they disappear in the sun.
        var above = chunk.getBlockState(pos.above());
        if (!above.isAir() && !above.is(Blocks.BROWN_MUSHROOM) && !above.is(Blocks.RED_MUSHROOM)) return false;
        chunk.setBlockState(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
        if (!above.isAir()) return true;
        // Continue the same meadow patches without scattering flowers inside crop rows.
        if (kinds[i - 1] == GRASS || kinds[i + 1] == GRASS || kinds[i - width] == GRASS || kinds[i + width] == GRASS) {
            var plant = cover(pos.getX(), pos.getZ(), null);
            if (plant != null && !plant.is(Blocks.TALL_GRASS))
                chunk.setBlockState(pos.move(Direction.UP), plant, 0);
        }
        return true;
    }

    // Keep the walking line clear. Grass can soften the outside of a three-wide
    // lane, but never a narrow path, a bridge approach or a change of grade.
    Block ground(int i, int x, int z) {
        if (kinds[i] == GRASS) return Blocks.GRASS_BLOCK;
        long wear = mix(((long) x << 32) ^ z);
        if (kinds[i] != PATH)
            return (wear & 15) == 0 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK;
        if (wideVerge(i, 1) || wideVerge(i, width))
            return (wear & 7) == 0 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK;
        return (wear & 31) == 0 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH;
    }

    private boolean wideVerge(int i, int step) {
        if (i % width < 2 || i % width >= width - 2) return false;
        if (i < step * 2 || i + step * 2 >= kinds.length) return false;
        if (kinds[i - step] != GRASS) {
            if (kinds[i + step] != GRASS) return false;
            step = -step;
        }
        return kinds[i + step] == PATH && kinds[i + step * 2] == PATH
                && grades[i] == grades[i + step] && grades[i] == grades[i + step * 2]
                && i >= width && i + width < kinds.length
                && kinds[i - width] != 4 && kinds[i + width] != 4
                && kinds[i - 1] != 4 && kinds[i + 1] != 4;
    }

    void decorate(ChunkAccess chunk, int start, boolean orchard) {
        int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
        var pos = new BlockPos.MutableBlockPos();
        Tree tree = select(bx, bz, start, 0, orchard);
        if (tree != null && !plant(chunk, pos, tree, orchard)) tree = null;
        double grove = GensokyoUnderstoryDistribution.habitat(0x776f6f64L, bx + 8, bz + 8);
        if (tree != null && (orchard || grove > .53)) {
            for (int pass = 1; pass <= 2; pass++) {
                Tree companion = select(bx, bz, start, pass, orchard);
                if (companion != null && companion.x != tree.x && companion.z != tree.z)
                    plant(chunk, pos, companion, orchard);
            }
        } else if (tree == null && !orchard && grove < .31) {
            bamboo(chunk, pos, start, bx, bz);
        }

        for (int dz = 0; dz < 16; dz++) {
            for (int dx = 0; dx < 16; dx++) {
                int i = start + dz * width + dx;
                if (kinds[i] != GRASS) continue;
                int x = bx + dx, z = bz + dz;
                pos.set(x, grades[i] + 1, z);
                if (!chunk.getBlockState(pos).isAir()) continue;
                BlockState plant = cover(x, z, tree);
                if (plant == null) continue;
                chunk.setBlockState(pos, plant, 0);
                if (plant.is(Blocks.TALL_GRASS)) {
                    // Grading cleared both cells and even the lowest bough leaves two free.
                    chunk.setBlockState(pos.move(Direction.UP),
                            plant.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), 0);
                }
            }
        }
    }

    // The farm survey is fixed. Sample continuous patches in world coordinates, independent
    // of crop rotation and chunk order. Test a bounded number of complete, local silhouettes.
    Tree select(int bx, int bz, int start) {
        return select(bx, bz, start, 0, false);
    }

    private Tree select(int bx, int bz, int start, int pass, boolean orchard) {
        int offset = Math.floorMod(mix(((long) bx << 32) ^ bz) + pass * 29L, 100);
        int attempts = 0;
        for (int n = 0; n < 100; n++) {
            int cell = (offset + n * 37) % 100; // permutation of the inner 10 x 10
            int dx = 3 + cell % 10, dz = 3 + cell / 10, i = start + dx + dz * width;
            if (kinds[i] != GRASS) continue;
            int x = bx + dx, z = bz + dz;
            long hash = mix(((long) x << 32) ^ z ^ 0x636f707365L);
            boolean edge = kinds[i - 1] != GRASS || kinds[i + 1] != GRASS
                    || kinds[i - width] != GRASS || kinds[i + width] != GRASS;
            // A road shoulder has few viable roots. In open meadows leave larger glades
            // between clumps, even when an entire chunk would support trees.
            if ((hash & 63) >= (orchard ? 19 : edge ? 48 : 6) || !roomAtRoot(i)) continue;
            double density = GensokyoUnderstoryDistribution.habitat(0x676c616465L, x, z);
            if (!orchard && density < (edge ? .42 : .49)) continue;

            var profile = orchard ? GensokyoTreeProfile.UNDERSTORY_OAK : switch ((int) (hash >>> 8) & 15) {
                case 0, 1 -> GensokyoTreeProfile.YOUNG_CHERRY;
                case 2, 3, 4 -> GensokyoTreeProfile.YOUNG_BIRCH;
                case 5, 6, 7 -> GensokyoTreeProfile.FOREST_OAK;
                default -> GensokyoTreeProfile.UNDERSTORY_OAK;
            };
            var shape = GensokyoTreeShape.create(profile.settings(), new Random(hash));
            if (fits(shape, i, dx, dz)) return new Tree(x, grades[i] + 1, z, profile, shape);
            if (++attempts == 4) break;
        }
        return null;
    }

    // Leave the banks and bridge approaches free. A narrow verge needs a parallel,
    // level three-block bypass on grass or path, never through the planted rows.
    private boolean roomAtRoot(int i) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int j = i + dx + dz * width;
                if (kinds[j] != FIELD && kinds[j] != GRASS && kinds[j] != PATH) return false;
                if (grades[j] != grades[i]) return false;
            }
        }
        // Reject a junction where the stem would split two walkable strips.
        int transitions = 0;
        boolean field = kinds[i - width - 1] == FIELD;
        for (int offset : new int[]{-width, 1 - width, 1, width + 1, width, width - 1, -1, -width - 1}) {
            boolean next = kinds[i + offset] == FIELD;
            if (field != next) transitions++;
            field = next;
        }
        if (transitions > 2) return false;
        return bypass(i + 1, width) || bypass(i - 1, width)
                || bypass(i + width, 1) || bypass(i - width, 1);
    }

    private boolean bypass(int i, int step) {
        return kinds[i] != FIELD && kinds[i - step] != FIELD && kinds[i + step] != FIELD;
    }

    private boolean fits(GensokyoTreeShape.Tree shape, int i, int dx, int dz) {
        for (var voxel : shape.voxels()) {
            var p = voxel.point();
            if (dx + p.x() < 0 || dx + p.x() > 15 || dz + p.z() < 0 || dz + p.z() > 15)
                return false;
            int j = i + p.x() + p.z() * width;
            int kind = kinds[j];
            if (kind != GRASS && kind != FIELD && kind != WATER && kind != PATH) return false;
            // Only the stem may occupy walking height. Allow high shade above the edge.
            if (j != i && grades[i] + p.y() - grades[j] < (kind == GRASS ? 2 : 4)) return false;
        }
        return true;
    }

    private static boolean plant(ChunkAccess chunk, BlockPos.MutableBlockPos pos, Tree tree, boolean orchard) {
        for (var voxel : tree.shape.voxels()) {
            var p = voxel.point();
            if (!chunk.getBlockState(pos.set(tree.x + p.x(), tree.y + p.y(), tree.z + p.z())).isAir())
                return false;
        }
        var config = GensokyoForestBootstrap.configuration(tree.profile);
        for (var voxel : tree.shape.voxels()) {
            var p = voxel.point();
            var wood = orchard ? RDWoodBlocks.PEACH_BUNDLE.log().defaultBlockState() : config.log();
            var leaves = config.leaves();
            if (orchard) {
                long hash = mix(BlockPos.asLong(tree.x + p.x(), tree.y + p.y(), tree.z + p.z()));
                leaves = (hash & 7) == 0 ? RDWoodBlocks.PEACH_FRUIT_LEAVES.defaultBlockState()
                        : RDWoodBlocks.PEACH_BUNDLE.leaves().defaultBlockState();
            }
            var state = voxel.log()
                    ? wood.setValue(RotatedPillarBlock.AXIS, Direction.Axis.valueOf(voxel.axis().name()))
                    : leaves.setValue(LeavesBlock.DISTANCE, voxel.leafDistance())
                            .setValue(LeavesBlock.PERSISTENT, false);
            chunk.setBlockState(pos.set(tree.x + p.x(), tree.y + p.y(), tree.z + p.z()), state, 0);
        }
        return true;
    }

    // A clump requires a complete meadow footprint, including a walkable buffer.
    private void bamboo(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int start, int bx, int bz) {
        long seed = mix(((long) bx << 32) ^ bz ^ 0x62616d62L);
        int cx = 5 + Math.floorMod(seed, 6), cz = 5 + Math.floorMod(seed >>> 16, 6);
        int root = start + cz * width + cx;
        for (int dz = -4; dz <= 4; dz++)
            for (int dx = -4; dx <= 4; dx++) {
                int i = root + dx + dz * width;
                if (kinds[i] != GRASS || grades[i] != grades[root]) return;
            }
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                long roll = mix(seed + dx + 7L * dz);
                if (dx * dx + dz * dz > 5 || (roll & 7) > 3) continue;
                int height = 4 + Math.floorMod(roll >>> 8, 5);
                int x = bx + cx + dx, z = bz + cz + dz;
                for (int h = 1; h <= height; h++) {
                    var leaf = h == height ? BambooLeaves.LARGE : h == height - 1 ? BambooLeaves.SMALL : BambooLeaves.NONE;
                    var block = Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.AGE, 1)
                            .setValue(BambooStalkBlock.STAGE, h == height ? 1 : 0).setValue(BambooStalkBlock.LEAVES, leaf);
                    chunk.setBlockState(pos.set(x, grades[root] + h, z), block, 0);
                }
            }
        }
    }

    private static BlockState cover(int x, int z, Tree tree) {
        long roll = mix(((long) x << 32) ^ z);
        if (tree != null) {
            int dx = x - tree.x, dz = z - tree.z;
            if (dx * dx + dz * dz <= 10 && (roll & 7) < 3) {
                if (tree.profile == GensokyoTreeProfile.YOUNG_CHERRY)
                    return Blocks.PINK_PETALS.defaultBlockState().setValue(BlockStateProperties.FLOWER_AMOUNT, 1 + (int) (roll >>> 62));
                return switch ((int) (roll >>> 3) & 3) {
                    case 0 -> Blocks.FERN.defaultBlockState();
                    case 1 -> Blocks.BUSH.defaultBlockState();
                    default -> Blocks.LEAF_LITTER.defaultBlockState()
                            .setValue(BlockStateProperties.SEGMENT_AMOUNT, 1 + (int) (roll >>> 62));
                };
            }
        }
        double patch = GensokyoUnderstoryDistribution.habitat(0x6772617373L, x * 3, z * 3);
        if ((roll >>> 11) * 0x1.0p-53 >= .02 + .48 * patch * patch) return null;
        if (patch > .58 && (roll & 3) == 0) {
            double flowers = GensokyoUnderstoryDistribution.habitat(0x626c6f6f6dL, x * 2, z * 2);
            return (flowers < .34 ? Blocks.CORNFLOWER : flowers < .65 ? Blocks.OXEYE_DAISY
                    : Blocks.DANDELION).defaultBlockState();
        }
        if (patch > .62 && (roll & 7) == 1) return Blocks.TALL_GRASS.defaultBlockState();
        return Blocks.SHORT_GRASS.defaultBlockState();
    }
}

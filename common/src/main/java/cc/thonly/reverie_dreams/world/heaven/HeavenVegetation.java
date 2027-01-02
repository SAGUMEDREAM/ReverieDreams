package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeProfile;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.Column;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.Region;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.clearOfPlants;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.sample;
import static cc.thonly.reverie_dreams.world.moon.MoonTerrain.noise;
import static cc.thonly.reverie_dreams.world.moon.MoonTerrain.unit;

final class HeavenVegetation {
    // Use the same branching silhouettes and six-neighbour leaf distances as the orchards below.
    private static final int CELL = 13;
    private static final List<GensokyoTreeShape.Tree> TREES = IntStream.range(0, 24)
            .mapToObj(i -> GensokyoTreeShape.create(GensokyoTreeProfile.UNDERSTORY_OAK.settings(),
                    new Random(0x74656e6b6169L + i * 7919L))).toList();
    private static final int RADIUS = TREES.stream().flatMap(tree -> tree.voxels().stream())
            .mapToInt(v -> Math.max(Math.abs(v.point().x()), Math.abs(v.point().z()))).max().orElseThrow();

    private HeavenVegetation() {}

    static void place(long seed, ChunkAccess chunk) {
        var cp = chunk.getPos();
        var pos = new BlockPos.MutableBlockPos();
        // Replay identical world-space cells on either side of a chunk seam. No neighbour writes.
        for (int u = Math.floorDiv(cp.getMinBlockX() - RADIUS, CELL);
             u <= Math.floorDiv(cp.getMaxBlockX() + RADIUS, CELL); u++) {
            for (int v = Math.floorDiv(cp.getMinBlockZ() - RADIUS, CELL);
                 v <= Math.floorDiv(cp.getMaxBlockZ() + RADIUS, CELL); v++) {
                peach(seed, chunk, pos, u, v);
            }
        }
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) {
            for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                if (clearOfPlants(x, z)) continue;
                double pick = unit(seed + 21, x, z);
                if (pick > .65) continue;
                Column c = sample(seed, x, z);
                if (c.region() != Region.FLOWER_MEADOW && c.region() != Region.PEACH_GROVE) continue;
                if (!chunk.getBlockState(pos.set(x, c.floor(), z)).is(Blocks.GRASS_BLOCK)) continue;
                if (!chunk.getBlockState(pos.move(Direction.UP)).isAir()) continue;
                Block plant = meadow(seed, x, z, c.region(), pick);
                if (plant != null) chunk.setBlockState(pos, plant.defaultBlockState(), Block.UPDATE_NONE);
            }
        }
    }

    private static Block meadow(long seed, int x, int z, Region region, double pick) {
        if (region == Region.PEACH_GROVE) {
            return pick < .08 ? Blocks.LILY_OF_THE_VALLEY : pick < .29 ? Blocks.SHORT_GRASS : null;
        }
        // Broad sweeps of white cut across the green, with smaller drifts of one dominant species.
        double bloom = noise(seed + 22, x + .65 * z, z, 15);
        if (pick < .27 + .25 * bloom) {
            double patch = noise(seed + 23, x, z, 7);
            if (patch > .42) return Blocks.LILY_OF_THE_VALLEY;
            if (patch < -.46) return Blocks.OXEYE_DAISY;
            return Blocks.AZURE_BLUET;
        }
        return pick < .44 + .16 * bloom ? Blocks.SHORT_GRASS : null;
    }

    private static void peach(long seed, ChunkAccess chunk, BlockPos.MutableBlockPos pos, int u, int v) {
        int x = u * CELL + 4 + (int) (unit(seed + 31, u, v) * 5);
        int z = v * CELL + 4 + (int) (unit(seed + 32, u, v) * 5);
        var root = sample(seed, x, z);
        if (root.region() != Region.PEACH_GROVE) return;
        var tree = TREES.get((int) (unit(seed + 33, u, v) * TREES.size()));
        int base = root.floor() + 1;
        // Reject the whole tree if its crown would enter a pavilion or a steeper neighbouring slope.
        for (var voxel : tree.voxels()) {
            var p = voxel.point();
            if (clearOfPlants(x + p.x(), z + p.z())
                    || sample(seed, x + p.x(), z + p.z()).surface() >= base + p.y()) return;
        }
        var cp = chunk.getPos();
        for (var voxel : tree.voxels()) {
            var p = voxel.point();
            int px = x + p.x(), py = base + p.y(), pz = z + p.z();
            if (px < cp.getMinBlockX() || px > cp.getMaxBlockX()
                    || pz < cp.getMinBlockZ() || pz > cp.getMaxBlockZ()) continue;
            pos.set(px, py, pz);
            if (voxel.log()) {
                var log = RDWoodBlocks.PEACH_BUNDLE.log().defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS, Direction.Axis.valueOf(voxel.axis().name()));
                chunk.setBlockState(pos, log, Block.UPDATE_NONE);
            } else if (chunk.getBlockState(pos).isAir()) {
                var leaves = unit(seed + py, px, pz) < .08 ? RDWoodBlocks.PEACH_FRUIT_LEAVES.defaultBlockState()
                        : RDWoodBlocks.PEACH_BUNDLE.leaves().defaultBlockState();
                chunk.setBlockState(pos, leaves.setValue(LeavesBlock.DISTANCE, voxel.leafDistance())
                        .setValue(LeavesBlock.PERSISTENT, false), Block.UPDATE_NONE);
            }
        }
    }
}

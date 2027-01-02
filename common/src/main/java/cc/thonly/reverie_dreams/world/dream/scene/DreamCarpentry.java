package cc.thonly.reverie_dreams.world.dream.scene;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.Map;

import static net.minecraft.world.level.block.Blocks.AIR;
import static net.minecraft.world.level.block.Blocks.CALCITE;
import static net.minecraft.world.level.block.Blocks.CHERRY_LEAVES;
import static net.minecraft.world.level.block.Blocks.CHERRY_LOG;
import static net.minecraft.world.level.block.Blocks.CHISELED_POLISHED_BLACKSTONE;
import static net.minecraft.world.level.block.Blocks.CUT_COPPER_SLAB;
import static net.minecraft.world.level.block.Blocks.DARK_OAK_LOG;
import static net.minecraft.world.level.block.Blocks.DARK_OAK_PLANKS;
import static net.minecraft.world.level.block.Blocks.DARK_OAK_SLAB;
import static net.minecraft.world.level.block.Blocks.DEEPSLATE_TILES;
import static net.minecraft.world.level.block.Blocks.DEEPSLATE_TILE_SLAB;
import static net.minecraft.world.level.block.Blocks.POLISHED_ANDESITE;
import static net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE_BRICKS;
import static net.minecraft.world.level.block.Blocks.STRIPPED_DARK_OAK_LOG;
import static net.minecraft.world.level.block.Blocks.STRIPPED_MANGROVE_LOG;
import static net.minecraft.world.level.block.Blocks.WAXED_OXIDIZED_CUT_COPPER;
import static net.minecraft.world.level.block.Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB;

/** Structural details shared by the timber buildings. All elevations are local block positions. */
final class DreamCarpentry {
    private final Map<BlockPos, BlockState> plan;

    DreamCarpentry(Map<BlockPos, BlockState> plan) {
        this.plan = plan;
    }

    void put(int x, int y, int z, Block block) {
        plan.put(new BlockPos(x, y, z), block.defaultBlockState());
    }

    void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        for (int x = x1; x <= x2; x++)
            for (int z = z1; z <= z2; z++)
                for (int y = y1; y <= y2; y++) put(x, y, z, block);
    }

    void beam(int x, int y, int z, int endX, int endZ) {
        var axis = x == endX ? Direction.Axis.Z : Direction.Axis.X;
        var state = STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
        for (int i = x; i <= endX; i++)
            for (int j = z; j <= endZ; j++) plan.put(new BlockPos(i, y, j), state);
    }

    void pillar(int x, int z, int floor, int plate, Block wood) {
        put(x, floor, z, POLISHED_ANDESITE);
        fill(x, floor + 1, z, x, plate - 1, z, wood);
        put(x, plate - 1, z, STRIPPED_MANGROVE_LOG);
        beam(x - 1, plate, z, x + 1, z);
        beam(x, plate, z - 1, x, z + 1);
    }

    void frame(int x1, int x2, int z1, int z2, int floor, int plate, Block wood) {
        for (int x : new int[]{x1, x2}) {
            for (int z : new int[]{z1,z2}) pillar(x, z, floor, plate, wood);
            beam(x, plate, z1 - 1, x, z2 + 1);
        }
        for (int z : new int[]{z1, z2}) beam(x1 - 1, plate, z, x2 + 1, z);
    }

    // The tiled skirt slopes on all four sides. The upper gable rises from the two long faces.
    // Course heights are expressed in half blocks, with upturned tips and a continuous soffit.
    void roof(int cx, int y, int cz, int rx, int rz, boolean copper) {
        Block tile = copper ? WAXED_OXIDIZED_CUT_COPPER : DEEPSLATE_TILES;
        Block slab = copper ? WAXED_OXIDIZED_CUT_COPPER_SLAB : DEEPSLATE_TILE_SLAB;
        int hip = Math.min(3, Math.min(rx - 2, rz - 1));
        for (int dx = -rx; dx <= rx; dx++) {
            int u = rx - Math.abs(dx);
            for (int dz = -rz; dz <= rz; dz++) {
                int v = rz - Math.abs(dz);
                int course = u < hip ? Math.min(u, v) : v;
                int tip = Math.max(0, 3 - u - v);
                int height = course + Math.max(0, course - hip) + tip;
                int top = y + height / 2;
                int x = cx + dx, z = cz + dz;
                if (u == hip && v > hip) {
                    fill(x, y + hip / 2, z, x, top - 1, z, dz == 0 ? DARK_OAK_LOG : CALCITE);
                    put(x, y + hip / 2, z, DARK_OAK_PLANKS);
                }
                if (u == 1 || v == 1) put(x, y - 1, z, DARK_OAK_PLANKS);
                if (u == 0 || v == 0) {
                    plan.put(new BlockPos(x, top - 1, z), DARK_OAK_SLAB.defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.TOP));
                } else if (top > y && (u != hip || v <= hip)) put(x, top - 1, z, tile);
                put(x, top, z, (height & 1) == 0 ? slab : tile);
            }
        }
        int ridge = y + (2 * rz - hip + 1) / 2;
        fill(cx - rx + hip - 1, ridge, cz, cx + rx - hip + 1, ridge, cz, POLISHED_BLACKSTONE_BRICKS);
        for (int side : new int[]{-1,1}) {
            int end = cx + side * (rx - hip + 1);
            put(end, ridge + 1, cz, CHISELED_POLISHED_BLACKSTONE);
            put(end + side, ridge + 1, cz, CUT_COPPER_SLAB);
        }
    }

    void pendant(int x, int y, int z, Block glass) {
        put(x, y, z, DARK_OAK_PLANKS);
        put(x, y - 1, z, glass);
        plan.put(new BlockPos(x, y - 2, z), DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
    }

    // Interlocking crowns with drooping ends instead of a solid cylinder of leaves.
    void blossom(int x, int z, int height, int spread) {
        fill(x, 1, z, x, height - 2, z, CHERRY_LOG);
        int[] xs = {-1,1,0,0,0}, zs = {0,0,-1,1,0};
        for (int i = 0; i < 5; i++) {
            int a = xs[i], b = zs[i];
            int reach = i == 4 ? 0 : spread - 1;
            int crown = height - (i * 3 % 5);
            for (int step = 0; step <= reach; step++) {
                int branch = crown - (reach - step + 1) / 2;
                fill(x + step * a, branch - 1, z + step * b, x + step * a, branch, z + step * b, CHERRY_LOG);
            }
            int radius = spread - (i % 2);
            for (int u = -radius; u <= radius; u++) for (int v = -radius; v <= radius; v++) {
                int dist = u*u + v*v;
                if (dist > radius*radius + 1) continue;
                int cx = x + a*reach + u, cz = z + b*reach + v;
                int droop = Math.floorMod(cx * 3 + cz * 7, 11) == 0 ? 2 : 0;
                for (int y = crown - 1 - droop; y <= crown + (radius*radius-dist)*3/(radius*radius); y++) {
                    var p = new BlockPos(cx,y,cz);
                    if (plan.getOrDefault(p,AIR.defaultBlockState()).isAir())
                        plan.put(p, CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                }
            }
        }
    }
}

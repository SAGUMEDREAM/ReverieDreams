package cc.thonly.reverie_dreams.world.dream.scene;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.LinkedHashMap;
import java.util.Map;

/** Local coordinates before the archipelago rotates the scene, including its stairs and exits. */
abstract class DreamRuinBuilder {
    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private final Map<BlockPos, ResourceKey<LootTable>> chests = new LinkedHashMap<>();

    final void put(int x, int y, int z, Block block) {
        put(x, y, z, block.defaultBlockState());
    }

    final void put(int x, int y, int z, BlockState state) {
        blocks.put(new BlockPos(x, y, z), state);
    }

    final void fill(int x, int y, int z, int endX, int endY, int endZ, Block block) {
        fill(x, y, z, endX, endY, endZ, block.defaultBlockState());
    }

    final void fill(int x, int y, int z, int endX, int endY, int endZ, BlockState state) {
        for (int i = x; i <= endX; i++)
            for (int j = y; j <= endY; j++)
                for (int k = z; k <= endZ; k++)
                    put(i, j, k, state);
    }

    final void beamX(int x, int endX, int y, int z, Block wood) {
        fill(x, y, z, endX, y, z, wood.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
    }

    final void beamZ(int x, int y, int z, int endZ, Block wood) {
        fill(x, y, z, x, y, endZ, wood.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
    }

    final void railX(int x, int endX, int y, int z) {
        fill(x, y, z, endX, y, z, Blocks.DARK_OAK_FENCE.defaultBlockState()
                .setValue(FenceBlock.EAST, true).setValue(FenceBlock.WEST, true));
    }

    final void railZ(int x, int y, int z, int endZ) {
        fill(x, y, z, x, y, endZ, Blocks.DARK_OAK_FENCE.defaultBlockState()
                .setValue(FenceBlock.NORTH, true).setValue(FenceBlock.SOUTH, true));
    }

    final BlockState stair(Block block, Direction direction, boolean upsideDown) {
        return block.defaultBlockState().setValue(StairBlock.FACING, direction)
                .setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
    }

    final void hangingLight(int x, int y, int z, int length) {
        fill(x, y - length, z, x, y - 1, z, Blocks.IRON_CHAIN);
        put(x, y - length - 1, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** A chipped, tapering spur of stone underneath a single pier or landing. */
    final void spur(int x, int y, int z, int radius, int depth, long seed) {
        double phase = (seed & 255) * Math.PI / 128.0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double edge = Math.hypot(dx, dz) + Math.sin(phase + dx * .61 + dz * .29) * .75;
                if (edge > radius) continue;
                int height = 1 + (int) ((depth - 1) * Math.pow(1.0 - Math.max(0, edge) / radius, .7));
                Block stone = RDBlocks.DREAM_STONE.block().asBlock();
                fill(x + dx, y - height + 1, z + dz, x + dx, y, z + dz, stone);
                if (height > 4 && dx * dx + dz * dz <= 4)
                    put(x + dx, y - height + 1, z + dz, Blocks.AMETHYST_BLOCK);
            }
        }
    }

    final void treasure(int x, int y, int z, ResourceKey<LootTable> loot) {
        put(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST));
        chests.put(new BlockPos(x, y, z), loot);
    }

    final DreamScene finish(String id) {
        return new DreamScene(id, blocks, new BlockPos(-30, 1, 0),
                Map.of(Direction.WEST, new BlockPos(-34, 0, 0)), chests);
    }
}

package cc.thonly.reverie_dreams.world.moon.travel;

import cc.thonly.reverie_dreams.world.dream.DreamArchipelagoLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;

import java.util.Map;

/** The bridge continues the upper landing of the first suspended sanctuary. */
public record DreamCorridor(BlockPos origin, Rotation rotation) {
    public static DreamCorridor locate(ServerLevel level) {
        for (var module : DreamArchipelagoLayout.modules(level.getSeed(), 0, 0)) {
            if (!module.id().equals("wild_0_suspended_sanctuary")) continue;
            for (var rotation : Rotation.values()) {
                if (module.scene().exits().containsKey(rotation.rotate(Direction.WEST)))
                    return new DreamCorridor(module.origin(), rotation);
            }
        }
        return null;
    }

    public BlockPos at(int x, int y, int z) {
        return origin.offset(new BlockPos(x, y, z).rotate(rotation));
    }

    public BlockPos gate() { return at(-5, 9, -19); }
    public BlockPos landing() { return at(-5, 9, -15); }
    public BlockPos seal(int step) {
        return switch (step) {
            case 0 -> at(-9, 2, 6);
            case 1 -> at(2, 7, -5);
            default -> at(-5, 9, -5);
        };
    }

    public static void build(Map<BlockPos, BlockState> blocks) {
        var rim = Blocks.DEEPSLATE_TILES.defaultBlockState();
        var light = Blocks.SEA_LANTERN.defaultBlockState();
        var rail = Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState()
                .setValue(WallBlock.NORTH, WallSide.LOW).setValue(WallBlock.SOUTH, WallSide.LOW)
                .setValue(WallBlock.UP, false);
        for (int z = -11; z >= -22; z--) {
            for (int x = -7; x <= -3; x++) {
                var p = new BlockPos(x, 8, z);
                boolean edge = x == -7 || x == -3;
                blocks.put(p, edge ? rim : x == -5 && z % 3 == 0 ? light : Blocks.SMOOTH_QUARTZ.defaultBlockState());
                for (int y = 1; y <= 4; y++) blocks.put(p.above(y), Blocks.AIR.defaultBlockState());
                if (edge) blocks.put(p.above(), rail);
                if (edge && (z == -11 || z == -22)) blocks.put(p.above(), rim);
                else if (z == -22) blocks.put(p.above(), rail.rotate(Rotation.CLOCKWISE_90));
            }
        }
        for (int z : new int[]{-13, -19}) {
            for (int x : new int[]{-7, -3}) {
                for (int y = 9; y <= 12; y++) blocks.put(new BlockPos(x,y,z),
                        y == 11 ? light : Blocks.DARK_OAK_LOG.defaultBlockState());
                blocks.put(new BlockPos(x,7,z), rim);
            }
            for (int x = -8; x <= -2; x++) {
                blocks.put(new BlockPos(x,13,z), x == -5 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : rim);
                if (x >= -7 && x <= -3) blocks.put(new BlockPos(x,14,z), Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
            }
        }
    }
}

package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;

/** A reversible vanilla minecart line. The freight aisle stays open beside the rails. */
final class WaterfallRail {
    static final BlockPos PLATFORM = new BlockPos(5359, 731, 4987);
    private static final BlockPos DEPOT = new BlockPos(5373, 731, 4957);
    private static final int BEND_Z = 4981;

    private WaterfallRail() {}

    static void build(CavePlan p) {
        window(p);
        gallery(p);
        unloading(p);

        int west = PLATFORM.getX(), east = DEPOT.getX();
        for (int z = BEND_Z + 1; z < PLATFORM.getZ(); z++) {
            track(p, west, z, RailShape.NORTH_SOUTH, z == 4985 || z == 4983);
        }
        track(p, west, BEND_Z, RailShape.SOUTH_EAST, false);
        for (int x = west + 1; x < east; x++) {
            track(p, x, BEND_Z, RailShape.EAST_WEST, (x - west) % 3 == 0);
        }
        track(p, east, BEND_Z, RailShape.NORTH_WEST, false);
        for (int z = DEPOT.getZ() + 1; z < BEND_Z; z++) {
            track(p, east, z, RailShape.NORTH_SOUTH, (z - DEPOT.getZ()) % 4 == 2);
        }
        stop(p, PLATFORM, Direction.SOUTH);
        stop(p, DEPOT, Direction.NORTH);
    }

    private static void track(CavePlan p, int x, int z, RailShape shape, boolean boost) {
        p.put(x, 730, z, boost ? Blocks.REDSTONE_BLOCK : Blocks.DEEPSLATE_TILES);
        p.put(x, 731, z, boost ? Blocks.POWERED_RAIL.defaultBlockState()
                .setValue(PoweredRailBlock.SHAPE, shape).setValue(PoweredRailBlock.POWERED, true)
                : Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, shape));
    }

    private static void stop(CavePlan p, BlockPos end, Direction outward) {
        // The button strongly powers a solid buffer. Leave a plain rail between the
        // brake and the first booster, otherwise the brake would stay powered.
        int x = end.getX(), z = end.getZ(), bumper = z + outward.getStepZ();
        p.put(x, 730, z, Blocks.DEEPSLATE_TILES);
        p.put(x, 731, z, Blocks.POWERED_RAIL.defaultBlockState());
        p.put(x, 731, bumper, Blocks.POLISHED_ANDESITE);
        p.put(x, 732, bumper, Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, outward));
        for (int side : new int[]{x - 1, x + 1}) {
            p.put(side, 730, bumper, Blocks.OCHRE_FROGLIGHT);
            p.put(side, 730, z, Blocks.WAXED_CHISELED_COPPER);
        }
    }

    private static void window(CavePlan p) {
        // z=4991 is the first column of falling water. Never excavate into it.
        p.box(5356, 731, 4990, 5361, 735, 4990, Blocks.GLASS);
        p.box(5356, 730, 4990, 5361, 730, 4990, Blocks.SEA_LANTERN);
        p.box(5356, 735, 4989, 5361, 735, 4989, Blocks.WAXED_WEATHERED_CUT_COPPER);
        p.box(5356, 730, 4989, 5361, 730, 4989, Blocks.WAXED_WEATHERED_COPPER_GRATE);
        p.box(5356, 735, 4984, 5361, 735, 4984, WaterfallCave.beam(true));
        for (int x : new int[]{5356, 5361}) {
            p.box(x, 731, 4984, x, 734, 4984, Blocks.TUFF_BRICKS);
            p.box(x, 731, 4989, x, 734, 4989, Blocks.WAXED_WEATHERED_CUT_COPPER);
            p.put(x, 732, 4989, Blocks.WAXED_WEATHERED_CHISELED_COPPER);
            p.put(x, 735, 4989, Blocks.SEA_LANTERN);
            p.put(x, 735, 4986, Blocks.IRON_CHAIN);
            p.put(x, 734, 4986, WaterfallCave.hangingLantern());
        }
    }

    private static void gallery(CavePlan p) {
        p.box(5358, 730, 4982, 5358, 730, 4987, Blocks.WAXED_WEATHERED_CUT_COPPER);
        p.box(5359, 730, 4980, 5372, 730, 4980, Blocks.WAXED_WEATHERED_CUT_COPPER);
        p.box(5372, 730, 4957, 5372, 730, 4979, Blocks.WAXED_WEATHERED_CUT_COPPER);
        // Carry the copper line around the hall, with a lamp at each wall bracket.
        p.box(5353, 736, 4983, 5375, 736, 4983, Blocks.WAXED_WEATHERED_CUT_COPPER);
        p.box(5375, 736, 4967, 5375, 736, 4982, Blocks.WAXED_WEATHERED_CUT_COPPER);
        for (int x : new int[]{5353, 5363, 5369, 5375}) {
            bracket(p, x, 4983, 0, -1);
        }
        for (int z : new int[]{4968, 4973, 4978}) {
            bracket(p, 5375, z, -1, 0);
        }
        for (int z : new int[]{4964, 4966}) {
            p.box(5371, 735, z, 5375, 735, z, WaterfallCave.beam(true));
            p.put(5373, 734, z, WaterfallCave.hangingLantern());
        }
        p.box(5375, 731, 4964, 5375, 734, 4966, Blocks.TUFF_BRICKS);
    }

    private static void bracket(CavePlan p, int x, int z, int dx, int dz) {
        p.put(x, 731, z, Blocks.CHISELED_TUFF_BRICKS);
        p.box(x, 732, z, x, 735, z, Blocks.POLISHED_TUFF);
        p.box(x, 737, z, x, 738, z, Blocks.TUFF_BRICKS);
        p.put(x, 736, z, Blocks.WAXED_WEATHERED_CHISELED_COPPER);
        p.put(x + dx, 736, z + dz, WaterfallCave.beam(dx != 0));
        p.put(x + dx, 735, z + dz, Blocks.IRON_CHAIN);
        p.put(x + dx, 734, z + dz, WaterfallCave.hangingLantern());
    }

    private static void unloading(CavePlan p) {
        p.box(5374, 730, 4957, 5379, 730, 4959, Blocks.TUFF_BRICKS);
        for (int z : new int[]{4954, 4961}) {
            for (int x : new int[]{5369, 5378}) {
                p.put(x, 731, z, Blocks.CHISELED_TUFF_BRICKS);
                p.box(x, 732, z, x, 735, z, Blocks.STRIPPED_SPRUCE_LOG);
            }
            p.box(5369, 736, z, 5378, 736, z, WaterfallCave.beam(true));
            for (int x : new int[]{5371, 5376}) {
                p.put(x, 735, z, Blocks.IRON_CHAIN);
                p.put(x, 734, z, WaterfallCave.hangingLantern());
            }
        }
        // Stagger stacked freight around the clear crossing at z=4958.
        p.box(5370, 731, 4952, 5374, 731, 4952, Blocks.SPRUCE_PLANKS);
        p.box(5370, 732, 4952, 5371, 733, 4952, Blocks.BARREL.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        p.put(5372, 732, 4952, Blocks.LANTERN);
        p.put(5373, 731, 4952, Blocks.CRAFTING_TABLE);
        p.put(5374, 731, 4952, Blocks.SMITHING_TABLE);
        p.box(5376, 731, 4952, 5377, 732, 4953, Blocks.SPRUCE_PLANKS);
        p.box(5377, 731, 4954, 5377, 731, 4955, Blocks.BARREL);
        p.put(5376, 733, 4953, Blocks.BARREL);
        p.box(5376, 731, 4962, 5378, 731, 4963, Blocks.SPRUCE_PLANKS);
        p.box(5377, 732, 4962, 5378, 732, 4963, Blocks.BARREL.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH));
        p.put(5376, 732, 4962, Blocks.LANTERN);
    }
}

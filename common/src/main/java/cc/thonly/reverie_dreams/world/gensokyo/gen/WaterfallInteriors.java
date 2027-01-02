package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.TatamiBlock;
import cc.thonly.reverie_dreams.block.decor.ZabutonBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.block.entity.PlateBlockEntity;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.world.settlement.tengu.TenguStationEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/** Furnishings on the dry side of the waterfall, in the same coordinates as the excavation. */
final class WaterfallInteriors {
    private static final BlockPos GUARD_RACK = new BlockPos(5340, 733, 4969);
    private static final BlockPos PATROL_RACK = new BlockPos(5342, 733, 4969);
    private static final BlockPos BOARD = new BlockPos(5349, 731, 4985);
    private static final BlockPos SNACK = new BlockPos(5351, 732, 4985);

    private WaterfallInteriors() {}

    static void furnish(CavePlan p) {
        watchRoom(p);
        shogiRoom(p);
        councilHall(p);
    }

    /** Only invoked for newly generated block entities, before the chunk takes ownership. */
    static void stock(BlockEntity entity) {
        BlockPos pos = entity.getBlockPos();
        if (entity instanceof ShelfBlockEntity shelf) {
            if (GUARD_RACK.equals(pos)) {
                shelf.setItem(0, new ItemStack(Items.BOW));
                shelf.setItem(1, new ItemStack(Items.SHIELD));
                shelf.setItem(2, new ItemStack(Items.ARROW));
            } else if (PATROL_RACK.equals(pos)) {
                shelf.setItem(0, new ItemStack(Items.PAPER));
                shelf.setItem(1, new ItemStack(Items.MAP));
                shelf.setItem(2, new ItemStack(Items.COMPASS));
            }
        } else if (SNACK.equals(pos) && entity instanceof PlateBlockEntity plate) {
            plate.setItem(new IngredientStack(RDIngredientItems.CUCUMBER.asItem()));
        } else if (BOARD.equals(pos) && entity instanceof TenguStationEntity station && station.table() != null) {
            // Leave the guards' opening in progress using the same moves as an idle sentry.
            for (int move = 0; move < 4; move++) {
                if (!station.table().opening()) break;
            }
        }
    }

    private static void watchRoom(CavePlan p) {
        p.box(5336, 730, 4969, 5346, 730, 4976, Blocks.SPRUCE_PLANKS);
        p.box(5340, 730, 4971, 5342, 730, 4976, Blocks.STRIPPED_SPRUCE_WOOD);
        for (int z : new int[]{4969, 4972, 4976}) {
            for (int x : new int[]{5336, 5346}) {
                p.box(x, 731, z, x, 734, z, Blocks.STRIPPED_DARK_OAK_LOG);
            }
            p.box(5336, 735, z, 5346, 735, z, crossbeam());
        }
        // A pair of hanging lamps frames the desk without obstructing the door or the view down the corridor.
        for (int x : new int[]{5338, 5344}) {
            p.put(x, 734, 4972, pendant());
            p.box(x, 731, 4969, x, 734, 4969, Blocks.STRIPPED_SPRUCE_LOG);
        }
        p.box(5340, 734, 4976, 5342, 734, 4976, RDBlocks.NOREN_RED.asBlock());
        p.box(5339, 731, 4969, 5343, 734, 4969, Blocks.DARK_OAK_PLANKS);
        p.box(5341, 732, 4969, 5341, 734, 4969, Blocks.WHITE_TERRACOTTA);
        p.put(5341, 733, 4969, Blocks.RED_GLAZED_TERRACOTTA);
        for (BlockPos rack : new BlockPos[]{GUARD_RACK, PATROL_RACK}) {
            p.put(rack.getX(), rack.getY(), rack.getZ(), facing(Blocks.DARK_OAK_SHELF, Direction.SOUTH));
        }
        p.box(5339, 731, 4970, 5343, 731, 4970, Blocks.STRIPPED_DARK_OAK_WOOD);
        p.put(5341, 731, 4970, Blocks.CARTOGRAPHY_TABLE);
        p.put(5340, 732, 4970, manuscript(WorkshopKind.BOOK_STACK));
        p.put(5342, 732, 4970, manuscript(WorkshopKind.SUZURI));
        p.put(5343, 732, 4970, RDBlocks.ANDON.asBlock());
        p.box(5336, 731, 4970, 5336, 732, 4971, Blocks.BOOKSHELF);
        p.put(5336, 731, 4973, Blocks.FLETCHING_TABLE);
        p.put(5336, 731, 4974, Blocks.SMITHING_TABLE);
        p.put(5336, 731, 4975, RDBlocks.ANDON.asBlock());
        p.box(5346, 731, 4973, 5346, 731, 4975, facing(Blocks.SPRUCE_STAIRS, Direction.EAST));
        p.put(5345, 731, 4975, RDBlocks.ANDON.asBlock());
    }

    private static void shogiRoom(CavePlan p) {
        // Keep the northeast partition intact and leave a free aisle west of the board.
        for (int x = 5347; x <= 5350; x++) {
            for (int z = 4983; z <= 4986; z++) {
                boolean n = z > 4983, s = z < 4986, w = x > 5347, e = x < 5350;
                BlockState mat = RDBlocks.TATAMI_BLOCK.asBlock().defaultBlockState()
                        .setValue(TatamiBlock.NORTH, n).setValue(TatamiBlock.SOUTH, s)
                        .setValue(TatamiBlock.WEST, w).setValue(TatamiBlock.EAST, e)
                        .setValue(TatamiBlock.NORTH_WEST, n && w).setValue(TatamiBlock.NORTH_EAST, n && e)
                        .setValue(TatamiBlock.SOUTH_WEST, s && w).setValue(TatamiBlock.SOUTH_EAST, s && e);
                p.put(x, 730, z, mat);
            }
        }
        p.box(5346, 734, 4984, 5351, 734, 4984, crossbeam());
        p.box(5346, 734, 4987, 5351, 734, 4987, crossbeam());
        p.box(5346, 731, 4987, 5346, 733, 4987, Blocks.STRIPPED_SPRUCE_LOG);
        p.box(5351, 731, 4987, 5351, 733, 4987, Blocks.STRIPPED_SPRUCE_LOG);
        p.box(5347, 733, 4987, 5350, 733, 4987, RDBlocks.NOREN_INDIGO.asBlock());
        p.put(5347, 733, 4984, pendant());
        p.put(5350, 733, 4984, pendant());
        p.put(BOARD.getX(), BOARD.getY(), BOARD.getZ(), RDTenguBlocks.SHOGI.asBlock());
        for (Direction side : new Direction[]{Direction.NORTH, Direction.SOUTH}) {
            int z = BOARD.getZ() + side.getStepZ();
            DyeColor color = side == Direction.NORTH ? DyeColor.RED : DyeColor.CYAN;
            p.put(BOARD.getX(), 731, z, Blocks.SPRUCE_SLAB);
            p.put(BOARD.getX(), 732, z, cushion(color, side.getOpposite())
                    .setValue(ZabutonBlock.SUPPORT, ZabutonBlock.Support.HALF));
        }
        p.box(5346, 731, 4984, 5346, 731, 4986, Blocks.DARK_OAK_PLANKS);
        p.put(5346, 732, 4985, facing(RDBlocks.TEA_SET.asBlock(), Direction.EAST));
        p.put(5346, 732, 4986, RDBlocks.ANDON.asBlock());
        p.put(SNACK.getX(), SNACK.getY() - 1, SNACK.getZ(), Blocks.DARK_OAK_PLANKS);
        p.put(SNACK.getX(), SNACK.getY(), SNACK.getZ(), RDBlocks.PLATE.asBlock());
    }

    private static void councilHall(CavePlan p) {
        // An open-sided set of stone ribs carries the air ducts. Leave the rock above the circle exposed.
        for (int side : new int[]{-1, 1}) {
            int x = 5362 + side * 6;
            Direction outward = side < 0 ? Direction.WEST : Direction.EAST;
            p.box(x, 736, 4968, x, 736, 4977, Blocks.WAXED_WEATHERED_CUT_COPPER);
            for (int z : new int[]{4968, 4972, 4977}) {
                p.put(x, 731, z, Blocks.CHISELED_TUFF_BRICKS);
                p.box(x, 732, z, x, 735, z, Blocks.POLISHED_TUFF);
                p.put(x, 736, z, Blocks.WAXED_WEATHERED_COPPER_GRATE);
                p.box(x, 737, z, x, 738, z, Blocks.TUFF_BRICKS);
                p.put(x - side, 736, z, Blocks.POLISHED_TUFF);
                p.put(x - side, 737, z, Blocks.TUFF_BRICKS);
                p.put(x - side, 738, z, Blocks.POLISHED_TUFF);
                if (z != 4968) {
                    p.put(x - 2 * side, 737, z, facing(Blocks.POLISHED_TUFF_STAIRS, outward)
                            .setValue(BlockStateProperties.HALF, Half.TOP));
                    p.put(x - 2 * side, 738, z, Blocks.TUFF_BRICKS);
                }
                p.put(x - side, 735, z, Blocks.IRON_CHAIN);
                p.put(x - side, 734, z, pendant());
            }
            p.put(x, 736, 4974, RDTenguBlocks.VENT.asBlock().defaultBlockState()
                    .setValue(BlockStateProperties.FACING, outward.getOpposite()));
        }
        p.box(5358, 738, 4968, 5366, 738, 4968, Blocks.TUFF_BRICKS);
        p.box(5358, 737, 4968, 5366, 737, 4968, Blocks.WAXED_WEATHERED_CUT_COPPER);
        p.box(5359, 731, 4967, 5365, 731, 4969, Blocks.SPRUCE_PLANKS);
        p.box(5360, 731, 4970, 5364, 731, 4970, facing(Blocks.SPRUCE_STAIRS, Direction.NORTH));
        p.box(5359, 736, 4967, 5365, 736, 4967, crossbeam());
        for (int x : new int[]{5359, 5365}) {
            p.box(x, 732, 4967, x, 735, 4967, Blocks.STRIPPED_DARK_OAK_LOG);
            p.put(x, 732, 4969, RDBlocks.ANDON.asBlock());
        }
        p.box(5360, 735, 4967, 5364, 735, 4967, RDBlocks.NOREN_GREEN.asBlock());
        p.box(5361, 732, 4967, 5363, 734, 4967, Blocks.WAXED_WEATHERED_CUT_COPPER);
        p.put(5362, 733, 4967, Blocks.WAXED_CHISELED_COPPER);
        p.put(5362, 734, 4967, Blocks.WAXED_WEATHERED_CHISELED_COPPER);
        p.box(5361, 732, 4968, 5363, 732, 4968, Blocks.DARK_OAK_PLANKS);
        p.put(5362, 732, 4968, facing(Blocks.LECTERN, Direction.SOUTH));
        p.put(5361, 733, 4968, manuscript(WorkshopKind.SUZURI));
        p.put(5363, 733, 4968, manuscript(WorkshopKind.BOOK_STACK));
        seatingCircle(p);
    }

    private static void seatingCircle(CavePlan p) {
        // Diameter nine. Leave breaks for the dais, the western approach and the station to the south.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int radiusSquared = dx * dx + dz * dz;
                if (radiusSquared > 20) continue;
                Block floor = radiusSquared > 12 ? Blocks.DARK_OAK_PLANKS : Blocks.BAMBOO_MOSAIC;
                if (radiusSquared == 1) floor = Blocks.WAXED_WEATHERED_CUT_COPPER;
                BlockState tile = radiusSquared == 0
                        ? Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(BlockStateProperties.LIT, true)
                        : floor.defaultBlockState();
                p.put(5362 + dx, 730, 4974 + dz, tile);
            }
        }
        for (int side : new int[]{-1, 1}) {
            Direction inward = side < 0 ? Direction.EAST : Direction.WEST;
            p.put(5362 + 3 * side, 731, 4972, cushion(DyeColor.GREEN, inward));
            p.put(5362 + 4 * side, 731, 4974, cushion(DyeColor.CYAN, inward));
            p.put(5362 + 3 * side, 731, 4976, cushion(DyeColor.CYAN, inward));
            p.put(5362 + 2 * side, 731, 4977, cushion(DyeColor.GREEN, Direction.NORTH));
            p.put(5362 + side, 731, 4978, cushion(DyeColor.CYAN, Direction.NORTH));
        }
    }

    private static BlockState crossbeam() {
        return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
    }

    private static BlockState pendant() {
        return RDBlocks.CHOCHIN.asBlock().defaultBlockState().setValue(BlockStateProperties.HANGING, true);
    }

    private static BlockState manuscript(WorkshopKind kind) {
        return facing(RDJapaneseSet2Blocks.get(kind).asBlock(), Direction.SOUTH);
    }

    private static BlockState cushion(DyeColor color, Direction direction) {
        return facing(RDBlocks.ZABUTONS.get(color).asBlock(), direction);
    }

    private static BlockState facing(Block block, Direction direction) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
    }
}

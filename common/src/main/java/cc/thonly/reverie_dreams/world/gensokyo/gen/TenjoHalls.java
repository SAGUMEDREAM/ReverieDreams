package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.ChabudaiBlock;
import cc.thonly.reverie_dreams.block.decor.TatamiBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.block.entity.WorkshopStorageBlockEntity;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.world.gensokyo.gen.TenjoPlateau.Plan;
import cc.thonly.reverie_dreams.world.gensokyo.tenjo.TenjoHouse;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;

import java.util.List;

/** The three halls share a floor plan and a south entrance. Local y=0 is the grass under the sill. */
final class TenjoHalls {
    private static final Block POST = TenjoHouse.LINTEL;
    private static final BlockState BEAM = POST.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
    private static final BlockState TIE = POST.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);

    private TenjoHalls() {}

    static void build(Plan p, TenjoHouse house) {
        frame(p, house);
        roof(p, house);
        porch(p, house);
        tables(p, house);
    }

    /** A pair of parity markers behind the table, plus the supplies visible in the open shelves. */
    static void stock(BlockEntity entity, HolderLookup.Provider registries) {
        if (entity instanceof SignBlockEntity sign) {
            boolean even = sign.getBlockState().is(Blocks.BIRCH_WALL_SIGN);
            var plate = new GensokyoVillageDecorations.Prop(sign.getBlockPos(), sign.getBlockState(),
                    List.of("", even ? "丁" : "半", even ? "2  4  6  8  10  12" : "3  5  7  9  11"));
            GensokyoVillageDecorations.inscribe(sign, plate, registries);
        } else if (entity instanceof WorkshopStorageBlockEntity shelf) {
            if (shelf.workshopKind() == WorkshopKind.BOOK_BOX) shelf.setItem(0, new ItemStack(Items.BOOK));
            if (shelf.workshopKind() == WorkshopKind.INGREDIENT_BASKET) shelf.setItem(0, new ItemStack(Items.APPLE));
        }
    }

    private static void frame(Plan p, TenjoHouse house) {
        p.box(-12, 1, -9, 12, 1, 9, Blocks.SPRUCE_PLANKS);
        p.box(-1, 1, -5, 1, 1, 7, Blocks.OAK_PLANKS);
        for (int side : new int[]{-1, 1}) {
            int x = 11 * side;
            int z = 7 * side;
            p.box(-12, 1, 9 * side, 12, 1, 9 * side, BEAM);
            p.box(12 * side, 1, -8, 12 * side, 1, 8, TIE);
            p.box(-11, 2, z, 11, 2, z, Blocks.SPRUCE_PLANKS);
            p.box(-11, 3, z, 11, 5, z, RDBlocks.SHIKKUI_BLOCK.asBlock());
            p.box(-12, 6, z, 12, 6, z, BEAM);
            p.box(x, 2, -6, x, 2, 6, Blocks.SPRUCE_PLANKS);
            p.box(x, 3, -6, x, 5, 6, RDBlocks.SHIKKUI_BLOCK.asBlock());
            p.box(x, 6, -8, x, 6, 8, TIE);
            for (int post : new int[]{-11, -6, -2, 2, 6, 11}) {
                p.box(post, 2, z, post, 5, z, POST);
            }
            for (int post : new int[]{-3, 3}) {
                p.box(x, 2, post, x, 5, post, POST);
            }
            for (int bay : new int[]{-8, -4, 4, 8}) {
                // Keep two bays shuttered, with the remaining paper screens set back from the veranda.
                boolean closed = switch (house) {
                    case WEST -> bay == -8 || bay == -4;
                    case SOUTH -> Math.abs(bay) == 8;
                    case NORTH -> bay == 4 || bay == 8;
                };
                BlockState panel = closed == (side > 0) ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()
                        : pane(RDBlocks.SHOJI_PANE.asBlock(), true);
                p.box(bay - 1, 3, z, bay + 1, 4, z, panel);
                p.box(bay - 1, 5, z, bay + 1, 5, z, pane(RDBlocks.RANMA.asBlock(), true));
            }
            p.box(x, 3, -2, x, 4, 2, pane(RDBlocks.SHOJI_PANE.asBlock(), false));
            p.box(x, 5, -2, x, 5, 2, pane(RDBlocks.MUSHIKO_MADO.asBlock(), false));
            // The rear alcove and the cross ties stay clear of the dealer and guest positions.
            p.box(-11, 7, side * 3, 11, 7, side * 3, BEAM);
            p.box(side * 3, 8, -6, side * 3, 8, 6, TIE);
        }
        p.box(-1, 2, 7, 1, 4, 7, Blocks.AIR);
        Block curtain = switch (house) {
            case WEST -> RDBlocks.NOREN_BROWN.asBlock();
            case SOUTH -> RDBlocks.NOREN_INDIGO.asBlock();
            case NORTH -> RDBlocks.NOREN_GREEN.asBlock();
        };
        p.box(-1, 5, 7, 1, 5, 7, curtain);
    }

    private static BlockState pane(Block block, boolean across) {
        return across ? block.defaultBlockState().setValue(BlockStateProperties.WEST, true)
                .setValue(BlockStateProperties.EAST, true)
                : block.defaultBlockState().setValue(BlockStateProperties.NORTH, true)
                .setValue(BlockStateProperties.SOUTH, true);
    }

    // The first six courses rise by half a block. Above the shoulder the stair treads
    // continue the same half-block rhythm at half the horizontal spacing.
    private static int roofY(int course) {
        return course < 6 ? 7 + course / 2 : 10 + (course - 6);
    }

    private static BlockState shallowTile(int course, Direction uphill) {
        return facing((course % 2 == 0 ? RDBlocks.KAWARA_TILES_SLAB : RDBlocks.KAWARA_TILES).asBlock(), uphill);
    }

    private static BlockState hipCorner(BlockState stair, Direction across) {
        boolean left = stair.getValue(StairBlock.FACING).getCounterClockWise() == across;
        return stair.setValue(StairBlock.SHAPE, left ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT);
    }

    private static void roof(Plan p, TenjoHouse house) {
        int hip = switch (house) {
            case WEST -> 10; // Full hipped roof.
            case SOUTH -> 5;
            case NORTH -> 6;
        };
        int end = 14 - hip;
        for (int x = -14; x <= 14; x++) {
            int dx = 14 - Math.abs(x);
            Direction inward = x < 0 ? Direction.EAST : Direction.WEST;
            for (int z = -10; z <= 10; z++) {
                int dz = 10 - Math.abs(z);
                boolean flank = dx < hip && dx < dz;
                int course = flank ? dx : dz;
                Direction uphill = flank ? inward : (z < 0 ? Direction.SOUTH : Direction.NORTH);
                int y = roofY(course);
                boolean seam = dx == dz && dx < hip;
                // The joint belongs to the slope itself. A separate cap on every
                // diagonal cell would project above both neighbours at the eaves.
                BlockState tile;
                if (course < 6) {
                    tile = shallowTile(course, uphill);
                } else if (course == 10) {
                    tile = facing(RDBlocks.KAWARA_TILES.asBlock(), Direction.EAST);
                } else {
                    tile = facing(RDBlocks.KAWARA_TILES_STAIRS.asBlock(), uphill);
                    if (seam) tile = hipCorner(tile, inward);
                }
                p.put(x, y, z, tile);
                if (course == 0) {
                    var lip = facing(Blocks.DARK_OAK_STAIRS, uphill).setValue(StairBlock.HALF, Half.TOP);
                    p.put(x, y - 1, z, seam ? hipCorner(lip, inward) : lip);
                } else {
                    boolean trim = course == 1 || seam || (dx == hip && dz > hip);
                    p.put(x, y - 1, z, trim ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
                }
                if (hip < 10 && Math.abs(x) == end - 1 && dz > hip && y >= 11) {
                    p.box(x, 9, z, x, y - 2, z, z == 0 ? POST : RDBlocks.SHIKKUI_BLOCK.asBlock());
                }
            }
        }
        if (hip < 10) {
            for (int side : new int[]{-1, 1}) {
                p.box(side * (end - 1), 9, -4, side * (end - 1), 9, 4, TIE);
                // Bridge the recessed gable sill to the side pitch under the overhang.
                // The two outermost ends already meet the slope's timber lining.
                p.box(side * end, 9, -3, side * end, 9, 3, TIE);
            }
        }
        if (house == TenjoHouse.SOUTH) entranceGable(p);
        if (house == TenjoHouse.NORTH) smokeVent(p);
    }

    private static void entranceGable(Plan p) {
        for (int x = -3; x <= 3; x++) {
            int y = 11 - Math.abs(x);
            Direction uphill = x < 0 ? Direction.EAST : Direction.WEST;
            // Follow the main pitch until the short ridge actually meets it.
            for (int z = 10; z > 0; z--) {
                int course = 10 - z;
                int surface = roofY(course);
                if (surface > y || (surface == y && course < 6 && course % 2 == 1)) break;
                BlockState tile = x == 0 ? facing(RDBlocks.KAWARA_TILES.asBlock(), Direction.NORTH)
                        : facing(RDBlocks.KAWARA_TILES_STAIRS.asBlock(), uphill);
                if (surface == y) {
                    if (course >= 6 && x != 0) {
                        tile = tile.setValue(StairBlock.SHAPE,
                                x < 0 ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT);
                    }
                } else {
                    if (surface < y - 1) {
                        p.box(x, surface, z, x, y - 2, z, x == 0 ? POST : RDBlocks.SHIKKUI_BLOCK.asBlock());
                    }
                    p.put(x, y - 1, z, Blocks.DARK_OAK_PLANKS);
                }
                p.put(x, y, z, tile);
            }
        }
    }

    private static void smokeVent(Plan p) {
        // A slatted lantern roof straddles the north house's ridge.
        p.box(-4, 12, -2, 4, 15, 2, Blocks.AIR);
        for (int side : new int[]{-1, 1}) {
            p.box(-4, 12, side * 2, 4, 12, side * 2, BEAM);
            p.box(-4, 13, side * 2, 4, 13, side * 2, pane(RDBlocks.MUSHIKO_MADO.asBlock(), true));
            p.put(-2, 13, side * 2, POST);
            p.put(2, 13, side * 2, POST);
            p.box(side * 4, 12, -2, side * 4, 14, 2, Blocks.DARK_OAK_PLANKS);
            p.box(-5, 14, side * 3, 5, 14, side * 3, BEAM);
        }
        p.box(-5, 14, -2, 5, 14, 2, Blocks.SPRUCE_PLANKS);
        for (int x = -5; x <= 5; x++) {
            for (int z = -3; z <= 3; z++) {
                int dx = 5 - Math.abs(x);
                int dz = 3 - Math.abs(z);
                int course = Math.min(dx, dz);
                Direction uphill = dx < dz ? (x < 0 ? Direction.EAST : Direction.WEST)
                        : (z < 0 ? Direction.SOUTH : Direction.NORTH);
                if (course >= 2) p.put(x, 15, z, Blocks.SPRUCE_PLANKS);
                p.put(x, 15 + course / 2, z, shallowTile(course, course == 3 ? Direction.EAST : uphill));
            }
        }
    }

    private static void porch(Plan p, TenjoHouse house) {
        p.box(-2, 1, 10, 2, 1, 10, facing(Blocks.SPRUCE_STAIRS, Direction.NORTH));
        p.box(-3, 6, 10, 3, 6, 10, BEAM);
        for (int side : new int[]{-1, 1}) {
            int z = 9 * side;
            p.box(-12, 6, z, 12, 6, z, BEAM);
            for (int x : new int[]{-10, -3, 3, 10}) {
                p.put(x, 1, z, Blocks.POLISHED_TUFF);
                p.box(x, 2, z, x, 5, z, POST);
                p.put(x - 1, 5, z, bracket(Direction.EAST));
                p.put(x + 1, 5, z, bracket(Direction.WEST));
            }
            p.put(side * 3, 1, 10, Blocks.MOSSY_STONE_BRICKS);
            p.put(side * 3, 2, 10, RDBlocks.ANDON.asBlock());
            p.put(side * 12, 2, -5, RDBlocks.ANDON.asBlock());
            p.put(side * 12, 2, 5, RDBlocks.ANDON.asBlock());
            p.put(side * 4, 2, -9, RDBlocks.ANDON.asBlock());
            p.box(side * 12, 2, -2, side * 12, 2, 2, Blocks.SPRUCE_SLAB);
        }
        switch (house) {
            case WEST -> {
                p.box(-9, 2, 8, -6, 2, 8, TIE);
                p.box(-8, 3, 8, -7, 3, 8, TIE);
                p.box(5, 6, 8, 8, 6, 8, BEAM);
                p.box(5, 4, 8, 8, 5, 8, RDBlocks.SUDARE.asBlock());
            }
            case SOUTH -> {
                p.put(8, 2, 8, workshop(WorkshopKind.SAKE_CASK_RACK));
                p.put(9, 2, 8, workshop(WorkshopKind.INGREDIENT_BASKET));
                p.box(-8, 2, 8, -5, 2, 8, Blocks.SPRUCE_SLAB);
            }
            case NORTH -> {
                p.box(-9, 6, 8, -6, 6, 8, BEAM);
                p.box(-9, 4, 8, -6, 5, 8, RDBlocks.SUDARE.asBlock());
                p.put(-8, 2, 8, workshop(WorkshopKind.HERB_DRYING_TRAY));
                p.put(-7, 2, 8, workshop(WorkshopKind.INGREDIENT_BASKET));
                p.box(12, 6, -2, 12, 6, 2, TIE);
                p.box(12, 5, -2, 12, 5, 2, facing(RDBlocks.NOREN_GREEN.asBlock(), Direction.WEST));
            }
        }
    }

    private static BlockState bracket(Direction face) {
        return facing(Blocks.SPRUCE_STAIRS, face).setValue(BlockStateProperties.HALF, Half.TOP);
    }

    private static void tables(Plan p, TenjoHouse house) {
        DyeColor cushion = switch (house) {
            case WEST -> DyeColor.RED;
            case SOUTH -> DyeColor.BLUE;
            case NORTH -> DyeColor.CYAN;
        };
        p.box(-1, 2, -3, 1, 2, -3, Blocks.DARK_OAK_PLANKS);
        p.put(0, 2, -3, facing(TenjoHouse.TABLE, Direction.SOUTH));
        p.put(-1, 3, -3, workshop(WorkshopKind.SUZURI));
        p.put(1, 3, -3, Blocks.FLOWER_POT);
        p.put(0, 4, -6, RDBlocks.KAKEJIKU.asBlock());
        p.put(-2, 4, -6, facing(Blocks.BIRCH_WALL_SIGN, Direction.SOUTH));
        p.put(2, 4, -6, facing(Blocks.OAK_WALL_SIGN, Direction.SOUTH));
        for (int side : new int[]{-1, 1}) {
            p.put(side * 2, 2, -6, RDBlocks.ANDON.asBlock());
            p.put(side * 2, 2, 6, RDBlocks.ANDON.asBlock());
            p.box(side * 9, 2, -6, side * 9, 4, -6, Blocks.BOOKSHELF);
            p.box(side * 10, 2, -6, side * 10, 3, -6, Blocks.SPRUCE_PLANKS);
            p.box(side * 10, 2, 4, side * 10, 2, 6, Blocks.DARK_OAK_PLANKS);
            p.put(side * 10, 3, 5, facing(RDBlocks.TEA_SET.asBlock(), side < 0 ? Direction.EAST : Direction.WEST));
            p.put(side * 10, 3, 6, RDBlocks.ANDON.asBlock());
            p.put(side * 8, 2, -6, workshop(WorkshopKind.BOOK_BOX));
            p.put(side * 7, 2, -6, workshop(WorkshopKind.BOOK_STACK));
            for (int z : new int[]{-3, 3}) {
                int x = side * 6;
                tatami(p, x, z);
                p.put(x, 2, z, RDBlocks.CHABUDAI.asBlock().defaultBlockState()
                        .setValue(ChabudaiBlock.HAS_TEA_SET, z > 0));
                for (Direction face : Direction.Plane.HORIZONTAL) {
                    p.put(x - face.getStepX(), 2, z - face.getStepZ(), facing(RDBlocks.ZABUTONS.get(cushion).asBlock(), face));
                }
                lamp(p, x, z);
                lamp(p, side * 2, z);
            }
        }
    }

    private static void lamp(Plan p, int x, int z) {
        p.put(x, 6, z, Blocks.IRON_CHAIN);
        p.put(x, 5, z, RDBlocks.CHOCHIN.asBlock().defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    private static void tatami(Plan p, int x, int z) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean n = dz > -2, s = dz < 2, e = dx < 2, w = dx > -2;
                BlockState mat = RDBlocks.TATAMI_BLOCK.asBlock().defaultBlockState()
                        .setValue(TatamiBlock.NORTH, n).setValue(TatamiBlock.SOUTH, s)
                        .setValue(TatamiBlock.EAST, e).setValue(TatamiBlock.WEST, w)
                        .setValue(TatamiBlock.NORTH_WEST, n && w).setValue(TatamiBlock.NORTH_EAST, n && e)
                        .setValue(TatamiBlock.SOUTH_WEST, s && w).setValue(TatamiBlock.SOUTH_EAST, s && e);
                p.put(x + dx, 1, z + dz, mat);
            }
        }
    }

    private static BlockState workshop(WorkshopKind kind) {
        return facing(RDJapaneseSet2Blocks.get(kind).asBlock(), Direction.SOUTH);
    }

    private static BlockState facing(Block block, Direction direction) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
    }
}

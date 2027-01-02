package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayStations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Village waiting hall and the two passenger aprons. Existing Moriya NBT ends at Z4845. */
final class RopewayTerminals {
    private static final BlockState BEAM = RopewayWorks.timber(Direction.Axis.X);
    private static final BlockState TIE = RopewayWorks.timber(Direction.Axis.Z);
    private static final Block POST = Blocks.STRIPPED_DARK_OAK_LOG;

    private RopewayTerminals() {}

    static void lower(CavePlan p) {
        // The hall opens east to the existing three-wide village path. At the rear,
        // the lower trough runs past both car ends and clears the first rising span.
        p.box(6394, 683, 5091, 6413, 698, 5109, Blocks.AIR);
        p.box(6396, 679, 5092, 6411, 682, 5108, Blocks.STONE_BRICKS);
        p.box(6396, 683, 5092, 6411, 683, 5108, Blocks.SPRUCE_PLANKS);
        p.box(6396, 683, 5092, 6411, 683, 5092, BEAM);
        p.box(6396, 683, 5108, 6411, 683, 5108, BEAM);
        p.box(6411, 683, 5093, 6411, 683, 5107, TIE);
        p.box(6403, 683, 5100, 6411, 683, 5102, Blocks.OAK_PLANKS);
        p.box(6393, 683, 5094, 6402, 688, 5104, Blocks.AIR);
        p.box(6393, 681, 5094, 6402, 681, 5104, Blocks.STONE_BRICKS);
        p.box(6393, 682, 5094, 6402, 682, 5104, Blocks.POLISHED_DEEPSLATE);
        rearBank(p);
        for (int z : new int[]{5097, 5101}) {
            p.box(6394, 682, z, 6402, 682, z, Blocks.WAXED_CUT_COPPER);
        }
        p.box(6403, 683, 5094, 6403, 683, 5104, Blocks.WAXED_CUT_COPPER);
        // A half-step across the pit meets the extended tread on either car.
        p.box(6399, 683, 5099, 6402, 683, 5101, Blocks.SPRUCE_SLAB);
        frame(p);
        roof(p);
        machinery(p);
        kiosk(p);
        callPost(p, false);
        RopewayApproaches.village(p);
    }

    /** Feather the short rise immediately beyond the trough into the original grass shoulder. */
    private static void rearBank(CavePlan p) {
        for (int x = 6387; x <= 6392; x++) {
            int first = x >= 6391 ? 5095 : x == 6390 ? 5096 : 5097;
            int last = x >= 6391 ? 5102 : x == 6390 ? 5101 : 5100;
            for (int z = first; z <= last; z++) {
                int y = switch (x) {
                    case 6392 -> 683;
                    case 6391, 6390 -> 684;
                    case 6389, 6388 -> 685;
                    default -> 686;
                };
                p.box(x, y + 1, z, x, 688, z, Blocks.AIR);
                p.put(x, y, z, x == 6392 ? Blocks.ANDESITE : Blocks.GRASS_BLOCK);
            }
        }
    }

    private static void frame(CavePlan p) {
        for (int side : new int[]{-1, 1}) {
            int z = 5100 + side * 7;
            p.box(6397, 684, z, 6410, 684, z, Blocks.SPRUCE_PLANKS);
            p.box(6397, 685, z, 6410, 685, z, Blocks.WHITE_TERRACOTTA);
            p.box(6397, 689, z, 6411, 689, z, BEAM);
            p.box(6397, 690, z, 6411, 690, z, Blocks.SPRUCE_PLANKS);
            for (int x : new int[]{6397, 6401, 6405, 6410}) {
                p.put(x, 684, z, Blocks.CHISELED_STONE_BRICKS);
                p.box(x, 685, z, x, 689, z, POST);
                p.put(x, 688, z + side, bracket(Blocks.SPRUCE_STAIRS, side < 0 ? Direction.SOUTH : Direction.NORTH));
                p.put(x, 689, z + side, TIE);
            }
            for (int x : new int[]{6399, 6403, 6407, 6408}) {
                p.box(x, 686, z, x, 688, z, Blocks.STRIPPED_SPRUCE_LOG);
            }
            for (int x : new int[]{6398, 6400, 6402, 6404, 6406, 6409}) {
                p.box(x, 686, z, x, 687, z, Blocks.WHITE_STAINED_GLASS);
                p.put(x, 688, z, Blocks.SPRUCE_PLANKS);
            }
            p.box(6410, 684, z - side * 3, 6410, 689, z - side * 3, POST);
            p.box(6410, 690, z - side * 3, 6410, 691, z - side * 3, POST);
            for (int i = 1; i <= 2; i++) {
                p.put(6410, 684, z - i * side, Blocks.SPRUCE_PLANKS);
                p.box(6410, 685, z - i * side, 6410, 687, z - i * side, Blocks.WHITE_TERRACOTTA);
                p.put(6410, 688, z - i * side, Blocks.SPRUCE_PLANKS);
            }
        }
        p.box(6410, 689, 5093, 6410, 689, 5107, TIE);
        p.box(6410, 688, 5096, 6410, 688, 5104, TIE);
        p.box(6410, 687, 5098, 6410, 687, 5102, Blocks.BLUE_WOOL);
        p.put(6410, 687, 5100, Blocks.WHITE_WOOL);
        RopewayWorks.sign(p, 6411, 688, 5100, Direction.EAST, "", "foot", "village");
        for (int z : new int[]{5097, 5103}) {
            p.put(6411, 688, z, BEAM);
            p.put(6411, 687, z, hangingLamp());
        }
        // North wall seating and the open aisle lead to the copper call post.
        p.box(6405, 684, 5094, 6409, 684, 5094, facing(Blocks.SPRUCE_STAIRS, Direction.NORTH));
        for (int x : new int[]{6405, 6409}) p.put(x, 684, 5094, Blocks.STRIPPED_SPRUCE_LOG);
        for (int z : new int[]{5095, 5105}) {
            p.put(6403, 690, z, BEAM);
            p.box(6403, 688, z, 6403, 689, z, Blocks.IRON_CHAIN);
            p.put(6403, 687, z, hangingLamp());
        }
    }

    /** A shallow tiled eave with a steeper gable above. The west opening has no low tie. */
    private static void roof(CavePlan p) {
        for (int z = 5091; z <= 5109; z++) {
            int course = 9 - Math.abs(z - 5100);
            int y = 690 + (course < 6 ? course / 2 : course - 3);
            Direction up = z < 5100 ? Direction.SOUTH : Direction.NORTH;
            boolean edge = course == 0;
            BlockState tile = course == 9 ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                    : course >= 6 ? facing(Blocks.DEEPSLATE_TILE_STAIRS, up)
                    : (course % 2 == 0 ? Blocks.DEEPSLATE_TILE_SLAB : Blocks.DEEPSLATE_TILES).defaultBlockState();
            p.box(6396, y, z, 6412, y, z, tile);
            if (edge) {
                p.box(6396, y - 1, z, 6412, y - 1, z, topSlab(Blocks.DARK_OAK_SLAB));
            } else if (course >= 2) {
                p.box(6410, 690, z, 6410, y - 1, z, Blocks.WHITE_TERRACOTTA);
                if (course == 9 || course == 5) p.box(6410, 690, z, 6410, y - 1, z, POST);
                for (int x : new int[]{6397, 6401, 6405, 6410}) {
                    p.put(x, y - 1, z, course >= 6 ? bracket(Blocks.SPRUCE_STAIRS, up.getOpposite()) : TIE);
                }
            }
            if (course > 1) {
                p.put(6396, y - 1, z, Blocks.STRIPPED_DARK_OAK_LOG);
                p.put(6412, y - 1, z, Blocks.STRIPPED_DARK_OAK_LOG);
            }
        }
        p.box(6396, 695, 5100, 6412, 695, 5100, BEAM);
        p.box(6395, 697, 5100, 6413, 697, 5100, Blocks.POLISHED_DEEPSLATE_SLAB);
        for (int x : new int[]{6395, 6413}) {
            p.put(x, 696, 5100, Blocks.CHISELED_POLISHED_BLACKSTONE);
            p.put(x, 697, 5100, Blocks.POLISHED_DEEPSLATE);
        }
        // The first span rises under the western gable. Lift just the terminal tie and
        // its two returns so the roller clears the projecting timber at full pitch.
        p.box(6396, 690, 5094, 6397, 691, 5106, Blocks.AIR);
        p.box(6397, 692, 5097, 6397, 692, 5103, TIE);
        for (int side : new int[]{-1, 1}) {
            int end = 5100 + side * 6;
            p.box(6396, 691, end + side, 6397, 691, end + side, Blocks.DEEPSLATE_TILES);
            p.box(6396, 692, end, 6397, 692, end, Blocks.DEEPSLATE_TILE_SLAB);
        }
        p.box(6401, 691, 5094, 6401, 691, 5106, TIE);
        p.box(6405, 691, 5094, 6405, 691, 5106, TIE);
        p.box(6410, 691, 5094, 6410, 691, 5106, TIE);
    }

    private static void machinery(CavePlan p) {
        p.box(6405, 688, 5098, 6407, 688, 5106, Blocks.WAXED_CUT_COPPER);
        for (int z : new int[]{5099, 5101, 5103, 5105}) {
            p.put(6405, 688, z, Blocks.WAXED_CHISELED_COPPER);
            p.put(6406, 688, z, Blocks.POLISHED_DEEPSLATE);
        }
        p.box(6405, 689, 5098, 6405, 690, 5106, TIE);
        p.box(6407, 689, 5098, 6407, 689, 5106, TIE);
        for (int z : new int[]{5098, 5102, 5106}) {
            p.box(6404, 690, z, 6409, 690, z, BEAM);
        }
    }

    private static void kiosk(CavePlan p) {
        BlockPos stall = RopewayStations.STALL;
        int x = stall.getX(), y = stall.getY(), z = stall.getZ();
        p.box(x - 2, y, z, x + 2, y, z, Blocks.STRIPPED_SPRUCE_LOG);
        p.put(x, y, z, Blocks.WAXED_CUT_COPPER);
        for (int end : new int[]{x - 2, x + 2}) {
            p.box(end, y, z, end, y + 3, z, POST);
            p.put(end, y, z - 1, Blocks.POTTED_FERN);
        }
        p.box(x - 2, y + 3, z, x + 2, y + 3, z, BEAM);
        p.box(x - 1, y + 2, z, x + 1, y + 2, z, Blocks.RED_WOOL);
        p.put(x, y + 2, z, Blocks.WHITE_WOOL);
        RopewayWorks.sign(p, x, y + 2, z - 1, Direction.NORTH, "", "bun");
        p.put(x - 1, y + 1, z, Blocks.CAKE);
        p.put(x + 1, y + 1, z, Blocks.LANTERN);
    }

    static void upper(CavePlan p) {
        // Keep the whole old station and Mike's centre at 5608,818,4850 intact.
        // Both rail throats start outside the south edge of the original template.
        p.box(5609, 818, 4846, 5617, 825, 4855, Blocks.AIR);
        p.box(5609, 817, 4846, 5617, 817, 4855, Blocks.POLISHED_DEEPSLATE);
        for (int x : new int[]{5611, 5615}) {
            p.box(x, 817, 4846, x, 817, 4855, Blocks.WAXED_CUT_COPPER);
        }
        p.box(5618, 817, 4846, 5620, 817, 4853, Blocks.STONE_BRICKS);
        p.box(5618, 819, 4846, 5620, 824, 4853, Blocks.AIR);
        p.box(5618, 818, 4846, 5620, 818, 4853, Blocks.SPRUCE_PLANKS);
        p.box(5618, 818, 4846, 5618, 818, 4853, Blocks.WAXED_CUT_COPPER);
        p.box(5612, 818, 4848, 5617, 818, 4849, Blocks.SPRUCE_SLAB);
        p.box(5607, 818, 4846, 5608, 822, 4851, Blocks.AIR);
        p.box(5607, 817, 4846, 5608, 817, 4851, Blocks.STONE_BRICKS);
        for (int z : new int[]{4846, 4853}) {
            p.box(5620, 819, z, 5620, 823, z, POST);
            p.box(5618, 823, z, 5620, 823, z, BEAM);
            p.put(5618, 822, z, hangingLamp());
        }
        p.box(5618, 823, 4846, 5618, 823, 4853, TIE);
        p.box(5620, 823, 4846, 5620, 823, 4853, TIE);
        p.box(5618, 824, 4846, 5620, 824, 4853, Blocks.DEEPSLATE_TILES);
        p.box(5619, 825, 4846, 5619, 825, 4853, Blocks.DEEPSLATE_TILE_SLAB);
        for (int z = 4846; z <= 4853; z++) {
            p.put(5618, 824, z, facing(Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST));
            p.put(5620, 824, z, facing(Blocks.DEEPSLATE_TILE_STAIRS, Direction.WEST));
        }
        callPost(p, true);
        RopewayApproaches.shrine(p);
    }

    private static void callPost(CavePlan p, boolean upper) {
        BlockPos pos = RopewayStations.button(upper);
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        p.put(x, y - 1, z, POST);
        p.put(x, y, z, Blocks.WAXED_CHISELED_COPPER);
        p.put(x, y + 1, z, Blocks.SEA_LANTERN);
        p.put(x, y + 2, z, POST);
        RopewayWorks.sign(p, x, y + 2, z + 1, Direction.SOUTH, "",
                upper ? "shrine" : "village", "call");
    }

    private static BlockState hangingLamp() {
        return Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
    }

    private static BlockState bracket(Block block, Direction direction) {
        return facing(block, direction).setValue(BlockStateProperties.HALF, Half.TOP);
    }

    private static BlockState topSlab(Block block) {
        return block.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP);
    }

    static BlockState facing(Block block, Direction direction) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
    }
}

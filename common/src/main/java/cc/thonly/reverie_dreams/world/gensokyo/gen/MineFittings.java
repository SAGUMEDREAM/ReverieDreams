package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RailShape;

import java.util.List;
import java.util.Map;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.RainbowMine.beam;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.RainbowMine.facing;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.RainbowMine.lamp;

final class MineFittings {
    private MineFittings() {}

    static final BlockPos SEAM = new BlockPos(4342, 804, 5988);
    static final BlockPos GRILLE = new BlockPos(4352, 810, 6011);
    private record Board(Direction front, List<String> lines) {}
    private static final Map<BlockPos, Board> BOARDS = Map.of(
            new BlockPos(4369, 828, 6050), new Board(Direction.EAST, List.of("虹 龙 洞", "东 井 口", "空手右击", "下方试音石")),
            new BlockPos(4356, 812, 6020), new Board(Direction.WEST, List.of("分风台", "西去听矿房", "北接回风室", "试音可在此补录")),
            new BlockPos(4324, 808, 6026), new Board(Direction.NORTH, List.of("空手试敲三样", "北行直达采场", "西行旧验玉台", "两道相通")),
            new BlockPos(4292, 810, 6004), new Board(Direction.EAST, List.of("验 玉", "试敲找双环", "潜行空手右击", "取下拓片")),
            new BlockPos(4337, 804, 5986), new Board(Direction.WEST, List.of("采 场", "辨声护玉", "空手试敲", "持镐凿开风隙")),
            new BlockPos(4354, 808, 5984), new Board(Direction.SOUTH, List.of("回风室", "空手右击铜阀", "南行回到分风台", "井口领取工钱")));

    static List<String> signText(BlockPos pos) {
        return BOARDS.get(pos).lines;
    }

    static void build(CavePlan p) {
        portal(p);
        timber(p, RainbowMine.FORK, 5, 5);
        timber(p, RainbowMine.SAMPLES, 7, 5);
        timber(p, RainbowMine.FAN, 4, 4);
        timber(p, RainbowMine.ASSAY, 4, 3);
        haulage(p);
        stope(p);
        blower(p);
        shutter(p, SEAM, Direction.WEST);
        shutter(p, GRILLE, Direction.NORTH);
        for (MineStation site : MineStation.values()) {
            var pos = site.pos;
            p.put(pos.getX(), pos.getY() - 1, pos.getZ(), Blocks.WAXED_CHISELED_COPPER);
            p.put(pos.getX(), pos.getY(), pos.getZ(), site.block);
        }
        BOARDS.forEach((pos, board) -> {
            var support = pos.relative(board.front.getOpposite());
            p.box(support.getX(), pos.getY() - 2, support.getZ(),
                    support.getX(), pos.getY(), support.getZ(), Blocks.STRIPPED_SPRUCE_LOG);
            p.put(pos.getX(), pos.getY(), pos.getZ(), facing(Blocks.BIRCH_WALL_SIGN, board.front));
        });
    }

    private static void portal(CavePlan p) {
        // The natural cover is less than three blocks on the first eight slices.
        // Step the retaining cheeks and the tiled canopy down with the cut.
        for (int x = 4361; x <= 4368; x++) {
            int floor = RainbowMine.DRIFTS.getFirst().floor(4368 - x);
            int crown = floor + 6;
            for (int z : new int[]{6045, 6051}) {
                p.box(x, floor, z, x, crown - 1, z, Blocks.TUFF_BRICKS);
            }
            if (x < 4366) {
                var cap = RainbowMine.DRIFTS.getFirst().floor(4367 - x) > floor
                        ? facing(Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST)
                        : Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState();
                p.box(x, crown, 6045, x, crown, 6051, cap);
                p.box(x, crown - 1, 6046, x, crown - 1, 6050, beam(false));
            }
        }
        approach(p);
        for (int z : new int[]{6045, 6051}) {
            p.box(4367, 824, z, 4369, 826, z, Blocks.TUFF_BRICKS);
            p.box(4368, 827, z, 4369, 829, z, Blocks.DARK_OAK_LOG);
            p.put(4369, 829, z, Blocks.WAXED_CHISELED_COPPER);
            p.put(4370, 829, z, lamp(false));
        }
        roof(p);
        p.put(4370, 830, 6048, Blocks.WAXED_WEATHERED_CHISELED_COPPER);
        p.put(4370, 829, 6048, Blocks.PEARLESCENT_FROGLIGHT);
        for (int z : new int[]{6046, 6050}) p.put(4368, 829, z, lamp(false));
        p.put(4369, 826, 6046, Blocks.BARREL);
        p.put(4369, 827, 6046, Blocks.LANTERN);
        p.put(4368, 826, 6046, Blocks.RAW_IRON_BLOCK);
    }

    private static void roof(CavePlan p) {
        // Keep the gable one block behind the verge. The ridge cap must be a
        // bottom slab so the landmark search continues down to the entry floor.
        p.box(4366, 830, 6045, 4370, 830, 6051, beam(false));
        for (int x : new int[]{4366, 4368, 4370}) {
            p.box(x, 831, 6047, x, 831, 6049, Blocks.SPRUCE_PLANKS);
            p.box(x, 831, 6048, x, 832, 6048, Blocks.STRIPPED_DARK_OAK_LOG);
        }
        p.box(4366, 833, 6048, 4371, 833, 6048, beam(true));
        p.box(4366, 834, 6048, 4371, 834, 6048, Blocks.DEEPSLATE_TILE_SLAB);
        for (int side : new int[]{-1, 1}) {
            Direction uphill = side < 0 ? Direction.SOUTH : Direction.NORTH;
            var tile = facing(Blocks.DEEPSLATE_TILE_STAIRS, uphill);
            var rafter = facing(Blocks.DARK_OAK_STAIRS, uphill.getOpposite())
                    .setValue(BlockStateProperties.HALF, Half.TOP);
            for (int offset = 1; offset <= 3; offset++) {
                int z = 6048 + side * offset;
                int y = 834 - offset;
                p.box(4366, y, z, 4371, y, z, tile);
                if (offset < 3) p.box(4366, y - 1, z, 4370, y - 1, z, rafter);
            }
            int eave = 6048 + side * 4;
            p.box(4366, 831, eave, 4371, 831, eave, Blocks.DEEPSLATE_TILE_SLAB);
            var bracket = facing(Blocks.DARK_OAK_STAIRS, uphill).setValue(BlockStateProperties.HALF, Half.TOP);
            for (int x : new int[]{4366, 4368, 4370}) p.put(x, 830, eave, bracket);
        }
    }

    private static void approach(CavePlan p) {
        // Follow the three natural terraces east of the portal. The apron narrows
        // before the second flight and finishes flush with the grass at Y820.
        int[] levels = {825, 824, 823, 823, 823, 822, 821, 821, 821, 820, 820};
        for (int i = 0; i < levels.length; i++) {
            int x = 4369 + i;
            int y = levels[i];
            int halfWidth = x <= 4373 ? 2 : 1;
            for (int z = 6048 - halfWidth; z <= 6048 + halfWidth; z++) {
                p.put(x, y - 1, z, Blocks.TUFF);
                p.put(x, y, z, x < 4372 ? Blocks.POLISHED_ANDESITE : x == 4379 ? Blocks.GRAVEL : Blocks.ANDESITE);
                p.box(x, y + 1, z, x, 829, z, Blocks.AIR);
                if (i > 0 && levels[i - 1] > y) {
                    p.put(x, y + 1, z, facing(Blocks.POLISHED_ANDESITE_STAIRS, Direction.WEST));
                }
            }
        }
    }

    private static void timber(CavePlan p, RainbowMine.Room r, int a, int b) {
        int h = r.floor() + r.high() - 1;
        for (int x : new int[]{r.x() - a, r.x() + a}) {
            p.box(x, h, r.z() - b, x, h, r.z() + b, beam(false));
            for (int z : new int[]{r.z() - b, r.z() + b}) {
                p.put(x, r.floor() + 1, z, Blocks.CHISELED_TUFF_BRICKS);
                p.box(x, r.floor() + 2, z, x, h - 1, z, Blocks.STRIPPED_DARK_OAK_LOG);
                p.box(r.x() - a, h, z, r.x() + a, h, z, beam(true));
                p.put(x + Integer.signum(r.x() - x), h - 1, z, lamp(false));
            }
        }
        p.box(r.x() - a, h, r.z(), r.x() + a, h, r.z(), beam(true));
        p.put(r.x(), h - 1, r.z(), Blocks.OCHRE_FROGLIGHT);
    }

    private static void haulage(CavePlan p) {
        // A short siding under the north wall leaves the working floor unobstructed.
        for (int x = 4317; x <= 4322; x++) {
            p.put(x, 805, 6017, Blocks.SPRUCE_PLANKS);
            p.put(x, 806, 6017, Blocks.RAIL.defaultBlockState()
                    .setValue(RailBlock.SHAPE, RailShape.EAST_WEST));
        }
        p.put(4316, 806, 6017, Blocks.DARK_OAK_LOG);
        p.put(4329, 806, 6016, Blocks.BARREL);
        p.put(4330, 806, 6016, Blocks.RAW_COPPER_BLOCK);
        p.put(4330, 807, 6016, Blocks.LANTERN);
        p.box(4319, 806, 6026, 4329, 806, 6026, beam(true));
        p.put(4299, 808, 6003, Blocks.GRINDSTONE);
        p.put(4299, 808, 6005, Blocks.CARTOGRAPHY_TABLE);
        p.put(4299, 809, 6005, Blocks.LANTERN);
        for (int z : new int[]{6002, 6006}) p.put(4293, 808, z + (6004 - z) / 2, Blocks.SPRUCE_PLANKS);
        p.put(4296, 811, 6020, Blocks.OCHRE_FROGLIGHT);
        p.put(4352, 822, 6048, Blocks.OCHRE_FROGLIGHT);
        p.put(4296, 811, 5988, Blocks.OCHRE_FROGLIGHT);
    }

    private static void shutter(CavePlan p, BlockPos foot, Direction face) {
        Direction side = face.getClockWise();
        for (int i = -2; i <= 2; i++) {
            var at = foot.relative(side, i);
            Block frame = Math.abs(i) == 2 ? Blocks.POLISHED_TUFF : Blocks.WAXED_WEATHERED_COPPER_GRATE;
            p.box(at.getX(), at.getY(), at.getZ(), at.getX(), at.getY() + 3, at.getZ(), frame);
            p.put(at.getX(), at.getY() + 4, at.getZ(), Blocks.TUFF_BRICKS);
        }
        p.put(foot.getX(), foot.getY() + 2, foot.getZ(), Blocks.SEA_LANTERN);
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            p.put(foot.getX(), foot.getY() + (half == DoubleBlockHalf.UPPER ? 1 : 0), foot.getZ(),
                    facing(Blocks.IRON_DOOR, face).setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, half));
        }
    }

    private static void blower(CavePlan p) {
        for (int i = -3; i <= 3; i++) {
            for (int j = -2; j <= 2; j++) {
                int ring = Math.abs(i) + Math.abs(j);
                if (ring > 4) continue;
                Block b = ring == 0 ? Blocks.OCHRE_FROGLIGHT
                        : ring >= 3 ? Blocks.WAXED_CUT_COPPER
                        : i == 0 || j == 0 ? Blocks.WAXED_WEATHERED_COPPER_GRATE : Blocks.POLISHED_DEEPSLATE;
                p.put(4352 + i, 808 + j, 5983, b);
            }
        }
        p.box(4356, 806, 5989, 4356, 809, 5989, Blocks.WAXED_WEATHERED_CUT_COPPER);
        p.box(4356, 809, 5989, 4356, 809, 5994, Blocks.WAXED_WEATHERED_CUT_COPPER);
        for (int z : new int[]{6017, 6023}) {
            p.put(4346, 810, z, Blocks.WAXED_WEATHERED_CUT_COPPER);
            p.put(4346, 811, z, Blocks.LANTERN);
        }
    }

    private static void stope(CavePlan p) {
        // Split calcite ribs along the north face. The luminous seam bends around a dark core.
        Block[] seam = {Blocks.RED_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS,
                Blocks.LIME_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.BLUE_STAINED_GLASS,
                Blocks.MAGENTA_STAINED_GLASS};
        for (int u = -11; u <= 11; u++) {
            int top = 8 - (u * u / 22);
            int x = 4324 + u;
            int z = 5978 + Math.abs(u) / 5;
            p.box(x, 802, z - 1, x, 801 + top, z, Blocks.SMOOTH_BASALT);
            p.put(x, 801 + top, z, Blocks.CALCITE);
            p.put(x, 800 + top, z, Blocks.SEA_LANTERN);
            p.put(x, 800 + top, z + 1, seam[(u + 11) * 7 / 23]);
            if (Math.abs(u) >= 3) p.put(x, 799 + top, z, Blocks.AMETHYST_BLOCK);
        }
        for (int side : new int[]{-1, 1}) {
            int x = 4324 + side * 8;
            for (int z : new int[]{5983, 5994}) {
                p.box(x, 802, z, x, 803, z, Blocks.POLISHED_TUFF);
                p.box(x, 804, z, x, 810, z, Blocks.DARK_OAK_LOG);
                p.box(x - 1, 810, z, x + 1, 810, z, beam(true));
            }
            p.box(x, 811, 5983, x, 811, 5994, beam(false));
            for (int z : new int[]{5985, 5992}) {
                p.box(x, 807, z, x, 810, z, Blocks.IRON_CHAIN);
                p.put(x, 806, z, lamp(false));
            }
        }
        for (int z : new int[]{5983, 5994}) p.box(4316, 811, z, 4332, 811, z, beam(true));
        // A mineral outcrop rises from the floor west of the main walking axis.
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) {
            int r = Math.abs(i) + Math.abs(j);
            if (r > 3) continue;
            int x = 4319 + i, z = 5993 + j;
            int top = 802 + (3 - r) + (i == -1 ? 2 : 0);
            p.box(x, 802, z, x, top, z, Blocks.CALCITE);
            p.put(x, top, z, r == 3 ? Blocks.SMOOTH_BASALT : r == 2 ? Blocks.AMETHYST_BLOCK : Blocks.PEARLESCENT_FROGLIGHT);
            if (r <= 1) p.put(x, top + 1, z, Blocks.AMETHYST_CLUSTER);
        }
        for (int x : new int[]{4312, 4336}) for (int z : new int[]{5983, 5994}) {
            p.put(x, 802, z, Blocks.TUFF_BRICKS);
            p.put(x, 803, z, Blocks.LANTERN);
        }
    }
}

package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;

/** The kappa meeting place behind the falls. Only the western trail emerges above ground. */
public final class WaterfallCave {
    private WaterfallCave() {}

    /** Reserve the eaves and the air just above them before planting whole cliff trees. */
    public static boolean reservesEntrance(BlockPos pos) {
        return pos.getX() >= 5316 && pos.getX() <= 5322 && pos.getZ() >= 5015 && pos.getZ() <= 5022
                && pos.getY() >= 729 && pos.getY() <= 740;
    }

    // Hold a single read-only layout, constructed after content registration on first approach.
    private static final class Layout {
        static final CavePlan PLAN = build();

        private static CavePlan build() {
            CavePlan plan = excavate();
            WaterfallInteriors.furnish(plan);
            WaterfallGarden.build(plan);
            return plan;
        }
    }

    static void generate(WorldGenLevel level, ChunkAccess chunk) {
        var cp = chunk.getPos();
        if (cp.x() < 332 || cp.x() > 338 || cp.z() < 309 || cp.z() > 313) return;
        Layout.PLAN.place(chunk, WaterfallInteriors::stock);
        // This is the feature stage of a new chunk. The cart is subsequently saved like any
        // other entity, never replenished when a player reloads the chunk or takes it away.
        if (ChunkPos.pack(WaterfallRail.PLATFORM) == cp.pack()) {
            var start = WaterfallRail.PLATFORM;
            var cart = new Minecart(EntityType.MINECART, level.getLevel());
            cart.setPos(start.getX() + .5, start.getY() + .0625, start.getZ() + .5);
            chunk.addEntity(cart);
        }
    }

    // At the west end of the lake outlet the rock roof under the riverbed is at least 16 blocks thick.
    static CavePlan excavate() {
        CavePlan p = new CavePlan();
        trail(p);
        // Keep the two small rooms on opposite sides of the passage.
        chamber(p, 5336, 4969, 5346, 4976, 5);
        chamber(p, 5340, 4977, 5342, 4978, 4);
        for (int x : new int[]{5337, 5345}) {
            p.box(x, 732, 4977, x, 733, 4978, Blocks.AIR);
            p.box(x, 731, 4977, x, 731, 4978, beam(false));
        }
        chamber(p, 5346, 4982, 5351, 4987, 4);
        p.box(5351, 731, 4982, 5351, 734, 4983, Blocks.STRIPPED_SPRUCE_LOG);
        chamber(p, 5352, 4967, 5376, 4983, 8);
        vault(p);
        chamber(p, 5356, 4984, 5361, 4989, 5);
        chamber(p, 5371, 4964, 5375, 4966, 5);
        chamber(p, 5369, 4952, 5378, 4963, 6);
        chamber(p, 5379, 4957, 5379, 4959, 4);
        WaterfallRail.build(p);
        return p;
    }

    private static void chamber(CavePlan p, int x0, int z0, int x1, int z1, int height) {
        p.box(x0, 731, z0, x1, 730 + height, z1, Blocks.AIR);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean border = x == x0 || x == x1 || z == z0 || z == z1;
                p.put(x, 730, z, border ? Blocks.POLISHED_TUFF : Blocks.STONE_BRICKS);
                p.put(x, 731 + height, z, rock(x, 731 + height, z));
            }
        }
    }

    private static Block rock(int x, int y, int z) {
        int layer = Math.floorMod(y + Math.floorDiv(x - 2 * z, 9), 13);
        return layer < 2 ? Blocks.TUFF : layer < 5 ? Blocks.ANDESITE : Blocks.STONE;
    }

    private static void vault(CavePlan p) {
        // An uneven stone springing above the lower side aisles. Keep the crown eight
        // blocks above the seats and cut the two copper ducts through the outer rim.
        for (int z = 4967; z <= 4983; z++) {
            int west = 5356 + Math.floorMod((z - 4967) / 3, 3);
            int east = 5370 - Math.floorMod((z - 4966) / 4, 3);
            for (int x = 5352; x <= 5376; x++) {
                int edge = Math.max(west - x, x - east);
                int overhang = Math.max(0, 3 - Math.min(z - 4967, 4983 - z));
                int depth = Math.min(3, Math.max(0, edge + overhang + 1) / 2);
                if (z >= 4981 || z == 4967) depth = Math.max(depth, 1);
                for (int y = 739 - depth; y < 739; y++) p.put(x, y, z, rock(x, y, z));
            }
        }
        // Leave a spur of the original west wall, well short of the passage mouth.
        for (int z = 4967; z <= 4976; z++) {
            int height = switch (z - 4967) {
                case 0, 1, 6 -> 7;
                case 2, 5, 7 -> 4;
                default -> 2;
            };
            for (int y = 731; y <= 730 + height; y++) p.put(5352, y, z, rock(5352, y, z));
            if (height >= 4) p.put(5353, 731, z, Blocks.TUFF);
        }
    }

    private static void trail(CavePlan p) {
        // One continuous three-block walking strip. Recessed bays and transverse ribs break
        // up the long approach without placing any posts or lamps in the walking volume.
        for (int z = 4979; z <= 5018; z++) {
            boolean bay = z < 5012 && (z % 9 >= 3 && z % 9 <= 6);
            passage(p, 5319, z, true, bay);
        }
        for (int x = 5321; x <= 5351; x++) {
            passage(p, x, 4980, false, x < 5336 && x % 10 >= 6);
        }
        chamber(p, 5318, 4979, 5321, 4981, 5);
        for (int z : new int[]{4982, 4991, 5000, 5009, 5017}) arch(p, 5319, z, true);
        for (int x : new int[]{5323, 5331, 5338, 5344, 5350}) arch(p, x, 4980, false);
        // Sill and braces of the west entrance, tucked against the slope above the gravel.
        p.box(5318, 731, 5019, 5320, 734, 5021, Blocks.AIR);
        p.box(5318, 730, 5019, 5320, 730, 5021, Blocks.ANDESITE);
        // The cliff drops one block under the eastern lantern. Extend the stone sill
        // to the existing gravel, and recess the rock screening the western post.
        p.box(5317, 730, 5020, 5317, 730, 5022, Blocks.POLISHED_TUFF);
        p.box(5317, 731, 5020, 5317, 733, 5022, Blocks.AIR);
        p.put(5321, 730, 5020, Blocks.POLISHED_TUFF);
        for (int x : new int[]{5317, 5321}) {
            p.box(x, 729, 5018, x, 731, 5019, Blocks.TUFF_BRICKS);
            p.box(x, 732, 5018, x, 734, 5019, Blocks.STRIPPED_DARK_OAK_LOG);
            p.put(x, 734, 5020, hangingLantern());
        }
        p.box(5317, 735, 5015, 5321, 735, 5019, Blocks.TUFF_BRICKS);
        p.box(5316, 735, 5020, 5322, 735, 5020, beam(true));
        p.box(5316, 736, 5019, 5322, 736, 5019, Blocks.DEEPSLATE_TILES);
        p.box(5316, 736, 5020, 5322, 736, 5020, Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        p.box(5317, 736, 5016, 5321, 736, 5018, Blocks.TUFF);
        p.box(5318, 737, 5017, 5320, 737, 5019, Blocks.DEEPSLATE_TILE_SLAB);
        p.put(5319, 735, 5020, Blocks.WAXED_WEATHERED_CHISELED_COPPER);
    }

    private static void passage(CavePlan p, int x, int z, boolean north, boolean bay) {
        for (int i = -2; i <= 2; i++) {
            int px = north ? x + i : x, pz = north ? z : z + i;
            boolean side = Math.abs(i) == 2;
            int top = side ? (bay ? 733 : 730) : i == 0 ? 735 : 734;
            p.put(px, 730, pz, side ? Blocks.TUFF_BRICKS :
                    i == 1 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS);
            for (int y = 731; y <= 736; y++) {
                p.put(px, y, pz, y <= top ? Blocks.AIR : rock(px, y, pz));
            }
        }
    }

    private static void arch(CavePlan p, int x, int z, boolean north) {
        for (int i : new int[]{-2, 2}) {
            int px = north ? x + i : x, pz = north ? z : z + i;
            p.put(px, 731, pz, Blocks.CHISELED_TUFF_BRICKS);
            p.box(px, 732, pz, px, 734, pz, Blocks.STRIPPED_SPRUCE_LOG);
        }
        p.box(north ? x - 2 : x, 735, north ? z : z - 2,
                north ? x + 2 : x, 735, north ? z : z + 2, beam(north));
        p.put(x, 734, z, hangingLantern());
    }

    static BlockState hangingLantern() {
        return Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
    }

    static BlockState beam(boolean alongX) {
        return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
                .setValue(BlockStateProperties.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
    }
}

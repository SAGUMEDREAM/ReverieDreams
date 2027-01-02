package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Short, three-wide links only. The road junctions and the shrine gate are authored pavement. */
final class RopewayApproaches {
    private static final BlockState STONE = Blocks.STONE_BRICKS.defaultBlockState();

    private RopewayApproaches() {}

    static void village(CavePlan p) {
        // Descend from the sill to the existing half step at 6419,680,5101.
        for (int x = 6412; x <= 6418; x++) {
            // The flat EAST of each descending stair meets its low edge.
            int y = 683 - (x - 6411) / 2;
            for (int z = 5100; z <= 5102; z++) {
                pave(p, x, y, z, x % 2 == 0 && x < 6418 ? step(Direction.WEST) : STONE);
            }
        }
        for (int z : new int[]{5100, 5102}) pave(p, 6419, 680, z, Blocks.ANDESITE_SLAB.defaultBlockState());
        for (int z : new int[]{5099, 5103}) {
            for (int x = 6412; x <= 6417; x++) {
                int y = 683 - (x - 6412) / 2;
                p.box(x, y - 3, z, x, y, z, Blocks.STONE_BRICKS);
                p.put(x, y + 1, z, Blocks.POLISHED_ANDESITE_SLAB);
            }
            lantern(p, 6412, 683, z);
            lantern(p, 6417, 681, z);
        }
        // West gate, north verge. The waymark is outside the gate and bridge templates.
        post(p, 6770, 664, 5148, Direction.SOUTH, "foot", "village", "<----");
    }

    static void shrine(CavePlan p) {
        eastWalk(p);
        pilgrims(p);
        // Close the old path into the pit. The new route stays east of both moving cars.
        for (int x = 5608; x <= 5620; x++) {
            int z = 4856;
            p.box(x, 817, z, x, 819, z, Blocks.STONE_BRICKS);
            p.put(x, 820, z, Blocks.DARK_OAK_FENCE.defaultBlockState()
                    .setValue(BlockStateProperties.WEST, true).setValue(BlockStateProperties.EAST, true));
        }
        for (int z = 4854; z <= 4855; z++) {
            p.box(5618, 817, z, 5620, 818, z, Blocks.STONE_BRICKS);
            p.box(5618, 819, z, 5620, 822, z, Blocks.AIR);
        }
        // The displaced dirt/slab spur is now the outer gravel verge of the upper footway.
        for (int z = 4857; z <= 4862; z++) {
            int y = 820 + (z - 4857) / 3;
            for (int x = 5615 + z - 4857; x <= 5620; x++) {
                pave(p, x, y, z, Blocks.COARSE_DIRT.defaultBlockState());
            }
        }
        lantern(p, 5608, 819, 4856);
        lantern(p, 5620, 819, 4856);
    }

    private static void eastWalk(CavePlan p) {
        for (int z = 4831; z <= 4864; z++) {
            int y = 817 + (z >= 4839 ? 1 : 0) + (z >= 4852 ? 1 : 0)
                    + (z >= 4855 ? 1 : 0) + (z >= 4858 ? 1 : 0) + (z >= 4861 ? 1 : 0);
            boolean stair = z == 4839 || z == 4852 || z == 4855 || z == 4858 || z == 4861;
            for (int x = 5621; x <= 5623; x++) {
                pave(p, x, y, z, stair ? step(Direction.SOUTH) : STONE);
            }
        }
        // Join the old centreline at X5625 without disturbing its shoulder or foundation.
        for (int z = 4863; z <= 4865; z++) pave(p, 5624, 822, z, STONE);
        for (int x = 5621; x <= 5623; x++) pave(p, x, 822, 4865, STONE);
        for (int z : new int[]{4832, 4847, 4857, 4862}) {
            int y = z == 4832 ? 817 : z == 4847 ? 818 : z == 4857 ? 820 : 822;
            lantern(p, 5624, y, z);
        }
        post(p, 5625, 818, 4850, Direction.WEST, "approach", "shrine", "<----");
    }

    private static void pilgrims(CavePlan p) {
        // Travel outside the south edge of the shrine, then turn north beside its west gate.
        for (int z = 4810; z <= 4827; z++) {
            for (int x = 5570; x <= 5572; x++) pave(p, x, 813, z, STONE);
        }
        // Shift south on the flats, keeping a full three steps per riser.
        for (int x = 5573; x <= 5623; x++) {
            int y = x < 5597 ? 813 : x < 5601 ? 814 : x < 5605 ? 815 : x < 5610 ? 816 : 817;
            int first = x <= 5595 ? 4825 : x <= 5604 ? 4826 : x <= 5609 ? 4827 : 4828;
            int last = x < 5593 ? 4827 : x < 5602 ? 4828 : x < 5607 ? 4829 : 4830;
            boolean stair = x == 5597 || x == 5601 || x == 5605 || x == 5610;
            for (int z = first; z <= last; z++) {
                pave(p, x, y, z, stair ? step(Direction.EAST) : STONE);
            }
        }
        lantern(p, 5570, 813, 4828);
        lantern(p, 5581, 813, 4828);
        lantern(p, 5593, 813, 4829);
        lantern(p, 5604, 815, 4825);
        post(p, 5615, 816, 4826, Direction.SOUTH, "approach", "<----");
        post(p, 5568, 813, 4812, Direction.EAST, "foot", "direction", "<----");
    }

    private static void pave(CavePlan p, int x, int y, int z, BlockState top) {
        p.box(x, y - 3, z, x, y - 1, z, Blocks.STONE_BRICKS);
        p.put(x, y, z, top);
        p.box(x, y + 1, z, x, y + 4, z, Blocks.AIR);
    }

    private static BlockState step(Direction uphill) {
        return RopewayTerminals.facing(Blocks.POLISHED_ANDESITE_STAIRS, uphill);
    }

    private static void lantern(CavePlan p, int x, int y, int z) {
        p.box(x, y - 3, z, x, y, z, Blocks.STONE_BRICKS);
        p.put(x, y + 1, z, Blocks.CHISELED_STONE_BRICKS);
        p.put(x, y + 2, z, Blocks.LANTERN);
    }

    private static void post(CavePlan p, int x, int y, int z, Direction facing, String... rows) {
        p.box(x, y - 2, z, x, y + 1, z, Blocks.STONE_BRICKS);
        p.box(x, y + 2, z, x, y + 3, z, Blocks.STRIPPED_DARK_OAK_LOG);
        p.put(x, y + 4, z, Blocks.LANTERN);
        RopewayWorks.sign(p, x + facing.getStepX(), y + 2, z + facing.getStepZ(), facing, rows);
    }
}

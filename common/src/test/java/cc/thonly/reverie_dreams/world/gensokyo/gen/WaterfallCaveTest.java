package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The vanilla excavation before mod furniture and the greenhouse are installed. */
class WaterfallCaveTest {
    private static CavePlan plan;

    @BeforeAll static void bootstrap() throws Exception {
        GensokyoOreGenerationTest.bootstrap();
        plan = WaterfallCave.excavate();
    }

    @Test void approachStaysThreeBlocksWideThroughTheTurnAndHallEntrance() {
        walkable(5318, 4979, 5320, 5021);
        walkable(5321, 4979, 5352, 4981);
        for (int x : new int[]{5317, 5321}) {
            solid(x, 730, 5020);
            solid(x, 735, 5020);
            assertEquals(Blocks.LANTERN, state(x, 734, 5020).getBlock());
        }
        walkable(5317, 5020, 5317, 5022);
        clear(5317, 733, 5020);
    }

    @Test void vaultedHallKeepsTheSeatsAndTheWesternAisleClear() {
        walkable(5354, 4970, 5355, 4979);
        for (int x = 5358; x <= 5366; x++) {
            for (int z = 4970; z <= 4978; z++) {
                for (int y = 731; y <= 738; y++) clear(x, y, z);
                solid(x, 739, z);
            }
        }
        solid(5352, 738, 4974);
        solid(5376, 738, 4974);
    }

    @Test void branchThresholdsJoinTheMainPassageAndBothPlatforms() {
        walkable(5340, 4976, 5342, 4978);
        walkable(5347, 4982, 5349, 4983);
        walkable(5357, 4983, 5358, 4984);
        walkable(5371, 4963, 5372, 4967);
        walkable(5374, 4957, 5379, 4959);
    }

    @Test void observationWindowSealsThePlatformWithoutWritingIntoTheFalls() {
        for (int x = 5356; x <= 5361; x++) {
            for (int y = 731; y <= 735; y++) {
                assertEquals(Blocks.GLASS, state(x, y, 4990).getBlock(), new BlockPos(x, y, 4990).toString());
            }
            for (int y = 730; y <= 736; y++) {
                assertNull(plan.at(x, y, 4991), new BlockPos(x, y, 4991).toString());
            }
        }
    }

    @Test void boostersCoverAllThreeRuns() {
        for (int z : new int[]{4985, 4983}) booster(5359, z);
        for (int x : new int[]{5362, 5365, 5368, 5371}) booster(x, 4981);
        for (int z : new int[]{4979, 4975, 4971, 4967, 4963, 4959}) booster(5373, z);
    }

    private static void booster(int x, int z) {
        String where = new BlockPos(x, 731, z).toString();
        BlockState rail = state(x, 731, z);
        assertEquals(Blocks.POWERED_RAIL, rail.getBlock(), where);
        assertTrue(rail.getValue(PoweredRailBlock.POWERED), where);
        assertEquals(Blocks.REDSTONE_BLOCK, state(x, 730, z).getBlock(), where);
    }

    @Test void trackHasMatchingStraightRunsConnectedByTwoLevelBends() {
        assertEquals(new BlockPos(5359, 731, 4987), WaterfallRail.PLATFORM);
        for (int z = 4987; z >= 4982; z--) rail(5359, z, RailShape.NORTH_SOUTH);
        rail(5359, 4981, RailShape.SOUTH_EAST);
        for (int x = 5360; x <= 5372; x++) rail(x, 4981, RailShape.EAST_WEST);
        rail(5373, 4981, RailShape.NORTH_WEST);
        for (int z = 4980; z >= 4957; z--) rail(5373, z, RailShape.NORTH_SOUTH);
    }

    @Test void bothTerminalsWaitForTheirOwnButton() {
        terminal(5359, 4987, 4988);
        terminal(5373, 4957, 4956);
    }

    private static void terminal(int x, int z, int stopZ) {
        String where = new BlockPos(x, 731, z).toString();
        BlockState launch = state(x, 731, z);
        assertEquals(Blocks.POWERED_RAIL, launch.getBlock(), where);
        assertFalse(launch.getValue(PoweredRailBlock.POWERED), where);
        assertFalse(state(x, 730, z).is(Blocks.REDSTONE_BLOCK), where);
        // A regular rail breaks power propagation from the first always-on booster.
        assertEquals(Blocks.RAIL, state(x, 731, 2 * z - stopZ).getBlock(), where);
        solid(x, 731, stopZ);
        BlockState button = state(x, 732, stopZ);
        assertTrue(button.getBlock() instanceof ButtonBlock, where);
        assertEquals(AttachFace.FLOOR, button.getValue(BlockStateProperties.ATTACH_FACE), where);
        assertFalse(button.getValue(BlockStateProperties.POWERED), where);
    }

    private static void rail(int x, int z, RailShape expected) {
        solid(x, 730, z);
        clear(x, 732, z);
        clear(x, 733, z);
        String where = new BlockPos(x, 731, z).toString();
        BlockState rail = state(x, 731, z);
        if (rail.is(Blocks.POWERED_RAIL)) {
            assertEquals(expected, rail.getValue(PoweredRailBlock.SHAPE), where);
        } else {
            assertEquals(Blocks.RAIL, rail.getBlock(), where);
            assertEquals(expected, rail.getValue(RailBlock.SHAPE), where);
        }
    }

    private static void walkable(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                solid(x, 730, z);
                clear(x, 731, z);
                clear(x, 732, z);
            }
        }
    }

    private static void solid(int x, int y, int z) {
        var pos = new BlockPos(x, y, z);
        assertTrue(state(x, y, z).isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, pos), pos.toString());
    }

    private static void clear(int x, int y, int z) {
        assertTrue(state(x, y, z).isAir(), new BlockPos(x, y, z).toString());
    }

    private static BlockState state(int x, int y, int z) {
        BlockState block = plan.at(x, y, z);
        assertNotNull(block, new BlockPos(x, y, z).toString());
        return block;
    }
}

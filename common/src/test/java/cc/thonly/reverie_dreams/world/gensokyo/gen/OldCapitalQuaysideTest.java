package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrainTest.at;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrainTest.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OldCapitalQuaysideTest {
    private static GensokyoMapData streets;

    @BeforeAll static void setup() throws Exception {
        GensokyoOreGenerationTest.bootstrap();
        streets = map(640);
    }

    @Test void naturalHairballsStayOutOfTheUndergroundRoutesAndDistricts() {
        for (int sea : new int[]{640, 1024}) {
            for (var home : OldCapitalPopulation.HOMES) {
                assertTrue(GensokyoOldHellTerrain.excludesHairballs(
                        new BlockPos(home.x(), sea - 399, home.z()), sea), home.toString());
            }
            for (var p : GensokyoOldHellTerrain.DESCENT) {
                assertTrue(GensokyoOldHellTerrain.excludesHairballs(
                        new BlockPos(p.x(), sea + p.y() + 1, p.z()), sea), p.toString());
            }
            assertTrue(GensokyoOldHellTerrain.excludesHairballs(new BlockPos(3920, sea - 590, 7728), sea));
            assertFalse(GensokyoOldHellTerrain.excludesHairballs(new BlockPos(3718, sea, 7774), sea));
            assertFalse(GensokyoOldHellTerrain.excludesHairballs(new BlockPos(2200, sea - 399, 7774), sea));
        }
    }

    @Test void addressesHaveSolidFloorsAndClearance() {
        assertEquals(OldCapitalPopulation.HOMES.size(), OldCapitalPopulation.HOMES.stream().distinct().count());
        for (var home : OldCapitalPopulation.HOMES) checkPassage(home.x(), home.z());
    }

    @Test void threeWideWalkFromBridgeToBothThresholds() {
        for (int side = -1; side <= 1; side++) {
            for (int z = 7782; z <= 7795; z++) checkPassage(3740 + side, z);
            for (int x = 3717; x <= 3741; x++) checkPassage(x, 7782 + side);
            for (int z = 7773; z <= 7782; z++) {
                checkPassage(3718 + side, z);
                if (z >= 7774) checkPassage(3734 + side, z);
            }
        }
    }

    private static void checkPassage(int x, int z) {
        var spans = GensokyoOldHellTerrain.column(streets, x, z);
        String at = x + "," + z;
        assertTrue(at(spans, 240).isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE,
                BlockPos.ZERO), at);
        for (int y = 241; y <= 243; y++) assertTrue(at(spans, y).isAir(), at + " y=" + y);
    }

    @Test void quaysideFoundationsAndBellSupportAreContinuous() {
        var map = map(640);
        for (int x = 3710; x <= 3742; x++) for (int z = 7765; z <= 7788; z++) {
            var added = new ArrayList<GensokyoOldHellTerrain.Span>();
            OldCapitalQuayside.column(added, x, z, 240);
            if (added.isEmpty() || added.stream().noneMatch(s -> s.top() == 241)) continue;
            assertTrue(GensokyoOldCapitalLandscape.riverMargin(x, z) > 0);
            var spans = GensokyoOldHellTerrain.column(map, x, z);
            for (int y = 216; y <= 240; y++) assertFalse(at(spans, y).isAir(), x + "," + y + "," + z);
        }
        for (int x = 3726; x <= 3730; x++) checkPassage(x, 7773);
        var bell = GensokyoOldHellTerrain.column(map, 3734, 7773);
        assertTrue(at(bell, 243).is(Blocks.BELL));
        assertTrue(at(bell, 244).is(Blocks.DARK_OAK_PLANKS));
    }

    @Test void tablesRestOnTheFloorAndRoadEdgesBlendIntoTheBank() {
        for (int x : new int[]{3713, 3714, 3722, 3723}) {
            var spans = GensokyoOldHellTerrain.column(streets, x, 7773);
            assertTrue(at(spans, 241).is(Blocks.DARK_OAK_PLANKS));
            assertTrue(at(spans, 240).is(Blocks.SPRUCE_PLANKS));
        }
        for (int z = 7780; z <= 7788; z++) for (int x = 3743; x <= 3748; x++) {
            var spans = GensokyoOldHellTerrain.column(streets, x, z);
            // The existing east-west river walk centred on Z7789 meets the new lane here.
            assertEquals(z >= 7787, at(spans, 240).is(Blocks.STONE_BRICKS), x + "," + z);
            assertFalse(at(spans, 240 - (x - 3742)).isAir(), x + "," + z);
        }
        for (int x = 3727; x <= 3730; x++) for (int z = 7785; z <= 7786; z++)
            assertFalse(at(GensokyoOldHellTerrain.column(streets, x, z), 240 - (z - 7784)).isAir());
    }

    @Test void windCaveDripstoneJoinsActualTunnelRoof() {
        var map = map(640);
        int checked = 0;
        for (int z = 8536; z < 8620; z++) for (int x = 3418; x <= 3430; x++) {
            var spans = GensokyoOldHellTerrain.column(map, x, z);
            for (var span : spans) if (span.state().is(Blocks.DRIPSTONE_BLOCK)) {
                checked++;
                assertFalse(at(spans, span.top()).isAir(), x + "," + z);
            }
        }
        assertTrue(checked > 0);
    }
}

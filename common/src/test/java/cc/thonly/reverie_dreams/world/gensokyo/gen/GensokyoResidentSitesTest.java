package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoResidentSitesTest {
    @BeforeAll static void bootstrap() throws Exception { GensokyoOreGenerationTest.bootstrap(); }

    @Test void fiveStationsHaveGeneratedSupportAndClearanceAtBothSeaLevels() {
        var offsets = Map.of(
                "kisume", Map.entry(GensokyoResidentSites.WIND_CAVE, new BlockPos(-6, 0, 0)),
                "mizuhashi_parsee", Map.entry(GensokyoResidentSites.DEEP_ROAD_BRIDGE, new BlockPos(-26, 0, -2)),
                "kurodani_yamame", Map.entry(GensokyoResidentSites.DEEP_ROAD_BRIDGE, new BlockPos(23, 0, 2)),
                "toutetsu_yuuma", Map.entry(GensokyoResidentSites.BLOOD_POND_PIER, new BlockPos(-1, 0, 0)),
                "tenkajin_chiyari", Map.entry(GensokyoResidentSites.BLOOD_POND_PIER, new BlockPos(1, 0, 3)));
        for (int sea : new int[]{640, 1024}) {
            var map = GensokyoOldHellTerrainTest.map(sea);
            var occupied = new HashSet<BlockPos>();
            offsets.forEach((role, site) -> {
                var feet = GensokyoResidentSites.origin(map, site.getKey()).orElseThrow().offset(site.getValue());
                assertTrue(occupied.add(feet), "separate stations " + role);
                var column = GensokyoOldHellTerrain.column(map, feet.getX(), feet.getZ());
                var floor = GensokyoOldHellTerrainTest.at(column, feet.getY() - 1);
                assertFalse(floor.isAir(), "support " + role + " " + feet);
                assertTrue(floor.getFluidState().isEmpty(), "dry support " + role);
                assertFalse(floor.is(Blocks.MAGMA_BLOCK), "no magma " + role);
                assertTrue(floor.isCollisionShapeFullBlock(null, feet.below()), "full support " + role + " " + floor);
                assertTrue(GensokyoOldHellTerrainTest.at(column, feet.getY()).isAir(), "feet " + role + " " + feet);
                assertTrue(GensokyoOldHellTerrainTest.at(column, feet.getY() + 1).isAir(), "head " + role);
            });
        }
    }

    @Test void semanticLookupDoesNotCaptureOtherNamespacesOrTemplateAnchors() {
        var map = GensokyoOldHellTerrainTest.map(640);
        assertTrue(GensokyoResidentSites.origin(map, Identifier.parse("addon:old_hell/wind_cave")).isEmpty());
        assertTrue(GensokyoResidentSites.origin(map, Identifier.parse("reverie_dreams:chireiden")).isEmpty());
        assertTrue(GensokyoResidentSites.origin(map, Identifier.parse("reverie_dreams:old_hell/unknown")).isEmpty());
        var before = map.anchors();
        GensokyoResidentSites.origin(map, GensokyoResidentSites.WIND_CAVE);
        assertSame(before, map.anchors(), "lookup never modifies authored data");
    }
}

package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoForestType;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenbuWorkplacesTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static GensokyoMapData hillside(BlockPos water, BlockPos forest) {
        int width = 99, depth = 59, west = 10090, north = 2180;
        var heights = new short[width * depth];
        var biomes = new byte[heights.length];
        var surfaces = new short[heights.length];
        Arrays.fill(heights, (short) 697);
        if (water != null) surfaces[(water.getZ() - north) * width + water.getX() - west] = 1;
        if (forest != null) biomes[(forest.getZ() - north) * width + forest.getX() - west] = 1;
        return new GensokyoMapData(1, 63, Identifier.parse("reverie_dreams:gensokyo"), width, depth,
                west, north, 0, 1280, 640, 3, 0, new GensokyoMapData.Spawn(new BlockPos(10122, 694, 2228), 0, 0),
                List.of(GensokyoForestType.FOREST.biomeId(), GensokyoForestType.MAGIC_FOREST.biomeId()),
                List.of(Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.WATER.defaultBlockState()),
                heights, biomes, surfaces, List.of(), Map.of());
    }

    @Test
    void refusesWaterAndMagicForestEvenAtTheOuterEdge() {
        for (var point : List.of(new BlockPos(10115, 0, 2226), new BlockPos(10090, 0, 2180), new BlockPos(10188, 0, 2238))) {
            var bend = hillside(point, null);
            var forest = hillside(null, point);
            assertSame(bend, GenbuWorkplaces.resolve(bend));
            assertSame(forest, GenbuWorkplaces.resolve(forest));
        }
    }

    @Test
    void placesOneVillageAndGradesOnlyTheFourStalls() {
        var original = hillside(null, null);
        var village = GenbuWorkplaces.resolve(original);
        assertEquals(10, village.anchors().size());
        assertTrue(village.anchors().stream().allMatch(a -> a.pos().getX() >= 10100 && a.pos().getX() <= 10178
                && a.pos().getZ() >= 2190 && a.pos().getZ() <= 2228));
        assertSame(village, GenbuWorkplaces.resolve(village));
        assertEquals(697, original.heightAt(10113, 2221));
        assertEquals(693, village.heightAt(10113, 2221));
        assertEquals(693, village.heightAt(10113, 2226));
        assertEquals(697, village.heightAt(10113, 2227));
        int graded = 0;
        for (int x = 10090; x <= 10188; x++) {
            for (int z = 2180; z <= 2238; z++) {
                if (village.heightAt(x, z) != original.heightAt(x, z)) graded++;
            }
        }
        assertEquals(2 * 5 * 6 + 2 * 4 * 3, graded);
    }
}

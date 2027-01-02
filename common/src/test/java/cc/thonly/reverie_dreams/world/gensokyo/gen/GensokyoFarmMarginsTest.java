package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.BitSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoFarmMarginsTest {
    @Test void onlyStoneAndRedSandCanFillSmallSurveyGaps() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        assertTrue(GensokyoFarmMargins.isGapSurface(Blocks.STONE.defaultBlockState()));
        assertTrue(GensokyoFarmMargins.isGapSurface(Blocks.RED_SAND.defaultBlockState()));
        for (var preserved : List.of(
                Blocks.SAND, Blocks.RED_SANDSTONE, Blocks.GRAVEL, Blocks.DIRT_PATH, Blocks.WATER))
            assertFalse(GensokyoFarmMargins.isGapSurface(preserved.defaultBlockState()));
    }

    @Test void smallGapsAreEvaluatedAcrossChunksWithoutChangingTheSurvey() {
        int w = 32, i = 5 * w + 15;
        byte[] kinds = new byte[w * 12];
        short[] grades = new short[kinds.length];
        Arrays.fill(kinds, (byte) 5);
        Arrays.fill(grades, (short) 665);
        var margins = new GensokyoFarmMargins(w, kinds, grades);
        kinds[i] = kinds[i + 1] = kinds[i + w + 2] = 0;
        byte[] before = kinds.clone();
        var expected = new BitSet();
        expected.set(i);
        expected.set(i + 1);
        expected.set(i + w + 2);
        assertEquals(expected, margins.surfaceGaps(j -> 665));
        assertArrayEquals(before, kinds);
        assertTrue(margins.surfaceGaps(j -> j == i + 1 ? Short.MIN_VALUE : 665).isEmpty());
        assertTrue(margins.surfaceGaps(j -> 663).isEmpty());
        kinds[i + w + 3] = 0;
        assertTrue(margins.surfaceGaps(j -> 665).isEmpty(), "Keep a larger rock intact");
    }

    @Test void stoneCleanupLeavesInfrastructureAndSurveyEdgesAlone() {
        int w = 16, i = 6 * w + 6;
        byte[] kinds = new byte[w * 12];
        var margins = new GensokyoFarmMargins(w, kinds, new short[kinds.length]);
        Arrays.fill(kinds, (byte) 1);
        kinds[i] = kinds[i + 1] = 0;
        kinds[2 * w] = kinds[2 * w + 1] = 0;
        assertEquals(2, margins.surfaceGaps(j -> 0).cardinality());
        for (byte type : new byte[]{2, 3}) {
            kinds[i - 1] = kinds[i + 2] = type;
            assertTrue(margins.surfaceGaps(j -> 0).isEmpty());
        }
        kinds[i - 1] = kinds[i + 2] = 1;
        for (byte type : new byte[]{4, 6, 7}) {
            kinds[i + w] = type;
            assertTrue(margins.surfaceGaps(j -> 0).isEmpty());
        }
    }

    @Test void shadeIsLocalRepeatableAndNeverClipsTheNextChunk() {
        byte[] kinds = new byte[256];
        Arrays.fill(kinds, (byte) 5);
        var margins = new GensokyoFarmMargins(16, kinds, new short[256]);
        int count = 0;
        for (int bx = 8064; bx < 8320; bx += 16) {
            for (int bz = 5440; bz < 5696; bz += 16) {
                var tree = margins.select(bx, bz, 0);
                if (tree == null) continue;
                count++;
                assertEquals(tree, margins.select(bx, bz, 0));
                assertEquals(1, tree.y());
                for (var voxel : tree.shape().voxels()) {
                    var p = voxel.point();
                    assertEquals(bx, (tree.x() + p.x()) & ~15);
                    assertEquals(bz, (tree.z() + p.z()) & ~15);
                    if (p.x() != 0 || p.z() != 0) assertTrue(p.y() >= 2);
                }
            }
        }
        assertTrue(count > 0 && count < 256, "Expected both trees and glades");
    }

    @Test void aVergeNeedsAnUnbrokenLevelBypassAndClearHeadroom() {
        byte[] kinds = new byte[256];
        short[] heights = new short[256];
        var margins = new GensokyoFarmMargins(16, kinds, heights);
        Arrays.fill(kinds, (byte) 1);
        Arrays.fill(kinds, 8 * 16, 9 * 16, (byte) 5);
        Arrays.fill(kinds, 9 * 16, 10 * 16, (byte) 3);
        int planted = 0;
        for (int bx = 7296; bx < 8320; bx += 16) {
            var tree = margins.select(bx, 5376, 0);
            if (tree == null) continue;
            planted++;
            assertEquals(5384, tree.z());
            for (var v : tree.shape().voxels())
                if (v.point().z() != 0) assertTrue(v.point().y() >= 4);
            for (byte obstacle : new byte[]{0, 1, 2, 4, 6, 7}) {
                Arrays.fill(kinds, 9 * 16, 10 * 16, obstacle);
                assertNull(margins.select(bx, 5376, 0));
            }
            Arrays.fill(kinds, 9 * 16, 10 * 16, (byte) 3);
            Arrays.fill(heights, 9 * 16, 10 * 16, (short) 1);
            assertNull(margins.select(bx, 5376, 0));
            Arrays.fill(heights, (short) 0);
        }
        assertTrue(planted > 0, "Fixture must exercise a real verge tree");
    }
}

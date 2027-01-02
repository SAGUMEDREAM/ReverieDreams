package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoRiverbed.BankCover;
import cc.thonly.reverie_dreams.world.gensokyo.road.GensokyoRoadNetwork;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoRiverbankAccessTest {
    private static GensokyoMapData channel(int width, int bankRise) {
        return channel(width, bankRise, -64, 0);
    }

    private static GensokyoMapData channel(int width, int bankRise, int x0, int z0) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        short[] heights = new short[128 * 256], surfaces = new short[heights.length];
        for (int i = 0; i < heights.length; i++) {
            int x = i % 128 - 64;
            int fromWater = x < 0 ? -x : x - width + 1;
            heights[i] = (short) (70 + (fromWater <= 0 ? 0 : bankRise + (fromWater > 2 ? 1 : 0)));
            surfaces[i] = (short) (fromWater <= 0 ? 0 : fromWater <= 5 ? 1 : 2);
        }
        var roads = GensokyoRoadNetwork.EMPTY.with(List.of(new GensokyoRoadNetwork.Column(0, 128, 72, 73, 76)));
        return new GensokyoMapData(1, 1, Identifier.parse("test:river"), 128, 256, x0, z0, 0, 128, 63, 3, 0,
                null, List.of(), List.of(Blocks.WATER.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(),
                Blocks.GRASS_BLOCK.defaultBlockState()), heights, new byte[heights.length], surfaces, List.of(), Map.of(), roads);
    }

    @Test void bendsCrossTilesWithoutChangingTheSourceBlockingTheChannelOrCuttingTheBridge() {
        var source = channel(14, 0);
        var level = GensokyoRiverBends.apply(source);
        var reversed = GensokyoRiverBends.apply(source);
        var columns = reversed.columns();
        for (int z = 255; z >= 0; z--) columns.at(3, z);
        int cut = 0, fill = 0;
        for (int z = 0; z < 256; z++) {
            int wet = 0, transitions = 0;
            boolean previous = false;
            for (int x = -6; x < 20; x++) {
                var cell = columns.at(x, z);
                boolean water = cell.surface() == 0, original = x >= 0 && x < 14;
                assertEquals(original, source.surfaceIndexAt(x, z) == 0);
                assertEquals(cell.surface(), level.surfaceIndexAt(x, z));
                assertEquals(cell.height(), level.heightAt(x, z));
                assertTrue(Math.abs(cell.height() - source.heightAt(x, z)) <= 1);
                if ((Math.abs(z - 128) <= 3 && x < 5) || (x >= 3 && x < 11)) assertEquals(original, water);
                if (water != original) {
                    assertTrue((level.surfaceIndexAt(x, z - 1) == 0) == water
                            || (level.surfaceIndexAt(x, z + 1) == 0) == water, "Single-column spur");
                }
                if (water) {
                    assertEquals(70, cell.height());
                    wet++;
                }
                if (water != previous) transitions++;
                if (water && !original) cut++;
                if (!water && original) fill++;
                previous = water;
            }
            assertEquals(2, transitions);
            assertTrue(wet >= 8 && wet <= 20);
        }
        assertTrue(cut > 50 && fill > 50);
    }

    @Test void bendTapersBeforeEnteringTheFarmlandSurveyEvenFromOutsideItsWestEdge() {
        var source = channel(14, 0, 6336, 3800);
        var level = GensokyoRiverBends.apply(source);
        int changes = 0;
        for (int z = 3800; z < 4056; z++) for (int x = 6394; x < 6420; x++) {
            if (level.surfaceIndexAt(x, z) == source.surfaceIndexAt(x, z)
                    && level.heightAt(x, z) == source.heightAt(x, z)) continue;
            assertTrue(z < 3896);
            changes++;
        }
        assertTrue(changes > 0);
    }

    @Test void narrowCanalsAndCliffsRemainIntact() {
        for (var source : List.of(channel(8, 0), channel(18, 3))) {
            var result = GensokyoRiverBends.apply(source);
            assertArrayEquals(source.surfaces(), result.surfaces());
            assertArrayEquals(source.heights(), result.heights());
        }
    }

    @Test void narrowBanksAlternateBetweenGrassAndGravelInContinuousStretches() {
        GensokyoRiverbed.BankProfile strip = (x, z) -> x < 0 ? BankCover.WATER
                : x < 4 ? BankCover.GRAVEL : BankCover.SOIL;
        int grass = 0, transitions = 0;
        boolean previous = false;
        for (int z = 0; z < 512; z++) {
            boolean green = GensokyoRiverbed.stripCover(0, z, strip) == BankCover.SOIL;
            if (green) grass++;
            if (z > 0 && green != previous) transitions++;
            previous = green;
            for (int x = 1; x < 4; x++) {
                if (green) assertEquals(BankCover.SOIL, GensokyoRiverbed.stripCover(x, z, strip));
                green = GensokyoRiverbed.stripCover(x, z, strip) == BankCover.SOIL;
            }
        }
        assertTrue(grass > 50 && grass < 450);
        assertTrue(transitions > 5 && transitions < 70);
    }

    @Test void preserveWideBeachesAndDoNotReachAcrossWallsOrDryGround() {
        for (int z = 0; z < 96; z++) {
            for (int x = 0; x < 8; x++) {
                assertEquals(BankCover.OTHER, GensokyoRiverbed.stripCover(x, z, (u, v) -> u < 0 ? BankCover.WATER
                        : u < 8 ? BankCover.GRAVEL : BankCover.SOIL));
                if (x < 4 && x != 2)
                    assertEquals(BankCover.OTHER, GensokyoRiverbed.stripCover(x, z, (u, v) -> u < 0 ? BankCover.WATER
                            : u == 2 ? BankCover.OTHER : u < 4 ? BankCover.GRAVEL : BankCover.SOIL));
                assertEquals(BankCover.OTHER, GensokyoRiverbed.stripCover(x, z, (u, v) -> u < 4 ? BankCover.GRAVEL : BankCover.SOIL));
            }
        }
    }

    @Test void naturalCliffBanksKeepTheirDeepFoot() {
        GensokyoRiverbed.WaterMask halfPlane = (x, z) -> x >= 0;
        for (int z = -80; z <= 80; z++) {
            assertEquals(3, GensokyoRiverbed.depthAt(0, z, halfPlane, (x, bankZ) -> false));
            assertEquals(1, GensokyoRiverbed.depthAt(0, z, halfPlane, (x, bankZ) -> true));
        }
    }

    @Test void lowBayBlendsBackIntoDeepCliffWaterWithoutAnAbruptBedWall() {
        GensokyoRiverbed.WaterMask halfPlane = (x, z) -> x >= 0;
        GensokyoRiverbed.LowBank bay = (x, z) -> z >= 0;
        for (int x = 0; x < 8; x++) for (int z = -10; z < 10; z++) {
            int depth = GensokyoRiverbed.depthAt(x, z, halfPlane, bay);
            assertTrue(Math.abs(depth-GensokyoRiverbed.depthAt(x, z+1, halfPlane, bay)) <= 1);
        }
    }

    @Test void shorelineHasAnActualOneBlockWadingStep() {
        GensokyoRiverbed.WaterMask halfPlane = (x, z) -> x >= 0;
        for (int z = -80; z <= 80; z++) {
            assertEquals(1, GensokyoRiverbed.depthAt(0, z, halfPlane));
            assertEquals(2, GensokyoRiverbed.depthAt(1, z, halfPlane));
            assertEquals(3, GensokyoRiverbed.depthAt(2, z, halfPlane));
        }
    }

    @Test void diagonalLandAlsoProvidesTheShallowStep() {
        GensokyoRiverbed.WaterMask island = (x, z) -> x != 0 || z != 0;
        assertEquals(1, GensokyoRiverbed.depthAt(1, 1, island));
        assertEquals(2, GensokyoRiverbed.depthAt(2, 2, island));
    }

    @Test void interiorDepthAndMaterialAreUnaffectedByTheNewShoreRamp() {
        GensokyoRiverbed.WaterMask allWater = (x, z) -> true;
        for (int z = -100; z < 100; z += 3) for (int x = -100; x < 100; x += 3) {
            int interior = GensokyoRiverbed.depthAt(x, z);
            assertTrue(interior >= 3 && interior <= 8);
            assertEquals(interior, GensokyoRiverbed.depthAt(x, z, allWater));
        }
    }

    @Test void windingBanksAndNarrowChannelsHaveNoDeepVerticalLip() {
        GensokyoRiverbed.WaterMask river = (x, z) -> Math.abs(x - (int) Math.round(4*Math.sin(z/8.0))) <= 8;
        for (int z = -100; z <= 100; z++) for (int x = -13; x <= 13; x++) {
            if (!river.isWater(x, z)) continue;
            int depth = GensokyoRiverbed.depthAt(x, z, river);
            for (int[] move : new int[][]{{1, 0}, {0, 1}}) {
                if (river.isWater(x+move[0], z+move[1])) {
                    assertTrue(Math.abs(depth-GensokyoRiverbed.depthAt(x+move[0], z+move[1], river)) <= 1);
                }
            }
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                if (!river.isWater(x+dx, z+dz)) assertEquals(1, depth);
            }
        }
    }
}

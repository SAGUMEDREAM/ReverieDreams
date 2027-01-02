package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.Column;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.HEIGHT;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.LANDING;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.MEADOW;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.MIN_Y;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.Region;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.SEA;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.biomeAt;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.clearOfPlants;
import static cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.sample;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeavenTerrainTest {
    @Test
    void theLandingAndAscentRemainWalkableForAllSeeds() {
        for (long seed : new long[] {0L, Long.MIN_VALUE, 491337L}) {
            for (int x = -8; x <= 8; x++) {
                for (int z = -8; z <= 8; z++) {
                    assertDryGround(seed, x, z, LANDING);
                    assertTrue(clearOfPlants(x, z));
                }
            }
            for (int x = -4; x <= 4; x++) {
                int last = LANDING;
                for (int z = 0; z <= 146; z++) {
                    var here = sample(seed, x, z);
                    assertTrue(here.solid() && !here.wet());
                    assertTrue(here.floor() >= last && here.floor() <= last + 1);
                    if (z >= 96) assertEquals(MEADOW, here.floor());
                    last = here.floor();
                }
            }
            for (int x = -24; x <= 24; x++) {
                for (int z = 110; z <= 146; z++) assertDryGround(seed, x, z, MEADOW);
            }
            assertOutlook(seed, -40, 112);
            assertOutlook(seed, 40, 136);
        }
    }

    private static void assertDryGround(long seed, int x, int z, int floor) {
        var c = sample(seed, x, z);
        assertTrue(c.solid() && !c.wet());
        assertEquals(floor, c.floor());
    }

    private static void assertOutlook(long seed, int x, int z) {
        for (int u = -7; u <= 7; u++) {
            for (int v = -7; v <= 7; v++) {
                assertDryGround(seed, x + u, z + v, MEADOW);
                assertTrue(clearOfPlants(x + u, z + v));
            }
        }
        for (int v = -2; v <= 2; v++) {
            int last = MEADOW;
            for (int u = 24; u <= 40; u++) {
                var c = sample(seed, Integer.signum(x) * u, z + v);
                assertTrue(c.solid() && !c.wet());
                assertTrue(Math.abs(c.floor() - last) <= 1);
                last = c.floor();
            }
        }
    }

    @Test
    void theCloudDeckClearsAboveTheSpurAndCragsStayDetached() {
        for (long seed : new long[] {0, -1234, 6101483022947492702L}) {
            var spur = sample(seed, 0, 33);
            assertEquals(Region.CLOUD_SEA, biomeAt(spur, 117));
            assertEquals(Region.FLOATING_ROCKS, biomeAt(spur, 180));
            assertFalse(sample(seed, -22, 0).solid());
            assertTrue(sample(seed, 80, 4).solid());
            for (int x = 50; x <= 110; x++) {
                for (int z = -20; z <= 28; z++) {
                    double r = Math.hypot((x - 80) / 17.0, (z - 4) / 14.0);
                    if (r >= 1.1 && r <= 1.6) assertFalse(sample(seed, x, z).solid());
                }
            }
        }
    }

    @Test
    void waterNeverMeetsOpenSkyOrAnUndercutInTheBank() {
        for (long seed : new long[] {0, -1234, 491337}) {
            assertEquals(Region.MIRROR_LAKE, sample(seed, 72, 150).region());
            // Both sides of the landing, the full inner lake and the first seeded shelves.
            for (int x = -224; x <= 224; x++) {
                for (int z = -240; z <= 288; z++) {
                    var c = sample(seed, x, z);
                    if (!c.wet()) continue;
                    assertEquals(SEA, c.surface());
                    assertBank(c, sample(seed, x + 1, z));
                    assertBank(c, sample(seed, x - 1, z));
                    assertBank(c, sample(seed, x, z + 1));
                    assertBank(c, sample(seed, x, z - 1));
                }
            }
        }
    }

    private static void assertBank(Column water, Column neighbour) {
        assertTrue(neighbour.surface() >= water.surface() && neighbour.bottom() <= water.floor() + 1,
                () -> "Unsealed bank between " + water + " and " + neighbour);
    }

    @Test
    void islandsHaveRealUndersidesAndTheWildernessVariesBySeed() {
        var regions = EnumSet.noneOf(Region.class);
        int gaps = 0;
        int changed = 0;
        for (int x = -4096; x <= 4096; x += 37) {
            for (int z = -4096; z <= 4096; z += 41) {
                var c = sample(91, x, z);
                assertEquals(c, sample(91, x, z));
                if (!c.equals(sample(92, x, z))) changed++;
                if (!c.solid()) {
                    assertEquals(MIN_Y - 1, c.surface());
                    assertFalse(c.wet());
                    gaps++;
                } else {
                    assertTrue(c.bottom() > 16 && c.bottom() < c.floor());
                    assertTrue(c.surface() + 20 < MIN_Y + HEIGHT);
                    regions.add(c.region());
                }
            }
        }
        assertTrue(gaps > 5000);
        assertTrue(changed > 20000);
        assertEquals(Region.CLOUD_SEA, sample(91, 0, 0).region());
        assertEquals(Region.FLOWER_MEADOW, sample(91, 0, 128).region());
        assertEquals(Region.PEACH_GROVE, sample(91, -60, 128).region());
        assertEquals(Region.PEAKS, sample(91, 26, 218).region());
        assertEquals(EnumSet.allOf(Region.class), regions);
    }
}

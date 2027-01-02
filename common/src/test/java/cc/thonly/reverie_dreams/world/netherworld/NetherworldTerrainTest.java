package cc.thonly.reverie_dreams.world.netherworld;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.CORE_RADIUS;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.Column;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.GARDEN;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.HEIGHT;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.LANDING;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.MIN_Y;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.Region;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.distance;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.sample;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetherworldTerrainTest {
    @Test
    void wholeGardenAndEveryStairLandingAreSeedIndependent() {
        for (int x = -160; x <= 160; x++) {
            for (int z = -242; z <= 326; z++) {
                if (distance(x, z) > CORE_RADIUS) continue;
                var c = sample(0, x, z);
                assertEquals(c, sample(Long.MIN_VALUE, x, z));
                assertEquals(Region.CHERRY, c.region());
                assertFalse(c.wet());
                if (Math.abs(x) <= 94 && z >= -164 && z <= 144) assertEquals(GARDEN, c.floor());
            }
        }
        for (int x = -11; x <= 11; x++) {
            int floor = LANDING;
            for (int z = 274; z >= 136; z--) {
                if (z >= 156 && z <= 247 && (247 - z) % 12 < 8) floor++;
                assertEquals(floor, sample(1, x, z).floor());
            }
            assertEquals(GARDEN, floor);
        }
    }

    @Test
    void rootBandProtectsEveryCrownReachingTheEstate() {
        // Tree centres jitter by at most three blocks on each axis. Crown offsets are bounded
        // by eight blocks on each axis, including diagonals. Check the full 12-block collar.
        for (int x = -172; x <= 172; x++) {
            for (int z = -254; z <= 338; z++) {
                double d = distance(x, z);
                if (d <= CORE_RADIUS || d > CORE_RADIUS + 12) continue;
                for (long seed : new long[]{3, -17, 9127, Long.MIN_VALUE}) {
                    assertEquals(sample(0, x, z), sample(seed, x, z));
                }
            }
        }
    }

    @Test
    void bothShoresContainWaterAndTheBlendHasNoCliffAtItsBoundary() {
        for (long seed : new long[]{0, -1, 491337}) {
            for (int x = -274; x <= 274; x++) {
                for (int z = -356; z <= 440; z++) {
                    if (distance(x, z) < CORE_RADIUS - 2) continue;
                    Column a = sample(seed, x, z);
                    checkSeam(a, sample(seed, x + 1, z));
                    checkSeam(a, sample(seed, x, z + 1));
                }
            }
        }
    }

    private static void checkSeam(Column a, Column b) {
        if (a.wet()) assertTrue(b.surface() >= a.surface());
        if (b.wet()) assertTrue(a.surface() >= b.surface());
        assertTrue(Math.abs(a.floor() - b.floor()) <= 5);
    }

    @Test
    void allEightRegionsVaryOutsideAndHaveRoomForTreeCrowns() {
        var regions = EnumSet.noneOf(Region.class);
        int changed = 0;
        for (int x = -4096; x <= 4096; x += 37) {
            for (int z = -4096; z <= 4096; z += 37) {
                Column a = sample(91, x, z);
                regions.add(a.region());
                assertTrue(a.floor() > MIN_Y + 4 && a.surface() + 28 < HEIGHT);
                if (!sample(92, x, z).equals(a)) changed++;
                assertEquals(a, sample(91, x, z));
            }
        }
        assertEquals(EnumSet.allOf(Region.class), regions);
        assertTrue(changed > 40000);
    }
}

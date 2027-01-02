package cc.thonly.reverie_dreams.client.moon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoonSkyProfileTest {
    @Test void uniformRegionsKeepTheirOwnAppearanceAtNegativeAndPositiveCoordinates() {
        for (double x : new double[]{-10001.25, -48, -16, -0.1, 0, 15.999, 12345.5}) {
            assertEquals(0, MoonSkyProfile.seaWeight(x, -x, (sx, sz) -> 0), 0.000001);
            assertEquals(1, MoonSkyProfile.seaWeight(x, -x, (sx, sz) -> 1), 0.000001);
        }
    }

    @Test void walkingAcrossCoastAndSampleGridDoesNotPop() {
        float previous = 0;
        for (double x = -64; x <= 64; x += 0.1) {
            float sea = MoonSkyProfile.seaWeight(x, 3.5, (sx, sz) -> sx >= 0 ? 1 : 0);
            assertTrue(sea >= previous - 0.000001 && sea <= 1);
            assertTrue(sea - previous < 0.004, "Coast transition popped at " + x);
            previous = sea;
        }
        assertEquals(1, previous, 0.000001);
        for (double edge : new double[]{-32, -16, 0, 16, 32}) {
            assertEquals(MoonSkyProfile.seaWeight(edge - 0.0001, 0, (x, z) -> x >= 0 ? 1 : 0),
                    MoonSkyProfile.seaWeight(edge + 0.0001, 0, (x, z) -> x >= 0 ? 1 : 0), 0.00001);
        }
    }

    @Test void seaRetainsStarsAndBothBodiesStayAboveHorizon() {
        assertTrue(MoonSkyProfile.starBrightness(1) > 0);
        assertTrue(MoonSkyProfile.starBrightness(0) > MoonSkyProfile.starBrightness(1));
        assertTrue(MoonSkyProfile.EARTH_ALTITUDE > Math.toDegrees(Math.atan(MoonSkyProfile.EARTH_RADIUS / 100)));
        assertTrue(MoonSkyProfile.SUN_ALTITUDE > Math.toDegrees(Math.atan(MoonSkyProfile.SUN_RADIUS / 100)));
    }
}

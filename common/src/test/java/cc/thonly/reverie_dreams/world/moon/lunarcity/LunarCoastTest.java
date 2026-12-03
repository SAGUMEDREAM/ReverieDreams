package cc.thonly.reverie_dreams.world.moon.lunarcity;

import static org.junit.jupiter.api.Assertions.*;

import cc.thonly.reverie_dreams.world.moon.MoonTerrain;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LunarCoastTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void reservedSitesKeepOldWetBasinsIceAndRuinFootprints() {
        var ruins = new RandomSpreadStructurePlacement(50, 40, RandomSpreadType.LINEAR, 123456789);
        for (long seed : new long[] {62817, 314159, -74123}) {
            long start = System.nanoTime();
            var coast = LunarCoast.select(seed, ruins);
            assertNotNull(coast);
            var city = new LunarCity(coast);
            System.out.printf(
                    "lunar seed=%d site=(%d,%d) turns=%d plan=%.1fms ravine=%s%n",
                    seed,
                    coast.x(),
                    coast.z(),
                    coast.turns(),
                    (System.nanoTime() - start) / 1e6,
                    city.crossing());
            int wet = 0;
            for (int u = -1552; u <= 352; u += 12) {
                for (int v = -940; v <= 940; v += 12) {
                    int x = coast.worldX(u, v), z = coast.worldZ(u, v);
                    assertEquals(u, coast.localX(x, z));
                    assertEquals(v, coast.localZ(x, z));
                    var sample = MoonTerrain.sample(seed, x, z);
                    int natural = sample.floor(48, 1);
                    if (sample.seaWeight() > 0 || sample.iceWeight() > 0.015)
                        assertEquals(natural, coast.floor(x, z, natural, sample, 1));
                    if (coast.ocean(x, z, sample)) wet++;
                }
            }
            assertTrue(wet > 1200);
            for (int i = 0; i < coast.ruinX().length; i++) {
                int x = coast.ruinX()[i], z = coast.ruinZ()[i];
                var sample = MoonTerrain.sample(seed, x, z);
                assertEquals(36, coast.floor(x, z, 36, sample, 1));
            }
        }
    }
}

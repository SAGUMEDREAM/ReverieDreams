package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RopewayPathTest {
    @Test void endpointsMatchDoorsAndExistingChainPairs() {
        for (int lane = 0; lane < 2; lane++) {
            var path = RopewayPath.of(lane);
            assertEquals(684, path.floor(-1).y, 1e-8);
            assertEquals(new Vec3(lane == 0 ? 5615.5 : 5611.5, 819, 4848.5), path.floor(path.length() + 1));
            assertEquals(180, Math.abs(path.yaw(path.length())), .001);
            assertEquals(4, RopewayPath.towers().size());
            assertEquals(0.15, path.speed(path.bendStart()), 1e-8);
            assertTrue(path.length() > 860 && path.length() < 895);
        }
        assertThrows(IllegalArgumentException.class, () -> RopewayPath.of(2));
    }

    @Test void guideIsTangentToBothTracksAndKeepsSeparation() {
        var east = RopewayPath.of(0);
        var west = RopewayPath.of(1);
        assertTrue(west.length() > east.length() + 5);
        for (int i = 0; i <= 100; i++) {
            Vec3 a = east.cable(east.bendStart() + (east.bendEnd() - east.bendStart()) * i / 100);
            Vec3 b = west.cable(west.bendStart() + (west.bendEnd() - west.bendStart()) * i / 100);
            assertEquals(4, a.distanceTo(b), .003);
        }
    }

    @Test void bothTracksHaveContinuousMileageAndLocalizedTreeProtection() {
        for (int lane = 0; lane < 2; lane++) {
            var path = RopewayPath.of(lane);
            for (double d = 0; d < path.length(); d += .25) {
                Vec3 p = path.floor(d);
                assertTrue(RopewayClearance.corridor(BlockPos.containing(p)));
                assertTrue(RopewayClearance.corridor(BlockPos.containing(path.cable(d))));
                assertFalse(RopewayClearance.corridor(BlockPos.containing(p).below(15)));
                assertTrue(Math.abs(path.yaw(d) - path.yaw(Math.min(d + .25, path.length()))) < 2);
                double step = p.distanceTo(path.floor(d + .25));
                assertTrue(step <= .25001 && step >= Math.min(path.length() - d, .25) * .97);
            }
        }
        assertFalse(RopewayClearance.corridor(new BlockPos(5613, 820, 4840)));
    }
}

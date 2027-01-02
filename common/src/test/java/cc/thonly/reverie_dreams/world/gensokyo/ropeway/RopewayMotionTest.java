package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RopewayMotionTest {
    @Test
    void bothLanesReachBothStopsWithoutExceedingLocalSpeed() {
        for (int lane = 0; lane < 2; lane++) {
            var path = RopewayPath.of(lane);
            for (boolean upper : new boolean[]{true, false}) {
                var motion = new RopewayMotion(path, upper);
                int estimate = motion.secondsLeft();
                int ticks = 0;
                double lastStep = 0;
                while (motion.remaining() > 0 && ticks < 3000) {
                    double before = motion.distance();
                    double step = motion.step(motion.remaining());
                    assertTrue(step > 0 && step <= path.speed(before));
                    assertTrue(step <= lastStep + .003501);
                    motion.advance(step);
                    assertEquals(upper ? before - step : before + step, motion.distance(), 1e-9);
                    assertTrue(step <= path.speed(motion.distance()) + .0001);
                    ticks++;
                    lastStep = step;
                }
                assertEquals(upper ? 0 : path.length(), motion.distance(), 0);
                assertEquals(0, motion.step(100));
                assertTrue(lastStep < .005);
                assertTrue(Math.abs(ticks / 20.0 - estimate) < 2);
                assertTrue(ticks > 1600 && ticks < 2400);
            }
        }
    }

    @Test
    void brakesBeforeObstructionAndRestartsFromRest() {
        for (boolean upper : new boolean[]{true, false}) {
            var motion = new RopewayMotion(RopewayPath.of(0), upper);
            for (int i = 0; i < 500; i++) motion.advance(motion.step(motion.remaining()));
            double clear = motion.brakingDistance() + 3;
            double stop = motion.ahead(clear);
            for (int i = 0; i < 300 && clear > 0; i++) {
                double step = motion.step(clear);
                assertTrue(step <= clear);
                motion.advance(step);
                clear -= step;
            }
            assertEquals(stop, motion.distance(), 1e-8);
            assertEquals(0, motion.step(0));
            motion.brake();
            assertEquals(.0035, motion.step(motion.remaining()), 1e-9);
        }
    }

    @Test
    void fullSuspendedCabinAndSeatCentersFitTheSweep() {
        for (int lane = 0; lane < 2; lane++) {
            var path = RopewayPath.of(lane);
            for (double s = 0; s <= path.length(); s += .5) {
                var center = path.floor(s);
                var bounds = path.bounds(s);
                assertEquals(center.y - .125, bounds.minY, 1e-8);
                assertEquals(center.y + 5, bounds.maxY, 1e-8);
                assertTrue(bounds.getXsize() >= 2.59 && bounds.getZsize() >= 2.59);
                assertTrue(bounds.contains(center.x + .60, center.y - .10, center.z + .75));
                assertTrue(bounds.contains(center.x - .60, center.y + 2.18, center.z - .75));
            }
        }
    }
}

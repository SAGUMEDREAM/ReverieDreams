package cc.thonly.reverie_dreams.entity.misc;

import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuMath;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DanmakuVisualDirectionTest {
    private static final double EPSILON = 1.0E-5;

    @Test
    void followsActualVelocityInEveryWorldDirection() {
        for (Vec3 velocity : new Vec3[]{new Vec3(1, 0, 0), new Vec3(-1, 0, 0), new Vec3(0, 1, 0),
                new Vec3(0, -1, 0), new Vec3(0, 0, 1), new Vec3(0, 0, -1), new Vec3(1, -2, 3)}) {
            assertDirection(velocity.normalize(), new DanmakuVisualDirection(velocity).direction(0.5f));
        }
    }

    @Test
    void redirectIsInterpolatedAcrossFramesInsteadOfJumpingAtTheTick() {
        var direction = new DanmakuVisualDirection(new Vec3(0, 0, 1));
        direction.sample(new Vec3(1, 0, 0));
        assertDirection(new Vec3(0, 0, 1), direction.direction(0));
        assertDirection(new Vec3(1, 0, 1).normalize(), direction.direction(0.5f));
        assertDirection(new Vec3(1, 0, 0), direction.direction(1));
    }

    @Test
    void crossingTheYawSeamTakesTheShortTurn() {
        var direction = new DanmakuVisualDirection(DanmakuMath.direction(0, 179));
        direction.sample(DanmakuMath.direction(0, -179));
        assertDirection(new Vec3(0, 0, -1), direction.direction(0.5f));
    }

    @Test
    void reversalStaysFiniteAndKeepsUnitLengthThroughout() {
        var direction = new DanmakuVisualDirection(new Vec3(1, 0, 0));
        direction.sample(new Vec3(-1, 0, 0));
        for (int frame = 0; frame <= 16; frame++) {
            Vec3 sampled = direction.direction(frame / 16f);
            assertTrue(Double.isFinite(sampled.x) && Double.isFinite(sampled.y) && Double.isFinite(sampled.z));
            assertEquals(1, sampled.length(), EPSILON);
        }
        assertDirection(new Vec3(-1, 0, 0), direction.direction(1));
    }

    @Test
    void freezeRetainsHeadingAndResumesTowardsTheNewVelocity() {
        var direction = new DanmakuVisualDirection(new Vec3(1, 1, 0));
        direction.sample(Vec3.ZERO);
        assertDirection(new Vec3(1, 1, 0).normalize(), direction.direction(1));
        direction.sample(new Vec3(-1, 0, 0));
        assertDirection(new Vec3(1, 1, 0).normalize(), direction.direction(0));
        assertDirection(new Vec3(-1, 0, 0), direction.direction(1));
    }

    @Test
    void screenHeadingTracksCameraProjectionForHorizontalAndVerticalShots() {
        var camera = new Quaternionf().rotateY(0.8f).rotateX(-0.3f);
        for (Vec3 velocity : new Vec3[]{new Vec3(1, 0, 0), new Vec3(-1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, -1, 0)}) {
            var direction = new DanmakuVisualDirection(velocity);
            float angle = direction.rotation(camera, 1);
            var screen = camera.transformInverse(velocity.toVector3f());
            double length = Math.hypot(screen.x, screen.y);
            assertEquals(screen.x / length, -Math.sin(angle), EPSILON);
            assertEquals(screen.y / length, Math.cos(angle), EPSILON);
        }
    }

    @Test
    void endOnShotKeepsItsPreviousScreenHeading() {
        var direction = new DanmakuVisualDirection(new Vec3(1, 0, 0));
        var camera = new Quaternionf();
        float previous = direction.rotation(camera, 1);
        direction.sample(new Vec3(0, 0, 1));
        assertEquals(previous, direction.rotation(camera, 1), EPSILON);
        assertEquals(previous, direction.rotation(camera, 0.5f), EPSILON);
    }

    @Test
    void screenRotationStaysContinuousAcrossReversalsAndNearEndOnTurns() {
        for (double depth : new double[]{0, 10}) {
            var direction = new DanmakuVisualDirection(new Vec3(1, 0, depth));
            var camera = new Quaternionf();
            direction.sample(new Vec3(-1, 0, depth));
            float previous = direction.rotation(camera, 0);
            for (int frame = 1; frame <= 32; frame++) {
                float angle = direction.rotation(camera, frame / 32f);
                float step = Mth.wrapDegrees((float) Math.toDegrees(angle - previous));
                assertEquals(180.0 / 32, Math.abs(step), 1.0E-3);
                previous = angle;
            }
            assertEquals(1, -Math.sin(direction.rotation(camera, 0)), EPSILON);
            assertEquals(-1, -Math.sin(direction.rotation(camera, 1)), EPSILON);
        }
    }

    @Test
    void leavingEndOnViewDoesNotDependOnTheNumberOfRenderedFrames() {
        var camera = new Quaternionf();
        var direction = new DanmakuVisualDirection(new Vec3(0, 0, 1));
        direction.sample(new Vec3(1, 0, 0));
        float halfway = direction.rotation(camera, 0.5f);
        direction.rotation(camera, 0.1f);
        direction.rotation(camera, 0.3f);
        assertEquals(halfway, direction.rotation(camera, 0.5f), EPSILON);
    }

    @Test
    void textureTipPointsAlongTheWorldFlightDirectionAtEveryAimAngle() {
        for (float pitch : new float[]{-89, -45, 0, 45, 89}) {
            for (int yaw = 0; yaw < 360; yaw++) {
                Vec3 velocity = DanmakuMath.direction(pitch, yaw);
                var direction = new DanmakuVisualDirection(velocity);
                assertDirection(velocity, new Vec3(direction.orientation(1).transform(new Vector3f(0, 1, 0))));
            }
        }
    }

    @Test
    void oneDegreeAimChangesRotateTheWholeArrowByOneDegree() {
        for (float pitch : new float[]{-89, -45, 0, 45, 89}) {
            Quaternionf previous = new DanmakuVisualDirection(DanmakuMath.direction(pitch, -180)).orientation(1);
            for (int yaw = -179; yaw <= 180; yaw++) {
                Quaternionf current = new DanmakuVisualDirection(DanmakuMath.direction(pitch, yaw)).orientation(1);
                double angle = 2 * Math.acos(Math.clamp(Math.abs(previous.dot(current)), 0, 1));
                assertEquals(1, Math.toDegrees(angle), 0.01);
                previous = current;
            }
        }
    }

    @Test
    void worldOrientationKeepsTheTipOnTheInterpolatedRedirectAndFreezeHeading() {
        var direction = new DanmakuVisualDirection(new Vec3(1, 1, 0));
        direction.sample(Vec3.ZERO);
        assertDirection(new Vec3(1, 1, 0).normalize(), new Vec3(direction.orientation(1).transform(new Vector3f(0, 1, 0))));
        direction.sample(new Vec3(-1, 0, 1));
        for (int frame = 0; frame <= 32; frame++) {
            float partial = frame / 32f;
            assertDirection(direction.direction(partial), new Vec3(direction.orientation(partial).transform(new Vector3f(0, 1, 0))));
        }
    }

    private static void assertDirection(Vec3 expected, Vec3 actual) {
        assertEquals(expected.x, actual.x, EPSILON);
        assertEquals(expected.y, actual.y, EPSILON);
        assertEquals(expected.z, actual.z, EPSILON);
    }
}

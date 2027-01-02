package cc.thonly.reverie_dreams.polymer.entity;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuMath;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LaserImplTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void fixedBeamCoversOriginToTipForHorizontalVerticalAndObliqueDirections() {
        for (var angles : new float[][]{{0, 0}, {0, 180}, {-90, 45}, {90, 135}, {32, 45}}) {
            var direction = DanmakuMath.direction(angles[0], angles[1]);
            var transform = LaserImpl.transform(angles[0], angles[1], 22, 0.5f, true, false);
            var tail = point(transform, new Vector3f(0, -0.5f, 0));
            var tip = point(transform, new Vector3f(0, 0.5f, 0));
            assertEquals(0, tail.length(), 0.00001);
            assertEquals(0, tip.distance(direction.toVector3f().mul(22)), 0.00001);
            assertEquals(0.5f, transform.scale().x * 6 / 16, 0.00001);
        }
    }

    @Test void warningIsThinAndMovingSpriteUsesItsHorizontalAxis() {
        var warning = LaserImpl.transform(0, 0, 22, 0.5f, false, false);
        assertEquals(0.11f, warning.scale().x * 6 / 16, 0.00001);
        var moving = LaserImpl.transform(0, -90, 8, 0.4f, true, true);
        assertEquals(0, point(moving, new Vector3f(-0.5f, 0, 0)).length(), 0.00001);
        assertEquals(0, point(moving, new Vector3f(0.5f, 0, 0)).distance(new Vector3f(8, 0, 0)), 0.00001);
    }

    @Test void obliqueSquareSectionKeepsTheNativeCollisionBasis() {
        for (var angles : new float[][]{{0, 45}, {35, 67}, {-90, 123}}) {
            var transform = LaserImpl.transform(angles[0], angles[1], 22, 0.5f, true, false);
            var right = new Vector3f((float) Math.cos(Math.toRadians(angles[1])), 0,
                    (float) Math.sin(Math.toRadians(angles[1])));
            assertEquals(0, new Vector3f(1, 0, 0).rotate(transform.rotation()).distance(right), 0.00001);
        }
    }

    private static Vector3f point(LaserImpl.BeamTransform transform, Vector3f point) {
        return point.mul(transform.scale()).rotate(transform.rotation()).add(transform.translation());
    }

}

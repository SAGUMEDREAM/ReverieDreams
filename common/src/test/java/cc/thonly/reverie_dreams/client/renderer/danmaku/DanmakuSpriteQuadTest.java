package cc.thonly.reverie_dreams.client.renderer.danmaku;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DanmakuSpriteQuadTest {
    private static OrbSpriteCache.Face face(boolean dyed, float normalZ) {
        return new OrbSpriteCache.Face(new float[]{
                1, 1, 0, .2f, .4f,
                0, 1, 0, .2f, .8f,
                0, 0, 0, .6f, .8f,
                1, 0, 0, .6f, .4f
        }, dyed, 0, 0, normalZ, null);
    }

    @Test void packedQuadReconstructsTheOriginalTransformedVerticesAndUvs() {
        var source = face(true, -1);
        var quad = DanmakuSpriteQuad.capture(source, true);
        assertNotNull(quad);
        var pose = new Matrix4f().translation(17, -3, 11).rotateXYZ(.2f, 1.1f, -.7f).scale(.85f);
        var data = ByteBuffer.allocate(DanmakuSpriteQuad.STRIDE).order(ByteOrder.nativeOrder());
        quad.write(data, pose, 0xff19a7cd, 0x00f000a0);
        assertEquals(80, data.position());
        Vector3f origin = vector(data, 0), u = vector(data, 12), v = vector(data, 24);
        int[] strip = {0, 1, 3, 2};
        for (int i = 0; i < 4; i++) {
            int at = strip[i] * 5;
            var expected = pose.transformPosition(source.vertices()[at], source.vertices()[at + 1], source.vertices()[at + 2], new Vector3f());
            var actual = new Vector3f(origin).fma(i & 1, u).fma(i >> 1, v);
            assertEquals(expected.x, actual.x, .00001f);
            assertEquals(expected.y, actual.y, .00001f);
            assertEquals(expected.z, actual.z, .00001f);
            assertEquals(source.vertices()[at + 3], data.getFloat(36 + strip[i] * 8));
            assertEquals(source.vertices()[at + 4], data.getFloat(40 + strip[i] * 8));
        }
        assertEquals(0xff19a7cd, data.getInt(68));
        assertEquals(0x00f000a0, data.getInt(72));
        assertEquals(3, data.getInt(76));
        var normal = new Vector3f(u).cross(v).normalize().negate();
        var expectedNormal = pose.transformDirection(0, 0, -1, new Vector3f()).normalize();
        assertTrue(normal.dot(expectedNormal) > .99999f);
    }

    @Test void baseLayerStaysWhiteAndCutoutFlagsDoNotBecomeTranslucent() {
        var data = ByteBuffer.allocate(80).order(ByteOrder.nativeOrder());
        DanmakuSpriteQuad.capture(face(false, -1), false).write(data, new Matrix4f(), 0xff00ff00, 0);
        assertEquals(-1, data.getInt(68));
        assertEquals(2, data.getInt(76));
    }

    @Test void feedbackPreservesOpacityAndExistingNormalFlags() {
        var data = ByteBuffer.allocate(80).order(ByteOrder.nativeOrder());
        DanmakuSpriteQuad.capture(face(false, -1), true).write(data, new Matrix4f(), 0x99ffffff, 0, 12);
        assertEquals(0x99ffffff, data.getInt(68));
        assertEquals(15, data.getInt(76));
    }

    @Test void extrusionAndNonAffineFacesStayOnTheExistingRenderer() {
        assertNull(DanmakuSpriteQuad.capture(face(false, 1), false));
        var warped = face(false, -1);
        warped.vertices()[10] += .25f;
        assertNull(DanmakuSpriteQuad.capture(warped, false));
        var empty = face(false, -1);
        Arrays.fill(empty.vertices(), 0);
        assertNull(DanmakuSpriteQuad.capture(empty, false));
    }

    @Test void tangentViewsRetainTheOriginalExtrusionWhileFrontAndBackUseSprites() {
        var quad = DanmakuSpriteQuad.capture(face(false, -1), false);
        assertTrue(quad.edgeOn(new Matrix4f().translation(10, 0, 0)));
        assertFalse(quad.edgeOn(new Matrix4f().translation(0, 0, 10)));
        assertFalse(quad.edgeOn(new Matrix4f().translation(0, 0, -10)));
        assertFalse(quad.edgeOn(new Matrix4f().translation(0, 10, 0).rotateX((float)Math.PI / 2)));
    }

    private static Vector3f vector(ByteBuffer bytes, int offset) {
        return new Vector3f(bytes.getFloat(offset), bytes.getFloat(offset + 4), bytes.getFloat(offset + 8));
    }
}

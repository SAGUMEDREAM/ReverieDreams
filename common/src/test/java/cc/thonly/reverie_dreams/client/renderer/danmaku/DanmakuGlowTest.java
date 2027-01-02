package cc.thonly.reverie_dreams.client.renderer.danmaku;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class DanmakuGlowTest {
    @Test
    void strengthRespectsVisibilityAndBounds() {
        assertEquals(0, DanmakuGlow.alpha(-10, 255));
        assertEquals(0, DanmakuGlow.alpha(0, 255));
        assertEquals(0, DanmakuGlow.alpha(100, 0));
        assertEquals(31, DanmakuGlow.alpha(100, 255));
        assertEquals(31, DanmakuGlow.alpha(250, 255));
        assertEquals(12, DanmakuGlow.alpha(50, 200));
        assertEquals(12, DanmakuGlow.alpha(100, 100));
    }

    @Test
    void glowKeepsBothSidesAndDyeOrderWithoutChangingTheBody() {
        var front = face(-1, false);
        var back = face(1, false);
        var edge = face(0, false);
        var overlay = face(-1, true);
        var overlayBack = face(1, true);
        var original = new OrbSpriteCache.Face[]{front, back, edge, overlay, overlayBack, face(0, true)};
        var sprite = new OrbSpriteCache.Sprite(original, null, null);
        assertArrayEquals(new OrbSpriteCache.Face[]{front, back, overlay, overlayBack}, sprite.glowFaces());
        assertEquals(6, sprite.faces().length);
    }

    private static OrbSpriteCache.Face face(float normalZ, boolean dyed) {
        return new OrbSpriteCache.Face(new float[20], dyed, normalZ == 0 ? 1 : 0, 0, normalZ, null);
    }
}

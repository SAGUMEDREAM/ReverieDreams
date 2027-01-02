package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions;
import org.junit.jupiter.api.Test;

import static cc.thonly.reverie_dreams.client.DanmakuCombatClient.followStep;
import static cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions.LockCamera.FREE;
import static cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions.LockCamera.SOFT;
import static cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions.LockCamera.TRACK;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DanmakuCameraTest {
    private static final double HALF = Math.toRadians(35);

    @Test
    void freshAndMissingPreferencesLeaveAimIndependent() {
        var options = new DanmakuRenderOptions();
        assertSame(FREE, options.lockCamera());
        options.lockCamera = null;
        assertSame(FREE, options.lockCamera());
        assertEquals(0, followStep(FREE, 178, HALF, 12));
    }

    @Test
    void softFollowOnlyTurnsNearTheEdgeAndAdaptsToFov() {
        assertEquals(0, followStep(SOFT, 20, HALF, 12));
        assertEquals(0, followStep(SOFT, 32, Math.toRadians(55), 12));
        assertTrue(followStep(SOFT, 32, HALF, 12) > 0);
        assertEquals(-4.8f, followStep(SOFT, -100, HALF, 12), 1e-5);
    }

    @Test
    void followingWrapsYawAndLimitsPitch() {
        assertEquals(0, followStep(TRACK, .6f, HALF, 12));
        assertEquals(-.72f, followStep(TRACK, 358, HALF, 12), 1e-5);
        assertEquals(12, followStep(TRACK, 70, HALF, 12));
        assertEquals(-6, followStep(TRACK, -70, HALF, 6));
    }
}

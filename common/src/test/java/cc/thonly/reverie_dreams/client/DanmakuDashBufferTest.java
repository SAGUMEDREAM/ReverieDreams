package cc.thonly.reverie_dreams.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DanmakuDashBufferTest {
    private final DanmakuDashBuffer buffer = new DanmakuDashBuffer();

    @Test void standingStillBacksteps() {
        assertTrue(buffer.offer(0, false, false, false, false));
        var dash = buffer.poll(0, 20);
        assertNotNull(dash);
        assertEquals(-1, dash.forward());
        assertEquals(0, dash.right());
        assertNull(buffer.poll(0, 100));
    }

    @Test void allEightDirectionsSurviveBuffer() {
        for (int f = -1; f <= 1; f++) for (int r = -1; r <= 1; r++) {
            if (f == 0 && r == 0) continue;
            assertTrue(buffer.offer(4, f > 0, f < 0, r < 0, r > 0));
            for (int cooldown = 4; cooldown > 0; cooldown--) assertNull(buffer.poll(cooldown, 20));
            var dash = buffer.poll(0, 20);
            assertNotNull(dash);
            assertEquals(f, dash.forward());
            assertEquals(r, dash.right());
            assertNull(buffer.poll(0, 20));
        }
    }

    @Test void earlyOrStaleInputNeverLaunches() {
        assertFalse(buffer.offer(5, true, false, false, false));
        assertNull(buffer.poll(0, 100));
        buffer.offer(3, true, false, false, false);
        for (int i = 0; i < 5; i++) assertNull(buffer.poll(2, 100));
        assertNull(buffer.poll(0, 100));
    }

    @Test void interruptionOrResourceLossCancels() {
        buffer.offer(1, false, false, false, true);
        buffer.clear();
        assertNull(buffer.poll(0, 100));
        buffer.offer(1, false, false, false, true);
        assertNull(buffer.poll(0, 19));
        assertNull(buffer.poll(0, 100));
    }
}

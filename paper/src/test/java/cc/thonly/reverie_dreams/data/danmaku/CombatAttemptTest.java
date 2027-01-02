package cc.thonly.reverie_dreams.data.danmaku;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatAttemptTest {
    private static final CombatAttempt.Direction LEFT = new CombatAttempt.Direction(0, -1);

    @Test void movementAndInputWindow() {
        var attempt = new CombatAttempt();
        assertFalse(attempt.offer(LEFT, 12));
        attempt.begin();
        assertEquals(new CombatAttempt.Direction(-1, 0), new CombatAttempt.Direction(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new CombatAttempt.Direction(Integer.MIN_VALUE, 1));
        assertTrue(attempt.offer(LEFT, 12));
        assertEquals(LEFT, attempt.poll(12, true, true, false));
        assertEquals(80, attempt.spirit());
        for (double speed : new double[]{.85, .85, .85, .65, .30, 0}) assertEquals(speed, attempt.impulse());
        assertFalse(attempt.offer(LEFT, 47));
        assertTrue(attempt.offer(LEFT, 48));
        for (int i = 48; i < 52; i++) assertNull(attempt.poll(i, true, true, false));
        assertEquals(LEFT, attempt.poll(52, true, true, false));
        assertEquals(60, attempt.spirit());
        assertTrue(attempt.offer(LEFT, 88));
        assertNull(attempt.poll(93, true, true, false));
        assertTrue(attempt.offer(LEFT, 94));
        assertNull(attempt.poll(94, true, false, false));
        assertNull(attempt.poll(95, true, true, false));
        assertEquals(60, attempt.spirit());
    }

    @Test void preciseOnlyOnceInFirstThreeImpulsesAndNoCooldownReset() {
        for (int elapsed = 0; elapsed <= 5; elapsed++) {
            var attempt = new CombatAttempt();
            attempt.begin();
            var score = attempt.score();
            assertTrue(attempt.offer(LEFT, 1));
            assertEquals(LEFT, attempt.poll(1, false, true, false));
            for (int i = 0; i < elapsed; i++) attempt.impulse();
            assertEquals(elapsed < 3, attempt.graze(false));
            assertFalse(attempt.graze(false));
            assertEquals(elapsed < 3 ? 94 : 84, attempt.spirit());
            assertEquals(elapsed < 3 ? 120 : 20, score.points(false));
            assertEquals(2, attempt.grazes());
            attempt.begin();
            assertSame(score, attempt.score());
            attempt.end();
            assertNull(attempt.score());
            assertEquals(0, attempt.grazes());
            assertTrue(attempt.airSpent(false));
            assertEquals(39, attempt.cooldown(2));
            assertFalse(attempt.restored(41));
            attempt.begin();
            assertNotSame(score, attempt.score());
            assertTrue(attempt.offer(LEFT, 41));
            assertNull(attempt.poll(41, false, true, false));
            assertEquals(elapsed < 3 ? 94 : 84, attempt.spirit());
        }
    }

    @Test void tenguGetsTwoAirDashesAndBellRestoresOncePerPreciseWindow() {
        var attempt = new CombatAttempt();
        attempt.begin();
        for (int i = 0; i < 2; i++) {
            int now = 30 * i;
            assertTrue(attempt.offer(LEFT, now));
            assertEquals(LEFT, attempt.poll(now, false, true, true));
            assertEquals(30, attempt.cooldown(now));
            assertEquals(i == 1, attempt.airSpent(true));
            assertTrue(attempt.airSpent(false));
        }
        assertEquals(60, attempt.spirit());
        assertTrue(attempt.graze(true));
        assertEquals(79, attempt.spirit());
        assertFalse(attempt.graze(true));
        assertEquals(83, attempt.spirit());
        assertTrue(attempt.offer(LEFT, 60));
        assertNull(attempt.poll(60, false, true, true));
        attempt.landed();
        assertFalse(attempt.airSpent(false));
    }

    @Test void ribbonResetsOnlyOnGroundAndCannotPulseWhileExhausted() {
        var attempt = new CombatAttempt();
        attempt.begin();
        for (int i = 0; i < 60; i++) assertTrue(attempt.tick(false, true, true));
        assertEquals(55, attempt.spirit());
        assertEquals(0, attempt.flight());
        attempt.end();
        attempt.begin();
        assertFalse(attempt.tick(false, true, true));
        assertFalse(attempt.tick(true, false, false));
        assertEquals(60, attempt.flight());
        assertTrue(attempt.offer(LEFT, 1));
        assertNotNull(attempt.poll(1, true, true, false));
        assertTrue(attempt.offer(LEFT, 41));
        assertNotNull(attempt.poll(41, true, true, false));
        attempt.stop();
        for (int i = 0; i < 20; i++) assertTrue(attempt.tick(false, true, true));
        assertEquals(0, attempt.spirit());
        for (int i = 0; i < 8; i++) assertFalse(attempt.tick(false, true, true));
        assertFalse(attempt.tick(false, true, false));
        assertTrue(attempt.tick(false, true, true));
    }

    @Test void spiritUsesFractionalRecoveryAndNeverGoesNegative() {
        var attempt = new CombatAttempt();
        attempt.begin();
        for (int i = 1; i <= 5; i++) {
            assertTrue(attempt.offer(LEFT, i * 40));
            assertEquals(LEFT, attempt.poll(i * 40, true, true, false));
        }
        assertEquals(0, attempt.spirit());
        assertFalse(attempt.offer(LEFT, 240));
        for (int i = 0; i < 133; i++) attempt.tick(false, false, false);
        assertEquals(19, attempt.spirit());
        attempt.tick(false, false, false);
        assertEquals(20, attempt.spirit());
        attempt.end();
        for (int i = 0; i < 533; i++) attempt.tick(false, false, false);
        assertTrue(attempt.restored(800));
        assertEquals(100, attempt.spirit());
    }
}

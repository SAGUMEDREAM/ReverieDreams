package cc.thonly.reverie_dreams.data.danmaku;

import cc.thonly.reverie_dreams.server.player.SpiritComponent;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpellScoreTest {
    @Test void failedOrAssistedRunsNeverCapture() {
        var score = new SpellScore();
        assertFalse(score.captured(false));
        score.disqualify();
        assertFalse(score.captured(true));
        score = new SpellScore();
        score.bomb();
        assertFalse(score.captured(true));
        assertEquals(0, score.points(false));
        assertEquals(1500, score.points(true));
    }

    @Test void captureAndPenalties() {
        var score = new SpellScore();
        for (int i = 0; i < 3; i++) score.phaseCleared();
        score.graze();
        score.precise();
        assertEquals(8110, score.points(true));
        score.hit();
        assertFalse(score.captured(true));
        assertEquals(4860, score.points(true));
    }

    @Test void preciseOnlyOnFirstGrazeDuringOpeningThreeTicks() {
        for (int remaining = 6; remaining >= 0; remaining--) {
            assertEquals(remaining >= 3 && remaining <= 5, DanmakuCombat.preciseWindow(remaining, false));
            assertFalse(DanmakuCombat.preciseWindow(remaining, true));
        }
    }

    @Test void farmingHasLimits() {
        var score = new SpellScore();
        for (int i = 0; i < 600; i++) {
            score.graze();
            score.precise();
        }
        assertEquals(9000, score.points(false));
    }

    @Test void bellAndStandardRecoveryRespectCap() {
        for (boolean bell : new boolean[]{true, false}) {
            var spirit = new SpiritComponent();
            var resources = new DanmakuResources();
            assertTrue(resources.spendDash(spirit));
            resources.graze(spirit, bell);
            resources.preciseDash(spirit, bell);
            assertEquals(bell ? 99 : 92, spirit.current());
            resources.preciseDash(spirit, bell);
            assertEquals(100, spirit.current());
        }
    }
}

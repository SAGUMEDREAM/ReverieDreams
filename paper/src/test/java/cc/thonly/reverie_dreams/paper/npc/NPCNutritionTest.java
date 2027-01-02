package cc.thonly.reverie_dreams.paper.npc;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NPCNutritionTest {
    @Test void fastRecoveryConsumesSaturationAndOnlyCountsInjuredTicks() {
        var n = new NPCNutrition(20, 6, 2);
        assertEquals(0, run(n, 20, 31));
        assertEquals(0, run(n, 16, 19));
        assertEquals(1, run(n, 16, 1));
        assertEquals(new NPCNutrition.Snapshot(20, 5, 0), n.snapshot());
        assertEquals(0, run(n, 16, 40));
        assertEquals(new NPCNutrition.Snapshot(20, 1, 0), n.snapshot());
        assertEquals(1, run(n, 16, 10));
        assertEquals(0, run(n, 16, 79));
        assertEquals(1, run(n, 16, 1));
        assertEquals(19, n.snapshot().food());
    }

    @Test void starvationUsesTheSourceInjuryAndHalfHealthChecks() {
        var n = new NPCNutrition(0, 20, 0);
        assertEquals(0, run(n, 20, 100));
        assertEquals(0, run(n, 19, 19));
        assertEquals(-1, run(n, 19, 1));
        assertEquals(0, run(n, 17, 79));
        assertEquals(-1, run(n, 17, 1));
        assertEquals(0, run(n, 10, 170));
        assertEquals(0, n.snapshot().saturation());
    }

    @Test void hungerIsSampledAfterDrainAndClearsInsteadOfSubtractingFour() {
        var n = new NPCNutrition(18, 1, 3.9f);
        assertEquals(0, run(n, 20, 19));
        n.tick(20, 20, true, 2);
        assertEquals(4.115f, n.snapshot().exhaustion(), 1e-5);
        assertEquals(1, n.snapshot().saturation());
        n.tick(20, 20, false, 0);
        assertEquals(new NPCNutrition.Snapshot(18, 0, 0), n.snapshot());
        assertEquals(0, run(n, 20, 19));
        assertEquals(0, n.snapshot().exhaustion());
    }

    @Test void roleAndInjuryThresholdsDifferForPlatesAndPersonalFood() {
        var n = new NPCNutrition(10, 0, 0);
        assertFalse(n.wantsInventory(20, 20, false));
        assertTrue(n.wantsInventory(20, 20, true));
        assertTrue(n.wantsInventory(20, 24, false));
        assertFalse(n.wantsPlate(20));
        assertTrue(n.wantsPlate(19));
        var hungry = new NPCNutrition(9, 1, 0);
        assertTrue(hungry.wantsPlate(24));
        assertTrue(hungry.wantsInventory(24, 24, false));
        hungry.eat(13, 2.6f);
        assertEquals(new NPCNutrition.Snapshot(20, 4, 0), hungry.snapshot());
        assertFalse(hungry.wantsInventory(19, 20, true));
    }

    @Test void emptyFoodsAndMalformedStoredValues() {
        assertFalse(NPCNutrition.nourishing(0, .49f));
        assertTrue(NPCNutrition.nourishing(0, .5f));
        assertTrue(NPCNutrition.nourishing(1, 0));
        var n = new NPCNutrition(22, 25, Float.NaN);
        assertEquals(new NPCNutrition.Snapshot(20, 20, 0), n.snapshot());
        n.eat(Integer.MAX_VALUE, Float.MAX_VALUE);
        assertEquals(new NPCNutrition.Snapshot(20, 20, 0), n.snapshot());
    }

    private static int run(NPCNutrition n, int health, int ticks) {
        int result = 0;
        for (int i = 0; i < ticks; i++) result += n.tick(health, 20, false, 0);
        return result;
    }
}

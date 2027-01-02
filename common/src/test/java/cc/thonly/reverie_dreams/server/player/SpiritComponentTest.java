package cc.thonly.reverie_dreams.server.player;

import cc.thonly.reverie_dreams.api.player.Spirit;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpiritComponentTest {
    private static final Spirit.Bonus NINE = new Spirit.Bonus(10, 10);

    private SpiritComponent reload(SpiritComponent balance, Spirit.Bonus bonus) {
        var saved = SpiritComponent.CODEC.encodeStart(JsonOps.INSTANCE, balance).getOrThrow();
        var loaded = SpiritComponent.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        loaded.apply(bonus);
        return loaded;
    }

    @Test
    void regenThresholdsAndFlight() {
        for (boolean nine : new boolean[]{false, true}) {
            var balance = new SpiritComponent();
            var bonus = nine ? NINE : Spirit.Bonus.NONE;
            balance.apply(bonus);
            assertEquals(100, balance.current());
            assertEquals(nine ? 3.3 : 3, balance.regenPerSecond());
            assertTrue(balance.trySpend(100));
            assertFalse(balance.trySpend(1));
            balance = reload(balance, bonus);
            assertEquals(0, balance.current());
            for (int i = 1; i <= 667; i++) {
                balance.finishTick();
                if (i == 121) balance = reload(balance, bonus);
                assertEquals(i >= (nine ? 122 : 134), balance.current() >= 20);
                assertEquals(i == 667, balance.current() == balance.maximum());
            }
            balance = reload(balance, bonus);
            for (int i = 0; i < 60; i++) {
                assertTrue(balance.payFlightTick());
                balance.finishTick();
            }
            assertEquals(nine ? 65 : 55, balance.current());
            balance.afterDeath();
            balance.finishTick();
            assertEquals(nine ? 110 : 100, balance.current());
            balance.apply(Spirit.Bonus.NONE);
            balance.apply(bonus);
            assertEquals(100, balance.current());
        }
    }

    @Test
    void directRecoveryAndMultipleActions() {
        var balance = new SpiritComponent();
        balance.apply(NINE);
        assertTrue(balance.trySpend(81));
        assertFalse(balance.trySpend(20));
        assertEquals(19, balance.current());
        balance.restore(10);
        assertEquals(29, balance.current());
        assertThrows(IllegalArgumentException.class, () -> balance.trySpend(-1));
        assertThrows(IllegalArgumentException.class, () -> balance.restore(-1));
    }
}

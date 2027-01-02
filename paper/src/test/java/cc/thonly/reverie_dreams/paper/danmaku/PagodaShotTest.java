package cc.thonly.reverie_dreams.paper.danmaku;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class PagodaShotTest {
    private static RandomGenerator fixed(float value) {
        return new RandomGenerator() {
            @Override public long nextLong() { throw new AssertionError("Unexpected random draw"); }
            @Override public float nextFloat() { return value; }
        };
    }

    @Test void rollOnceEvenIfDropsAreOffOrTheFirstRollMisses() {
        var direct = new PagodaShot(true);
        var enemy = UUID.randomUUID();
        assertFalse(direct.roll(enemy, true, false, fixed(0)));
        assertFalse(direct.roll(enemy, true, true, fixed(0)));
        assertFalse(direct.roll(UUID.randomUUID(), false, true, fixed(0)));
        var miss = UUID.randomUUID();
        assertFalse(direct.roll(miss, true, true, fixed(.15f)));
        assertFalse(direct.roll(miss, true, true, fixed(0)));
        assertTrue(direct.roll(UUID.randomUUID(), true, true, fixed(.1499f)));
        var domain = new PagodaShot(false);
        assertFalse(domain.roll(UUID.randomUUID(), true, true, fixed(.06f)));
        assertTrue(domain.roll(enemy, true, true, fixed(.0599f)));
    }

    @Test void reloadKeepsTheDomainAndConsumedRolls() {
        var domain = new PagodaShot(false);
        var enemy = UUID.randomUUID();
        assertTrue(domain.roll(enemy, true, true, fixed(.03f)));
        var state = new JsonObject();
        domain.save(state);
        var restored = assertInstanceOf(PagodaShot.class, ShotEffect.restore(state, List.of()));
        assertFalse(restored.roll(enemy, true, true, fixed(0)));
        assertFalse(restored.roll(UUID.randomUUID(), true, true, fixed(.10f)));
        var ids = state.getAsJsonArray("rolled");
        for (int i = 0; i < 21; i++) ids.add(UUID.randomUUID().toString());
        assertThrows(IllegalArgumentException.class, () -> ShotEffect.restore(state, List.of()));
    }
}

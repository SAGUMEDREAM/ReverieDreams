package cc.thonly.reverie_dreams.paper.food;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.ANTIDOTE;
import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.CLARITY;
import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.COOLING;
import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.DIVING;
import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.SALVE;
import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.WARMING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class HerbalMedicineTest {
    @Test void idsDurationsAndTwoTopicalMedicines() {
        var kinds = List.of(SALVE, ANTIDOTE, CLARITY, WARMING, COOLING, DIVING);
        assertEquals(List.of("herbal_salve", "antidote_powder", "clarity_pill", "warming_medicine", "cooling_salve", "diving_pill"),
                kinds.stream().map(kind -> kind.id().split(":")[1]).toList());
        assertEquals(List.of(160, 300, 0, 3600, 1200, 2400), kinds.stream().map(HerbalMedicine::ticks).toList());
        assertEquals(List.of(SALVE, COOLING), kinds.stream().filter(HerbalMedicine::topical).toList());
        for (var kind : kinds) assertSame(kind, HerbalMedicine.fromId(kind.id()));
        assertNull(HerbalMedicine.fromId("example:herbal_salve"));
        assertNull(HerbalMedicine.fromId("reverie_dreams:herbal_powder"));
        assertNull(HerbalMedicine.fromId(null));
    }

    @Test void onlySalveAndClarityRequireAnAilment() {
        assertEquals("full_health", SALVE.denial(false, false, true));
        assertEquals("already_healing", SALVE.denial(true, true, false));
        assertEquals("already_healing", SALVE.denial(false, true, true));
        assertNull(SALVE.denial(true, false, false));
        assertEquals("clear_senses", CLARITY.denial(true, true, false));
        assertNull(CLARITY.denial(false, false, true));
        for (var kind : List.of(ANTIDOTE, WARMING, COOLING, DIVING)) assertNull(kind.denial(false, false, false));
    }

    @Test void salveRestoresFourHealthAndDivingDoesNotRefillAir() {
        var pulses = new ArrayList<Integer>();
        for (int time = SALVE.ticks(); time >= 0; --time) if (HerbalMedicine.recovers(time)) pulses.add(time);
        assertEquals(List.of(160, 120, 80, 40), pulses);
        int air = 300;
        for (int age = 1; age <= 40; age++) if (!HerbalMedicine.reserveAir(age, air, air - 1)) air--;
        assertEquals(280, air);
        assertFalse(HerbalMedicine.reserveAir(2, 120, 123));
        assertFalse(HerbalMedicine.reserveAir(2, 120, 100));
        assertFalse(HerbalMedicine.reserveAir(2, -20, 0));
    }
}

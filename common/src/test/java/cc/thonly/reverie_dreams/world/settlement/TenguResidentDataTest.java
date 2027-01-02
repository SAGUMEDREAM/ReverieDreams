package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenguResidentDataTest {
    private static UUID entity(int n) { return new UUID(0, n); }
    private static Identifier id(int n) { return Identifier.parse("reverie_dreams:tengu_population/house/" + n); }
    private static TenguResidentData.Slot slot(int n) {
        return new TenguResidentData.Slot(id(n), Identifier.parse("reverie_dreams:house_" + n),
                TenguResidentData.Role.RESIDENT, n % 2 == 0,
                new BlockPos(n, 64, 0), new BlockPos(n, 64, 3), new BlockPos(n + 2, 64, 3));
    }
    @Test void unloadedAndMissingEntitiesNeverBecomeVacancies() {
        var data = new TenguResidentData();
        assertTrue(data.claim(slot(1), entity(1), 0));
        assertFalse(data.canSpawn(id(1), Long.MAX_VALUE));
        assertFalse(data.claim(slot(1), entity(2), 100000));
        assertTrue(data.claim(slot(1), entity(1), 100000));
        assertEquals(1, data.residents().size());
    }
    @Test void uuidCannotOccupyTwoHouses() {
        var data = new TenguResidentData();
        assertTrue(data.claim(slot(1), entity(1), 0));
        assertFalse(data.claim(slot(2), entity(1), 0));
        assertNull(data.resident(id(2)));
    }
    @Test void onlyConfirmedDeathAllowsDelayedReplacementAndCannotExtendTheTimerTwice() {
        var data = new TenguResidentData();
        data.claim(slot(1), entity(1), 0);
        data.died(entity(1), 50);
        data.died(entity(1), 500);
        assertEquals(50 + TenguResidentData.REPLACEMENT_DELAY, data.resident(id(1)).replaceAt());
        assertFalse(data.canSpawn(id(1), 24049));
        assertFalse(data.claim(slot(1), entity(2), 24049));
        assertTrue(data.canSpawn(id(1), 24050));
        assertTrue(data.claim(slot(1), entity(2), 24050));
        data.died(entity(1), 99999);
        assertFalse(data.resident(id(1)).deceased(), "late death of the previous occupant cannot kill the replacement");
        assertEquals(entity(2), data.resident(id(1)).entity());
    }
    @Test void populationCapIncludesUnloadedAndDeadReservedHousesButAllowsReplacement() {
        var data = new TenguResidentData();
        for (int i = 0; i < TenguResidentData.MAX_POPULATION; i++) assertTrue(data.claim(slot(i), entity(i), 0));
        assertFalse(data.claim(slot(90), entity(90), 0));
        data.died(entity(0), 0);
        assertFalse(data.canSpawn(id(90), 999999));
        assertTrue(data.claim(slot(0), entity(91), 24000));
        assertEquals(TenguResidentData.MAX_POPULATION, data.residents().size());
    }
    @Test void savingReloadingRetainsReservationsDeathsAndDailyStockMarkers() {
        var data = new TenguResidentData();
        data.claim(slot(1), entity(1), 0); data.claim(slot(2), entity(2), 0);
        data.died(entity(2), 100); data.stocked(entity(1), 8);
        var json = TenguResidentData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        var restored = TenguResidentData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(data.residents(), restored.residents());
        assertFalse(restored.canSpawn(id(1), 999999));
        assertFalse(restored.canSpawn(id(2), 24099));
        assertTrue(restored.canSpawn(id(2), 24100));
        restored.stocked(entity(1), 7);
        assertEquals(8, restored.resident(id(1)).stockedDay(), "clock rollback cannot reset the refill marker");
    }
    @Test void duplicateReservationInSavedDataFailsRatherThanSilentlyReplacingAnIdentity() {
        var data = new TenguResidentData();
        data.claim(slot(1), entity(1), 0);
        var json = TenguResidentData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow().getAsJsonObject();
        var rows = json.getAsJsonArray("residents");
        rows.add(rows.get(0).deepCopy());
        assertThrows(IllegalArgumentException.class, () -> TenguResidentData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }
    @Test void residentsUseExistingRoutinesAndShortLocalRoutesWithoutFloatingNames() {
        var layout = TenguResidents.layout(slot(1));
        assertEquals(SettlementPilotData.Behavior.INSPECT_ROUTE, layout.roles().values().iterator().next().behavior());
        var routine = layout.routines().values().iterator().next();
        assertTrue(routine.isWorking(1000)); assertFalse(routine.isWorking(12000));
        assertEquals(slot(1).home(), layout.sites().get(routine.restSite()));
        var tavern = TenguResidentData.Role.TAVERN.routine(id(1));
        assertFalse(tavern.isWorking(5999)); assertTrue(tavern.isWorking(6000));
        assertTrue(tavern.isWorking(21999)); assertFalse(tavern.isWorking(22000));
    }
}

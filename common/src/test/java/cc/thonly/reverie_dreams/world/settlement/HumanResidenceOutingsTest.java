package cc.thonly.reverie_dreams.world.settlement;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class HumanResidenceOutingsTest {
    @Test void blockedOrRoofedStopsAllowRediscoveryOnlyWhenAllAreLost() {
        var outings = new HumanResidenceOutings();
        var a = new BlockPos(2, 64, 3);
        var b = a.east();
        outings.surveyed(List.of(a, b), 0);
        outings.revalidate(1199, p -> fail("no per-tick scan"));
        outings.revalidate(1200, b::equals);
        assertFalse(outings.needsSurvey(1200));
        outings.revalidate(1201, p -> fail("valid cache keeps its cooldown"));
        outings.revalidate(2400, p -> false);
        assertTrue(outings.needsSurvey(2400));
        outings.surveyed(List.of(), 2400);
        assertFalse(outings.needsSurvey(2401));
    }

    @Test void reloadedIndoorJobStillNeedsAnIndependentOutdoorSurvey() {
        // The saved-post fast path performs no neighbourhood survey. A new goal must not
        // mistake that valid job for a populated outdoor cache.
        var outings = new HumanResidenceOutings();
        assertTrue(outings.stops().isEmpty());
        assertTrue(outings.needsSurvey(6000));
        outings.surveyed(List.of(new BlockPos(0, 64, 8)), 6000);
        assertFalse(outings.needsSurvey(6001));
        assertFalse(outings.needsSurvey(30000), "valid cached destinations do not need constant rescanning");
    }
    @Test void noOutdoorResultBacksOffButDoesNotDisableFutureDiscovery() {
        var outings = new HumanResidenceOutings();
        outings.surveyed(List.of(), 100);
        assertFalse(outings.needsSurvey(101));
        assertFalse(outings.needsSurvey(1299));
        assertTrue(outings.needsSurvey(1300));
        outings.surveyed(List.of(new BlockPos(8, 64, 0)), 1300);
        assertFalse(outings.needsSurvey(2500));
    }
    @Test void surveySnapshotsAreImmutableDeduplicatedAndSeparateFromJobSelection() {
        var outings = new HumanResidenceOutings();
        var mutable = new BlockPos.MutableBlockPos(1, 64, 8);
        var points = new ArrayList<BlockPos>(List.of(mutable, new BlockPos(1, 64, 8)));
        outings.surveyed(points, 100);
        mutable.set(99, 99, 99); points.clear();
        assertEquals(List.of(new BlockPos(1, 64, 8)), outings.stops());
        assertThrows(UnsupportedOperationException.class, () -> outings.stops().clear());
    }
}

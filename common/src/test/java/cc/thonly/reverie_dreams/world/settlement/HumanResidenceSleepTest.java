package cc.thonly.reverie_dreams.world.settlement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HumanResidenceSleepTest {
    @Test
    void daylightIsNotBedtimeEvenOutsideWorkHours() {
        for (long day : new long[]{0, 24000, 240000}) {
            assertFalse(HumanResidenceGoal.isSleepTime(day));
            assertFalse(HumanResidenceGoal.isSleepTime(day + 1000));
            assertFalse(HumanResidenceGoal.isSleepTime(day + 6000));
            assertFalse(HumanResidenceGoal.isSleepTime(day + 11000));
            assertFalse(HumanResidenceGoal.isSleepTime(day + 11999));
            assertFalse(HumanResidenceGoal.isSleepTime(day + 12000));
            assertFalse(HumanResidenceGoal.isSleepTime(day + 15999));
            assertTrue(HumanResidenceGoal.isSleepTime(day + 16000));
            var shift = new SettlementPilotData.Routine(1000, 12000, null);
            assertTrue(HumanResidenceGoal.isGatheringTime(shift, day + 12000));
            assertTrue(HumanResidenceGoal.isGatheringTime(shift, day + 15999));
            assertFalse(HumanResidenceGoal.isGatheringTime(shift, day + 16000));
            assertFalse(HumanResidenceGoal.isGatheringTime(shift, day + 1000));
            assertTrue(HumanResidenceGoal.isSleepTime(day + 18000));
            assertTrue(HumanResidenceGoal.isSleepTime(day + 23999));
        }
    }
}

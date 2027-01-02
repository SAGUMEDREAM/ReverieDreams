package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.ai.work.WorkClaims;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HumanFarmTasksTest {
    @Test void commuteDoesNotGetInterruptedByTheFirstMatureCropAtTheSharedEntrance() {
        var entrance = new BlockPos(0, 64, 0);
        var assigned = new BlockPos(32, 64, 0);
        assertFalse(HumanFarmTasks.inWorkArea(entrance, assigned));
        assertFalse(HumanFarmTasks.inWorkArea(entrance, null));
        assertTrue(HumanFarmTasks.inWorkArea(assigned.west(8), assigned));
        assertTrue(HumanFarmTasks.inWorkArea(assigned, assigned));
    }

    @Test void replantedRemovedUnloadedOrTimedOutCropIsNotAWorkTarget() {
        assertTrue(HumanFarmTasks.validCrop(true, true, true, 100, 120));
        assertFalse(HumanFarmTasks.validCrop(true, true, false, 100, 120), "newly replanted crop");
        assertFalse(HumanFarmTasks.validCrop(true, false, true, 100, 120), "player replaced crop");
        assertFalse(HumanFarmTasks.validCrop(false, true, true, 100, 120), "chunk unloaded");
        assertFalse(HumanFarmTasks.validCrop(true, true, true, 100, 300), "path/claim cannot last forever");
    }

    @Test void cropsAndStandingPositionsAreExclusiveAtomicAndReleasedOnCompletionOrStop() {
        var claims = new WorkClaims();
        var a = new UUID(0, 1);
        var b = new UUID(0, 2);
        var crop = new BlockPos(0, 64, 0);
        var stand = new HumanFarmTasks.Stand(crop.east());
        var anotherCrop = crop.north();
        assertTrue(claims.take(List.of(crop, stand), a, 100));
        assertFalse(claims.take(List.of(crop), b, 101));
        assertFalse(claims.take(List.of(anotherCrop, stand), b, 101));
        assertTrue(claims.available(anotherCrop, a, 101), "failed multi-resource claim must not partially reserve");
        claims.release(a);
        assertTrue(claims.take(List.of(crop, stand), b, 102), "harvest/stop makes resources immediately available");
        claims.release(a);
        assertFalse(claims.available(crop, a, 103), "old owner cannot release new owner's reservation");
    }

    @Test void unloadWithoutStopExpiresAndItemClaimsAreAlsoExclusive() {
        var claims = new WorkClaims();
        var a = new UUID(0, 1);
        var b = new UUID(0, 2);
        var item = new UUID(0, 100);
        assertTrue(claims.take(List.of(item), a, 0));
        assertFalse(claims.take(List.of(item), b, 199));
        assertTrue(claims.take(List.of(item), b, 200));
    }

    @Test void failedPickupCannotBeSelectedAgainAfterTimeoutOrNextHarvest() {
        var tasks = new HumanFarmTasks();
        var item = new UUID(0, 100);
        assertFalse(tasks.canPickUp(item, 0));
        tasks.harvested(100);
        assertTrue(tasks.canPickUp(item, 140));
        tasks.rejectItem(item, 200);
        assertFalse(tasks.canPickUp(item, 201));
        tasks.harvested(300);
        assertFalse(tasks.canPickUp(item, 301), "another harvest must not reset failed-item cooldown");
        assertTrue(tasks.canPickUp(new UUID(0, 101), 301));
        assertFalse(tasks.canPickUp(new UUID(0, 101), 540), "total collection window is bounded");
        tasks.harvested(1400);
        assertTrue(tasks.canPickUp(item, 1400));
        tasks.reset();
        assertFalse(tasks.canPickUp(item, 1401), "returning home or interruption clears collection phase");
    }

    @Test void workersStartApartAndPatrolTheWholeParcelInsteadOfReturningToCentre() {
        var areas = IntStream.range(0, 24).mapToObj(i -> new BlockPos(i * 8, 64, 0)).toList();
        var starts = new HashSet<BlockPos>();
        for (int slot = 0; slot < 6; slot++) {
            var tasks = new HumanFarmTasks();
            var visited = new HashSet<BlockPos>();
            var first = tasks.nextArea(areas, slot, 6);
            starts.add(first);
            visited.add(first);
            for (int i = 1; i < areas.size(); i++) visited.add(tasks.nextArea(areas, slot, 6));
            assertEquals(Set.copyOf(areas), visited, "far ends must be visited even after local crops are replanted");
            assertEquals(first, tasks.nextArea(areas, slot, 6));
        }
        assertEquals(6, starts.size());
        assertNull(new HumanFarmTasks().nextArea(List.of(), 0, 1));
    }
}

package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoFarmField;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.ToIntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HumanFarmAssignmentsTest {
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }

    private static HumanFarmAssignments.Worker worker(int id, int familyParcel) {
        return new HumanFarmAssignments.Worker(new UUID(0, id), new BlockPos(0, 64, 0),
                HumanEconomyData.Profession.FARMER, familyParcel);
    }

    @Test void missingCropIsCachedUntilFieldsRosterOrDayChange() {
        var cache = new HumanFarmAssignments();
        var economy = new HumanEconomyData();
        var farmer = new UUID(0, 1);
        var neighbor = new UUID(0, 2);
        var checks = new AtomicInteger();
        ToIntFunction<BlockPos> household = home -> {
            checks.incrementAndGet();
            return -1;
        };
        economy.enroll(farmer, BlockPos.ZERO, 0, HumanEconomyData.Profession.FARMER);
        var carrots = List.of(new GensokyoFarmField(1, BlockPos.ZERO, 256, Blocks.CARROTS));
        assertNull(cache.lookup(farmer, 0, economy, carrots, household));
        assertNull(cache.lookup(farmer, 0, economy, carrots, household));
        assertEquals(1, checks.get());

        var wheat = new GensokyoFarmField(2, BlockPos.ZERO, 256, Blocks.WHEAT);
        var fields = List.of(carrots.getFirst(), wheat);
        var first = cache.lookup(farmer, 0, economy, fields, household);
        assertEquals(wheat, first.field());
        economy.enroll(farmer, BlockPos.ZERO, 1);
        assertSame(first, cache.lookup(farmer, 0, economy, fields, household));
        economy.enroll(neighbor, BlockPos.ZERO, 1, HumanEconomyData.Profession.FARMER);
        assertEquals(2, cache.lookup(farmer, 0, economy, fields, household).workers());
        assertEquals(1, cache.lookup(neighbor, 0, economy, fields, household).slot());
        assertEquals(4, checks.get());
        economy.retire(neighbor);
        assertEquals(1, cache.lookup(farmer, 0, economy, fields, household).workers());
        assertNull(cache.lookup(neighbor, 0, economy, fields, household));
        assertEquals(5, checks.get());
        cache.lookup(farmer, 1, economy, fields, household);
        assertEquals(6, checks.get());
    }

    @Test void crowdsSpreadBeyondTheOldFourCandidatesWithUniqueSlots() {
        var fields = new ArrayList<GensokyoFarmField>();
        for (int i = 1; i <= 8; i++)
            fields.add(new GensokyoFarmField(i, new BlockPos(8 * i, 64, 0), 256, Blocks.WHEAT));
        var roster = new ArrayList<HumanFarmAssignments.Worker>();
        for (int i = 1; i <= 16; i++) roster.add(worker(i, -1));
        var plan = HumanFarmAssignments.allocate(fields, roster);
        assertEquals(16, plan.size());
        assertEquals(8, plan.values().stream().map(a -> a.field().parcel()).distinct().count());
        for (var field : fields) {
            var local = plan.values().stream().filter(a -> a.field().equals(field)).toList();
            assertEquals(2, local.size());
            assertEquals(Set.of(0, 1), new HashSet<>(local.stream().map(HumanFarmAssignments.Assignment::slot).toList()));
            assertTrue(local.stream().allMatch(a -> a.workers() == 2));
        }
    }

    @Test void wholeRosterIncludingUnloadedWorkersGivesOrderIndependentAssignments() {
        var fields = List.of(new GensokyoFarmField(1, new BlockPos(10, 64, 0), 256, Blocks.WHEAT),
                new GensokyoFarmField(2, new BlockPos(20, 64, 0), 256, Blocks.WHEAT));
        var roster = new ArrayList<>(List.of(worker(1, -1), worker(2, -1), worker(3, -1), worker(4, -1)));
        var expected = HumanFarmAssignments.allocate(fields, roster);
        Collections.reverse(roster);
        var reversedFields = new ArrayList<>(fields);
        Collections.reverse(reversedFields);
        assertEquals(expected, HumanFarmAssignments.allocate(reversedFields, roster));
        // No live-entity list or previous FarmParcel input: an old concentration cannot pin the plan.
        assertNotEquals(expected.get(new UUID(0, 1)).field(), expected.get(new UUID(0, 2)).field());
    }

    @Test void familyKeepsSharedParcelAndCountsAgainstIncomingTownWorkers() {
        var family = new GensokyoFarmField(1, new BlockPos(8, 64, 0), 256, Blocks.WHEAT);
        var other = new GensokyoFarmField(2, new BlockPos(24, 64, 0), 256, Blocks.WHEAT);
        var plan = HumanFarmAssignments.allocate(List.of(family, other),
                List.of(worker(1, -1), worker(2, 1), worker(3, 1), worker(4, 1)));
        for (int id = 2; id <= 4; id++) assertEquals(family, plan.get(new UUID(0, id)).field());
        assertEquals(other, plan.get(new UUID(0, 1)).field());
    }

    @Test void areaCapacityAndDistanceMatterButProfessionStillMustMatch() {
        var small = new GensokyoFarmField(1, new BlockPos(10, 64, 0), 256, Blocks.WHEAT);
        var large = new GensokyoFarmField(2, new BlockPos(-10, 64, 0), 1536, Blocks.WHEAT);
        var far = new GensokyoFarmField(3, new BlockPos(2000, 64, 0), 1536, Blocks.WHEAT);
        var wrong = new GensokyoFarmField(4, new BlockPos(0, 64, 0), 1536, Blocks.CARROTS);
        var roster = new ArrayList<HumanFarmAssignments.Worker>();
        for (int i = 1; i <= 7; i++) roster.add(worker(i, -1));
        var plan = HumanFarmAssignments.allocate(List.of(small, large, far, wrong), roster);
        assertEquals(1, plan.values().stream().filter(a -> a.field().equals(small)).count());
        assertEquals(6, plan.values().stream().filter(a -> a.field().equals(large)).count());
        assertTrue(plan.values().stream().noneMatch(a -> a.field().equals(far) || a.field().equals(wrong)));
        assertTrue(HumanFarmAssignments.allocate(List.of(wrong), roster).isEmpty());
        assertTrue(HumanFarmAssignments.allocate(List.of(), roster).isEmpty());
    }
}

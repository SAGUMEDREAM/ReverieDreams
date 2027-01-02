package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenguSettlementResidentsTest {
    @Test void visitorAreaIncludesReportedSlopeAndGateButNotMountainRoad() {
        assertTrue(TenguSettlementPlan.inBasin(4835, 5469));
        assertTrue(TenguSettlementPlan.inBasin(TenguSettlementPlan.GATE_X, TenguSettlementPlan.GATE_Z));
        assertFalse(TenguSettlementPlan.inBasin(TenguSettlementPlan.GATE_X + 1, TenguSettlementPlan.GATE_Z));
        assertFalse(TenguSettlementPlan.inBasin(4835, 5291));
        assertFalse(TenguSettlementPlan.inBasin(4835, 5653));
        assertFalse(TenguSettlementPlan.inBasin(4499, 5469));
    }

    private static GensokyoMapData.Anchor anchor(String id, String template) {
        return new GensokyoMapData.Anchor(Identifier.parse("reverie_dreams:" + id), "template",
                Identifier.parse("reverie_dreams:gensokyo/" + template), null, new BlockPos(4700, 760, 5450),
                "NONE", "NONE", 1, 1);
    }
    @Test void everyHouseInstanceHasIndependentStableSlotsAndMixedSpecies() {
        var plan = TenguSettlementResidents.plan(List.of(anchor("home_a", "tengu_house_a"), anchor("home_b", "tengu_house_a"),
                anchor("home_c", "tengu_house_b"), anchor("home_d", "tengu_house_c")));
        assertEquals(4, plan.stream().map(c -> c.anchor().id()).distinct().count());
        assertEquals(plan.size(), plan.stream().map(TenguSettlementResidents.Candidate::id).distinct().count());
        assertTrue(plan.stream().anyMatch(TenguSettlementResidents.Candidate::crow));
        assertTrue(plan.stream().anyMatch(c -> !c.crow()));
        for (var house : plan.stream().map(c -> c.anchor().id()).distinct().toList())
            assertTrue(plan.stream().filter(c -> c.anchor().id().equals(house)).count() <= 2);
    }
    @Test void capacityIsDeterministicAndReservesTheThreeOldRolesFirst() {
        var anchors = new ArrayList<GensokyoMapData.Anchor>();
        for (int i = 0; i < 100; i++) anchors.add(anchor("house_" + i, "tengu_house_a"));
        anchors.add(anchor("gate", "tengu_gate")); anchors.add(anchor("tavern", "tengu_tavern"));
        anchors.add(anchor("press", "tengu_press"));
        var plan = TenguSettlementResidents.plan(anchors);
        assertEquals(TenguResidentData.MAX_POPULATION, plan.size());
        assertEquals(3, plan.stream().filter(c -> c.legacyTag() != null).count());
        Collections.reverse(anchors);
        assertEquals(plan, TenguSettlementResidents.plan(anchors));
    }
    @Test void decorationsAndAbsentBuildingsDoNotInventPopulation() {
        assertTrue(TenguSettlementResidents.plan(List.of()).isEmpty());
        assertTrue(TenguSettlementResidents.plan(List.of(anchor("lamp", "tengu_lantern"),
                anchor("garden", "tengu_garden"), anchor("human", "human_village_tavern"))).isEmpty());
    }
    @Test void localPositionsFollowRotationAndMirrorRatherThanUsingTheTemplateOrigin() {
        var anchor = anchor("home", "tengu_house_a");
        var rotated = new GensokyoMapData.Anchor(anchor.id(), anchor.type(), anchor.template(), null, anchor.pos(),
                "CLOCKWISE_90", "NONE", 1, 1);
        assertEquals(anchor.pos().offset(-3, 1, 2),
                TenguSettlementResidents.transform(rotated, new BlockPos(2, 1, 3)));
    }
    @Test void exactSlotTagsRecoverEntitiesAfterPartialSavesWithoutClaimingOtherHouses() {
        var candidates = TenguSettlementResidents.plan(List.of(anchor("home", "tengu_house_a"), anchor("gate", "tengu_gate")));
        var house = candidates.stream().filter(c -> c.role() == TenguResidentData.Role.RESIDENT).findFirst().orElseThrow();
        var gate = candidates.stream().filter(c -> c.role() == TenguResidentData.Role.GUARD).findFirst().orElseThrow();
        String prefix = TenguResidents.SLOT_TAG;
        assertTrue(house.matchesTags(Set.of(prefix + house.id())));
        assertFalse(house.matchesTags(Set.of(prefix + gate.id())));
        assertTrue(gate.matchesTags(Set.of(gate.legacyTag())));
        assertFalse(gate.matchesTags(Set.of(gate.legacyTag(), prefix + house.id())));
    }
}

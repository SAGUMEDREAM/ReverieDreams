package cc.thonly.reverie_dreams.server.player;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static cc.thonly.reverie_dreams.server.player.FactionReputationComponent.Faction.DEITY;
import static cc.thonly.reverie_dreams.server.player.FactionReputationComponent.Faction.FAIRY;
import static cc.thonly.reverie_dreams.server.player.FactionReputationComponent.Faction.HUMAN;
import static cc.thonly.reverie_dreams.server.player.FactionReputationComponent.Faction.ONI;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompanionReputationTest {
    private FactionReputationComponent fresh() { return new FactionReputationComponent(0, 0, 0, 0, 0, 0, 0, 0, 0); }
    private FactionReputationComponent reload(FactionReputationComponent c) {
        return FactionReputationComponent.CODEC.parse(JsonOps.INSTANCE,
                FactionReputationComponent.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow()).getOrThrow();
    }

    @Test void companionsAndFactionsSharePersistedQuotaAndCannotResetItByRewindingTime() {
        var data = fresh();
        for (var faction : new FactionReputationComponent.Faction[]{HUMAN, FAIRY, DEITY, ONI}) {
            assertTrue(data.acceptCompanionFeeding(10, faction));
            data = reload(data);
        }
        assertEquals(1, data.getHuman()); assertEquals(1, data.getFairy());
        assertEquals(1, data.getDeity()); assertEquals(1, data.getOni());
        assertFalse(data.acceptCompanionFeeding(10, HUMAN));
        assertFalse(data.acceptCompanionFeeding(9, HUMAN));
        assertTrue(data.acceptCompanionFeeding(11, HUMAN));
        assertFalse(data.acceptCompanionFeeding(10, HUMAN), "even an unused quota cannot move to an earlier day");
        assertEquals(2, data.getHuman());
        assertTrue(fresh().acceptCompanionFeeding(10, HUMAN), "players remain independent");
    }

    @Test void allFourPreviouslyBlockedFactionGoalsHaveAnOrdinaryBoundedGrowthPath() {
        var data = fresh();
        for (long day = 0; day < 50; day++) {
            for (var faction : new FactionReputationComponent.Faction[]{HUMAN, FAIRY, DEITY, ONI})
                assertTrue(data.acceptCompanionFeeding(day, faction));
            data = reload(data);
        }
        assertEquals(50, data.getHuman()); assertEquals(50, data.getFairy());
        assertEquals(50, data.getDeity()); assertEquals(50, data.getOni());
        assertEquals(0, data.getYokai()); assertEquals(0, data.getHouseOfEternity());
    }

    @Test void oldSavesStartWithFreshSocialQuotaAndPreserveExistingMeatQuota() {
        var old = FactionReputationComponent.CODEC.encodeStart(JsonOps.INSTANCE, fresh()).getOrThrow().getAsJsonObject();
        old.remove("companion_feeding"); old.addProperty("youkai_feed_day", 8); old.addProperty("youkai_feeds", 4);
        var data = FactionReputationComponent.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow();
        assertTrue(data.acceptCompanionFeeding(8, null));
        assertFalse(data.canFeedYoukai(8)); assertFalse(data.canFeedYoukai(7));
        assertTrue(data.acceptYoukaiFeeding(9));
        assertFalse(data.acceptYoukaiFeeding(8));
        assertEquals(5, data.getYokai());
    }

    @Test void gainsClampAndUnmappedRolesDoNotAwardAnInventedFaction() {
        var data = new FactionReputationComponent(200, 0, 0, 0, 0, 0, 0, 0, 0);
        assertTrue(data.acceptCompanionFeeding(0, HUMAN)); assertEquals(200, data.getHuman());
        assertTrue(data.acceptCompanionFeeding(0, null)); assertEquals(0, data.getYokai());
        assertEquals(2, data.getCompanionFeeding().used());
    }
}

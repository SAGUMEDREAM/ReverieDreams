package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ArenaRequestTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void rejectConflictingMapPlanAndPartyBeforeReservingALease() {
        var role = BossRoster.require("rumia");
        var practice = BossPlan.build(role, BossPlan.Difficulty.NORMAL);
        var field = BossTuning.field(role, BossPlan.Difficulty.NORMAL);
        var map = role.site().map();
        assertThrows(IllegalArgumentException.class, () -> new ArenaRequest.Preview(map, BossRoster.require("cirno").site()));
        assertThrows(IllegalArgumentException.class, () -> new ArenaRequest.Practice(role.trial(), null));
        assertThrows(IllegalArgumentException.class, () -> new ArenaRequest.Field(practice, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new ArenaRequest.Duel(field, Optional.empty(), null));
        assertThrows(IllegalArgumentException.class, () -> new ArenaRequest.Duel(practice, Optional.empty(), map));
        var requested = Optional.of(ReverieDreams.id("missing"));
        assertThrows(IllegalArgumentException.class, () -> new ArenaRequest.Duel(practice, requested, null));
        assertThrows(IllegalArgumentException.class, () -> new ArenaRequest.Duel(practice, requested, map));
        var allies = new LinkedHashMap<UUID, GlobalPos>();
        for (int i = 0; i < BossParty.LIMIT; i++)
            allies.put(UUID.randomUUID(), GlobalPos.of(Level.OVERWORLD, new BlockPos(i, 0, 0)));
        assertThrows(IllegalArgumentException.class, () -> new ArenaRequest.Field(field, allies));
        allies.pollLastEntry();
        var accepted = new ArenaRequest.Field(field, allies);
        assertSame(role.site(), accepted.site());
        assertEquals(allies.keySet().stream().toList(), accepted.allies().keySet().stream().toList());
        allies.clear();
        assertEquals(BossParty.LIMIT - 1, accepted.allies().size());
        assertThrows(UnsupportedOperationException.class, accepted.allies()::clear);
    }
}

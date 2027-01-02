package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResidentBondTest {
    private static ResourceKey<NPCRoleType> ROLE;
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion(); Bootstrap.bootStrap();
        ROLE = ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE, Identifier.parse("addon:people/visitor"));
    }
    private ResidentBond reload(ResidentBond b) {
        return ResidentBond.CODEC.parse(JsonOps.INSTANCE, ResidentBond.CODEC.encodeStart(JsonOps.INSTANCE, b).getOrThrow()).getOrThrow();
    }
    @Test void talkGiftAndServiceHaveIndependentDailyLimitsButShareAForwardClock() {
        var b = ResidentBond.EMPTY.talk(10).orElseThrow();
        assertEquals(2, b.points()); assertTrue(b.talk(10).isEmpty());
        assertTrue(b.gift(9, 4).isEmpty(), "rewinding before a different action must not award credit");
        b = reload(b.gift(10, 4).orElseThrow());
        assertEquals(6, b.points()); assertTrue(b.gift(10, 1).isEmpty());
        assertTrue(b.gift(11, 0).isEmpty()); assertTrue(b.service(11).isEmpty());
        b = b.talk(11).orElseThrow(); assertEquals(8, b.points());
    }
    @Test void memoriesAreOneTimeAndLowRelationsLockServiceUntilRepaired() {
        var b = new ResidentBond(60, 0, 0, 0, Set.of());
        assertEquals(ResidentBond.Memory.MEETING, b.nextMemory().orElseThrow());
        b = reload(b.remember(ResidentBond.Memory.MEETING).orElseThrow());
        assertEquals(65, b.points()); assertTrue(b.remember(ResidentBond.Memory.MEETING).isEmpty());
        assertTrue(b.remember(ResidentBond.Memory.CONFIDENCE).isEmpty());
        b = b.service(1).orElseThrow(); assertTrue(b.service(1).isEmpty());
        b = new ResidentBond(60, 1, 1, 1, Set.of()).gift(2, -3).orElseThrow();
        assertEquals(57, b.points()); assertTrue(b.service(2).isEmpty());
        b = b.talk(2).orElseThrow().gift(3, 4).orElseThrow();
        assertTrue(b.service(3).isPresent(), "normal interaction can repair a damaged relationship");
    }
    @Test void everyRankAndThePointBoundsRemainReachable() {
        for (int[] p : new int[][]{{0,0},{19,0},{20,1},{59,1},{60,2},{119,2},{120,3},{179,3},{180,4},{200,4}})
            assertEquals(p[1], new ResidentBond(p[0], 0, 0, 0, Set.of()).rank());
        assertEquals(200, new ResidentBond(199, 0, 0, 0, Set.of()).gift(1, 4).orElseThrow().points());
        assertEquals(0, ResidentBond.EMPTY.gift(1, -3).orElseThrow().points());
    }
    @Test void journalCopiesAndOldQuestProfilesPreserveBothKindsOfProgress() {
        var fact = Identifier.parse("addon:kept"); var receipt = UUID.randomUUID();
        var bond = ResidentBond.EMPTY.talk(8).orElseThrow();
        var journal = ResidentQuestJournal.EMPTY.bond(ROLE, bond).fact(fact, "yes").receipt(receipt, true)
                .attempt(fact, null).notice(Optional.empty());
        var profile = ResidentQuestProfile.EMPTY.journal(journal).withActive(fact, Map.of())
                .choose(fact, fact).complete(fact, new ResidentQuestProfile.Stamp(Optional.of(8L), Optional.of(1L)), false).clearTrial();
        var loaded = ResidentQuestProfile.CODEC.parse(JsonOps.INSTANCE,
                ResidentQuestProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile).getOrThrow()).getOrThrow();
        assertEquals(bond, loaded.journal().bond(ROLE)); assertEquals("yes", loaded.journal().facts().get(fact));
        assertTrue(loaded.journal().receipts().contains(receipt)); assertTrue(loaded.completed().containsKey(fact));
        var old = ResidentQuestJournal.CODEC.encodeStart(JsonOps.INSTANCE, journal).getOrThrow().getAsJsonObject();
        old.remove("bonds"); var migrated = ResidentQuestJournal.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow();
        assertEquals(ResidentBond.EMPTY, migrated.bond(ROLE)); assertEquals("yes", migrated.facts().get(fact));
        assertTrue(migrated.receipts().contains(receipt));
    }
}

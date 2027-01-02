package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.Difficulty;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossFieldTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void npcDifficultyMapsAllWorldLevelsInOrder() {
        assertEquals(BossPlan.Difficulty.EASY, BossPlan.Difficulty.fromWorld(Difficulty.PEACEFUL));
        assertEquals(BossPlan.Difficulty.NORMAL, BossPlan.Difficulty.fromWorld(Difficulty.EASY));
        assertEquals(BossPlan.Difficulty.HARD, BossPlan.Difficulty.fromWorld(Difficulty.NORMAL));
        assertEquals(BossPlan.Difficulty.LUNATIC, BossPlan.Difficulty.fromWorld(Difficulty.HARD));
    }

    @Test void partyHealthScalesFromSoloAndCapsAtTripleForEveryStage() {
        assertThrows(IllegalArgumentException.class, () -> BossTuning.partyHealth(100, 0));
        for (var entry : BossRoster.entries().values()) {
            for (var tier : BossPlan.Difficulty.values()) {
                for (var phase : BossTuning.field(entry, tier).bars()) {
                    int hp = phase.hp();
                    // The longest deck still needs several seconds of sustained fire per bar.
                    double dps = BossTuning.forTier(tier).sustainedDps();
                    assertTrue(hp >= Math.round(dps * (phase.spell() ? 9 : 7)), entry.id() + tier);
                    assertTrue(BossTuning.partyHealth(hp, 4) <= 2048, "health plus absorption " + entry.id());
                    assertEquals(hp, BossTuning.partyHealth(hp, 1));
                    assertEquals(Math.round(hp * 1.8), BossTuning.partyHealth(hp, 2));
                    assertEquals(Math.round(hp * 2.6), BossTuning.partyHealth(hp, 3));
                    assertEquals(3 * hp, BossTuning.partyHealth(hp, 4));
                    assertEquals(3 * hp, BossTuning.partyHealth(hp, 5));
                }
            }
        }
    }

    @Test void onlyThePrismriverSistersOfferTheExtraGroupFight() {
        var group = BossRoster.entries().get("prismriver");
        assertNotNull(group);
        var reachable = new HashSet<BossRoster.Entry>();
        var sisters = Set.of("lunasa_prismriver", "merlin_prismriver", "lyrica_prismriver");
        for (var entry : BossRoster.entries().values()) {
            if (entry == group) continue;
            var solo = BossRoster.byRole(ReverieDreams.id(entry.id()));
            assertSame(entry, solo);
            reachable.add(solo);
            var extra = BossRoster.groupFor(solo);
            if (sisters.contains(solo.id())) {
                assertSame(group, extra);
                reachable.add(extra);
            } else assertNull(extra);
        }
        assertEquals(98, reachable.size());
        assertNull(BossRoster.byRole(null));
        assertNull(BossRoster.byRole(ReverieDreams.id("not_a_boss")));
        assertNull(BossRoster.byRole(Identifier.parse("other:reimu")));
    }

    @Test void stagePreservesOriginalCardsAndSupportsAllFourLoadouts() throws IOException {
        var rows = new ArrayList<String>();
        rows.add("role	tier	width	name	response	hp	minDps	baselineSeconds	beginner	standard	skilled	expert");
        var rules = EnumSet.noneOf(BossCounter.Rule.class);
        for (var entry : BossRoster.entries().values()) {
            int prior = 0;
            var site = BossSite.of(entry.id());
            for (var d : BossPlan.Difficulty.values()) {
                var standard = BossPlan.build(entry, d);
                var plan = BossTuning.field(entry, d);
                var tuning = BossTuning.forTier(d);
                assertFalse(standard.stage());
                assertTrue(plan.stage());
                var receipt = plan.trial(Optional.empty());
                var codec = ResidentDefinition.Trial.CODEC;
                assertEquals(receipt, codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, receipt)
                        .getOrThrow()).getOrThrow());
                assertTrue(plan.totalHp() > prior, entry.id() + d);
                prior = plan.totalHp();
                assertEquals(standard.bars().size(), plan.bars().size());
                for (int i = 0; i < plan.bars().size(); i++) {
                    var phase = plan.bars().get(i);
                    assertEquals(standard.bars().get(i).card().id(), phase.card().id());
                    if (phase.spell()) assertEquals(standard.bars().get(i).ticks(), phase.ticks());
                    assertTrue(phase.killTicks(tuning.sustainedDps()) <= phase.ticks(), entry.id());
                }
                assertTrue(tuning.damage(100) <= tuning.damageCeiling());
                var counter = BossCounter.rule(plan.signature().technique(), 0);
                rules.add(counter);
                var row = new StringBuilder(String.format(Locale.ROOT, "%s\t%s\t%d\t%s\t%s\t%d\t%.2f\t%.1f",
                        entry.id(), d.id, entry.site().width(), plan.signature().name(), counter.hint,
                        plan.totalHp(), plan.requiredDps(), plan.simulatedTicks(tuning.sustainedDps()) / 20.0));
                for (var gear : BossBalance.PRESETS) {
                    var result = BossTuning.project(plan, gear);
                    assertTrue(result.ticks() > 0);
                    if (gear == BossBalance.PRESETS.get(d.ordinal()))
                        assertEquals(0, result.timeoutBar(), entry.id() + d);
                    row.append("\t").append(result.timeoutBar() == 0 ? result.ticks() / 20.0 : "T" + result.timeoutBar());
                }
                rows.add(row.toString());
            }
        }
        assertEquals(393, rows.size());
        assertEquals(EnumSet.allOf(BossCounter.Rule.class), rules);
        var path = System.getProperty("rd.test.fieldPlans");
        if (path != null) Files.write(Path.of(path), rows);
    }

    @Test void repeatedMoveBreakerAndDecisionsArePerDuel() {
        for (var id : BossRoster.entries().keySet()) {
            var brain = BossBrain.create(id);
            for (int i = 0; i < 120; i++) {
                var obs = new BossBrain.Observation(i / 40, false, i > 40, .55, i < 40 ? 2 : 7,
                        0, 0, 0, true, true, 0, 0, 0, 0);
                brain.next(obs, true);
                assertTrue(brain.repeats <= 2, id);
            }
            assertEquals(0, BossBrain.create(id).turn);
        }
    }

    @Test void cacheExpiresAndCannotBeReusedByTwoPlayersOrByDifferentRoles() {
        var pool = new ArenaPool();
        var shrine = BossSite.of("reimu");
        var other = BossSite.of("komano_aunn");
        var scene = new ArenaPool.Scene(shrine.map(), null, shrine);
        var lease = pool.acquire(UUID.randomUUID(), scene);
        assertEquals(ArenaProtection.field(lease.slot()), lease.dimension());
        pool.ready(lease);
        pool.release(null, lease);
        var now = System.nanoTime();
        var copy = BossSite.of("reimu");
        assertTrue(pool.reusable(lease.slot(), new ArenaPool.Scene(copy.map(), null, copy), now));
        assertFalse(pool.reusable(lease.slot(), scene, now + ArenaPool.LIFETIME));
        assertFalse(pool.reusable(lease.slot(), new ArenaPool.Scene(other.map(), null, other), now));
        var a = pool.acquire(UUID.randomUUID(), scene);
        var b = pool.acquire(UUID.randomUUID(), scene);
        assertEquals(lease.slot(), a.slot());
        assertNotEquals(a.slot(), b.slot());
        assertNotEquals(a.dimension(), b.dimension());
        pool.release(null, lease);
        assertEquals(2, pool.occupied());
    }

    @Test void rewardsRequireRealWinsAndCannotBeDoubledByRecovery() {
        var book = BossCollection.EMPTY;
        var id = BossRoster.entries().get("reimu").trial().challenge();
        for (var d : BossPlan.Difficulty.values()) {
            int before = book.stars();
            for (int i = 0; i < 4; i++) {
                var result = new ResidentChallengeResult(UUID.randomUUID(), id, d.id,
                        i == 0 ? ResidentChallengeResult.Outcome.DISCONNECT : ResidentChallengeResult.Outcome.WIN,
                        Map.of(ReverieDreams.id("eligible"), i == 1 ? 0.0 : 1.0,
                                ReverieDreams.id("phases_started"), 4.0, ReverieDreams.id("hits"), i == 2 ? 1.0 : 0.0));
                book = book.advance(result);
                assertSame(book, book.advance(result));
                int earned = i < 2 ? 0 : d.ordinal() + i - 1;
                assertEquals(before + earned, book.stars());
            }
            assertEquals(2, book.page("reimu", d).wins());
            assertEquals(1, book.page("reimu", d).flawless());
        }
        assertEquals(14, book.stars());
        assertEquals(10, book.recent().size());
        assertEquals(book, BossCollection.CODEC.parse(JsonOps.INSTANCE,
                BossCollection.CODEC.encodeStart(JsonOps.INSTANCE, book).getOrThrow()).getOrThrow());
    }
}

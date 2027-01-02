package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossPlanTest {
    @BeforeAll static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void everyPlanUsesItsOwnersCardsAndRealWindows() throws IOException {
        var rows = new ArrayList<String>();
        rows.add("id\tdifficulty\ttechnique\tname\thp\tdps\tbars\tphases (hp/ticks/cadence/card)");
        assertEquals(98, BossRoster.entries().size());
        for (var e : BossRoster.entries().values()) {
            int previous = 0;
            for (var d : BossPlan.Difficulty.values()) {
                var plan = BossPlan.build(e, d);
                assertEquals(d.id, plan.trial(Optional.empty()).difficulty());
                assertSame(e, BossRoster.byChallenge(plan.trial(Optional.empty()).challenge()));
                assertTrue(plan.bars().size() >= 4);
                assertTrue(plan.bars().getFirst().hp() > previous, e.id() + " " + d);
                long spells = plan.bars().stream().filter(BossPlan.Bar::spell).count();
                assertTrue(spells == e.cards().size(),
                        "Difficulty variant dropped or duplicated a slot: " + e.id() + " " + d);
                previous = plan.bars().getFirst().hp();
                var descriptions = new StringJoiner(" | ");
                var families = new HashSet<Identifier>();
                for (var bar : plan.bars()) {
                    assertEquals(e.key(), bar.card().characterKey());
                    assertTrue(bar.ticks() > 0 && bar.hp() > 0 && Double.isFinite(bar.requiredDps()));
                    assertTrue(bar.killTicks(plan.requiredDps() + .001) <= bar.ticks());
                    if (bar.spell()) assertTrue(families.add(BossCardFamilies.of(bar.card().id())),
                            e.id() + " " + d + " " + bar.card().id());
                    descriptions.add(bar.hp() + "/" + bar.ticks() + "/" + bar.cadence() + "/" +
                            (bar.spell() ? bar.card().id().getPath() : "-"));
                }
                rows.add(String.format(Locale.ROOT, "%s\t%s\t%s\t%s\t%d\t%.4f\t%d\t%s", e.id(), d.id,
                        plan.signature().technique(), plan.signature().name(), plan.totalHp(), plan.requiredDps(),
                        plan.bars().size(), descriptions));
            }
        }
        assertEquals(393, rows.size());
        var export = System.getProperty("rd.test.bossPlans");
        if (export != null) Files.write(Path.of(export), rows);
    }

    @Test void everyBarLeavesTimeToReacquireAfterDodging() {
        for (var entry : BossRoster.entries().values()) for (var tier : BossPlan.Difficulty.values()) {
            var gear = BossBalance.PRESETS.get(tier.ordinal());
            for (var plan : List.of(BossPlan.build(entry, tier), BossTuning.field(entry, tier))) {
                var context = entry.id() + " " + tier + " field=" + plan.stage();
                for (var bar : plan.bars()) {
                    assertTrue(bar.ticks() >= (bar.spell() ? 40 : 32) * 20, context);
                    assertTrue(bar.ticks() - gear.ticks(bar) >= 5 * 20, context + " " + bar.card().id());
                    if (bar.spell()) {
                        assertTrue(bar.ticks() > Math.ceilDiv(bar.card().originalFrames(), 3), context);
                    }
                }
            }
        }
    }

    @Test void clockSettlesEveryPlanAndHandlesDeadlinesAndClose() {
        for (var entry : BossRoster.entries().values()) for (var tier : BossPlan.Difficulty.values()) {
            var plan = BossPlan.build(entry, tier);
            var clock = new BossTimeline(plan);
            int now = 0;
            for (int i = 0; i < plan.bars().size(); i++) {
                var bar = plan.bars().get(i);
                assertEquals(i, clock.index());
                if (i > 0) assertEquals(bar.spell() ? BossTimeline.State.DECLARE : BossTimeline.State.TRANSITION,
                        clock.tick(now - 1, true));
                assertEquals(bar.spell() ? BossTimeline.State.SPELL : BossTimeline.State.NORMAL,
                        clock.tick(now, true));
                assertEquals(0, clock.age(now));
                now += bar.ticks();
                assertEquals(bar.spell() ? BossTimeline.State.EXPIRED : BossTimeline.State.BREAK,
                        clock.tick(now, !bar.spell()));
                clock.settle(now);
                now += tier.pause;
            }
            assertEquals(BossTimeline.State.VICTORY, clock.state());
            assertThrows(IllegalStateException.class, () -> clock.settle(0));
            clock.close();
            assertEquals(BossTimeline.State.CLOSED, clock.tick(now, false));
        }
        var score = new SpellScore();
        score.phaseCleared();
        score.spellExpired();
        assertFalse(score.captured(true));
        assertTrue(score.eligible());
        assertEquals(3000, score.points(true));
    }

    @Test void timeoutsReachTheLastBarInEveryArenaWithoutGrantingAnIdleWin() {
        for (var entry : BossRoster.entries().values()) for (var tier : BossPlan.Difficulty.values()) {
            for (var plan : List.of(BossPlan.build(entry, tier), BossTuning.field(entry, tier))) {
                var clock = new BossTimeline(plan);
                int now = 0;
                for (int i = 0; i < plan.bars().size(); i++) {
                    var bar = plan.bars().get(i);
                    var active = bar.spell() ? BossTimeline.State.SPELL : BossTimeline.State.NORMAL;
                    assertEquals(i, clock.index());
                    assertEquals(active, clock.tick(now, false));
                    now += bar.ticks();
                    assertEquals(active, clock.tick(now - 1, false));
                    assertEquals(BossTimeline.State.EXPIRED, clock.tick(now, false));
                    boolean last = i + 1 == plan.bars().size();
                    assertEquals(last ? BossTimeline.State.FAILED : BossTimeline.State.TRANSITION, clock.settle(now));
                    if (!last) now += tier.pause;
                }
                assertEquals(BossTimeline.State.FAILED, clock.tick(now + 1, true));
                var slow = BossTuning.project(plan, new BossTuning.Loadout("slow", .01, 1, 0, 1));
                assertEquals(1, slow.timeoutBar());
                assertEquals(now, slow.ticks());
                assertEquals(now, plan.simulatedTicks(.01));
            }
        }
    }

    @Test void missedNormalCannotGiveFlawlessCreditOrCountAsAnExpiredSpell() {
        var score = new SpellScore();
        score.normalExpired();
        score.phaseCleared();
        assertEquals(1, score.expiredNormals());
        assertEquals(0, score.expiredSpells());
        assertFalse(score.captured(true));
        assertEquals(3000, score.points(true));
        var win = new ResidentChallengeResult(UUID.randomUUID(), ReverieDreams.id("boss/rumia"),
                "hard", ResidentChallengeResult.Outcome.WIN, Map.of(
                ReverieDreams.id("eligible"), 1.0, ReverieDreams.id("phases_started"), 2.0,
                ReverieDreams.id("expired_normals"), 1.0));
        var page = BossJournal.advance(BossJournal.Page.EMPTY, win);
        assertEquals(1, page.wins());
        assertEquals(0, page.flawless());
    }

    @Test void stageTimersCaptureAndDefeatAccounting() {
        var stats = new ChallengeStats(20, 0, 0, 1);
        stats.startPhase(0, 100, 10, false);
        stats.damage(true, ChallengeStats.Family.MELEE, 10, 0);
        stats.endPhase(20, true);
        stats.action(ChallengeStats.Action.BOMB);
        stats.startPhase(44, 200, 20, true);
        var card = ReverieDreams.id("touhou/test/name");
        stats.combatSample(card, 40, 24);
        stats.endPhase(84, true);
        stats.startPhase(108, 100, 10, false);
        var metrics = new HashMap<Identifier, Double>();
        stats.write(metrics, 128);
        metrics.put(ReverieDreams.id("eligible"), 1.0);
        var loss = new ResidentChallengeResult(UUID.randomUUID(), ReverieDreams.id("boss/cirno"),
                "hard", ResidentChallengeResult.Outcome.LOSS, metrics);
        assertEquals(80, BossJournal.metric(loss, "combat_ticks"));
        assertEquals(48, BossJournal.metric(loss, "transition_ticks"));
        assertEquals(2.5, BossJournal.metric(loss, "dps"));
        assertEquals(20, BossJournal.metric(loss, "phase/2/shots_per_second"));
        var page = BossJournal.advance(BossJournal.Page.EMPTY, loss);
        assertEquals(1, page.defeats().get("3D"));
        assertEquals(List.of(card), page.cards());
        assertEquals(24, page.peak());
        assertSame(page, BossJournal.advance(page, loss));
        var codec = BossJournal.Page.CODEC;
        assertEquals(page, codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, page).getOrThrow()).getOrThrow());
    }

    @Test void bombHitOrAssistanceDisqualifiesCapture() {
        for (int i = 0; i < 3; i++) {
            var stats = new ChallengeStats(20, 0, 0, 1);
            stats.startPhase(0, 60, 10, true);
            if (i == 0) stats.action(ChallengeStats.Action.BOMB);
            if (i == 1) stats.damage(false, ChallengeStats.Family.MELEE, 0, 1);
            stats.combatSample(ReverieDreams.id("test"), 15, 12);
            stats.endPhase(40, true);
            var metrics = new HashMap<Identifier, Double>();
            stats.write(metrics, 40);
            metrics.put(ReverieDreams.id("eligible"), i < 2 ? 1.0 : 0.0);
            var win = new ResidentChallengeResult(UUID.randomUUID(), ReverieDreams.id("boss/cirno"),
                    "hard", ResidentChallengeResult.Outcome.WIN, metrics);
            var page = BossJournal.advance(BossJournal.Page.EMPTY, win);
            assertTrue(page.cards().isEmpty());
            assertEquals(i < 2 ? 1 : 0, page.wins());
        }
    }
}

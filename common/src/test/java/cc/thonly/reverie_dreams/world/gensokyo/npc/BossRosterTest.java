package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpell;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpells;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossRosterTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void duelCardsHaveDistinctTrajectoriesAndCues() {
        var trajectories = new HashSet<List<DuelPatterns.Shot>>();
        var muzzles = new HashSet<List<Vec3>>();
        var cues = new HashSet<Identifier>();
        for (var entry : BossRoster.entries().values()) {
            for (var spell : entry.deck().repertoire()) {
                if (spell.patternFactory() != null) continue;
                String label = spell.id().toString();
                var card = DuelPatterns.require(spell.id());
                assertTrue(cues.add(card.sound()), label);
                assertEquals("duel/" + spell.id().getPath(), card.sound().getPath());
                var sequence = new ArrayList<DuelPatterns.Shot>();
                var shape = new ArrayList<Vec3>();
                for (int beat = 0; beat < 24; beat++) {
                    assertTrue(card.interval(beat) >= 6, label);
                    int count = sequence.size();
                    for (int i = 0; i < card.lanes(); i++) {
                        var shot = card.plot(i, beat);
                        if (shot == null) continue;
                        assertTrue(Math.abs(shot.x()) <= 4.5 && Math.abs(shot.y()) <= 1.6
                                && Math.abs(shot.z()) <= 3 && Math.abs(shot.aimX()) <= 6
                                && Math.abs(shot.aimY()) <= 1 && shot.speed() > 0 && shot.speed() <= .5, label);
                        assertFalse(shot.motion().isEmpty(), label);
                        for (var segment : shot.motion()) {
                            assertTrue(segment.at() >= 0 && segment.at() < 70 && Float.isFinite(segment.value()), label);
                        }
                        sequence.add(shot);
                        shape.add(new Vec3(shot.x(), shot.y(), shot.z()));
                    }
                    assertTrue(sequence.size() > count, label);
                }
                // Exclude identity, cadence, projectile, sound and colors from both comparisons.
                assertTrue(trajectories.add(sequence), label);
                assertTrue(muzzles.add(shape), label);
            }
        }
        assertEquals(253, cues.size());
        assertEquals(cues, DuelPatterns.soundIds().collect(Collectors.toSet()));
    }

    @Test void everyEncounterHasAPlayableSequence() {
        var owners = TouhouSpells.catalog().stream().map(s -> s.characterKey()).filter(Objects::nonNull)
                .map(key -> key.substring(key.lastIndexOf('.') + 1)).collect(Collectors.toSet());
        assertEquals(owners, BossRoster.entries().keySet());
        var arranged = new HashSet<String>();
        var covered = new HashSet<Identifier>();
        for (var entry : BossRoster.entries().values()) {
            var plan = BossPlan.build(entry, BossPlan.Difficulty.NORMAL);
            assertTrue(entry.cards().size() >= 2, entry.id());
            var style = BossScore.style(entry.id());
            assertNotEquals(style.lead(), style.answer());
            for (var card : entry.deck().repertoire()) {
                covered.add(card.id());
                assertEquals(entry.key(), card.characterKey());
                if (card.patternFactory() == null) {
                    assertNotNull(DuelPatterns.require(card.id()));
                }
            }
            assertEquals(entry.deck().repertoire().stream().map(c -> BossCardFamilies.of(c.id())).collect(Collectors.toSet()),
                    entry.cards().stream().map(c -> BossCardFamilies.of(c.id())).collect(Collectors.toSet()));
            assertEquals(entry.cards().size() * 2 + (plan.signature().technique() == BossSignature.Technique.PHOENIX ? 1 : 0),
                    plan.bars().size(), entry.id());
            assertEquals("boss/" + entry.id(), entry.trial().challenge().getPath());
            assertTrue(entry.trial().defeatTarget());
            assertTrue(entry.cadence() >= 30);
            var families = new HashSet<Identifier>();
            for (var card : entry.cards()) {
                assertEquals(entry.key(), card.characterKey());
                assertTrue(families.add(BossCardFamilies.of(card.id())), entry.id());
                if (entry.deck().signatureCard(card)) arranged.add(entry.id());
            }
            for (int stage = 0; stage < plan.bars().size(); stage++) {
                String file = "/data/reverie_dreams/skin_config/" + entry.skinId(stage) + ".json";
                assertNotNull(getClass().getResource(file), file);
            }
        }
        for (var card : TouhouSpells.catalog()) assertTrue(covered.contains(card.id()), card.id().toString());
        assertEquals(Set.of("alice", "erin", "huziwara_no_mokou", "kagiyama_hina", "kawasiro_nitori",
                "kochiuya_sanae", "moriya_suwako", "wriggle_nightbug"), arranged);
    }

    @Test void translationsCannotMergeOrSplitEncounterSlots() {
        for (boolean identical : new boolean[]{true, false}) {
            var translated = TouhouSpells.catalog().stream().map(card -> new TouhouSpell(card.id(),
                    identical ? "同一个译名" : card.id().toString(), card.originalFrames(),
                    card.patternFactory(), card.characterKey())).toList();
            var roster = BossDefinitions.build(translated);
            for (var original : BossRoster.entries().values()) {
                var renamed = roster.get(original.id());
                assertEquals(original.cards().stream().map(TouhouSpell::id).toList(),
                        renamed.cards().stream().map(TouhouSpell::id).toList(), original.id());
                for (var tier : BossPlan.Difficulty.values()) {
                    assertSameBars(BossPlan.build(original, tier), BossPlan.build(renamed, tier));
                    assertSameBars(BossTuning.field(original, tier), BossTuning.field(renamed, tier));
                }
            }
        }
    }

    private static void assertSameBars(BossPlan expected, BossPlan actual) {
        var context = expected.entry().id() + " " + expected.difficulty() + " field=" + expected.stage();
        assertEquals(expected.bars().size(), actual.bars().size(), context);
        for (int i = 0; i < expected.bars().size(); i++) {
            var a = expected.bars().get(i);
            var b = actual.bars().get(i);
            assertEquals(a.card().id(), b.card().id(), context);
            assertEquals(a.spell(), b.spell(), context);
            assertEquals(a.hp(), b.hp(), context);
            assertEquals(a.ticks(), b.ticks(), context);
            assertEquals(a.cadence(), b.cadence(), context);
            assertEquals(a.enhanced(), b.enhanced(), context);
        }
    }

    @Test void familiesKeepSeparateNumbersAndCrossNumberAliases() {
        var playable = TouhouSpells.catalog().stream().filter(s -> s.patternFactory() != null)
                .collect(Collectors.toMap(TouhouSpell::id, TouhouSpell::characterKey));
        playable.forEach((id, owner) -> {
            var canonical = BossCardFamilies.of(id);
            assertEquals(owner, playable.get(canonical), id.toString());
            assertEquals(canonical, BossCardFamilies.of(canonical));
        });
        assertEquals(551, playable.keySet().stream().map(BossCardFamilies::of).distinct().count());
        assertNotEquals(BossCardFamilies.of(ReverieDreams.id("touhou/th07/s02_004_normal")),
                BossCardFamilies.of(ReverieDreams.id("touhou/th07/s02_004_hard")));
        assertEquals(BossCardFamilies.of(ReverieDreams.id("touhou/th13/s05_059_normal")),
                BossCardFamilies.of(ReverieDreams.id("touhou/th13/s06_060_normal")));
    }

    @Test void invalidDeclarationsIdentifyTheRoleAtRegistration() {
        var registry = new BossDefinitions(TouhouSpells.catalog());
        var role = BossRoster.require("rumia");
        var missing = assertThrows(IllegalStateException.class, () -> registry.add(role.id(), "medium_orb",
                role.color(), role.cadence(), role.signature(), id -> null, role.brainFactory(), null));
        assertTrue(missing.getMessage().contains(role.id()));
        Runnable register = () -> registry.add(role.id(), "medium_orb", role.color(), role.cadence(),
                role.signature(), id -> role.site(), role.brainFactory(), null);
        register.run();
        var duplicate = assertThrows(IllegalStateException.class, register::run);
        assertTrue(duplicate.getMessage().contains(role.id()));
    }
}

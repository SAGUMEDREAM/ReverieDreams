package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChallengeStatsTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private final Map<Identifier, Double> metrics = new HashMap<>();
    private double value(String key) { return metrics.get(ReverieDreams.id(key)); }

    @Test
    void excludesLockWaitAndSeparatesPhasesAndAbsorption() {
        var stats = new ChallengeStats(40, 20, 12, 30);
        stats.action(ChallengeStats.Action.BOMB);
        stats.write(metrics, 80);
        assertEquals(0, value("combat_ticks"));
        assertEquals(0, value("dps"));
        stats.startPhase(100);
        stats.damage(true, ChallengeStats.Family.LUNAR, 8, 2);
        stats.damage(false, ChallengeStats.Family.LASER, 0, 3);
        stats.damage(false, ChallengeStats.Family.BULLET, 0, 0);
        stats.damage(false, ChallengeStats.Family.PIERCING, Float.NaN, 2);
        stats.action(ChallengeStats.Action.GRAZE);
        stats.startPhase(120);
        stats.damage(false, ChallengeStats.Family.BULLET, 2, 0);
        stats.action(ChallengeStats.Action.BOMB);
        stats.write(metrics, 160);
        assertEquals(60, value("combat_ticks"));
        assertEquals(20, value("phase/1/combat_ticks"));
        assertEquals(40, value("phase/2/combat_ticks"));
        assertEquals(10, value("damage_dealt"));
        assertEquals(8, value("damage_dealt_health"));
        assertEquals(2, value("damage_dealt_absorbed"));
        assertEquals(10, value("damage_dealt/lunar"));
        assertEquals(10.0 / 3, value("dps"), 0.0001);
        assertEquals(10, value("phase/1/dps"));
        assertEquals(0, value("phase/2/dps"));
        assertEquals(5, value("damage_taken"));
        assertEquals(2, value("damage_taken_hits"));
        assertEquals(3, value("phase/1/damage_taken/laser"));
        assertEquals(1, value("grazes"));
        assertEquals(1, value("bombs"));
        assertEquals(0, value("phase/1/bombs"));
        assertEquals(1, value("phase/2/bombs"));
        assertEquals(40, value("start_max_health"));
    }

    @Test
    void aggregatesOnlyComparableCompletedFights() throws IOException {
        var results = new ArrayList<ResidentChallengeResult>();
        var outcomes = ResidentChallengeResult.Outcome.values();
        for (var outcome : outcomes) {
            results.add(new ResidentChallengeResult(UUID.randomUUID(), ReverieDreams.id("trial"), "normal", outcome,
                    Map.of(ReverieDreams.id("combat_ticks"), 60.0)));
        }
        results.add(new ResidentChallengeResult(UUID.randomUUID(), ReverieDreams.id("trial"), "normal",
                ResidentChallengeResult.Outcome.WIN, Map.of(ReverieDreams.id("combat_ticks"), 100.0)));
        results.add(new ResidentChallengeResult(UUID.randomUUID(), ReverieDreams.id("trial"), "hard",
                ResidentChallengeResult.Outcome.TIMEOUT, Map.of()));
        var lines = ChallengeHistory.overviewLines(results);
        assertEquals(2, lines.size());
        var original = Language.getInstance();
        try {
            Language.inject(language("zh_cn", original));
            assertTrue(lines.getFirst().getString().contains("2 胜 / 4 场（50%）  通关中位 4.0 秒  最快 3.0 秒  未结算 3"));
            assertTrue(lines.getLast().getString().contains("hard  0 胜 / 1 场"));
            Language.inject(language("ja_jp", original));
            assertTrue(lines.getFirst().getString().contains("4 戦中 2 勝（50%）"));
        } finally {
            Language.inject(original);
        }
    }

    @Test
    void challengePromptsShowLabelsInsteadOfRawCommands() throws IOException {
        var original = Language.getInstance();
        var plan = BossTuning.field(BossRoster.require("rumia"), BossPlan.Difficulty.HARD);
        var leave = new ClickEvent.RunCommand("/touhou challenge leave");
        try {
            for (var locale : List.of("zh_cn", "zh_tw", "ja_jp", "en_us")) {
                Language.inject(language(locale, original));
                var preparing = ChallengeText.preparing(Component.literal("A%1$s"));
                assertTrue(preparing.getString().contains("A%1$s"));
                assertEquals(leave, preparing.getSiblings().getLast().getStyle().getClickEvent());
                var opening = ChallengeText.duel(plan).append(ChallengeText.command(ChallengeText.message("arena.leave"), "leave"));
                assertEquals(leave, opening.getSiblings().getLast().getStyle().getClickEvent());
                assertTrue(opening.getString().contains(plan.entry().name().getString()));
                assertTrue(opening.getString().contains("6"));
                var progress = ChallengeText.message("arena.progress", 42);
                assertTrue(progress.getString().contains("42%"));
                for (var text : List.of(preparing, progress, opening)) {
                    String visible = text.getString();
                    assertFalse(visible.contains("/touhou"), visible);
                    assertFalse(visible.contains("challenge.reverie_dreams."), visible);
                    assertFalse(visible.replace("A%1$s", "").contains("$s"), visible);
                }
                if (locale.equals("zh_cn")) {
                    assertEquals("准备中 · A%1$s [取消]", preparing.getString());
                    assertEquals("露米娅 · " + ChallengeText.difficulty(plan.difficulty()).getString() + " · 6 管血 [退出]",
                            opening.getString());
                }
            }
        } finally {
            Language.inject(original);
        }
    }

    @Test
    void settlementKeepsCombatDetailsBehindTheRightReportLink() throws IOException {
        var original = Language.getInstance();
        try {
            Language.inject(language("zh_cn", original));
            var role = BossRoster.require("rumia");
            for (boolean field : List.of(false, true)) {
                var result = new ResidentChallengeResult(UUID.randomUUID(), role.trial().challenge(), "hard",
                        ResidentChallengeResult.Outcome.LOSS, Map.of(ReverieDreams.id("field_trial"), field ? 1.0 : 0.0,
                        ReverieDreams.id("combat_ticks"), 2236.0, ReverieDreams.id("damage_dealt"), 268.63));
                var summary = ChallengeHistory.summary(result);
                assertEquals("露米娅 · 战败  1:51.8 [实战报告]", summary.getString());
                assertEquals(new ClickEvent.RunCommand("/touhou challenge " + (field ? "stage report" : "stats 1")),
                        summary.getSiblings().getLast().getStyle().getClickEvent());
                var win = ChallengeHistory.summary(new ResidentChallengeResult(UUID.randomUUID(), result.challenge(),
                        result.difficulty(), ResidentChallengeResult.Outcome.WIN, result.metrics()));
                assertEquals("露米娅 · 胜利  1:51.8 [实战报告]" + (field ? " [返程]" : ""), win.getString());
                if (field) {
                    assertEquals(new ClickEvent.RunCommand("/touhou challenge stage report"),
                            win.getSiblings().get(win.getSiblings().size() - 2).getStyle().getClickEvent());
                    assertEquals(new ClickEvent.RunCommand("/touhou challenge leave"),
                            win.getSiblings().getLast().getStyle().getClickEvent());
                }
            }
        } finally {
            Language.inject(original);
        }
    }

    @Test
    void invitationAndDashFollowTheClientLanguageWithoutChangingPlayerText() throws IOException {
        var original = Language.getInstance();
        var invite = Component.translatable("challenge.reverie_dreams.party.invite", "P%1$s",
                Component.literal("Reimu"), "hard");
        var dash = Component.translatable("challenge.reverie_dreams.combat.precise_dash", 15);
        try {
            var labels = Map.of("zh_cn", "精准冲刺", "zh_tw", "精準衝刺", "ja_jp", "ジャストダッシュ", "en_us", "Perfect dash");
            for (var entry : labels.entrySet()) {
                Language.inject(language(entry.getKey(), original));
                String message = invite.getString();
                for (String token : List.of("P%1$s", "Reimu", "hard", "60")) {
                    assertTrue(message.contains(token), message);
                }
                assertEquals(entry.getValue() + "  +15", dash.getString());
            }
        } finally {
            Language.inject(original);
        }
    }

    private static Language language(String locale, Language fallback) throws IOException {
        var entries = new HashMap<String, String>();
        String path = "/assets/reverie_dreams/lang/" + locale + ".json";
        try (var stream = ChallengeStatsTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            Language.loadFromJson(stream, entries::put);
        }
        return new Language() {
            @Override
            public String getOrDefault(String key, String defaultValue) {
                return entries.getOrDefault(key, fallback.getOrDefault(key, defaultValue));
            }

            @Override
            public boolean has(String key) {
                return entries.containsKey(key) || fallback.has(key);
            }

            @Override
            public boolean isDefaultRightToLeft() {
                return false;
            }

            @Override
            public FormattedCharSequence getVisualOrder(FormattedText text) {
                return fallback.getVisualOrder(text);
            }
        };
    }

    @Test
    void roleCanOfferMultipleTrialsInOneArenaAndPreserveItsOldTrial() throws Exception {
        var codec = ResidentDefinition.CODEC;
        ResidentDefinition old;
        try (var stream = getClass().getResourceAsStream("/data/reverie_dreams/gensokyo_npc/prototype.json")) {
            assertNotNull(stream);
            var json = JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            old = codec.parse(JsonOps.INSTANCE, json).getOrThrow();
            assertEquals(json, codec.encodeStart(JsonOps.INSTANCE, old).getOrThrow());
        }
        var legacy = old.trial().orElseThrow();
        var map = Optional.of(ReverieDreams.id("shared"));
        var a = new ResidentDefinition.Trial(legacy.pattern(), 120, ReverieDreams.id("a"), "normal", true, map, 80);
        var b = new ResidentDefinition.Trial(legacy.pattern(), 200, ReverieDreams.id("b"), "hard", true, map, 160);
        var first = new ResidentDefinition.ChallengeOption("A", a);
        var second = new ResidentDefinition.ChallengeOption("B", b);
        var role = withChallenges(old, List.of(first, second));
        var copy = codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, role).getOrThrow()).getOrThrow();
        assertEquals(List.of(legacy, a, b), copy.trials().toList());
        assertEquals(160, copy.trialFor(b.challenge()).orElseThrow().targetHealth());
        assertTrue(copy.trialFor(ReverieDreams.id("unknown")).isEmpty());
        assertTrue(codec.encodeStart(JsonOps.INSTANCE, withChallenges(old, List.of(first, first))).isError());
        assertTrue(codec.encodeStart(JsonOps.INSTANCE, withChallenges(old,
                List.of(new ResidentDefinition.ChallengeOption("duplicate", legacy)))).isError());
    }

    private static ResidentDefinition withChallenges(ResidentDefinition role, List<ResidentDefinition.ChallengeOption> options) {
        return new ResidentDefinition(role.name(), role.walkRadius(), role.visitOffset(), role.reward(), role.dialogue(),
                role.trial(), role.quests(), role.access(), role.story(), role.activities(), role.shared(), role.ysmModel(), options);
    }

    @Test
    void historyIsBoundedAndReceiptsRoundTrip() {
        var stats = new ChallengeStats(20, 0, 0, 0);
        stats.startPhase(10);
        stats.damage(true, ChallengeStats.Family.MELEE, 3, 0);
        stats.write(metrics, 10);
        assertTrue(Double.isFinite(value("dps")));
        List<ResidentChallengeResult> history = List.of();
        for (int i = 0; i < 15; i++) {
            var result = new ResidentChallengeResult(UUID.randomUUID(), ReverieDreams.id("test/" + i), "normal",
                    ResidentChallengeResult.Outcome.WIN, metrics);
            history = ChallengeHistory.prepend(history, result);
            assertEquals(history, ChallengeHistory.prepend(history, result));
        }
        assertEquals(10, history.size());
        assertEquals(ReverieDreams.id("test/14"), history.getFirst().challenge());
        assertEquals(ReverieDreams.id("test/5"), history.getLast().challenge());
        var codec = ResidentChallengeResult.CODEC.listOf();
        assertEquals(history, codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, history).getOrThrow()).getOrThrow());
    }
}

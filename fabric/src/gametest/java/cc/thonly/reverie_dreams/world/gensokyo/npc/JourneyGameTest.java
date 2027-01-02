package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.advancement.JourneyEvents;
import cc.thonly.reverie_dreams.advancement.JourneyGoal;
import cc.thonly.reverie_dreams.advancement.JourneyLog;
import cc.thonly.reverie_dreams.advancement.JourneyTravel;
import cc.thonly.reverie_dreams.registry.content.FumoTypes;
import cc.thonly.reverie_dreams.registry.content.advancement.RDBuiltInAdvancements;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.restaurant.Settlement;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static cc.thonly.reverie_dreams.advancement.JourneyGoal.ACCEPT_QUEST;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BEAT_KOISHI;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BEAT_REIMU;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BULLET_ART;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BUSY;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BUSY_DAY;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CAPTURE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CARD_ALBUM;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CHAMPION;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.COLORS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CONCERT;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.COUNT_UP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CROWDED;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.DAMAGE_UP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.DELIGHTED;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.EARTH_FAMILY;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.FIFTY_CARDS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.FINISH_QUEST;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.FIRST_WIN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HANDYMAN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HELPER;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HEROINES;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.INSTRUMENTS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.IZAKAYA_LEGEND;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.LUNAR_HIT;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.LUNATIC;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.MAX_POWER;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.NO_BOMB;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.NO_HIT;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PERFECT;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PERFORM;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PHOTOGRAPHER;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PLUSHIES;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PLUSH_FAMILY;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PLUSH_TOWN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PRECISION_UP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.RAPID_UP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.REGULAR;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.RELOAD;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SCARLET_FAMILY;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SELFIE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SHAPES;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SPEED_UP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.TEN_CARDS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.TEN_WINS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.THREE_WINS;

public final class JourneyGameTest {
    private static boolean done(ServerPlayer player, ResourceKey<Advancement> key) {
        var entry = player.level().getServer().getAdvancements().get(key.identifier());
        return player.getAdvancements().getOrStartProgress(entry).isDone();
    }

    private static void check(GameTestHelper test, ServerPlayer player, JourneyGoal... goals) {
        for (var goal : goals) test.assertTrue(done(player, goal.key), "missing " + goal);
    }

    @GameTest
    public void firstTickAndPrerequisites(GameTestHelper test) {
        var p = test.makeMockServerPlayerInLevel();
        p.tick();
        test.assertTrue(done(p, RDBuiltInAdvancements.JOURNEY), "automatic entry");
        test.assertTrue(!done(p, RDBuiltInAdvancements.ROOT), "no free guide");
        for (var goal : JourneyGoal.values()) {
            var entry = p.level().getServer().getAdvancements().get(goal.key.identifier());
            test.assertTrue(entry != null && entry.value().parent().isPresent(), "missing child " + goal);
        }
        for (var goal : List.of(SPEED_UP, DAMAGE_UP, PRECISION_UP, COUNT_UP, RAPID_UP, MAX_POWER, PERFORM,
                LUNAR_HIT, RELOAD, FINISH_QUEST)) {
            goal.grant(p);
            test.assertTrue(!done(p, goal.key), "skipped parent " + goal);
        }
        var instrument = RDItems.VIOLIN.createStack();
        p.getInventory().add(instrument.copy());
        p.inventoryMenu.broadcastChanges();
        JourneyEvents.perform(p, instrument);
        check(test, p, PERFORM);
        test.succeed();
    }

    @GameTest
    public void inventoryCollections(GameTestHelper test) {
        var p = test.makeMockServerPlayerInLevel();
        for (int i = 0; i < 6; i++)
            CriteriaTriggers.INVENTORY_CHANGED.trigger(p, p.getInventory(), new ItemStack(FumoTypes.REIMU.item()));
        test.assertTrue(JourneyLog.of(p).get("plush") == 1 && !done(p, PLUSHIES.key), "duplicate plush");
        for (var fumo : FumoTypes.getView())
            CriteriaTriggers.INVENTORY_CHANGED.trigger(p, p.getInventory(), new ItemStack(fumo.item()));
        check(test, p, HEROINES, SCARLET_FAMILY, EARTH_FAMILY, PLUSH_FAMILY, PLUSHIES, PLUSH_TOWN);
        for (var item : List.of(RDItems.TRUMPET, RDItems.KEYBOARD, RDItems.VIOLIN)) {
            var stack = item.createStack();
            CriteriaTriggers.INVENTORY_CHANGED.trigger(p, p.getInventory(), stack);
            JourneyEvents.perform(p, stack);
        }
        check(test, p, INSTRUMENTS, CONCERT);
        int color = 0;
        for (var type : List.of(DanmakuTypes.AMULET, DanmakuTypes.ARROWHEAD, DanmakuTypes.BALL, DanmakuTypes.BUBBLE,
                DanmakuTypes.BULLET, DanmakuTypes.FIREBALL, DanmakuTypes.KUNAI, DanmakuTypes.RICE, DanmakuTypes.STAR, DanmakuTypes.NOTE)) {
            var stack = DanmakuTypes.random(type).create();
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(++color));
            JourneyEvents.crafted(p, stack);
            CriteriaTriggers.INVENTORY_CHANGED.trigger(p, p.getInventory(), stack);
        }
        check(test, p, COLORS, SHAPES, BULLET_ART);
        test.succeed();
    }

    @GameTest
    public void ordersAndPhotos(GameTestHelper test) {
        var p = test.makeMockServerPlayerInLevel();
        var failed = new Settlement(Optional.empty(), Settlement.Outcome.ANGRY, 0, 0, Optional.empty());
        JourneyEvents.order(p, p, failed);
        test.assertTrue(!done(p, RDBuiltInAdvancements.WAITER), "failed order");
        var success = new Settlement(Optional.empty(), Settlement.Outcome.SUCCESS, 3, 2, Optional.empty());
        for (int i = 0; i < 50; i++) JourneyEvents.order(p, p, success);
        check(test, p, REGULAR, DELIGHTED, BUSY, CROWDED);
        test.assertTrue(!done(p, IZAKAYA_LEGEND.key), "one customer counted as ten");
        for (int i = 0; i < 5; i++) JourneyTravel.photo(p, i == 0);
        check(test, p, SELFIE, PHOTOGRAPHER);
        test.assertTrue(done(p, RDBuiltInAdvancements.TAKING_PHOTO), "first photo");
        test.succeed();
    }

    @GameTest
    public void readHistoricalProgress(GameTestHelper test) {
        var p = test.makeMockServerPlayerInLevel();
        var completed = new HashMap<Identifier, ResidentQuestProfile.Stamp>();
        for (int i = 0; i < 15; i++) completed.put(ReverieDreams.id("test/q" + i),
                new ResidentQuestProfile.Stamp(Optional.of(2L), Optional.of(5L)));
        JourneyHistory.quests(p, new ResidentQuestProfile(Map.of(), completed, false, Map.of(), Optional.empty()));
        check(test, p, ACCEPT_QUEST, FINISH_QUEST, HELPER, HANDYMAN, BUSY_DAY);
        var book = new HashMap<String, BossJournal.Page>();
        var session = UUID.randomUUID();
        for (var boss : BossRoster.entries().values()) {
            for (var difficulty : BossPlan.Difficulty.values()) {
                var cards = boss.deck().forDifficulty(difficulty).stream().map(card -> card.id()).toList();
                book.put(boss.id() + "/" + difficulty.name().toLowerCase(Locale.ROOT),
                        new BossJournal.Page(session, 1, 1, 1, 0, 10, 10, 10, 10, Map.of(), cards, 0, 0, 0));
            }
        }
        var result = new ResidentChallengeResult(session, ReverieDreams.id("boss/cirno"), "lunatic",
                ResidentChallengeResult.Outcome.WIN, Map.of(ReverieDreams.id("bombs"), 0.0));
        JourneyHistory.result(p, "cirno", result, book);
        check(test, p, FIRST_WIN, THREE_WINS, TEN_WINS, CHAMPION, BEAT_REIMU, BEAT_KOISHI, CAPTURE,
                TEN_CARDS, FIFTY_CARDS, CARD_ALBUM, NO_HIT, NO_BOMB, LUNATIC, PERFECT);
        test.succeed();
    }
}

package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.advancement.JourneyEvents;
import cc.thonly.reverie_dreams.advancement.JourneyGoal;
import cc.thonly.reverie_dreams.advancement.JourneyLog;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static cc.thonly.reverie_dreams.advancement.JourneyGoal.ACCEPT_QUEST;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BEAT_CIRNO;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BEAT_FLANDRE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BEAT_KOISHI;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BEAT_MARISA;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BEAT_REIMU;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BEAT_REMILIA;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BEAT_SAKUYA;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BEAT_SATORI;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BUSY_DAY;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CAPTURE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CARD_ALBUM;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CHAMPION;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.FIFTY_CARDS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.FINISH_QUEST;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.FIRST_WIN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HANDYMAN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HARD_WIN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HELPER;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.LUNATIC;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.NINE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.NO_BOMB;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.NO_HIT;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.ONE_LIFE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PERFECT;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.REMATCH;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SPELL_RULES;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.TEN_CARDS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.TEN_WINS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.THREE_WINS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.UNARMORED;

final class JourneyHistory {
    private static final Map<String, JourneyGoal> FEATURED = Map.of(
            "reimu", BEAT_REIMU, "marisa", BEAT_MARISA, "cirno", BEAT_CIRNO,
            "sakuya", BEAT_SAKUYA, "remilia", BEAT_REMILIA, "flandre", BEAT_FLANDRE,
            "komeiji_satori", BEAT_SATORI, "komeiji_koishi", BEAT_KOISHI);
    private static final Set<Identifier> SALES = new HashSet<>();
    static {
        for (var request : SettlementRequest.values()) if (request.sale()) SALES.add(request.id());
    }

    static void restore(ServerPlayer player, ResidentQuestProfile profile) {
        if (profile != null) quests(player, profile);
        try {
            journal(player, BossJournal.read(player.level().getServer(), player.getUUID()));
        } catch (IOException error) {
            LogUtils.getLogger().warn("Could not read duel history for {}", player.getUUID(), error);
        }
    }

    static void quests(ServerPlayer player, ResidentQuestProfile profile) {
        int completed = 0;
        var days = new HashMap<Long, Integer>();
        for (var entry : profile.completed().entrySet()) {
            if (SALES.contains(entry.getKey()) || ResidentBonds.isGift(entry.getKey())) continue;
            completed++;
            var stamp = entry.getValue();
            stamp.day().ifPresent(day -> days.merge(day, stamp.daily(), Integer::sum));
        }
        if (!profile.active().isEmpty() || completed > 0) ACCEPT_QUEST.grant(player);
        if (completed > 0) FINISH_QUEST.grant(player);
        if (completed >= 5) HELPER.grant(player);
        if (completed >= 15) HANDYMAN.grant(player);
        if (days.values().stream().anyMatch(n -> n >= 3)) BUSY_DAY.grant(player);
        JourneyEvents.citizen(player);
    }

    static void result(ServerPlayer player, String opponent, ResidentChallengeResult result,
                       Map<String, BossJournal.Page> book) {
        if (result.outcome() == ResidentChallengeResult.Outcome.WIN) {
            if (JourneyLog.of(player).has("lost_to", opponent)) REMATCH.grant(player);
            if (BossJournal.metric(result, "bombs") == 0) NO_BOMB.grant(player);
            if (BossJournal.metric(result, "used_life") == 0) ONE_LIFE.grant(player);
            if (BossJournal.metric(result, "wore_armor") == 0) UNARMORED.grant(player);
            if (BossJournal.metric(result, "damage_taken_hits") == 0 && BossJournal.metric(result, "hits") == 0) {
                NO_HIT.grant(player);
                if (result.difficulty().equals("lunatic")) PERFECT.grant(player);
            }
        }
        journal(player, book);
    }

    private static void journal(ServerPlayer player, Map<String, BossJournal.Page> book) {
        if (book.isEmpty()) return;
        SPELL_RULES.grant(player);
        Set<String> winners = new HashSet<>();
        Set<Identifier> cards = new HashSet<>();
        var log = JourneyLog.of(player);
        for (var row : book.entrySet()) {
            String[] parts = row.getKey().split("/", 2);
            var page = row.getValue();
            String id = parts[0];
            cards.addAll(page.cards());
            if (page.defeats().keySet().stream().anyMatch(stage -> stage.endsWith("D"))) {
                log.collect("lost_to", id);
                if (id.equals("cirno")) NINE.grant(player);
            }
            if (page.wins() == 0) continue;
            winners.add(id);
            if (FEATURED.containsKey(id)) FEATURED.get(id).grant(player);
            if (row.getKey().endsWith("/hard")) HARD_WIN.grant(player);
            if (row.getKey().endsWith("/lunatic")) LUNATIC.grant(player);
            if (page.flawless() > 0) {
                NO_BOMB.grant(player);
                NO_HIT.grant(player);
                if (row.getKey().endsWith("/lunatic")) PERFECT.grant(player);
            }
        }
        if (!winners.isEmpty()) FIRST_WIN.grant(player);
        if (winners.size() >= 3) THREE_WINS.grant(player);
        if (winners.size() >= 10) TEN_WINS.grant(player);
        if (winners.containsAll(FEATURED.keySet())) CHAMPION.grant(player);
        if (!cards.isEmpty()) CAPTURE.grant(player);
        if (cards.size() >= 10) TEN_CARDS.grant(player);
        if (cards.size() >= 50) FIFTY_CARDS.grant(player);
        if (!cards.isEmpty() && hasAlbum(cards)) CARD_ALBUM.grant(player);
    }

    private static boolean hasAlbum(Set<Identifier> cards) {
        for (var id : FEATURED.keySet()) {
            var deck = BossRoster.require(id).deck();
            for (var difficulty : BossPlan.Difficulty.values())
                for (var card : deck.forDifficulty(difficulty))
                    if (!cards.contains(card.id())) return false;
        }
        return true;
    }
}

package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentChallengeResult.Outcome;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentChallengeResult.Recording;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

/** One ledger per player, independent of the rotating challenge history. */
final class BossJournal {
    record Page(UUID session, int fights, int wins, int flawless, int score, long bestTicks, long winTicks,
                long activeTicks, double damage, Map<String, Integer> defeats, List<Identifier> cards,
                int peak, int captures, int pendingPoints) {
        static final Codec<Page> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.STRING_CODEC.fieldOf("session").forGetter(Page::session),
                Codec.INT.fieldOf("fights").forGetter(Page::fights),
                Codec.INT.fieldOf("wins").forGetter(Page::wins),
                Codec.INT.fieldOf("flawless").forGetter(Page::flawless),
                Codec.INT.fieldOf("best_score").forGetter(Page::score),
                Codec.LONG.fieldOf("best_ticks").forGetter(Page::bestTicks),
                Codec.LONG.fieldOf("win_ticks").forGetter(Page::winTicks),
                Codec.LONG.fieldOf("active_ticks").forGetter(Page::activeTicks),
                Codec.DOUBLE.fieldOf("damage").forGetter(Page::damage),
                Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("defeats").forGetter(Page::defeats),
                Identifier.CODEC.listOf().fieldOf("cards").forGetter(Page::cards),
                Codec.INT.fieldOf("peak").forGetter(Page::peak),
                Codec.INT.fieldOf("captures").forGetter(Page::captures),
                Codec.intRange(0, 5).optionalFieldOf("pending_points", 0).forGetter(Page::pendingPoints)
        ).apply(i, Page::new));

        static final Page EMPTY = new Page(new UUID(0, 0), 0, 0, 0, 0, 0, 0, 0, 0, Map.of(), List.of(), 0, 0, 0);

        Page withPendingPoints(int points) {
            return new Page(session, fights, wins, flawless, score, bestTicks, winTicks, activeTicks, damage,
                    defeats, cards, peak, captures, points);
        }
    }

    private static final Codec<Map<String, Page>> CODEC = Codec.unboundedMap(Codec.STRING, Page.CODEC);

    static Map<String, Page> read(MinecraftServer server, UUID player) throws IOException {
        return ResidentFiles.read(ResidentFiles.bossJournal(server, player), CODEC).orElse(Map.of());
    }

    static double metric(ResidentChallengeResult r, String name) {
        return r.metrics().getOrDefault(ReverieDreams.id(name), 0.0);
    }

    static Page advance(Page old, ResidentChallengeResult r) {
        // Arena recovery dispatches each player's sessions in order. Only the latest can be replayed.
        boolean won = r.outcome() == Outcome.WIN;
        if (old.session().equals(r.session()) || metric(r, "eligible") != 1 ||
                !(won || r.outcome() == Outcome.LOSS || r.outcome() == Outcome.TIMEOUT)) return old;
        int stage = (int) metric(r, "phases_started");
        if (stage < 1) return old;
        var failures = new TreeMap<>(old.defeats());
        if (!won) failures.merge(stage + (r.outcome() == Outcome.TIMEOUT ? "T" : "D"), 1, Integer::sum);
        var cards = new LinkedHashSet<>(old.cards());
        int captures = old.captures();
        for (var key : r.metrics().keySet()) {
            if (!key.getNamespace().equals(ReverieDreams.MOD_ID)) continue;
            String[] parts = key.getPath().split("/", 5);
            if (parts.length != 5 || !parts[0].equals("phase") || !parts[2].equals("card")) continue;
            if (metric(r, "phase/" + parts[1] + "/captured") != 1) continue;
            cards.add(Identifier.fromNamespaceAndPath(parts[3], parts[4]));
            captures++;
        }
        long active = (long) metric(r, "combat_ticks");
        long time = active + (long) metric(r, "transition_ticks");
        boolean clean = won && metric(r, "expired_spells") == 0 && metric(r, "expired_normals") == 0
                && metric(r, "hits") == 0 && metric(r, "bombs") == 0;
        return new Page(r.session(), old.fights() + 1, old.wins() + (won ? 1 : 0),
                old.flawless() + (clean ? 1 : 0), Math.max(old.score(), (int) metric(r, "score")),
                won && (old.wins() == 0 || time < old.bestTicks()) ? time : old.bestTicks(),
                old.winTicks() + (won ? time : 0), old.activeTicks() + active, old.damage() + metric(r, "damage_dealt"),
                Map.copyOf(failures), List.copyOf(cards), Math.max(old.peak(), (int) metric(r, "peak_projectiles")), captures, 0);
    }

    static Recording record(MinecraftServer server, UUID playerId, ResidentChallengeResult result) {
        var player = server.getPlayerList().getPlayer(playerId);
        int capture = metric(result, "capture_point") == 1 && result.outcome() == Outcome.WIN ? 1 : 0;
        var entry = BossRoster.byChallenge(result.challenge());
        var difficulty = BossPlan.Difficulty.parse(result.difficulty());
        int newCards = 0;
        int points = capture;
        try {
            if (entry == null || difficulty.isEmpty()) {
                if (capture == 0) return Recording.ALREADY_HANDLED;
                if (!deliver(player, result.session(), capture)) return Recording.RETRY;
            } else {
                var book = new TreeMap<>(read(server, playerId));
                var key = entry.id() + "/" + difficulty.get().id;
                var old = book.getOrDefault(key, Page.EMPTY);
                var next = advance(old, result);
                if (old.pendingPoints() > 0 && !old.session().equals(result.session())) return Recording.RETRY;
                if (next == old) {
                    if (old.pendingPoints() == 0) return Recording.ALREADY_HANDLED;
                    points = old.pendingPoints();
                } else {
                    if (old.wins() == 0 && next.wins() == 1) points += difficulty.get().ordinal() + 1;
                    newCards = next.cards().size() - old.cards().size();
                    boolean firstWin = next.wins() > old.wins() && !BossSongbook.won(book, entry.id());
                    book.put(key, next.withPendingPoints(points));
                    ResidentFiles.write(ResidentFiles.bossJournal(server, playerId), CODEC, book);
                    if (player != null) JourneyHistory.result(player, entry.id(), result, book);
                    if (firstWin) BossSongbook.firstWin(player, entry.id(), false);
                }
                if (points > 0) {
                    if (!deliver(player, result.session(), points)) return Recording.RETRY;
                    book.put(key, next.withPendingPoints(0));
                    ResidentFiles.write(ResidentFiles.bossJournal(server, playerId), CODEC, book);
                }
            }
        } catch (IOException | RuntimeException ex) {
            LogUtils.getLogger().error("Could not update boss journal for {} session {}", playerId, result.session(), ex);
            return Recording.RETRY;
        }
        if (player == null || player.hasDisconnected()) return Recording.SAVED;
        try {
            if (points > capture) {
                player.sendSystemMessage(message("reward.first",
                        entry.name(), result.difficulty(), points - capture));
            }
            if (capture > 0) {
                player.sendSystemMessage(message("reward.capture"));
            }
            if (newCards > 0) {
                player.sendSystemMessage(message("reward.cards", newCards)
                        .append(ChallengeText.command(message("reward.view"), "book " + entry.id())));
            }
        } catch (RuntimeException ex) {
            LogUtils.getLogger().warn("Could not notify player {} about challenge {}", playerId, result.session(), ex);
        }
        return Recording.SAVED;
    }

    private static boolean deliver(ServerPlayer player, UUID session, int points) throws IOException {
        if (player == null || player.hasDisconnected() || !player.isAlive()) return false;
        var receipt = (ResidentQuestReceipt) player;
        if (!session.toString().equals(receipt.reverieDreams$challengeReceipt())) {
            var stack = new ItemStack(RDItems.POINT.asItem(), points);
            var inventory = player.getInventory();
            // Avoid a partial grant or dropping the remainder in a temporary arena.
            if (inventory.getFreeSlot() < 0 && inventory.getNonEquipmentItems().stream()
                    .filter(item -> ItemStack.isSameItemSameComponents(item, stack))
                    .mapToInt(item -> item.getMaxStackSize() - item.getCount()).sum() < points) return false;
            inventory.placeItemBackInInventory(stack);
            receipt.reverieDreams$challengeReceipt(session.toString());
        }
        return ResidentQuestSettlement.savePlayer(player, ResidentQuestReceipt.CHALLENGE_KEY, session.toString());
    }

    private BossJournal() {}
}

package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentChallengeResult.Recording;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

/** Field challenges have their own atomic receipts and collectible trophies. */
record BossCollection(Map<String, BossJournal.Page> pages, List<ResidentChallengeResult> recent) {
    static final BossCollection EMPTY = new BossCollection(Map.of(), List.of());
    static final Codec<BossCollection> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, BossJournal.Page.CODEC).fieldOf("pages").forGetter(BossCollection::pages),
            ResidentChallengeResult.CODEC.listOf().fieldOf("recent").forGetter(BossCollection::recent)
    ).apply(i, BossCollection::new));

    static BossCollection read(MinecraftServer server, UUID id) throws IOException {
        return ResidentFiles.read(ResidentFiles.fieldJournal(server, id), CODEC).orElse(EMPTY);
    }

    BossJournal.Page page(String id, BossPlan.Difficulty d) {
        return pages.getOrDefault(id + "/" + d.id, BossJournal.Page.EMPTY);
    }

    int stars() {
        int total = 0;
        for (var d : BossPlan.Difficulty.values()) {
            for (var entry : pages.entrySet()) {
                if (!entry.getKey().endsWith("/" + d.id)) continue;
                if (entry.getValue().wins() > 0) total += d.ordinal() + 1;
                if (entry.getValue().flawless() > 0) total++;
            }
        }
        return total;
    }

    BossCollection advance(ResidentChallengeResult result) {
        if (recent.stream().anyMatch(r -> r.session().equals(result.session()))) return this;
        var entry = BossRoster.byChallenge(result.challenge());
        var tier = BossPlan.Difficulty.parse(result.difficulty());
        if (entry == null || tier.isEmpty()) return this;
        var old = page(entry.id(), tier.get());
        if (old.session().equals(result.session())) return this;
        var next = BossJournal.advance(old, result);
        var updated = new TreeMap<>(pages);
        if (next != old) updated.put(entry.id() + "/" + tier.get().id, next);
        return new BossCollection(Collections.unmodifiableMap(updated), ChallengeHistory.prepend(recent, result));
    }

    static Recording record(MinecraftServer server, UUID id, ResidentChallengeResult result) {
        BossCollection old;
        BossCollection next;
        try {
            old = read(server, id);
            next = old.advance(result);
            if (next == old) return Recording.ALREADY_HANDLED;
            ResidentFiles.write(ResidentFiles.fieldJournal(server, id), CODEC, next);
        } catch (IOException | RuntimeException error) {
            LogUtils.getLogger().error("Field record failure {} {}", id, result.session(), error);
            return Recording.RETRY;
        }
        var player = server.getPlayerList().getPlayer(id);
        if (player == null || player.hasDisconnected()) return Recording.SAVED;
        try {
            int earned = next.stars() - old.stars();
            if (earned > 0) {
                var role = BossRoster.byChallenge(result.challenge());
                var d = BossPlan.Difficulty.parse(result.difficulty()).orElseThrow();
                var before = old.page(role.id(), d);
                var after = next.page(role.id(), d);
                var message = Component.empty().append(role.name()).append("  ");
                if (before.wins() == 0) {
                    if (!BossSongbook.won(old.pages(), role.id())) BossSongbook.firstWin(player, role.id(), true);
                    message.append(message("menu.first")).append(" ");
                }
                if (after.flawless() > 0 && before.flawless() == 0) {
                    message.append(message("menu.gold")).append(" ");
                }
                player.sendSystemMessage(message.append(message("reward.stars", earned, next.stars())));
            }
        } catch (RuntimeException error) {
            LogUtils.getLogger().warn("Could not notify player {} about field session {}", id, result.session(), error);
        }
        return Recording.SAVED;
    }

    void showReport(ServerPlayer player, int index) {
        if (index < 1 || index > recent.size()) {
            player.sendSystemMessage(message("report.none"));
            return;
        }
        var r = recent.get(index - 1);
        ChallengeHistory.details(player, message("report.label", ChallengeHistory.outcome(r),
                (int) BossJournal.metric(r, "counters")), r.challenge(), r.difficulty(), r.metrics());
    }
}

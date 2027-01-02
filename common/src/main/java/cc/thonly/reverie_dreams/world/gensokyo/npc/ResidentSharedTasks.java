package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToIntFunction;

/** Frozen team membership and game-calendar world rounds, with personal reward claims. */
final class ResidentSharedTasks {
    private static final Codec<Map<UUID, ResidentSharedRound>> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, ResidentSharedRound.CODEC)
            .validate(rounds -> rounds.size() <= 128 ? DataResult.success(rounds) : DataResult.error(() -> "shared round capacity exceeded"));
    private final Map<UUID, ResidentSharedRound> rounds = new HashMap<>();
    private final Map<ResidentQuest.Event, Set<UUID>> subscriptions = new EnumMap<>(ResidentQuest.Event.class);
    private final MinecraftServer server;
    private final ResidentQuestBook book;
    private boolean readable = true;
    private boolean dirty;
    ResidentSharedTasks(MinecraftServer server, ResidentQuestBook book) {
        this.server = server; this.book = book;
        try { rounds.putAll(ResidentFiles.read(ResidentFiles.shared(server), CODEC, server.registryAccess().createSerializationContext(JsonOps.INSTANCE)).orElse(Map.of())); reindex(); }
        catch (IOException failure) { readable = false; LogUtils.getLogger().error("Could not load resident shared tasks", failure); }
    }
    UUID createTeam(ServerPlayer player, Identifier activity, ResidentSharedTask definition) {
        if (!readable || definition.scope() != ResidentSharedTask.Scope.TEAM || team(player.getUUID()) != null || rounds.size() >= 128) return null;
        var quest = ResidentDefinition.allQuests().get(definition.quest()); if (quest == null) return null;
        var round = new ResidentSharedRound(UUID.randomUUID(), activity, definition, quest, 0, player.getUUID(), Map.of(player.getUUID(), 0), Set.of(), Map.of(), false, ResidentQuestProfile.EMPTY);
        return put(round) ? round.id() : null;
    }
    boolean joinTeam(ServerPlayer player, UUID id) {
        var round = rounds.get(id);
        return readable && round != null && round.definition().scope() == ResidentSharedTask.Scope.TEAM && !round.started() && round.members().size() < 8
                && !round.departed().contains(player.getUUID()) && team(player.getUUID()) == null && put(round.join(player.getUUID()));
    }
    boolean startTeam(ServerPlayer player) {
        var round = team(player.getUUID());
        return round != null && !round.started() && round.leader().equals(player.getUUID()) && put(round.start(server.overworld().getGameTime()));
    }
    boolean retryTeam(ServerPlayer player) {
        var round = team(player.getUUID()); if (round == null || !round.started() || !round.leader().equals(player.getUUID()) || !round.claims().isEmpty()) return false;
        var attempt = round.progress().journal().attempts().get(round.definition().quest());
        return attempt != null && !attempt.failure().isEmpty() && round.quest().flow().map(ResidentQuestFlow::retry).orElse(false)
                && put(round.start(server.overworld().getGameTime()));
    }
    boolean leaveTeam(ServerPlayer player) {
        var round = team(player.getUUID()); if (round == null) return false;
        if (!round.started()) {
            if (round.leader().equals(player.getUUID())) return remove(round.id());
            var members = new HashMap<>(round.members()); members.remove(player.getUUID());
            return put(new ResidentSharedRound(round.id(), round.activity(), round.definition(), round.quest(), round.period(), round.leader(), members, round.departed(), round.claims(), false, round.progress()));
        }
        return put(round.leave(player.getUUID()));
    }
    ResidentSharedRound team(UUID player) { return rounds.values().stream().filter(round -> round.definition().scope() == ResidentSharedTask.Scope.TEAM
            && round.members().containsKey(player) && !round.departed().contains(player)).findFirst().orElse(null); }
    UUID joinWorld(ServerPlayer player, Identifier activity, ResidentSharedTask definition) {
        if (!readable || definition.scope() != ResidentSharedTask.Scope.WORLD) return null;
        long period = period(definition);
        var id = UUID.nameUUIDFromBytes((activity + "/world/" + period).getBytes(StandardCharsets.UTF_8));
        var round = rounds.get(id);
        if (round == null) {
            if (rounds.size() >= 128) return null;
            var quest = ResidentDefinition.allQuests().get(definition.quest()); if (quest == null) return null;
            round = new ResidentSharedRound(id, activity, definition, quest, period, player.getUUID(), Map.of(), Set.of(), Map.of(), false, ResidentQuestProfile.EMPTY).start(server.overworld().getGameTime());
        }
        if (round.members().size() >= 4096 && !round.members().containsKey(player.getUUID())) return null;
        return put(round.join(player.getUUID())) ? id : null;
    }
    private long period(ResidentSharedTask definition) { return Math.floorDiv(Math.floorDiv(server.overworld().getOverworldClockTime(), 24000L), definition.rotationDays()); }
    private boolean current(ResidentSharedRound round) { return round.definition().scope() == ResidentSharedTask.Scope.TEAM || round.period() == period(round.definition()); }
    boolean watches(UUID player, ResidentQuest.Event event) {
        return subscriptions.getOrDefault(event, Set.of()).stream().map(rounds::get).anyMatch(round -> round != null && current(round)
                && round.members().containsKey(player) && !round.departed().contains(player));
    }
    void record(UUID player, ResidentQuest.Event event, ResidentQuestCheck.Snapshot snapshot, ToIntFunction<ResidentQuest.Count> amount) {
        record(player, event, snapshot, amount, null);
    }
    List<ResidentSharedRound> environment(UUID player) {
        return rounds.values().stream().filter(round -> round.started() && current(round) && round.members().containsKey(player)
                && !round.departed().contains(player)).toList();
    }
    void record(UUID player, ResidentQuest.Event event, ResidentQuestCheck.Snapshot snapshot, ToIntFunction<ResidentQuest.Count> amount, UUID onlyRound) {
        if (!readable) return;
        for (var id : List.copyOf(subscriptions.getOrDefault(event, Set.of()))) {
            if (onlyRound != null && !onlyRound.equals(id)) continue;
            var round = rounds.get(id);
            if (round == null || !round.started() || !current(round) || !round.members().containsKey(player) || round.departed().contains(player)) continue;
            var actor = server.getPlayerList().getPlayer(player);
            var context = actor == null ? ResidentQuestBook.Context.read(server, round.progress(), Map.of()) : ResidentQuestBook.Context.read(actor, round.progress(), Map.of());
            var changed = ResidentQuestBook.advance(round.progress(), context.at(snapshot), event, amount, null, Map.of(round.definition().quest(), round.quest()));
            if (!changed.equals(round.progress())) {
                rounds.put(id, round.advance(player, changed)); dirty = true;
            }
        }
        if (dirty) reindex();
    }
    boolean recordOnce(UUID player, UUID receipt, ResidentQuest.Event event, Identifier target, ResidentQuestCheck.Snapshot snapshot) {
        var changed = new HashMap<>(rounds);
        for (var id : List.copyOf(subscriptions.getOrDefault(event, Set.of()))) {
            var round = changed.get(id);
            if (round == null || !round.started() || !current(round) || round.notices().containsKey(receipt)
                    || !round.members().containsKey(player) || round.departed().contains(player)) continue;
            if (round.notices().size() >= 256) return false;
            var actor = server.getPlayerList().getPlayer(player);
            var context = actor == null ? ResidentQuestBook.Context.read(server, round.progress(), Map.of()) : ResidentQuestBook.Context.read(actor, round.progress(), Map.of());
            var profile = ResidentQuestBook.advance(round.progress(), context.at(snapshot), event, count -> count.matches(target) ? 1 : 0, null,
                    Map.of(round.definition().quest(), round.quest()));
            changed.put(id, (profile.equals(round.progress()) ? round : round.advance(player, profile)).notice(receipt, player));
        }
        if (changed.equals(rounds)) return true;
        if (!write(changed)) return false;
        rounds.clear(); rounds.putAll(changed); dirty = false; reindex(); return true;
    }

    boolean rewardNotice(UUID player, ResidentQuestNotice notice) {
        var changed = new HashMap<>(rounds);
        for (var id : List.copyOf(subscriptions.getOrDefault(ResidentQuest.Event.OBTAIN, Set.of()))) {
            var round = changed.get(id);
            if (round == null || !round.started() || round.notices().containsKey(notice.id()) || !round.members().containsKey(player) || round.departed().contains(player)
                    || round.definition().scope() == ResidentSharedTask.Scope.WORLD && round.period() != Math.floorDiv(notice.day(), round.definition().rotationDays())) continue;
            if (round.notices().size() >= 256) return false;
            var profile = round.progress();
            for (var gain : notice.gains()) {
                var snapshot = notice.snapshot().with(Map.of(ResidentQuestCounter.TARGET, gain.item().toString()), Map.of());
                var context = ResidentQuestBook.Context.read(server, profile, Map.of()).at(snapshot);
                profile = ResidentQuestBook.advance(profile, context, ResidentQuest.Event.OBTAIN, count ->
                        count.matches(BuiltInRegistries.ITEM.getValue(gain.item()).builtInRegistryHolder()) ? gain.amount() : 0, null,
                        Map.of(round.definition().quest(), round.quest()));
            }
            var next = profile.equals(round.progress()) ? round : round.advance(player, profile);
            changed.put(id, next.notice(notice.id(), player));
        }
        if (changed.equals(rounds)) return true;
        if (!write(changed)) return false;
        rounds.clear(); rounds.putAll(changed); dirty = false; reindex(); return true;
    }
    void acknowledgeNotice(UUID id) {
        acknowledgeNotices(Set.of(id));
    }
    void acknowledgeNotices(Set<UUID> ids) {
        var changed = new HashMap<>(rounds); changed.replaceAll((key, round) -> {
            var value = round;
            for (var id : ids) if (value.notices().containsKey(id)) value = value.notice(id, null);
            return value;
        });
        if (!changed.equals(rounds) && write(changed)) { rounds.clear(); rounds.putAll(changed); dirty = false; }
    }

    boolean eligible(ServerPlayer player, UUID id) {
        var round = rounds.get(id); if (round == null || !round.started() || !current(round) || round.departed().contains(player.getUUID())
                || round.members().getOrDefault(player.getUUID(), 0) < round.definition().minimumContribution()) return false;
        var counts = round.progress().active().get(round.definition().quest());
        var context = ResidentQuestBook.Context.read(player, round.progress(), counts);
        var attempt = round.progress().journal().attempts().get(round.definition().quest());
        return counts != null && (round.quest().flow().isEmpty() ? round.quest().objectives().test(context) : attempt != null && attempt.ready())
                && round.quest().turnInWhen().map(rule -> rule.test(context)).orElse(true);
    }
    boolean reserveClaim(ServerPlayer player, UUID id) {
        var round = rounds.get(id);
        return round != null && (round.claims().containsKey(player.getUUID()) ? !round.claims().get(player.getUUID())
                : eligible(player, id) && put(round.claim(player.getUUID(), false)));
    }
    boolean claim(ServerPlayer player, UUID id) {
        var round = rounds.get(id); if (round == null || Boolean.TRUE.equals(round.claims().get(player.getUUID()))) return false;
        if (!round.claims().containsKey(player.getUUID())) {
            if (!reserveClaim(player, id)) return false;
            round = rounds.get(id);
        }
        var key = claimKey(round);
        var rewards = new ArrayList<>(round.quest().rewards()); var frozen = round;
        round.quest().flow().ifPresent(flow -> flow.bonuses().stream().filter(bonus -> bonus.objectives().test(ResidentQuestBook.Context.read(player, frozen.progress(), frozen.progress().active().get(frozen.definition().quest()))))
                .forEach(bonus -> rewards.addAll(bonus.rewards())));
        if (!book.grant(player, key, rewards)) return false;
        if (!put(rounds.get(id).claim(player.getUUID(), true))) return false;
        book.forgetClaim(player.getUUID(), key);
        return true;
    }
    private static Identifier claimKey(ResidentSharedRound round) { return Identifier.parse("reverie_dreams:shared_claim/" + round.id()); }
    void tick() {
        if (server.getTickCount() % 20 == 0) sample();
    }
    void sample() {
        if (!readable) return;
        for (var round : List.copyOf(rounds.values())) if (round.started() && current(round)) {
            var key = round.definition().quest();
            var updated = ResidentQuestBook.stage(round.progress(), key, round.quest(), ResidentQuestBook.Context.read(server, round.progress(), round.progress().active().get(key)));
            if (!updated.equals(round.progress())) { rounds.put(round.id(), new ResidentSharedRound(round.id(), round.activity(), round.definition(), round.quest(), round.period(), round.leader(),
                    round.members(), round.departed(), round.claims(), round.started(), updated, round.notices())); dirty = true; }
        }
        if (dirty) reindex();
        for (var round : List.copyOf(rounds.values())) for (var notice : round.notices().entrySet())
            if (!book.hasNotice(notice.getValue(), notice.getKey())) acknowledgeNotice(notice.getKey());
        for (var round : List.copyOf(rounds.values())) for (var claim : round.claims().entrySet()) {
            if (claim.getValue()) book.forgetClaim(claim.getKey(), claimKey(round));
            else { var player = server.getPlayerList().getPlayer(claim.getKey()); if (player != null) claim(player, round.id()); }
        }
        for (var round : List.copyOf(rounds.values())) {
            boolean pending = round.claims().values().stream().anyMatch(delivered -> !delivered);
            if (!pending && (round.definition().scope() == ResidentSharedTask.Scope.WORLD && round.period() < period(round.definition()) - 1
                    || round.definition().scope() == ResidentSharedTask.Scope.TEAM && round.started() && round.members().keySet().stream().allMatch(id -> round.departed().contains(id) || Boolean.TRUE.equals(round.claims().get(id))))) remove(round.id());
        }
        if (dirty && server.getTickCount() % 100 == 0) flush();
    }
    void flush() { if (readable && dirty && write(rounds)) dirty = false; }
    private boolean put(ResidentSharedRound round) {
        var changed = new HashMap<>(rounds); changed.put(round.id(), round); if (!write(changed)) return false;
        rounds.put(round.id(), round); dirty = false; reindex(); return true;
    }
    private boolean remove(UUID id) {
        var changed = new HashMap<>(rounds); changed.remove(id); if (!write(changed)) return false;
        rounds.remove(id); dirty = false; reindex(); return true;
    }
    private boolean write(Map<UUID, ResidentSharedRound> values) {
        try { ResidentFiles.write(ResidentFiles.shared(server), CODEC, values, server.registryAccess().createSerializationContext(JsonOps.INSTANCE)); return true; }
        catch (IOException | RuntimeException failure) { LogUtils.getLogger().error("Could not save resident shared tasks", failure); return false; }
    }
    private void reindex() {
        subscriptions.clear();
        for (var round : rounds.values()) if (round.started()) round.quest().watch(round.progress(), round.definition().quest(), node -> {
            if (node instanceof ResidentQuest.Count count) {
                subscriptions.computeIfAbsent(count.event(), ignored -> new HashSet<>()).add(round.id());
                count.counter().resetOn().forEach(event -> subscriptions.computeIfAbsent(event, ignored -> new HashSet<>()).add(round.id()));
            }
        });
    }
    int activeCount() { return rounds.size(); }
    ResidentSharedRound round(UUID id) { return rounds.get(id); }
}

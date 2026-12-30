package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.mixin.accessor.PlayerListSaveInvoker;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentChallengeResult.Recording.RETRY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

/** Durable return tickets and ordered results. No lease is held for an already returned player. */
final class ArenaRecovery {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Codec<List<Recovery>> RECOVERY_CODEC = Codec.lazyInitialized(() -> Recovery.CODEC.listOf());
    private final MinecraftServer server;
    private final ResidentPrototype prototype;
    private final Map<UUID, Recovery> recoveries = new HashMap<>();
    // Only recoveries own a return trip. Returned results wait in session order without reserving a cell.
    private final Map<UUID, ArrayDeque<Recovery>> reports = new HashMap<>();
    private final Set<UUID> reported = new HashSet<>();
    private final Map<UUID, Integer> retryAfter = new HashMap<>();
    private boolean recoveryDirty;
    private boolean recoveryReadable;
    private final Consumer<UUID> releaseExit;

    ArenaRecovery(MinecraftServer server, ResidentPrototype prototype, Consumer<UUID> releaseExit) {
        this.server = server;
        this.prototype = prototype;
        this.releaseExit = releaseExit;
    }

    private record Session(UUID id, ResidentDefinition.Trial trial, long started, ResidentQuestCheck.Snapshot snapshot, boolean field) {
        private static final Codec<Session> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(Session::id), ResidentDefinition.Trial.CODEC.fieldOf("trial").forGetter(Session::trial),
                Codec.LONG.fieldOf("started").forGetter(Session::started), ResidentQuestCheck.Snapshot.CODEC.fieldOf("snapshot").forGetter(Session::snapshot),
                Codec.BOOL.optionalFieldOf("field", false).forGetter(Session::field)
        ).apply(i, Session::new));
    }
    private record Recovery(UUID player, int slot, GlobalPos origin, Optional<Session> session,
                            Optional<ResidentChallengeResult> result, boolean returned) {
        private static final Codec<Recovery> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("player").forGetter(Recovery::player),
                Codec.intRange(0, ArenaPool.SIZE - 1).fieldOf("slot").forGetter(Recovery::slot),
                GlobalPos.CODEC.fieldOf("origin").forGetter(Recovery::origin),
                Session.CODEC.optionalFieldOf("session").forGetter(Recovery::session),
                ResidentChallengeResult.CODEC.optionalFieldOf("result").forGetter(Recovery::result),
                Codec.BOOL.optionalFieldOf("returned", false).forGetter(Recovery::returned)
        ).apply(instance, Recovery::new));

        Recovery completed(ResidentChallengeResult value) {
            return new Recovery(player, slot, origin, session, Optional.of(value), false);
        }

        Recovery afterReturn() {
            return new Recovery(player, slot, origin, session, result, true);
        }
    }

    void load() {
        try {
            var records = ResidentFiles.read(ResidentFiles.recovery(server), RECOVERY_CODEC).orElse(List.of());
            Set<UUID> sessions = new HashSet<>();
            for (Recovery recovery : records) {
                var session = recovery.session().map(Session::id);
                if (session.isPresent() && !sessions.add(session.get())
                        || recovery.result().isPresent() && !session.equals(recovery.result().map(ResidentChallengeResult::session))
                        || recovery.returned() && recovery.result().isEmpty()) {
                    throw new IOException("Invalid or duplicate arena session for " + recovery.player());
                }
                if (recovery.returned()) {
                    reports.computeIfAbsent(recovery.player(), ignored -> new ArrayDeque<>()).addLast(recovery);
                } else if (recoveries.putIfAbsent(recovery.player(), recovery) != null) {
                    throw new IOException("Duplicate NPC prototype recovery");
                }
            }
            // Slot numbers are historical metadata only. Multiple offline players may have used the same cell.
            recoveryReadable = true;
        } catch (IOException failure) {
            recoveries.clear();
            reports.clear();
            LOGGER.error("Could not load NPC prototype recovery records", failure);
        }
    }

    private boolean save() {
        try {
            var records = new ArrayList<Recovery>();
            reports.values().forEach(records::addAll);
            records.addAll(recoveries.values());
            // Stable sort preserves the per-player queue, including sessions started in the same tick.
            records.sort(Comparator.comparing(Recovery::player));
            ResidentFiles.write(ResidentFiles.recovery(server), RECOVERY_CODEC, records);
            recoveryDirty = false;
            return true;
        } catch (IOException | RuntimeException failure) {
            recoveryDirty = true;
            LOGGER.error("Could not persist NPC prototype recovery records", failure);
            return false;
        }
    }

    boolean readable() { return recoveryReadable; }
    boolean hasReturn(UUID id) { return recoveries.containsKey(id); }
    boolean hasReturns() { return !recoveries.isEmpty(); }
    List<UUID> pendingPlayers() { return List.copyOf(recoveries.keySet()); }

    GlobalPos origin(UUID id) {
        var recovery = recoveries.get(id);
        return recovery == null ? null : recovery.origin();
    }

    // Capture the whole party and persist once before moving the first member.
    boolean begin(ServerPlayer leader, Set<ServerPlayer> participants, ServerLevel arena,
                  ArenaPool.Lease lease, ArenaRequest.Visit visit) {
        var records = new HashMap<UUID, Recovery>();
        var snapshot = visit instanceof ArenaRequest.Battle
                ? ResidentQuestCheck.Snapshot.capture(arena, lease.center()) : null;
        for (var member : participants) {
            var id = member.getUUID();
            if (recoveries.containsKey(id) || records.containsKey(id)) return false;
            var origin = GlobalPos.of(member.level().dimension(), member.blockPosition());
            Optional<Session> session = visit instanceof ArenaRequest.Battle battle
                    ? Optional.of(new Session(member == leader ? lease.session() : UUID.randomUUID(),
                            battle.trial(), server.overworld().getGameTime(), snapshot, visit.site() != null))
                    : Optional.empty();
            records.put(id, new Recovery(id, lease.slot(), origin, session, Optional.empty(), false));
        }
        recoveries.putAll(records);
        if (save()) return true;
        records.keySet().forEach(recoveries::remove);
        return false;
    }

    void complete(UUID id, ServerPlayer player, ResidentChallengeResult.Outcome outcome,
                  ChallengeStats stats, SpellChallenge boss) {
        var recovery = recoveries.get(id);
        if (recovery == null || recovery.session().isEmpty()) return;
        var session = recovery.session().get();
        var result = new ResidentChallengeResult(session.id(), session.trial().challenge(), session.trial().difficulty(),
                outcome, metrics(stats, boss, session, id, player, outcome));
        var completed = recovery.completed(result);
        recoveries.put(id, completed);
        if (!save()) return;
        dispatchResult(completed);
        if (player == null || player.hasDisconnected()) return;
        try {
            if (boss != null && outcome == ResidentChallengeResult.Outcome.WIN) boss.showVictory(player);
            player.sendSystemMessage(ChallengeHistory.summary(result));
        } catch (RuntimeException failure) {
            LOGGER.warn("Could not show challenge summary for {}", session.id(), failure);
        }
    }

    void showCurrent(ServerPlayer player, ChallengeStats stats, SpellChallenge boss) {
        var id = player.getUUID();
        var session = recoveries.get(id).session().orElseThrow();
        ChallengeHistory.details(player, message("report.live"), session.trial().challenge(), session.trial().difficulty(),
                metrics(stats, boss, session, id, player, null));
    }

    private Map<Identifier, Double> metrics(ChallengeStats stats, SpellChallenge boss, Session session,
                                            UUID id, ServerPlayer player, ResidentChallengeResult.Outcome outcome) {
        Map<Identifier, Double> metrics = new HashMap<>();
        long duration = server.overworld().getGameTime() - session.started();
        if (boss != null) duration -= boss.loadingTicks(server.getTickCount());
        metrics.put(Identifier.parse("reverie_dreams:duration"), (double) Math.max(0, duration));
        metrics.put(Identifier.parse("reverie_dreams:health"), player == null ? 0.0 : (double) player.getHealth());
        if (session.field()) metrics.put(Identifier.parse("reverie_dreams:field_trial"), 1.0);
        stats.write(metrics, server.getTickCount());
        if (boss != null) boss.metrics(metrics, outcome, id);
        return metrics;
    }

    void settleOffline(UUID player) {
        dispatchResult(recoveries.get(player));
    }

    private boolean dispatchResult(Recovery recovery) {
        if (recovery == null || recovery.session().isEmpty()) return true; // Preview or legacy return.
        var session = recovery.session().get();
        if (reported.contains(session.id())) return true;
        if (recovery.result().isEmpty()) {
            var result = new ResidentChallengeResult(session.id(), session.trial().challenge(), session.trial().difficulty(), ResidentChallengeResult.Outcome.INTERRUPTED,
                    Map.of(Identifier.parse("reverie_dreams:duration"), (double) Math.max(0, server.overworld().getGameTime() - session.started())));
            recovery = recovery.completed(result);
            recoveries.put(recovery.player(), recovery);
            recoveryDirty = true;
        }
        if (recoveryDirty && !save()) return false;
        if (!recovery.returned() && reports.containsKey(recovery.player())) return false;
        int now = server.getTickCount();
        if (now < retryAfter.getOrDefault(session.id(), 0)) return false;
        try {
            if (record(recovery)) {
                reported.add(session.id());
                retryAfter.remove(session.id());
                return true;
            }
        } catch (RuntimeException failure) {
            LOGGER.error("Could not settle arena session {}", session.id(), failure);
        }
        retryAfter.put(session.id(), now + 20 * 30);
        return false;
    }

    private boolean record(Recovery recovery) {
        var result = recovery.result().orElseThrow();
        if (recovery.session().get().field()) {
            return BossCollection.record(server, recovery.player(), result) != RETRY;
        }
        var context = recovery.session().get().snapshot().with(Map.of(Identifier.parse("reverie_dreams:result"), result.outcome().getSerializedName(),
                Identifier.parse("reverie_dreams:difficulty"), result.difficulty(), Identifier.parse("reverie_dreams:session"), result.session().toString(),
                ResidentQuestCounter.TARGET, result.challenge().toString()), result.metrics());
        if (!prototype.recordOnce(recovery.player(), result.session(), ResidentQuest.Event.CHALLENGE, result.challenge(), context)) return false;
        return BossJournal.record(server, recovery.player(), result) != RETRY
                && ChallengeHistory.remember(server, recovery.player(), result) != RETRY;
    }

    private void retryReports() {
        for (var player : List.copyOf(reports.keySet())) {
            var queue = reports.get(player);
            var head = queue.getFirst();
            if (!dispatchResult(head)) continue;
            queue.removeFirst();
            if (!save()) {
                queue.addFirst(head);
                continue;
            }
            if (queue.isEmpty()) reports.remove(player);
            acknowledge(head);
        }
    }

    private void acknowledge(Recovery recovery) {
        recovery.session().ifPresent(session -> {
            reported.remove(session.id());
            if (!session.field()) prototype.acknowledge(recovery.player(), session.id());
        });
    }

    boolean ownsReceipt(UUID id) {
        return recoveries.values().stream().anyMatch(recovery -> recovery.session().map(Session::id).filter(id::equals).isPresent())
                || reports.values().stream().flatMap(ArrayDeque::stream).anyMatch(report -> report.result().orElseThrow().session().equals(id));
    }

    void maintain() {
        retryReports();
        for (var player : List.copyOf(server.getPlayerList().getPlayers())) {
            if (ArenaProtection.isArena(player.level()) && !hasReturn(player.getUUID())
                    && returnToSpawn(player)) saveReturn(player);
        }
    }

    boolean returnPlayer(ServerPlayer player) {
        var recovery = recoveries.get(player.getUUID());
        if (recovery == null) return false;
        boolean settled = dispatchResult(recovery);
        // Dispatch can replace an interrupted session with its completed record.
        recovery = recoveries.get(player.getUUID());
        if (ArenaProtection.isArena(player.level())) {
            ServerLevel destination = server.getLevel(recovery.origin().dimension());
            Vec3 exit = destination == null ? null
                    : DreamTravel.findSafeLanding(player, destination, recovery.origin().pos(), 3).orElse(null);
            if (exit == null ? !returnToSpawn(player) : !teleport(player, destination, exit)) return false;
        }
        releaseExit.accept(player.getUUID());
        if (!saveReturn(player)) return false;
        recoveries.remove(recovery.player());
        var queue = settled ? null : reports.computeIfAbsent(recovery.player(), ignored -> new ArrayDeque<>());
        if (!settled) queue.addLast(recovery.afterReturn());
        if (!save()) {
            if (!settled) {
                queue.removeLast();
                if (queue.isEmpty()) reports.remove(recovery.player());
            }
            recoveries.put(recovery.player(), recovery);
            return false;
        }
        if (settled) acknowledge(recovery);
        else player.sendSystemMessage(message("exit.retry"));
        return true;
    }

    private boolean returnToSpawn(ServerPlayer player) {
        ServerLevel overworld = server.overworld();
        return DreamTravel.findSafeLanding(player, overworld, overworld.getRespawnData().pos(), 8)
                .filter(exit -> teleport(player, overworld, exit)).isPresent();
    }

    private boolean saveReturn(ServerPlayer player) {
        // Vanilla's save logs I/O failures internally. Keep the recovery until the destination is on disk.
        ((PlayerListSaveInvoker) server.getPlayerList()).reverie_dreams$savePlayer(player);
        var path = server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(player.getStringUUID() + ".dat");
        try {
            var dimension = new CollectFields(new FieldSelector(StringTag.TYPE, ServerPlayer.TAG_DIMENSION));
            NbtIo.parseCompressed(path, dimension, NbtAccounter.unlimitedHeap());
            return dimension.getResult() instanceof CompoundTag data
                    && data.getStringOr(ServerPlayer.TAG_DIMENSION, "").equals(player.level().dimension().identifier().toString());
        } catch (IOException failure) {
            LOGGER.warn("Could not confirm NPC prototype return for {}", player.getUUID(), failure);
            return false;
        }
    }

    private ServerPlayer transferring;

    boolean transferring(ServerPlayer player) { return transferring == player; }

    boolean teleport(ServerPlayer player, ServerLevel destination, Vec3 position) {
        var previous = transferring;
        transferring = player;
        try {
            if (!player.teleportTo(destination, position.x, position.y, position.z, EnumSet.noneOf(Relative.class),
                    player.getYRot(), player.getXRot(), true)) return false;
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            return true;
        } finally {
            transferring = previous;
        }
    }
}

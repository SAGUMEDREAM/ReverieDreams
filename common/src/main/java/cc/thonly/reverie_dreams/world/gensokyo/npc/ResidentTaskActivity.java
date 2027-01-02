package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.mixin.accessor.ResidentQuestLevelAccessor;
import cc.thonly.reverie_dreams.mixin.accessor.ResidentQuestStorageAccessor;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Bounded domain processes own order/actors; the book receives checkpoints and terminal results. */
public final class ResidentTaskActivity {
    public record Step(Identifier id, ResidentQuestCheck.Box area, Optional<ResourceKey<Block>> block, long holdTicks) {
        static final Codec<Step> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Step::id), ResidentQuestCheck.Box.CODEC.fieldOf("area").forGetter(Step::area),
                ResourceKey.codec(Registries.BLOCK).optionalFieldOf("block").forGetter(Step::block),
                ResidentQuest.ticks(0, 1000000).optionalFieldOf("hold_ticks", 0L).forGetter(Step::holdTicks)
        ).apply(i, Step::new));
    }
    public record Definition(ResidentQuest.Event kind, ResourceKey<Level> dimension, ResidentQuestCheck.Box bounds,
                             List<Step> steps, long timeout, Optional<ResourceKey<EntityType<?>>> actor,
                             Optional<ResidentQuest.Reward> cargo, boolean relative) {
        public Definition(ResidentQuest.Event kind, ResourceKey<Level> dimension, ResidentQuestCheck.Box bounds,
                          List<Step> steps, long timeout, Optional<ResourceKey<EntityType<?>>> actor, Optional<ResidentQuest.Reward> cargo) {
            this(kind, dimension, bounds, steps, timeout, actor, cargo, false);
        }
        public static final Codec<Definition> CODEC = RecordCodecBuilder.<Definition>create(i -> i.group(
                ResidentQuest.Event.CODEC.fieldOf("kind").forGetter(Definition::kind),
                ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Definition::dimension),
                ResidentQuestCheck.Box.CODEC.fieldOf("bounds").forGetter(Definition::bounds),
                Step.CODEC.listOf(1, 64).fieldOf("steps").forGetter(Definition::steps),
                ResidentQuest.ticks(20, 1000000).fieldOf("timeout").forGetter(Definition::timeout),
                ResourceKey.codec(Registries.ENTITY_TYPE).optionalFieldOf("actor").forGetter(Definition::actor),
                ResidentQuest.Reward.CODEC.optionalFieldOf("cargo").forGetter(Definition::cargo),
                Codec.BOOL.optionalFieldOf("relative", false).forGetter(Definition::relative)
        ).apply(i, Definition::new)).validate(definition -> {
            if (!List.of(ResidentQuest.Event.PATROL, ResidentQuest.Event.INVESTIGATE, ResidentQuest.Event.PUZZLE,
                    ResidentQuest.Event.ESCORT, ResidentQuest.Event.PROTECT, ResidentQuest.Event.TRANSPORT).contains(definition.kind))
                return DataResult.error(() -> "unsupported activity kind");
            if (definition.steps.stream().map(Step::id).distinct().count() != definition.steps.size()) return DataResult.error(() -> "duplicate checkpoint ID");
            if (definition.steps.stream().anyMatch(step -> !definition.bounds.contains(step.area.min()) || !definition.bounds.contains(step.area.max())))
                return DataResult.error(() -> "checkpoint outside activity bounds");
            if ((definition.kind == ResidentQuest.Event.ESCORT || definition.kind == ResidentQuest.Event.PROTECT) != definition.actor.isPresent())
                return DataResult.error(() -> "escort/protect require a dedicated actor");
            if (definition.actor.filter(key -> !BuiltInRegistries.ENTITY_TYPE.containsKey(key.identifier())).isPresent()) return DataResult.error(() -> "unknown activity actor");
            if (definition.kind == ResidentQuest.Event.TRANSPORT && definition.cargo.isEmpty()) return DataResult.error(() -> "transport needs cargo");
            return DataResult.success(definition);
        });
        public Definition { steps = List.copyOf(steps); }
        Definition at(BlockPos origin) {
            if (!relative) return this;
            return new Definition(kind, dimension, move(bounds, origin), steps.stream().map(step -> new Step(step.id, move(step.area, origin), step.block, step.holdTicks)).toList(), timeout, actor, cargo, false);
        }
        private static ResidentQuestCheck.Box move(ResidentQuestCheck.Box box, BlockPos origin) { return new ResidentQuestCheck.Box(box.min().offset(origin), box.max().offset(origin)); }
    }
    private record Session(UUID owner, UUID id, Identifier activity, Definition definition, int index, long started,
                           long entered, Optional<UUID> actor, BlockPos actorPosition, String result) {
        static final Codec<Session> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.STRING_CODEC.fieldOf("owner").forGetter(Session::owner), UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(Session::id),
                Identifier.CODEC.fieldOf("activity").forGetter(Session::activity), Definition.CODEC.fieldOf("definition").forGetter(Session::definition),
                Codec.intRange(0, 64).fieldOf("index").forGetter(Session::index), Codec.LONG.fieldOf("started").forGetter(Session::started),
                Codec.LONG.fieldOf("entered").forGetter(Session::entered), UUIDUtil.STRING_CODEC.optionalFieldOf("actor").forGetter(Session::actor),
                BlockPos.CODEC.fieldOf("actor_position").forGetter(Session::actorPosition), Codec.string(0, 40).fieldOf("result").forGetter(Session::result)
        ).apply(i, Session::new));
        Session next(int index, long entered, BlockPos position, String result) { return new Session(owner, id, activity, definition, index, started, entered, actor, position, result); }
    }
    private static final Codec<Map<UUID, Session>> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Session.CODEC)
            .validate(values -> values.size() <= 128 ? DataResult.success(values) : DataResult.error(() -> "too many activity sessions"));
    private final Map<UUID, String> lastResults = new HashMap<>();
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final MinecraftServer server;
    private final ResidentPrototype runtime;
    private boolean readable = true;
    ResidentTaskActivity(MinecraftServer server, ResidentPrototype runtime) {
        this.server = server; this.runtime = runtime;
        try { ResidentFiles.read(ResidentFiles.activities(server), CODEC).ifPresent(values -> values.forEach((owner, session) -> sessions.put(owner,
                session.result.isEmpty() ? session.next(session.index, session.entered, session.actorPosition, "interrupted") : session))); }
        catch (IOException failure) { readable = false; LogUtils.getLogger().error("Could not load resident activities", failure); }
    }
    boolean start(ServerPlayer player, Identifier id, Definition template) {
        var definition = template.at(player.blockPosition());
        if (!server.isSameThread() || !readable || sessions.size() >= 128 || sessions.containsKey(player.getUUID()) || !player.isAlive()
                || !GensokyoWorlds.matchesDimension(player.level().getServer(), definition.dimension.identifier(), player.level().dimension().identifier()) || !definition.bounds.contains(player.blockPosition())) return false;
        UUID sessionId = UUID.randomUUID(); UUID actorId = definition.actor.map(key -> UUID.nameUUIDFromBytes((sessionId + "/actor").getBytes(StandardCharsets.UTF_8))).orElse(null);
        var session = new Session(player.getUUID(), sessionId, id, definition, 0, server.overworld().getGameTime(), -1,
                Optional.ofNullable(actorId), player.blockPosition(), "");
        if (!put(session)) return false;
        lastResults.remove(player.getUUID());
        if (actorId != null) {
            var type = BuiltInRegistries.ENTITY_TYPE.getValue(definition.actor.orElseThrow().identifier());
            var entity = type.create(player.level(), EntitySpawnReason.MOB_SUMMONED);
            if (!(entity instanceof LivingEntity living)) { if (entity != null) entity.discard(); finish(session, "invalid_actor"); return false; }
            entity.setUUID(actorId); entity.addTag("resident_activity_actor"); entity.snapTo(player.position());
            if (living instanceof Mob mob) mob.setPersistenceRequired();
            if (!player.level().addFreshEntity(entity)) { finish(session, "spawn_failed"); return false; }
        }
        return true;
    }
    void tick() {
        if (server.getTickCount() % 10 == 0) sample();
    }
    void sample() {
        if (!readable) return;
        for (var session : List.copyOf(sessions.values())) {
            if (!session.result.isEmpty()) { finish(session, session.result); continue; }
            var player = server.getPlayerList().getPlayer(session.owner);
            if (player == null) { finish(session, "disconnect"); continue; }
            if (!player.isAlive()) { finish(session, "death"); continue; }
            if (!GensokyoWorlds.matchesDimension(player.level().getServer(), session.definition.dimension.identifier(), player.level().dimension().identifier()) || !session.definition.bounds.contains(player.blockPosition())) { finish(session, "out_of_bounds"); continue; }
            if (server.overworld().getGameTime() - session.started >= session.definition.timeout) { finish(session, "timeout"); continue; }
            var actor = session.actor.map(player.level()::getEntity).orElse(null);
            if (session.actor.isPresent() && actor == null) {
                actor = actor(session, player.level());
                if (!player.level().areEntitiesLoaded(ChunkPos.containing(session.actorPosition).pack())) continue;
                if (actor == null) { finish(session, "target_missing"); continue; }
            }
            if (actor != null && !ChunkPos.containing(actor.blockPosition()).equals(ChunkPos.containing(session.actorPosition))) {
                put(session.next(session.index, session.entered, actor.blockPosition(), ""));
            }
            if (session.actor.isPresent() && (!(actor instanceof LivingEntity living) || !living.isAlive())) { finish(session, "target_dead"); continue; }
            if (actor != null && !session.definition.bounds.contains(actor.blockPosition())) { finish(session, "target_out_of_bounds"); continue; }
            if (actor instanceof Mob mob && session.definition.kind == ResidentQuest.Event.ESCORT) mob.getNavigation().moveTo(player, 1.0);
            if (session.definition.kind == ResidentQuest.Event.PUZZLE || session.definition.kind == ResidentQuest.Event.INVESTIGATE) continue;
            var step = session.definition.steps.get(session.index);
            boolean inside = step.area.contains(player.blockPosition()) && (actor == null || step.area.contains(actor.blockPosition()));
            if (!inside) { if (session.entered != -1) put(session.next(session.index, -1, actor == null ? player.blockPosition() : actor.blockPosition(), "")); continue; }
            if (session.entered < 0 && step.holdTicks > 0) { put(session.next(session.index, server.overworld().getGameTime(), actor == null ? player.blockPosition() : actor.blockPosition(), "")); continue; }
            if (step.holdTicks > 0 && server.overworld().getGameTime() - session.entered < step.holdTicks) continue;
            if (session.definition.kind == ResidentQuest.Event.TRANSPORT && player.getInventory().countItem(BuiltInRegistries.ITEM.getValue(session.definition.cargo.orElseThrow().item())) < session.definition.cargo.orElseThrow().amount()) { finish(session, "cargo_missing"); continue; }
            checkpoint(session, player.blockPosition());
        }
    }
    void signal(ServerPlayer player, BlockPos position) {
        var session = sessions.get(player.getUUID()); if (session == null || !session.result.isEmpty() || !player.isAlive()
                || !GensokyoWorlds.matchesDimension(player.level().getServer(), session.definition.dimension.identifier(), player.level().dimension().identifier()) || player.distanceToSqr(position.getCenter()) > 36) return;
        if (session.definition.kind != ResidentQuest.Event.PUZZLE && session.definition.kind != ResidentQuest.Event.INVESTIGATE) return;
        var step = session.definition.steps.get(session.index);
        if (!step.area.contains(position)) {
            if (session.definition.steps.stream().anyMatch(other -> other.area.contains(position))) finish(session, "wrong_order");
            return;
        }
        if (step.block.isPresent() && !BuiltInRegistries.BLOCK.getKey(player.level().getBlockState(position).getBlock()).equals(step.block.get().identifier())) { finish(session, "wrong_block"); return; }
        checkpoint(session, position);
    }
    private void checkpoint(Session session, BlockPos position) {
        var step = session.definition.steps.get(session.index); var receipt = receipt(session, "step/" + session.index);
        var snapshot = snapshot(session, position, "checkpoint");
        if (!runtime.recordOnce(session.owner, receipt, session.definition.kind, step.id, snapshot)) return;
        var next = session.next(Math.min(session.index + 1, session.definition.steps.size() - 1), -1, position,
                session.index + 1 == session.definition.steps.size() ? "win" : "");
        if (put(next)) runtime.acknowledge(session.owner, receipt);
    }
    private void finish(Session session, String result) {
        var terminal = session.result.isEmpty() ? session.next(session.index, session.entered, session.actorPosition, result) : session;
        if (session.result.isEmpty() && !put(terminal)) return;
        var level = GensokyoWorlds.getLevel(server, session.definition.dimension); if (level == null) return;
        if (session.actor.isPresent()) {
            var entity = actor(session, level);
            if (!level.areEntitiesLoaded(ChunkPos.containing(entity == null ? session.actorPosition : entity.blockPosition()).pack())) return;
            if (entity != null) entity.discard();
        }
        var receipt = receipt(session, "result");
        if (!runtime.recordOnce(session.owner, receipt, session.definition.kind, session.activity, snapshot(terminal, terminal.actorPosition, result))) return;
        var remaining = new HashMap<>(sessions); remaining.remove(session.owner);
        if (write(remaining)) {
            sessions.remove(session.owner);
            var receipts = new HashSet<UUID>(); receipts.add(receipt);
            for (int step = 0; step < session.definition.steps.size(); step++) receipts.add(receipt(session, "step/" + step));
            runtime.acknowledge(session.owner, receipts);
            var player = server.getPlayerList().getPlayer(session.owner);
            if (player != null) { lastResults.put(session.owner, result); player.sendSystemMessage(Component.literal("活动 " + session.activity + " · " + result)); }
        }
    }
    private Entity actor(Session session, ServerLevel level) {
        var entity = level.getEntity(session.actor.orElseThrow()); if (entity != null) return entity;
        level.getChunkAt(session.actorPosition);
        var chunk = ChunkPos.containing(session.actorPosition);
        var manager = ((ResidentQuestLevelAccessor) level).reverieDreams$questEntityManager();
        var storage = (ResidentQuestStorageAccessor) manager;
        storage.reverieDreams$loadQuestChunk(chunk.pack()); storage.reverieDreams$questStorage().flush(true); manager.processPendingLoads();
        return level.areEntitiesLoaded(chunk.pack()) ? ResidentQuestSettlement.findDrop(level, chunk, session.actor.orElseThrow()) : null;
    }
    private ResidentQuestCheck.Snapshot snapshot(Session session, BlockPos position, String result) {
        return ResidentQuestCheck.Snapshot.capture(GensokyoWorlds.getLevel(server, session.definition.dimension), position).with(Map.of(
                ResidentQuestCounter.TARGET, session.activity.toString(), Identifier.parse("reverie_dreams:session"), session.id.toString(),
                Identifier.parse("reverie_dreams:result"), result), Map.of(Identifier.parse("reverie_dreams:duration"), (double) (server.overworld().getGameTime() - session.started)));
    }
    private static UUID receipt(Session session, String step) { return UUID.nameUUIDFromBytes((session.id + "/" + step).getBytes(StandardCharsets.UTF_8)); }
    private boolean put(Session session) { var changed = new HashMap<>(sessions); changed.put(session.owner, session); if (!write(changed)) return false; sessions.put(session.owner, session); return true; }
    private boolean write(Map<UUID, Session> values) {
        try { ResidentFiles.write(ResidentFiles.activities(server), CODEC, values); return true; }
        catch (IOException | RuntimeException failure) { LogUtils.getLogger().error("Could not save resident activity", failure); return false; }
    }
    void disconnect(ServerPlayer player) { var session = sessions.get(player.getUUID()); if (session != null) finish(session, "disconnect"); lastResults.remove(player.getUUID()); }
    void stop() { for (var session : List.copyOf(sessions.values())) finish(session, "interrupted"); }
    boolean ownsReceipt(UUID id) {
        for (var session : sessions.values()) {
            if (receipt(session, "result").equals(id)) return true;
            for (int step = 0; step < session.definition.steps.size(); step++) if (receipt(session, "step/" + step).equals(id)) return true;
        }
        return false;
    }
    boolean ownsActor(UUID id) { return sessions.values().stream().anyMatch(session -> session.actor.filter(id::equals).isPresent()); }
    boolean running(UUID owner) { return sessions.containsKey(owner); }
    String lastResult(UUID owner) { return lastResults.get(owner); }
    int activeCount() { return sessions.size(); }
}

package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.mixin.accessor.PlayerListSaveInvoker;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

final class ResidentArena {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int SLOTS = 8;
    private static final int SLOT_SPACING = 256;
    private static final int RADIUS = 7;
    private static final int ENTITY_TICKING_RADIUS = 2;
    private static final TicketType ACTIVE_CELL = new TicketType(0L,
            TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE);
    private static final Codec<List<Recovery>> RECOVERY_CODEC = Codec.lazyInitialized(() -> Recovery.CODEC.listOf(0, SLOTS));
    private final MinecraftServer server;
    private final ResidentPrototype prototype;
    private final Map<UUID, Recovery> recoveries = new HashMap<>();
    private final Map<UUID, Round> active = new HashMap<>();
    private final java.util.Set<UUID> reported = new java.util.HashSet<>();
    private boolean recoveryReadable;

    ResidentArena(MinecraftServer server, ResidentPrototype prototype) {
        this.server = server;
        this.prototype = prototype;
    }

    private record Session(UUID id, ResidentDefinition.Trial trial, long started, ResidentQuestCheck.Snapshot snapshot) {
        private static final Codec<Session> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(Session::id), ResidentDefinition.Trial.CODEC.fieldOf("trial").forGetter(Session::trial),
                Codec.LONG.fieldOf("started").forGetter(Session::started), ResidentQuestCheck.Snapshot.CODEC.fieldOf("snapshot").forGetter(Session::snapshot)
        ).apply(i, Session::new));
    }
    private record Recovery(UUID player, int slot, GlobalPos origin, Optional<Session> session, Optional<ResidentChallengeResult> result) {
        private static final Codec<Recovery> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("player").forGetter(Recovery::player),
                Codec.intRange(0, SLOTS - 1).fieldOf("slot").forGetter(Recovery::slot),
                GlobalPos.CODEC.fieldOf("origin").forGetter(Recovery::origin),
                Session.CODEC.optionalFieldOf("session").forGetter(Recovery::session),
                ResidentChallengeResult.CODEC.optionalFieldOf("result").forGetter(Recovery::result)
        ).apply(instance, Recovery::new));
    }

    private record Round(DanmakuPatternRuntime pattern, ArmorStand opponent, long end, boolean lost,
                         UUID session, ResidentDefinition.Trial trial, SpellChallenge boss) {
        void close() {
            if (boss != null) boss.close();
            else pattern.stopAndClear();
        }
    }

    void load() {
        try {
            var records = ResidentFiles.read(ResidentFiles.recovery(server), RECOVERY_CODEC).orElse(List.of());
            var slots = new boolean[SLOTS];
            for (Recovery recovery : records) {
                if (slots[recovery.slot()] || recoveries.putIfAbsent(recovery.player(), recovery) != null) {
                    throw new IOException("Duplicate NPC prototype recovery");
                }
                slots[recovery.slot()] = true;
            }
            // World loading can precede dimension creation. Interrupted slots are cleared when reclaimed.
            recoveryReadable = true;
        } catch (IOException failure) {
            recoveries.clear();
            LOGGER.error("Could not load NPC prototype recovery records", failure);
        }
    }

    boolean start(ServerPlayer player, ResidentDefinition.Trial trial) {
        ServerLevel arena = server.getLevel(RDBuiltinLevels.NPC_PROTOTYPE_ARENA);
        UUID id = player.getUUID();
        if (!recoveryReadable || arena == null || recoveries.containsKey(id)
                || player.level() == arena || !player.isAlive() || player.isSpectator()) return false;
        int slot = freeSlot();
        if (slot < 0) return false;
        BlockPos origin = player.blockPosition();
        if (DreamTravel.findSafeLanding(player, player.level(), origin, 2).isEmpty()) return false;
        var session = new Session(UUID.randomUUID(), trial, server.overworld().getGameTime(), ResidentQuestCheck.Snapshot.capture(arena, center(slot)));
        Recovery recovery = new Recovery(id, slot, GlobalPos.of(player.level().dimension(), origin), Optional.of(session), Optional.empty());
        if (!remember(recovery)) return false;

        BlockPos center = center(slot);
        try {
            clear(arena, center);
            arena.getChunkSource().addTicketWithRadius(ACTIVE_CELL, ChunkPos.containing(center), ENTITY_TICKING_RADIUS);
            prepare(arena, center);
            ArmorStand opponent = RDEntityTypes.NPC_PROTOTYPE_TARGET.get().create(arena, EntitySpawnReason.MOB_SUMMONED);
            if (opponent == null) return false;
            opponent.setInvulnerable(!trial.defeatTarget());
            opponent.setNoGravity(true);
            boolean boss = trial == SpellChallenge.TRIAL;
            opponent.setCustomName(Component.literal(boss ? "符卡幻影" : "练习标靶"));
            opponent.setCustomNameVisible(true);
            opponent.setPos(Vec3.atBottomCenterOf(center.offset(0, 0, -3)));
            opponent.setYRot(0);
            if (!arena.addFreshEntity(opponent) || !teleport(player, arena, Vec3.atBottomCenterOf(center.offset(0, 0, 3)))) {
                return false;
            }

            var pattern = boss ? null : DanmakuPatternRuntime.castPhase(arena, opponent, opponent.getEyePosition(), player, trial.pattern());
            if (!boss && pattern == null) return false;
            int now = server.getTickCount();
            if (boss) player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, opponent.getEyePosition());
            active.put(id, new Round(pattern, opponent, (long) now + trial.ticks(), false, session.id(), trial,
                    boss ? new SpellChallenge(now) : null));
            player.sendSystemMessage(Component.literal(boss
                    ? "10 秒内手持弹幕武器，Alt + 左键锁定符卡幻影。保持锁定坚持三轮。无伤且不用 Bomb 可获奖励。"
                    : "试炼开始。坚持到计时结束。")
                    .append(Component.literal(" [退出试炼]").withStyle(style ->
                            style.withClickEvent(new ClickEvent.RunCommand("/touhou challenge leave")))));
            return true;
        } finally {
            if (!active.containsKey(id)) returnPlayer(recovery, player, arena);
        }
    }

    private int freeSlot() {
        boolean[] occupied = new boolean[SLOTS];
        for (Recovery recovery : recoveries.values()) occupied[recovery.slot()] = true;
        for (int i = 0; i < occupied.length; i++) {
            if (!occupied[i]) return i;
        }
        return -1;
    }

    private boolean remember(Recovery recovery) {
        recoveries.put(recovery.player(), recovery);
        if (save()) return true;
        recoveries.remove(recovery.player());
        return false;
    }

    private boolean save() {
        try {
            var records = recoveries.values().stream().sorted(Comparator.comparingInt(Recovery::slot)).toList();
            ResidentFiles.write(ResidentFiles.recovery(server), RECOVERY_CODEC, records);
            return true;
        } catch (IOException failure) {
            LOGGER.error("Could not persist NPC prototype recovery records", failure);
            return false;
        }
    }

    boolean blocksDamage(ServerPlayer player, DamageSource source, float amount) {
        UUID id = player.getUUID();
        Round round = active.get(id);
        if (round == null || !player.level().dimension().equals(RDBuiltinLevels.NPC_PROTOTYPE_ARENA)) return false;
        Entity attacker = source.getEntity();
        if (attacker != null && attacker.getType() == RDEntityTypes.NPC_PROTOTYPE_TARGET.get()
                && attacker != round.opponent()) return true;
        if (!round.lost() && amount < player.getHealth() + player.getAbsorptionAmount()) return false;
        active.put(id, new Round(round.pattern(), round.opponent(), round.end(), true, round.session(), round.trial(), round.boss()));
        return true;
    }

    boolean leave(ServerPlayer player) {
        Recovery recovery = recoveries.get(player.getUUID());
        if (recovery == null) return false;
        finishRound(recovery.player(), player, ResidentChallengeResult.Outcome.EXIT);
        return returnPlayer(recovery, player, server.getLevel(RDBuiltinLevels.NPC_PROTOTYPE_ARENA));
    }

    void disconnect(ServerPlayer player) {
        boolean stopped = finishRound(player.getUUID(), player, ResidentChallengeResult.Outcome.DISCONNECT);
        var recovery = recoveries.get(player.getUUID());
        var arena = server.getLevel(RDBuiltinLevels.NPC_PROTOTYPE_ARENA);
        if (stopped && recovery != null && arena != null) clear(arena, center(recovery.slot()));
    }

    void tick() {
        ServerLevel arena = server.getLevel(RDBuiltinLevels.NPC_PROTOTYPE_ARENA);
        if (arena != null && server.getTickCount() % 20 == 0) {
            for (ServerPlayer player : List.copyOf(arena.players())) {
                if (!recoveries.containsKey(player.getUUID()) && returnToSpawn(player)) saveReturn(player);
            }
        }
        if (recoveries.isEmpty()) return;
        for (Recovery recovery : List.copyOf(recoveries.values())) {
            ServerPlayer player = server.getPlayerList().getPlayer(recovery.player());
            Round round = active.get(recovery.player());
            if (player == null || player.hasDisconnected()) {
                if (finishRound(recovery.player(), player, ResidentChallengeResult.Outcome.DISCONNECT) && arena != null)
                    clear(arena, center(recovery.slot()));
                if (!active.containsKey(recovery.player()) && server.getTickCount() % 20 == 0) dispatchResult(recoveries.get(recovery.player()));
                continue;
            }
            if (round == null && server.getTickCount() % 20 != 0) continue;
            if (round != null && !round.lost() && player.isAlive() && player.level() == arena
                    && inArena(player, center(recovery.slot()))) {
                if (round.boss() != null) {
                    var result = round.boss().tick(player, round.opponent(), server.getTickCount());
                    if (result == null) continue;
                    finishRound(recovery.player(), player, result);
                } else if (round.trial().defeatTarget() && !round.opponent().isAlive()) {
                    finishRound(recovery.player(), player, ResidentChallengeResult.Outcome.WIN);
                    prototype.completeTrial(player);
                } else {
                    if (server.getTickCount() < round.end()) continue;
                    var result = round.trial().defeatTarget() ? ResidentChallengeResult.Outcome.TIMEOUT : ResidentChallengeResult.Outcome.WIN;
                    finishRound(recovery.player(), player, result);
                    if (result == ResidentChallengeResult.Outcome.WIN && prototype.completeTrial(player)) player.sendSystemMessage(Component.literal("试炼通过。"));
                }
            } else if (round != null && round.lost()) {
                finishRound(recovery.player(), player, ResidentChallengeResult.Outcome.LOSS);
                if (round.boss() == null) player.sendSystemMessage(Component.literal("试炼失败，可返回接待员处重试。"));
            } else if (round != null) {
                finishRound(recovery.player(), player, ResidentChallengeResult.Outcome.EXIT);
            }
            stopRound(recovery.player());
            if (player.isAlive()) returnPlayer(recovery, player, arena);
        }
    }

    private boolean stopRound(UUID id) {
        Round round = active.remove(id);
        if (round == null) return false;
        round.close();
        return true;
    }

    private boolean finishRound(UUID id, ServerPlayer player, ResidentChallengeResult.Outcome outcome) {
        var round = active.remove(id);
        if (round == null) return false;
        round.close();
        var recovery = recoveries.get(id);
        if (recovery != null) {
            var session = recovery.session().orElseThrow();
            Map<Identifier, Double> metrics = new HashMap<>();
            metrics.put(Identifier.parse("reverie_dreams:duration"), (double) Math.max(0, server.overworld().getGameTime() - session.started()));
            metrics.put(Identifier.parse("reverie_dreams:health"), player == null ? 0.0 : (double) player.getHealth());
            if (round.boss() != null) round.boss().metrics(metrics, outcome);
            var result = new ResidentChallengeResult(session.id(), session.trial().challenge(), session.trial().difficulty(), outcome, metrics);
            var completed = new Recovery(id, recovery.slot(), recovery.origin(), recovery.session(), Optional.of(result));
            recoveries.put(id, completed);
            if (save()) {
                if (round.boss() != null && player != null && !player.hasDisconnected()) round.boss().settle(player, outcome);
                dispatchResult(completed);
            }
        }
        return true;
    }
    private boolean dispatchResult(Recovery recovery) {
        if (recovery == null || recovery.session().isEmpty() || reported.contains(recovery.player())) return true; // Published legacy return records have no challenge identity.
        if (recovery.result().isEmpty()) {
            var session = recovery.session().get();
            var result = new ResidentChallengeResult(session.id(), session.trial().challenge(), session.trial().difficulty(), ResidentChallengeResult.Outcome.INTERRUPTED,
                    Map.of(Identifier.parse("reverie_dreams:duration"), (double) Math.max(0, server.overworld().getGameTime() - session.started())));
            recovery = new Recovery(recovery.player(), recovery.slot(), recovery.origin(), recovery.session(), Optional.of(result));
            recoveries.put(recovery.player(), recovery);
        }
        if (!save()) return false;
        var result = recovery.result().orElseThrow();
        var context = recovery.session().get().snapshot().with(Map.of(Identifier.parse("reverie_dreams:result"), result.outcome().getSerializedName(),
                Identifier.parse("reverie_dreams:difficulty"), result.difficulty(), Identifier.parse("reverie_dreams:session"), result.session().toString(),
                ResidentQuestCounter.TARGET, result.challenge().toString()), result.metrics());
        if (!prototype.recordOnce(recovery.player(), result.session(), ResidentQuest.Event.CHALLENGE, result.challenge(), context)) return false;
        reported.add(recovery.player()); return true;
    }
    boolean ownsReceipt(UUID id) { return recoveries.values().stream().anyMatch(recovery -> recovery.session().map(Session::id).filter(id::equals).isPresent()); }

    void stop() {
        ServerLevel arena = server.getLevel(RDBuiltinLevels.NPC_PROTOTYPE_ARENA);
        for (UUID id : List.copyOf(active.keySet())) {
            finishRound(id, server.getPlayerList().getPlayer(id), ResidentChallengeResult.Outcome.INTERRUPTED);
            if (arena != null) clear(arena, center(recoveries.get(id).slot()));
        }
    }

    private void stopInterruptedRound(UUID id, ServerLevel arena) {
        if (stopRound(id) && arena != null) clear(arena, center(recoveries.get(id).slot()));
    }

    private boolean returnPlayer(Recovery recovery, ServerPlayer player, ServerLevel arena) {
        recovery = recoveries.getOrDefault(recovery.player(), recovery);
        if (!dispatchResult(recovery)) return false;
        recovery = recoveries.getOrDefault(recovery.player(), recovery);
        if (player.level().dimension().equals(RDBuiltinLevels.NPC_PROTOTYPE_ARENA)) {
            ServerLevel destination = server.getLevel(recovery.origin().dimension());
            Vec3 exit = destination == null ? null
                    : DreamTravel.findSafeLanding(player, destination, recovery.origin().pos(), 3).orElse(null);
            if (exit == null ? !returnToSpawn(player) : !teleport(player, destination, exit)) return false;
        }
        if (!saveReturn(player)) return false;
        if (arena != null) clear(arena, center(recovery.slot()));
        recoveries.remove(recovery.player());
        if (save()) { reported.remove(recovery.player()); recovery.session().ifPresent(session -> prototype.acknowledge(player.getUUID(), session.id())); return true; }
        recoveries.put(recovery.player(), recovery);
        return false;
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

    private static boolean teleport(ServerPlayer player, ServerLevel destination, Vec3 position) {
        if (!player.teleportTo(destination, position.x, position.y, position.z, EnumSet.noneOf(Relative.class),
                player.getYRot(), player.getXRot(), true)) return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        return true;
    }

    private static BlockPos center(int slot) {
        return new BlockPos(24 + slot * SLOT_SPACING, 80, 24);
    }

    private static boolean inArena(ServerPlayer player, BlockPos center) {
        return bounds(center).contains(player.position());
    }

    private static AABB bounds(BlockPos center) {
        return AABB.encapsulatingFullBlocks(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 4, RADIUS));
    }

    private static void prepare(ServerLevel level, BlockPos center) {
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                level.setBlock(center.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                boolean wall = Math.abs(x) == RADIUS || Math.abs(z) == RADIUS;
                for (int y = 0; y <= 4; y++) {
                    if (wall || y == 4) level.setBlock(center.offset(x, y, z), Blocks.BARRIER.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static void clear(ServerLevel level, BlockPos center) {
        var box = bounds(center);
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX - 1, box.maxY - 1, box.maxZ - 1);
        ChunkPos chunk = ChunkPos.containing(center);
        level.getChunk(chunk.x(), chunk.z());
        for (Entity entity : level.getEntitiesOfClass(ArmorStand.class, box,
                stand -> stand.getType() == RDEntityTypes.NPC_PROTOTYPE_TARGET.get())) {
            entity.discard();
        }
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) level.removeBlock(pos, false);
        level.getChunkSource().removeTicketWithRadius(ACTIVE_CELL, chunk, ENTITY_TICKING_RADIUS);
    }
}

package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

final class ResidentArena {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final Map<UUID, BossExit> exits = new HashMap<>();
    final BossParty parties;
    private final ArenaPool pool = new ArenaPool();
    private final Map<UUID, Pending> pending = new HashMap<>();
    private final MinecraftServer server;
    private final ResidentPrototype prototype;
    private final Map<UUID, Round> active = new HashMap<>();
    private final ArenaRecovery recovery;

    ResidentArena(MinecraftServer server, ResidentPrototype prototype) {
        this.server = server;
        this.parties = new BossParty(server, this);
        this.prototype = prototype;
        this.recovery = new ArenaRecovery(server, prototype, this::leaveExit);
    }

    void load() { recovery.load(); }
    boolean ownsReceipt(UUID session) { return recovery.ownsReceipt(session); }
    boolean transferring(ServerPlayer player) { return recovery.transferring(player); }

    private record Round(DanmakuPatternRuntime pattern, ArenaOpponent opponent, long end, boolean lost,
                         ArenaPool.Lease lease, ArenaRequest.Visit visit, SpellChallenge boss, ChallengeStats stats,
                         BossMatch match) {
        boolean observing() { return !(visit instanceof ArenaRequest.Battle); }

        void close() {
            if (match != null) match.close();
            if (boss != null) boss.close();
            else if (pattern != null) pattern.stopAndClear();
            if (opponent != null) opponent.discard();
        }
    }

    boolean start(ServerPlayer player, ResidentDefinition.Trial trial) {
        var entry = BossRoster.byChallenge(trial.challenge());
        if (entry != null) {
            var difficulty = BossPlan.Difficulty.parse(trial.difficulty());
            if (difficulty.isEmpty()) {
                return reject(player, message("arena.difficulty"));
            }
            return startDuel(player, entry, difficulty.get(), trial.arena());
        }
        if (trial.arena().isEmpty()) return request(player, new ArenaRequest.Practice(trial, null));
        var map = ResidentDefinition.arenas().get(trial.arena().get());
        if (map == null || map.access() != ChallengeArenaMap.Access.RELEASED)
            return reject(player, message("arena.closed"));
        return request(player, new ArenaRequest.Practice(trial, map));
    }

    boolean startMatch(ServerPlayer player, Identifier arena, String first, String second) {
        var a = BossRoster.entries().get(first);
        var b = BossRoster.entries().get(second);
        if (a == null || b == null)
            return reject(player, message("book.unknown").append(ChallengeText.command(message("book.list"), "boss list")));
        if (a == b) return reject(player, Component.literal("请选择两位不同的 Boss。"));
        if (arena.getNamespace().equals("minecraft")) {
            if (arena.getPath().equals("default"))
                return request(player, new ArenaRequest.Match(a, b, null, Optional.empty(), null));
            var host = BossRoster.entries().get(arena.getPath());
            if (host != null)
                return request(player, new ArenaRequest.Match(a, b, host.site(), Optional.empty(), host.site().map()));
        }
        var map = ResidentDefinition.arenas().get(arena);
        if (map == null || map.access() != ChallengeArenaMap.Access.RELEASED)
            return reject(player, message("arena.closed"));
        return request(player, new ArenaRequest.Match(a, b, null, Optional.of(arena), map));
    }

    boolean preview(ServerPlayer player, Identifier id, boolean admin) {
        var map = ResidentDefinition.arenas().get(id);
        if (map == null || !map.canPreview(player.getUUID(), admin))
            return reject(player, message("arena.no_preview"));
        return request(player, new ArenaRequest.Preview(map));
    }

    private static boolean reject(ServerPlayer player, Component message) {
        player.sendSystemMessage(message);
        return false;
    }

    int occupied() { return pool.occupied(); }

    private record Pending(ArenaPool.Lease lease, ArenaConstruction construction, ArenaRequest request,
                           GlobalPos origin, int deadline) {}

    private UUID queuedLeader(UUID id) {
        if (pending.containsKey(id)) return id;
        for (var e : pending.entrySet()) if (e.getValue().request().allies().containsKey(id)) return e.getKey();
        return null;
    }

    boolean busy(ServerPlayer player) {
        UUID id = player.getUUID();
        return recovery.hasReturn(id) || queuedLeader(id) != null || parties.waiting(id)
                || ArenaProtection.isArena(player.level());
    }

    boolean startParty(List<ServerPlayer> members, BossRoster.Entry role, BossPlan.Difficulty difficulty) {
        if (members.size() < 2 || members.size() > BossParty.LIMIT) return false;
        var leader = members.getFirst();
        var allies = new LinkedHashMap<UUID, GlobalPos>();
        for (var member : members) {
            if (member.level() != leader.level() || busy(member)
                    || !canEnter(member) || member.isSpectator() || member.hasDisconnected()) return false;
            if (member != leader) allies.put(member.getUUID(), GlobalPos.of(member.level().dimension(), member.blockPosition()));
        }
        if (allies.size() + 1 != members.size()) return false;
        return request(leader, new ArenaRequest.Field(BossTuning.field(role, difficulty), allies));
    }

    boolean startDuel(ServerPlayer player, BossRoster.Entry entry) {
        return startDuel(player, entry, BossPlan.Difficulty.NORMAL, Optional.empty());
    }

    boolean startDuel(ServerPlayer player, BossRoster.Entry entry, BossPlan.Difficulty difficulty,
                      Optional<Identifier> arenaId) {
        var map = arenaId.map(ResidentDefinition.arenas()::get).orElse(null);
        if (arenaId.isPresent() && (map == null || map.access() != ChallengeArenaMap.Access.RELEASED))
            return reject(player, message("arena.closed"));
        var plan = BossPlan.build(entry, difficulty);
        return request(player, new ArenaRequest.Duel(plan, arenaId, map));
    }

    // NPC menus select a nearby character and always use the current world's difficulty.
    boolean challenge(ServerPlayer player, BossRoster.Entry entry) {
        var difficulty = BossPlan.Difficulty.fromWorld(player.level().getDifficulty());
        return request(player, new ArenaRequest.Field(BossTuning.field(entry, difficulty), Map.of()));
    }

    boolean stage(ServerPlayer player, BossRoster.Entry entry, BossPlan.Difficulty difficulty, boolean preview) {
        if (!BossMenu.canManage(player)) {
            return reject(player, message("arena.admin"));
        }
        return request(player, preview ? new ArenaRequest.Preview(entry.site())
                : new ArenaRequest.Field(BossTuning.field(entry, difficulty), Map.of()));
    }

    boolean warmup(ServerPlayer player, BossRoster.Entry entry) {
        if (!BossMenu.canManage(player)) return false;
        return request(player, new ArenaRequest.Warmup(entry.site()));
    }

    private boolean request(ServerPlayer player, ArenaRequest request) {
        ServerLevel arena = server.getLevel(RDBuiltinLevels.NPC_PROTOTYPE_ARENA);
        UUID id = player.getUUID();
        if (!recovery.readable() || arena == null) {
            return reject(player, message("arena.unavailable"));
        }
        if (busy(player))
            return reject(player, message("arena.busy"));
        if (!canEnter(player)) {
            return reject(player, message("arena.ground"));
        }
        if (occupied() == ArenaPool.SIZE) {
            return reject(player, message("arena.full"));
        }

        var map = request.map();
        var site = request.site();
        ArenaPool.Lease lease = null;
        try {
            var scene = map == null ? null : site == null ? new ArenaPool.Scene(map, map.resolve(arena))
                    : new ArenaPool.Scene(map, null, site);
            lease = pool.acquire(UUID.randomUUID(), scene);
            if (lease == null) {
                return reject(player, message("arena.full"));
            }
            arena = server.getLevel(lease.dimension());
            var build = pool.prepare(arena, lease);
            var entry = new Pending(lease, build, request, GlobalPos.of(player.level().dimension(), player.blockPosition()),
                    server.getTickCount() + 20 * (site == null ? 600 : 180));
            if (build == null) return enter(player, arena, entry);
            pending.put(id, entry);
            var preparing = ChallengeText.preparing(site == null ? message("arena.generic") : Component.literal(site.title()));
            for (var member : request.allies().keySet()) {
                var other = server.getPlayerList().getPlayer(member);
                if (other != null) other.sendSystemMessage(preparing);
            }
            player.sendSystemMessage(preparing);
            return true;
        } catch (IOException | RuntimeException ex) {
            if (lease != null) pool.release(arena, lease);
            LOGGER.error("Could not prepare arena {}", map, ex);
            return reject(player, message("arena.load"));
        }
    }

    private boolean canEnter(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isVehicle()
                && DreamTravel.findSafeLanding(player, player.level(), player.blockPosition(), 2).isPresent();
    }

    private boolean available(UUID id, GlobalPos origin) {
        var player = server.getPlayerList().getPlayer(id);
        return player != null && player.isAlive() && !player.hasDisconnected() && !player.isSpectator()
                && player.level().dimension().equals(origin.dimension())
                && player.blockPosition().closerThan(origin.pos(), 8);
    }

    private static boolean managedField(ArenaRequest request) {
        return request instanceof ArenaRequest.Preview || request instanceof ArenaRequest.Warmup;
    }

    private void buildPending() {
        if (pending.isEmpty()) return;
        int budget = 16384 / pending.size();
        for (UUID id : List.copyOf(pending.keySet())) {
            var entry = pending.get(id);
            if (entry == null) continue;
            var arena = server.getLevel(entry.lease().dimension());
            var player = server.getPlayerList().getPlayer(id);
            try {
                if (arena == null || player == null || player.hasDisconnected() || !player.isAlive()
                        || !entry.request().allies().isEmpty() && (player.isSpectator()
                            || entry.request().allies().entrySet().stream().anyMatch(e -> !available(e.getKey(), e.getValue())))
                        || server.getTickCount() >= entry.deadline()
                        || (entry.lease().field() != null && (managedField(entry.request())
                            ? !BossMenu.canManage(player) : player.isSpectator()))
                        || !entry.origin().dimension().equals(player.level().dimension())
                        || !player.blockPosition().closerThan(entry.origin().pos(), 8)
                        || (entry.lease().scene().site() == null && ResidentDefinition.arenas().values().stream()
                            .noneMatch(map -> map == entry.lease().scene().map()))) {
                    cancel(id);
                    continue;
                }
                if (!entry.construction().step(arena, budget, 4_000_000L / pending.size())) {
                    if (server.getTickCount() % 40 == 0)
                        player.sendOverlayMessage(message("arena.progress", entry.construction().progress()));
                    continue;
                }
                pending.remove(id);
                enter(player, arena, entry);
            } catch (RuntimeException ex) {
                if (!cancel(id) && !active.containsKey(id)) pool.release(arena, entry.lease());
                LOGGER.error("Could not finish arena {}", entry.lease().session(), ex);
                if (player != null) {
                    reject(player, message("arena.template"));
                }
            }
        }
    }

    private boolean cancel(UUID id) {
        var leader = queuedLeader(id);
        if (leader == null) return false;
        var entry = pending.remove(leader);
        for (var player : server.getPlayerList().getPlayers()) {
            if (leader.equals(player.getUUID()) || entry.request().allies().containsKey(player.getUUID()))
                player.sendSystemMessage(message("arena.cancelled"));
        }
        pool.release(server.getLevel(entry.lease().dimension()), entry.lease());
        return true;
    }

    private static BlockPos partySpawn(ServerLevel level, ArenaPool.Lease lease, Map<ServerPlayer, BlockPos> spots) {
        var base = lease.spawn();
        for (int radius = 1; radius <= 5; radius++) {
            for (int dy : new int[]{0, 1, -1}) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        var pos = base.offset(dx, dy, dz);
                        if (pos.closerThan(lease.target(), 3) || !lease.bounds().contains(Vec3.atCenterOf(pos))
                                || spots.containsValue(pos) || !BossStageCopy.safe(level, pos)) continue;
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    private boolean enter(ServerPlayer player, ServerLevel arena, Pending entry) {
        var lease = entry.lease();
        var spots = new LinkedHashMap<ServerPlayer, BlockPos>();
        boolean saved = false;
        boolean entered = false;
        try {
            boolean field = lease.scene() != null && lease.scene().site() != null;
            if (field && managedField(entry.request()) && !BossMenu.canManage(player))
                return reject(player, message("arena.admin_preview"));
            if (!canEnter(player) || !safeSpawn(arena, lease.spawn(), field) || !safeSpawn(arena, lease.target(), field))
                return reject(player, message("arena.spawn"));
            if (lease.scene() != null) pool.ready(lease);
            if (!(entry.request() instanceof ArenaRequest.Visit visit)) {
                player.sendSystemMessage(message("arena.ready", lease.scene().site().title())
                        .append(ChallengeText.command(message("arena.open"), "stage menu " + lease.scene().site().role())));
                return true;
            }
            var spawn = visit instanceof ArenaRequest.Match ? BossMatch.viewpoint(arena, lease, player) : lease.spawn();
            if (spawn == null) return reject(player, Component.literal("场内没有能看清双方的安全观战位，请换个场地。"));
            spots.put(player, spawn);
            for (var ally : entry.request().allies().entrySet()) {
                var member = server.getPlayerList().getPlayer(ally.getKey());
                var spot = partySpawn(arena, lease, spots);
                if (member == null || !available(ally.getKey(), ally.getValue()) || !canEnter(member) || spot == null)
                    return reject(player, message("arena.team_spawn"));
                spots.put(member, spot);
            }
            if (!recovery.begin(player, spots.keySet(), arena, lease, visit))
                return reject(player, message("arena.return_failed"));
            saved = true;
            entered = switch (visit) {
                case ArenaRequest.Match match -> enterMatch(player, arena, lease, spawn, match);
                case ArenaRequest.Preview preview -> enterPreview(player, arena, lease, preview);
                case ArenaRequest.Battle battle -> enterBattle(player, arena, lease, spots, battle);
            };
            if (entered) {
                for (var member : spots.keySet()) announce(member, active.get(member.getUUID()));
            }
            return entered;
        } finally {
            if (!entered) {
                if (saved) for (var member : spots.keySet()) {
                    active.remove(member.getUUID());
                    recovery.returnPlayer(member);
                }
                pool.release(arena, lease);
            }
        }
    }

    private boolean enterMatch(ServerPlayer player, ServerLevel arena, ArenaPool.Lease lease,
                               BlockPos spawn, ArenaRequest.Match request) {
        if (!recovery.teleport(player, arena, Vec3.atBottomCenterOf(spawn))) return false;
        var match = new BossMatch(player, lease, request, spawn);
        if (!match.open()) return reject(player, message("arena.spawn"));
        active.put(player.getUUID(), new Round(null, null, 0, false, lease, request, null, null, match));
        return true;
    }

    private boolean enterPreview(ServerPlayer player, ServerLevel arena, ArenaPool.Lease lease, ArenaRequest.Preview preview) {
        if (!recovery.teleport(player, arena, Vec3.atBottomCenterOf(lease.spawn()))) return false;
        active.put(player.getUUID(), new Round(null, null, (long) server.getTickCount() + 12000,
                false, lease, preview, null, null, null));
        return true;
    }

    private boolean enterBattle(ServerPlayer player, ServerLevel arena, ArenaPool.Lease lease,
                                Map<ServerPlayer, BlockPos> spots, ArenaRequest.Battle battle) {
        var trial = battle.trial();
        var plan = battle.duel();
        boolean boss = trial == SpellChallenge.TRIAL || plan != null;
        BossDuel duel = null;
        ArenaOpponent opponent = RDEntityTypes.NPC_PROTOTYPE_TARGET.get().create(arena, EntitySpawnReason.MOB_SUMMONED);
        if (opponent == null) return false;
        opponent.setNoGravity(true);
        opponent.setPos(Vec3.atBottomCenterOf(lease.target()));
        opponent.setYRot(0);
        if (plan != null) {
            opponent.prepare(player, plan.entry());
            duel = new BossDuel(plan, opponent, lease.session(), lease.bounds(),
                    Vec3.atBottomCenterOf(lease.spawn()));
        } else {
            if (trial.defeatTarget()) {
                opponent.getAttribute(Attributes.MAX_HEALTH).setBaseValue(trial.targetHealth());
                opponent.setHealth(trial.targetHealth());
            }
            opponent.setInvulnerable(!trial.defeatTarget());
            opponent.setCustomName(boss ? message("arena.phantom") : message("arena.target"));
            opponent.setCustomNameVisible(true);
        }
        if (!arena.addFreshEntity(opponent)) return false;
        for (var placement : spots.entrySet())
            if (!recovery.teleport(placement.getKey(), arena, Vec3.atBottomCenterOf(placement.getValue()))) return false;
        DanmakuPatternRuntime pattern = null;
        if (!boss) {
            pattern = DanmakuPatternRuntime.castPhase(arena, opponent, opponent.getEyePosition(), player, trial.pattern());
            if (pattern == null) return false;
        }
        int now = server.getTickCount();
        var firstStats = new ChallengeStats(player);
        if (!boss) firstStats.startPhase(now);
        var fight = boss ? new SpellChallenge(now, firstStats, duel) : null;
        for (var member : spots.keySet()) {
            var stats = member == player ? firstStats : new ChallengeStats(member);
            if (fight != null) fight.join(member, stats);
            active.put(member.getUUID(), new Round(pattern, opponent, (long) now + trial.ticks(),
                    false, lease, battle, fight, stats, null));
        }
        return true;
    }

    private void announce(ServerPlayer member, Round round) {
        var lease = round.lease();
        if (lease.scene() != null) lease.scene().map().syncEnvironment(member, false);
        if (round.match() != null)
            member.lookAt(EntityAnchorArgument.Anchor.EYES, round.match().center());
        else if (round.boss() != null || lease.scene() != null)
            member.lookAt(EntityAnchorArgument.Anchor.EYES,
                    round.observing() ? Vec3.atCenterOf(lease.target()) : round.opponent().getEyePosition());
        if (lease.field() != null) BossEffects.arrive(member, lease, round.observing());
        var message = switch (round.visit()) {
            case ArenaRequest.Match match -> Component.literal("斗蛐蛐 · " + match.title() + "  ")
                    .append(match.first().name()).append("  VS  ").append(match.second().name())
                    .append("  ·  限时 " + BossMatch.SECONDS + " 秒，超时按剩余血量百分比决胜。");
            case ArenaRequest.Preview ignored -> message("arena.preview");
            case ArenaRequest.Battle battle -> {
                var plan = battle.duel();
                if (plan != null) yield ChallengeText.duel(plan);
                if (round.boss() != null) {
                    yield message("arena.training");
                }
                yield battle.trial().defeatTarget() ? message("arena.defeat") : message("arena.survive");
            }
        };
        member.sendSystemMessage(message.append(ChallengeText.command(message("arena.leave"), "leave")));
    }

    private static boolean safeSpawn(ServerLevel level, BlockPos pos, boolean field) {
        if (field) return BossStageCopy.safe(level, pos);
        var floor = pos.below();
        var state = level.getBlockState(floor);
        return state.isFaceSturdy(level, floor, Direction.UP)
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getFluidState(pos).isEmpty() && level.getFluidState(pos.above()).isEmpty();
    }

    boolean blocksDamage(ServerPlayer player, DamageSource source) {
        if (!ArenaProtection.isArena(player.level())) return false;
        UUID id = player.getUUID();
        Round round = active.get(id);
        if (round == null || round.observing() || round.lost()) return true;
        if (round.boss() != null && round.boss().loading()) return true;
        var box = round.lease().bounds().inflate(2);
        Entity attacker = source.getEntity();
        if (attacker != null && attacker != player && attacker != round.opponent()
                && (attacker instanceof ServerPlayer || attacker.getType() == RDEntityTypes.NPC_PROTOTYPE_TARGET.get()
                || !box.contains(attacker.position()))) return true;
        return source.getDirectEntity() != null && !box.contains(source.getDirectEntity().position());
    }

    boolean preventDeath(ServerPlayer player) {
        UUID id = player.getUUID();
        Round round = active.get(id);
        if (round == null || round.observing() || player.getHealth() > 0) return false;
        if (!round.lost()) {
            active.put(id, new Round(round.pattern(), round.opponent(), round.end(), true,
                    round.lease(), round.visit(), round.boss(), round.stats(), null));
        }
        player.setHealth(1.0F);
        return true;
    }

    void damage(LivingEntity victim, DamageSource source, float health, float absorbed) {
        if (victim instanceof ServerPlayer player) {
            var round = active.get(player.getUUID());
            if (round != null && round.stats() != null && !round.lost())
                round.stats().damage(false, ChallengeStats.Family.of(source), health, absorbed);
        } else if (source.getEntity() instanceof ServerPlayer player && ownsTarget(player, victim)) {
            active.get(player.getUUID()).stats().damage(true, ChallengeStats.Family.of(source), health, absorbed);
        }
    }

    SpellScore duelScore(ServerPlayer player) {
        var round = active.get(player.getUUID());
        return round == null || round.lost() || round.boss() == null ? null : round.boss().duelScore(player.getUUID());
    }

    void action(ServerPlayer player, ChallengeStats.Action action) {
        var round = active.get(player.getUUID());
        if (round != null && round.stats() != null && !round.lost()) round.stats().action(action);
    }

    // A decoy can absorb a hit but must never become the lock, grant score or inflate boss DPS.
    boolean canDamageTarget(Entity attacker, Entity target) {
        if (target instanceof ArenaOpponent actor && actor.inMatch()) return actor.fights(attacker);
        if (!(attacker instanceof ServerPlayer player)) return false;
        if (ownsTarget(player, target)) return true;
        var round = active.get(player.getUUID());
        return round != null && !round.lost() && target.level() == player.level()
                && target instanceof ArenaOpponent add && add.summonedBy(round.opponent());
    }

    boolean ownsTarget(ServerPlayer player, Entity target) {
        var round = active.get(player.getUUID());
        return round != null && !round.lost() && player.level() == target.level() && round.opponent() == target;
    }

    boolean acceptsBullet(Entity owner, Vec3 position) {
        if (owner instanceof ServerPlayer player) {
            var round = active.get(player.getUUID());
            return round != null && !round.observing() && round.lease().bounds().contains(position);
        }
        for (Round round : active.values()) {
            if (round.match() != null && round.match().owns(owner)) return round.lease().bounds().contains(position);
            if (!round.observing() && owner != null && owner.level().dimension().equals(round.lease().dimension())
                    && (owner == round.opponent()
                    || round.lease().bounds().contains(owner.position())))
                return round.lease().bounds().contains(position);
        }
        return false;
    }

    boolean leave(ServerPlayer player) {
        if (parties.leave(player.getUUID(), null) || cancel(player.getUUID())) return true;
        if (!recovery.hasReturn(player.getUUID())) return false;
        finishRound(player.getUUID(), player, ResidentChallengeResult.Outcome.EXIT);
        return recovery.returnPlayer(player);
    }

    void disconnect(ServerPlayer player) {
        parties.leave(player.getUUID(), null);
        cancel(player.getUUID());
        finishRound(player.getUUID(), player, ResidentChallengeResult.Outcome.DISCONNECT);
        leaveExit(player.getUUID());
    }

    void tick() {
        parties.tick();
        for (var id : List.copyOf(exits.keySet())) {
            var exit = exits.get(id);
            var viewer = server.getPlayerList().getPlayer(id);
            if (viewer == null || viewer.hasDisconnected() || !viewer.isAlive()) {
                leaveExit(id);
            } else if (viewer.level().dimension() != exit.lease.dimension() || viewer.isSpectator()
                    || !exit.staying(viewer, server.getTickCount())) {
                recovery.returnPlayer(viewer);
            }
        }
        buildPending();
        boolean maintenance = server.getTickCount() % 20 == 0;
        if (maintenance) recovery.maintain();
        if (!recovery.hasReturns()) return;
        // Validate each member before advancing any shared timeline. A lost or disconnected
        // member cannot inherit a win from a teammate who broke the last bar this tick.
        Map<SpellChallenge, ServerPlayer> fights = new LinkedHashMap<>();
        // Offline return records can outnumber the eight active cells. Only scan them on maintenance ticks.
        var players = maintenance ? recovery.pendingPlayers() : List.copyOf(active.keySet());
        for (UUID id : players) {
            if (exits.containsKey(id)) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            Round round = active.get(id);
            if (player == null || player.hasDisconnected()) {
                finishRound(id, player, ResidentChallengeResult.Outcome.DISCONNECT);
                if (maintenance) recovery.settleOffline(id);
                continue;
            }
            if (round != null && !round.lost() && player.isAlive()
                    && player.level().dimension().equals(round.lease().dimension())) {
                var arena = player.level();
                var lease = round.lease();
                if (round.boss() != null && round.boss().tickLoadTimeout(id, server.getTickCount())) {
                    finishRound(id, player, ResidentChallengeResult.Outcome.INTERRUPTED);
                    recovery.returnPlayer(player);
                    continue;
                }
                if (lease.scene() != null && lease.scene().site() != null) {
                    if (managedField(round.visit()) ? !BossMenu.canManage(player) : player.isSpectator()) {
                        finishRound(id, player, ResidentChallengeResult.Outcome.EXIT);
                        recovery.returnPlayer(player);
                        continue;
                    }
                    BossEffects.ambient(player, lease, server.getTickCount());
                }
                if (maintenance && lease.scene() != null) {
                    lease.scene().map().syncEnvironment(player, false);
                    if (!lease.bounds().deflate(1.5, 0, 1.5).contains(player.position()))
                        player.sendOverlayMessage(message("arena.boundary"));
                }
                if (!lease.bounds().contains(player.position())) {
                    var spawn = round.match() == null ? lease.spawn() : round.match().viewpoint();
                    if (lease.scene() != null && recovery.teleport(player, arena, Vec3.atBottomCenterOf(spawn))) {
                        if (round.boss() != null) fights.putIfAbsent(round.boss(), player);
                        continue;
                    }
                    finishRound(id, player, ResidentChallengeResult.Outcome.EXIT);
                } else if (round.match() != null) {
                    if (round.match().tick()) continue;
                    finishRound(id, player, ResidentChallengeResult.Outcome.EXIT);
                } else if (round.observing()) {
                    if (server.getTickCount() < round.end()) continue;
                    finishRound(id, player, ResidentChallengeResult.Outcome.TIMEOUT);
                } else if (round.boss() != null) {
                    fights.putIfAbsent(round.boss(), player);
                    continue;
                } else if (round.visit() instanceof ArenaRequest.Battle battle) {
                    boolean defeat = battle.trial().defeatTarget();
                    boolean defeated = defeat && !round.opponent().isAlive();
                    if (!defeated && server.getTickCount() < round.end()) continue;
                    var result = defeat && !defeated ? ResidentChallengeResult.Outcome.TIMEOUT : ResidentChallengeResult.Outcome.WIN;
                    finishRound(id, player, result);
                    if (result == ResidentChallengeResult.Outcome.WIN && battle.trial().challenge().equals(ResidentDefinition.PROTOTYPE)) {
                        prototype.completeTrial(player);
                    }
                }
            } else if (round != null && round.lost()) {
                finishRound(id, player, ResidentChallengeResult.Outcome.LOSS);
            } else if (round != null) {
                finishRound(id, player, ResidentChallengeResult.Outcome.EXIT);
            }
            if (player.isAlive()) recovery.returnPlayer(player);
        }
        for (var fight : fights.entrySet()) {
            var player = fight.getValue();
            var round = active.get(player.getUUID());
            if (round == null || round.boss() != fight.getKey()) continue;
            var result = round.boss().tick(player, round.opponent(), server.getTickCount());
            if (result != null) finishFight(round, result);
        }
    }

    private void finishFight(Round round, ResidentChallengeResult.Outcome outcome) {
        var lease = round.lease();
        var members = active.entrySet().stream().filter(e -> e.getValue().lease() == lease)
                .map(Map.Entry::getKey).toList();
        var level = server.getLevel(lease.dimension());
        BossExit exit = null;
        if (outcome == ResidentChallengeResult.Outcome.WIN && lease.field() != null && level != null) {
            exit = new BossExit(level, lease, round.opponent().position(), server.getTickCount());
            for (var id : members) exits.put(id, exit);
        }
        for (var id : members) {
            var player = server.getPlayerList().getPlayer(id);
            finishRound(id, player, outcome);
            if (exit == null && player != null && !player.hasDisconnected() && player.isAlive()) {
                recovery.returnPlayer(player);
            }
        }
        if (exit != null) {
            // Recover thrown weapons before removing leftover shots. Keep blocks and tickets until the last exit.
            ArenaPool.cleanEntities(level, lease);
        }
    }

    private void finishRound(UUID id, ServerPlayer player, ResidentChallengeResult.Outcome outcome) {
        var round = active.remove(id);
        if (round == null) return;
        // Death wins over a leave packet, logout or server stop in the same tick.
        if (round.lost()) outcome = ResidentChallengeResult.Outcome.LOSS;
        try {
            if (!round.observing()) recovery.complete(id, player, outcome, round.stats(), round.boss());
        } finally {
            // Snapshot combat health first. Each participant recovers once, even if the party keeps fighting.
            if (!round.observing() && player != null && player.isAlive() && !player.hasDisconnected()
                    && (outcome == ResidentChallengeResult.Outcome.WIN || outcome == ResidentChallengeResult.Outcome.LOSS
                    || outcome == ResidentChallengeResult.Outcome.TIMEOUT)) {
                player.setHealth(player.getMaxHealth());
                player.getFoodData().setFoodLevel(20);
                player.getFoodData().setSaturation(20.0f);
            }
            if (round.boss() != null) round.boss().depart(id);
            if (round.lease().scene() != null && player != null && !player.hasDisconnected())
                round.lease().scene().map().syncEnvironment(player, true);
            recoverWeapons(id, player, round.lease());
            if (active.values().stream().noneMatch(other -> other.lease() == round.lease())) {
                round.close();
                if (!exits.containsKey(id)) pool.release(server.getLevel(round.lease().dimension()), round.lease());
            }
        }
    }

    boolean showStats(ServerPlayer player, int index) {
        var id = player.getUUID();
        var round = active.get(id);
        if (index == 0 && round != null && !round.observing()) {
            recovery.showCurrent(player, round.stats(), round.boss());
            return true;
        }
        return ChallengeHistory.show(player, Math.max(1, index));
    }

    void stop() {
        for (var id : List.copyOf(exits.keySet())) leaveExit(id);
        for (UUID id : List.copyOf(pending.keySet())) cancel(id);
        for (UUID id : List.copyOf(active.keySet()))
            finishRound(id, server.getPlayerList().getPlayer(id), ResidentChallengeResult.Outcome.INTERRUPTED);
    }

    private void recoverWeapons(UUID id, ServerPlayer player, ArenaPool.Lease lease) {
        var arena = server.getLevel(lease.dimension());
        // A thrown trident (including the mod's spears) represents a real inventory item.
        // Creative copies and ordinary ammunition still go through projectile cleanup.
        if (arena == null || player == null) return;
        for (var spear : arena.getEntitiesOfClass(ThrownTrident.class, lease.bounds().inflate(128),
                e -> !e.isRemoved() && e.pickup == AbstractArrow.Pickup.ALLOWED && e.getOwner() == player)) {
            var stack = spear.getPickupItemStackOrigin().copy();
            if (stack.isEmpty()) continue;
            spear.discard();
            if (player.getInventory().add(stack) || stack.isEmpty()) continue;
            var origin = recovery.origin(id);
            if (origin != null) {
                var home = server.getLevel(origin.dimension());
                var pos = Vec3.atCenterOf(origin.pos());
                if (home != null) {
                    var drop = new ItemEntity(home, pos.x, pos.y, pos.z, stack, 0, 0, 0);
                    drop.setTarget(id);
                    if (home.addFreshEntity(drop)) {
                        player.sendSystemMessage(message("arena.weapon"));
                        continue;
                    }
                }
            }
            player.getInventory().placeItemBackInInventory(stack);
        }
    }

    private void leaveExit(UUID id) {
        var exit = exits.remove(id);
        if (exit != null) {
            var player = server.getPlayerList().getPlayer(id);
            recoverWeapons(id, player, exit.lease);
            if (!exits.containsValue(exit)) {
                exit.close();
                pool.release(server.getLevel(exit.lease.dimension()), exit.lease);
            }
        }
    }
}

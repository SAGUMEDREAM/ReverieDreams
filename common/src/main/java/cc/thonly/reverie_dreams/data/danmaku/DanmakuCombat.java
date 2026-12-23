package cc.thonly.reverie_dreams.data.danmaku;

import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.entity.npc.AbstractNPCEntity;
import cc.thonly.reverie_dreams.item.danmaku.CombatTechniqueItem;
import cc.thonly.reverie_dreams.item.danmaku.SpellcardItem;
import cc.thonly.reverie_dreams.item.prop.BombItem;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import eu.pb4.trinkets.api.TrinketsApi;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket.Effect;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import dev.architectury.networking.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

/** Server thread only. The client never supplies an aim vector, distance or cooldown. */
public final class DanmakuCombat {
    private static final Map<ServerPlayer, State> STATES = new IdentityHashMap<>();
    public static final int RANGE = 32;
    public static final int COOLDOWN = 50;
    private static final int DASH_TICKS = 5;
    private static final double CONE = Math.cos(Math.toRadians(25));

    private DanmakuCombat() {}

    private static final class State {
        LivingEntity target;
        int blocked;
        int nextSearch;
        int ready;
        int airDashes;
        boolean precise;
        SpellScore score;
        Vec3 dash;
        int dashTicks;
        final DanmakuResources resources = new DanmakuResources();
        boolean ribbon;
        int lastSpirit, lastGrazes, lastFlight, lastSync;

        int flightDisplay() {
            return ribbon ? resources.remainingFlight() : -1;
        }
    }

    public static boolean armed(Player player) {
        return player.isAlive() && !player.isSpectator()
                && (shooter(player.getMainHandItem()) || shooter(player.getOffhandItem()));
    }

    private static boolean shooter(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(RDItemTags.DANMAKU_SHOOTERS)) return false;
        if (stack.getItem() instanceof SpellcardItem) {
            return stack.getDamageValue() < stack.getMaxDamage()
                    && (stack.has(RDDataComponentTypes.DANMAKU_PATTERN.value())
                    || stack.has(RDDataComponentTypes.SPELL_CARD_COMPONENT.value()));
        }
        return !(stack.getItem() instanceof CombatTechniqueItem)
                || stack.has(RDDataComponentTypes.DANMAKU_PATTERN.value());
    }

    private static boolean valid(ServerPlayer player, LivingEntity target) {
        if (target == null || target == player || target.level() != player.level()) return false;
        if (target.getType() == cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes.NPC_PROTOTYPE_TARGET.get()
                && player.level().dimension().equals(cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels.NPC_PROTOTYPE_ARENA)) {
            return target.isAlive() && !target.isRemoved() && !target.isInvisibleTo(player)
                    && player.distanceToSqr(target) <= RANGE * RANGE;
        }
        Entity owner = target instanceof TamableAnimal pet ? pet.getOwner()
                : target instanceof AbstractNPCEntity npc ? npc.getOwner() : null;
        return (owner == null || owner != player && !player.isAlliedTo(owner))
                && target.isAlive() && !target.isRemoved() && !target.isSpectator()
                && target.isPickable() && target.isAttackable() && !target.isInvisibleTo(player)
                && player.distanceToSqr(target) <= RANGE * RANGE && !player.isAlliedTo(target)
                && player.canAttack(target) && (!(target instanceof Player other)
                || (!other.isCreative() && player.canHarmPlayer(other)));
    }

    private static LivingEntity pick(ServerPlayer player) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), end = eye.add(look.scale(RANGE));
        LivingEntity best = null;
        double score = Double.POSITIVE_INFINITY;
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(RANGE), e -> valid(player, e))) {
            AABB box = entity.getBoundingBox();
            Vec3 hit = box.clip(eye, end).orElse(null);
            double rank;
            if (hit != null || box.contains(eye)) {
                rank = hit == null ? 0 : eye.distanceToSqr(hit);
            } else {
                // Neutral mobs and other players require an explicit crosshair hit.
                if (!(entity instanceof Enemy) && !(entity instanceof Mob mob && mob.getTarget() == player)) continue;
                Vec3 delta = box.getCenter().subtract(eye);
                double dot = delta.normalize().dot(look);
                if (dot < CONE) continue;
                rank = 2 * RANGE * RANGE + (1 - dot) * 10000 + delta.length();
            }
            if (rank < score && player.hasLineOfSight(entity)) {
                best = entity;
                score = rank;
            }
        }
        return best;
    }

    @Nullable
    public static LivingEntity target(@Nullable Entity entity) {
        if (!(entity instanceof ServerPlayer player)) return null;
        State s = STATES.get(player);
        return s != null && s.blocked == 0 && valid(player, s.target) && armed(player) ? s.target : null;
    }

    public record Aim(float pitch, float yaw) {
        public static Aim from(Entity owner, Vec3 source) {
            LivingEntity target = target(owner);
            if (target == null) return new Aim(owner.getXRot(), owner.getYRot());
            return towards(target.getBoundingBox().getCenter().subtract(source));
        }

        public static Aim towards(Vec3 d) {
            return new Aim((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())),
                    (float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        }
    }

    public static void cue(ServerPlayer player, Effect effect) {
        LivingEntity target = target(player);
        if (target != null && NetworkManager.canPlayerReceive(player, DanmakuCombatPacket.Cue.TYPE)) {
            NetworkManager.sendToPlayer(player, new DanmakuCombatPacket.Cue(target.getId(), effect));
        }
    }

    private static void sync(ServerPlayer player, State s, int tick) {
        if (NetworkManager.canPlayerReceive(player, DanmakuCombatPacket.SYNC)) {
            s.lastSpirit = s.resources.spirit();
            s.lastGrazes = s.resources.grazes();
            s.lastFlight = s.flightDisplay();
            s.lastSync = tick;
            NetworkManager.sendToPlayer(player, new DanmakuCombatPacket.Status(
                    s.target == null ? -1 : s.target.getId(), Math.max(0, s.ready - tick),
                    s.lastSpirit, s.lastGrazes, s.lastFlight));
        }
    }

    private static void unlock(ServerPlayer player, State s, int now) {
        s.target = null;
        s.score = null;
        s.resources.endLock();
        s.ribbon = false;
        s.blocked = 0;
        stopDash(player, s);
        sync(player, s, now);
    }

    public static void handle(ServerPlayer player, DanmakuCombatPacket input) {
        if (!armed(player) || !NetworkManager.canPlayerReceive(player, DanmakuCombatPacket.SYNC)) return;
        int now = player.level().getServer().getTickCount();
        State s = STATES.computeIfAbsent(player, k -> new State());
        if (input.action() == DanmakuCombatPacket.Action.TOGGLE_LOCK) {
            if (s.target != null) {
                unlock(player, s, now);
            } else if (now >= s.nextSearch) {
                s.nextSearch = now + 4;
                s.target = pick(player);
                if (s.target != null) s.score = new SpellScore();
                s.ribbon = s.target != null && hasRibbon(player);
                sync(player, s, now);
            }
            return;
        }
        if (input.action() == DanmakuCombatPacket.Action.BOMB) {
            if (target(player) != null) BombItem.quickRelease(player);
            return;
        }
        boolean tengu = TrinketsApi.getAttachment(player).isEquipped(RDItems.TENGU_CHARM.asItem(), true);
        if (!canDash(now, s.ready, player.onGround(), s.airDashes >= (tengu ? 2 : 1), target(player) != null, mobile(player))) return;
        Vec3 direction = dashDirection(input.forward(), input.right(), player.getYRot());
        if (direction == null || !s.resources.spendDash()) return;
        s.airDashes = player.onGround() ? 0 : s.airDashes + 1;
        s.precise = false;
        s.ready = now + (tengu ? 30 : COOLDOWN);
        s.dashTicks = DASH_TICKS;
        s.dash = direction.scale(3.5 / DASH_TICKS);
        sync(player, s, now);
    }

    // Called only on the first qualifying graze of a projectile.
    static boolean preciseWindow(int remaining, boolean rewarded) {
        return !rewarded && remaining <= DASH_TICKS && remaining > DASH_TICKS - 3;
    }

    static boolean canDash(int now, int ready, boolean grounded, boolean airUsed, boolean locked, boolean mobile) {
        return locked && mobile && now >= ready && (grounded || !airUsed);
    }

    @Nullable
    static Vec3 dashDirection(int forward, int right, float yaw) {
        if (forward < -1 || forward > 1 || right < -1 || right > 1 || (forward == 0 && right == 0)) return null;
        return new Vec3(-right, 0, forward).normalize().yRot((float) -Math.toRadians(yaw));
    }

    private static boolean mobile(ServerPlayer player) {
        return !player.isPassenger() && !player.getAbilities().flying && !player.isFallFlying()
                && !player.isSwimming() && !player.onClimbable() && !player.isSleeping();
    }

    private static void horizontal(ServerPlayer player, Vec3 motion) {
        player.setDeltaMovement(motion.x, player.getDeltaMovement().y, motion.z);
        player.hurtMarked = true;
    }

    private static void stopDash(ServerPlayer player, State s) {
        if (s.dash != null) {
            s.dash = null;
            horizontal(player, Vec3.ZERO);
        }
    }

    public static @Nullable SpellScore score(ServerPlayer player) {
        return target(player) == null ? null : STATES.get(player).score;
    }

    public static void usedBomb(ServerPlayer player) {
        var score = score(player);
        if (score != null) {
            score.bomb();
            cue(player, Effect.BOMB);
        }
    }

    public static void graze(ServerPlayer player, BaseDanmakuEntity bullet) {
        if (target(player) != null && BombItem.hostile(player, bullet)) {
            State state = STATES.get(player);
            boolean bell = TrinketsApi.getAttachment(player).isEquipped(RDItems.GRAZE_BELL.asItem(), true);
            state.resources.graze(bell);
            state.score.graze();
            int remaining = state.dashTicks;
            if (state.dash != null && preciseWindow(remaining, state.precise)) {
                state.precise = true;
                state.resources.preciseDash(bell);
                state.score.precise();
                cue(player, Effect.PRECISE);
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        bell ? "精准冲刺  +15" : "精准冲刺  +10"), true);
            }
        }
    }

    private static boolean hasRibbon(ServerPlayer player) {
        return TrinketsApi.getAttachment(player).isEquipped(RDItems.HAKUREI_RIBBON.asItem(), true);
    }

    private static void tickResources(ServerPlayer player, State s, int now) {
        var input = player.getLastClientInput();
        boolean active = s.target != null && s.blocked == 0;
        s.ribbon = s.target != null && hasRibbon(player);
        boolean allowed = active && s.ribbon && s.dash == null && mobile(player)
                && !player.noPhysics && !player.isInWater() && !player.isInLava() && !player.onGround();
        boolean grounded = player.onGround() && s.resources.remainingFlight() < DanmakuResources.FLIGHT_TICKS
                && mobile(player) && !player.level().noBlockCollision(player, player.getBoundingBox().move(0, -0.05, 0));
        if (s.resources.tick(grounded, allowed, input.jump())) {
            int forward = (input.forward() ? 1 : 0) - (input.backward() ? 1 : 0);
            int right = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
            Vec3 direction = dashDirection(forward, right, player.getYRot());
            Vec3 horizontal = direction == null ? Vec3.ZERO : direction.scale(input.shift() ? 0.10 : 0.23);
            player.setDeltaMovement(horizontal.x, input.shift() ? -0.08 : 0.12, horizontal.z);
            player.hurtMarked = true;
        }
        // Coalesce dense waves of grazes and flight updates to at most five per second.
        if (s.target != null && now - s.lastSync >= 4 && (s.lastSpirit != s.resources.spirit()
                || s.lastGrazes != s.resources.grazes() || s.lastFlight != s.flightDisplay())) {
            sync(player, s, now);
        }
    }

    public static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        STATES.entrySet().removeIf(entry -> {
            ServerPlayer player = entry.getKey();
            State s = entry.getValue();
            if (player.isRemoved() || server.getPlayerList().getPlayer(player.getUUID()) != player) return true;
            if (player.onGround()) s.airDashes = 0;
            if (s.target != null) {
                if (!armed(player) || !valid(player, s.target)) {
                    unlock(player, s, now);
                } else {
                    s.blocked = player.hasLineOfSight(s.target) ? 0 : s.blocked + 1;
                    if (s.blocked >= 10) unlock(player, s, now);
                }
            }
            if (s.dash != null) {
                // Network input can arrive between ticks. Count applied impulses, not elapsed tick IDs.
                if (s.dashTicks == 0 || !mobile(player) || s.blocked > 0) {
                    stopDash(player, s);
                } else {
                    if (s.dashTicks == DASH_TICKS) cue(player, Effect.DASH);
                    horizontal(player, s.dash);
                    s.dashTicks--;
                }
            }
            tickResources(player, s, now);
            return s.target == null && s.airDashes == 0 && now >= s.ready && now >= s.nextSearch
                    && s.resources.restored();
        });
    }

    public static void clear() {
        STATES.clear();
    }

    public static AABB hitbox(Entity entity) {
        AABB box = entity.getBoundingBox();
        if (entity instanceof ServerPlayer player && player.isShiftKeyDown() && target(player) != null) {
            return AABB.ofSize(box.getCenter(), 0.24, 0.24, 0.24);
        }
        return box;
    }

    public static boolean canHit(BaseDanmakuEntity bullet, Entity entity) {
        if (!(entity instanceof ServerPlayer)) return true;
        AABB box = hitbox(entity);
        if (box == entity.getBoundingBox()) return true;
        return swept(box, bullet.position(), bullet.getDeltaMovement(), bullet.getBbWidth() * 0.5);
    }

    static boolean swept(AABB box, Vec3 start, Vec3 velocity, double radius) {
        AABB expanded = box.inflate(radius);
        return expanded.contains(start) || expanded.clip(start, start.add(velocity)).isPresent();
    }
}

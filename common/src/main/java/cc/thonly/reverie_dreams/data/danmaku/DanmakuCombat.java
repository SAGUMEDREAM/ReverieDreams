package cc.thonly.reverie_dreams.data.danmaku;

import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.entity.MoonbowMerchant;
import cc.thonly.reverie_dreams.item.danmaku.CombatTechniqueItem;
import cc.thonly.reverie_dreams.item.danmaku.SpellcardItem;
import cc.thonly.reverie_dreams.item.prop.BombItem;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.server.player.SpiritComponent;
import cc.thonly.reverie_dreams.data.accessory.AccessoryCombat;
import cc.thonly.reverie_dreams.data.accessory.KeepsakeCombat;
import eu.pb4.trinkets.api.TrinketsApi;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket.Effect;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals.Gate;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals.Kind;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

/** Server thread only. The client never supplies an aim vector, distance or cooldown. */
public final class DanmakuCombat {
    private static final Map<ServerPlayer, State> STATES = new IdentityHashMap<>();
    public static final int RANGE = 32;
    public static final int COOLDOWN = 40;
    private static final int DASH_TICKS = 5;

    private static DanmakuCombatRules rules = DanmakuCombatRules.DEFAULT;

    private DanmakuCombat() {}

    /** Install the stateless server policy during common initialization. */
    public static void registerRules(DanmakuCombatRules policy) {
        Objects.requireNonNull(policy);
        if (rules != DanmakuCombatRules.DEFAULT && rules != policy)
            throw new IllegalStateException("Combat rules already registered");
        rules = policy;
    }

    private static final class State {
        LivingEntity target;
        int blocked;
        int nextSearch;
        int nextSwitch;
        int ready;
        int airDashes;
        Gate lastGate;
        int nextHitCue, nextHurtCue;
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

    // Melee can track a target without granting projectile, dash or flight privileges.
    public static boolean canLock(Player player) {
        if (!player.isAlive() || player.isSpectator()) return false;
        var stack = player.getMainHandItem();
        return armed(player) || stack.has(DataComponents.WEAPON) || stack.has(DataComponents.PIERCING_WEAPON)
                || stack.has(DataComponents.KINETIC_WEAPON) || stack.is(ItemTags.SWORDS)
                || stack.is(ItemTags.AXES) || stack.is(ItemTags.TRIDENT_ENCHANTABLE);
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

    static DanmakuCombatRules.Target targetPolicy(ServerPlayer player, LivingEntity candidate) {
        return rules.target(player, candidate);
    }

    private static boolean valid(ServerPlayer player, LivingEntity target) {
        return target != null && DanmakuAim.eligible(player, target);
    }

    public static boolean hasSelection(ServerPlayer player) {
        State state = STATES.get(player);
        return state != null && state.target != null;
    }

    @Nullable
    public static LivingEntity target(@Nullable Entity entity) {
        if (!(entity instanceof ServerPlayer player)) return null;
        State s = STATES.get(player);
        return s != null && s.blocked == 0 && valid(player, s.target) && armed(player) ? s.target : null;
    }

    // Occlusion suspends aim immediately, but doesn't erase the attempt during the grace period.
    public static boolean maintainsLock(ServerPlayer player, LivingEntity opponent) {
        State s = STATES.get(player);
        return s != null && s.target == opponent && canLock(player) && valid(player, opponent);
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
            s.lastSpirit = SpiritComponent.of(player).current();
            s.lastGrazes = s.resources.grazes();
            s.lastFlight = s.flightDisplay();
            s.lastSync = tick;
            NetworkManager.sendToPlayer(player, new DanmakuCombatPacket.Status(
                    s.target == null ? -1 : s.target.getId(), Math.max(0, s.ready - tick),
                    s.lastSpirit, s.lastGrazes, s.lastFlight));
            syncMobility(player, s);
        }
    }

    private static boolean tengu(ServerPlayer player) {
        return TrinketsApi.getAttachment(player).isEquipped(RDItems.TENGU_CHARM.asItem(), true);
    }

    private static Gate gate(ServerPlayer player, State s) {
        if (s.blocked > 0) return Gate.OBSCURED;
        if (!mobile(player)) return Gate.IMMOBILE;
        if (!player.onGround() && s.airDashes > 0 && s.airDashes >= (tengu(player) ? 2 : 1)) return Gate.AIR_SPENT;
        return Gate.OPEN;
    }

    private static void syncMobility(ServerPlayer player, State s) {
        if (s.target == null) return;
        Gate next = gate(player, s);
        if (s.lastGate != next) {
            s.lastGate = next;
            CombatVisuals.send(player, new CombatVisuals.Mobility(s.target.getId(), next));
        }
    }

    private static void unlock(ServerPlayer player, State s, int now) {
        s.target = null;
        s.lastGate = null;
        s.score = null;
        s.resources.endLock();
        s.ribbon = false;
        s.blocked = 0;
        stopDash(player, s);
        sync(player, s, now);
    }

    public static void handle(ServerPlayer player, DanmakuCombatPacket input) {
        if (!NetworkManager.canPlayerReceive(player, DanmakuCombatPacket.SYNC)) return;
        if (input.action() == DanmakuCombatPacket.Action.TOGGLE_LOCK ? !canLock(player) : !armed(player)) return;
        int now = player.level().getServer().getTickCount();
        State s = STATES.computeIfAbsent(player, k -> new State());
        if (input.action() == DanmakuCombatPacket.Action.TOGGLE_LOCK) {
            if (s.target != null) {
                if (now < s.nextSwitch) return;
                s.nextSwitch = now + 1;
                LivingEntity replacement = DanmakuAim.pick(player, DanmakuAim.Search.SWITCH);
                if (replacement == null || replacement == s.target) {
                    unlock(player, s, now);
                } else {
                    // A transfer belongs to the same attempt. Keep score, resources and all timers.
                    s.target = replacement;
                    s.blocked = 0;
                    s.lastGate = null;
                    sync(player, s, now);
                }
            } else if (now >= s.nextSearch) {
                s.nextSearch = now + 4;
                s.target = DanmakuAim.pick(player, DanmakuAim.Search.LOCK);
                if (s.target != null) {
                    s.score = rules.score(player);
                    if (s.score == null) s.score = new SpellScore();
                }
                s.ribbon = s.target != null && hasRibbon(player);
                sync(player, s, now);
            }
            return;
        }
        if (input.action() == DanmakuCombatPacket.Action.BOMB) {
            if (target(player) != null) BombItem.quickRelease(player);
            return;
        }
        Gate mobility = gate(player, s);
        Vec3 direction = dashDirection(input.forward(), input.right(), player.getYRot());
        if (direction != null && s.dash == null && target(player) != null
                && (mobility == Gate.OPEN || mobility == Gate.AIR_SPENT) && KeepsakeCombat.blink(player, direction)) {
            rules.action(player, DanmakuCombatRules.Action.DASH);
            sync(player, s, now);
            return;
        }
        if (!canDash(now, s.ready, player.onGround(), mobility == Gate.AIR_SPENT, target(player) != null, mobility == Gate.OPEN)) {
            if (s.target != null) sync(player, s, now);
            return;
        }
        if (direction == null || !s.resources.spendDash(SpiritComponent.of(player))) return;
        s.airDashes = player.onGround() ? 0 : s.airDashes + 1;
        s.precise = false;
        s.ready = now + (tengu(player) ? 30 : COOLDOWN);
        s.dashTicks = DASH_TICKS;
        rules.action(player, DanmakuCombatRules.Action.DASH);
        s.dash = AccessoryCombat.dash(player, direction);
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

    static double dashSpeed(int remaining) {
        return switch (remaining) {
            case 5, 4, 3 -> .85;
            case 2 -> .65;
            case 1 -> .30;
            default -> 0;
        };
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
        SpellScore duel = rules.score(player);
        if (duel != null) return duel;
        State s = STATES.get(player);
        return s != null && maintainsLock(player, s.target) ? s.score : null;
    }

    public static void damage(LivingEntity victim, DamageSource source, float lost) {
        damage(victim, source, lost, 0);
    }

    /** Record every effective hit before death protection. Only the feedback is throttled. */
    public static void damage(LivingEntity victim, DamageSource source,
                              float healthLost, float absorbed) {
        float lost = Math.max(0, healthLost) + Math.max(0, absorbed);
        if (!(lost > 0) || !Float.isFinite(lost)) return;
        if (source instanceof DanmakuDamageSource impact) impact.record(lost);
        rules.damage(victim, source, healthLost, absorbed);
        if (victim instanceof ServerPlayer player) {
            SpellScore active = score(player);
            // A fatal hit may still be rescued by a totem after actuallyHurt returns.
            State locked = STATES.get(player);
            if (active == null && player.isDeadOrDying() && locked != null) active = locked.score;
            if (active != null) {
                active.hit();
                State state = STATES.computeIfAbsent(player, ignored -> new State());
                if (player.tickCount >= state.nextHurtCue) {
                    state.nextHurtCue = player.tickCount + 3;
                    Vec3 from = source.getSourcePosition();
                    CombatVisuals.send(player, new CombatVisuals.Impact(lost >= 4 ? Kind.HARD_HURT : Kind.HURT,
                            from == null ? player.position() : from));
                }
            }
        }
        if (source.getEntity() instanceof ServerPlayer player) {
            State state = STATES.get(player);
            // A lethal blow has already made valid() false by this point.
            if (rules.showUnlockedHit(player, victim)) {
                state = STATES.computeIfAbsent(player, ignored -> new State());
            } else if (state == null || state.target != victim || state.blocked > 0 || !armed(player)) return;
            if (player.tickCount >= state.nextHitCue) {
                state.nextHitCue = player.tickCount + 2;
                CombatVisuals.send(player, new CombatVisuals.Impact(lost >= 4 ? Kind.HEAVY : Kind.HIT,
                        victim.getBoundingBox().getCenter()));
            }
        }
    }

    public static void usedBomb(ServerPlayer player) {
        rules.action(player, DanmakuCombatRules.Action.BOMB);
        var score = score(player);
        if (score != null) {
            score.bomb();
            cue(player, Effect.BOMB);
        }
    }

    public static void graze(ServerPlayer player, BaseDanmakuEntity bullet) {
        if (target(player) == null) {
            var duel = rules.score(player);
            if (duel != null && BombItem.hostile(player, bullet)) {
                duel.graze();
                AccessoryCombat.graze(player);
                rules.action(player, DanmakuCombatRules.Action.GRAZE);
            }
            return;
        }
        if (BombItem.hostile(player, bullet)) {
            State state = STATES.get(player);
            boolean bell = TrinketsApi.getAttachment(player).isEquipped(RDItems.GRAZE_BELL.asItem(), true);
            var spirit = SpiritComponent.of(player);
            state.resources.graze(spirit, bell);
            AccessoryCombat.graze(player);
            state.score.graze();
            rules.action(player, DanmakuCombatRules.Action.GRAZE);
            int remaining = state.dashTicks;
            if (state.dash != null && preciseWindow(remaining, state.precise)) {
                state.precise = true;
                state.resources.preciseDash(spirit, bell);
                AccessoryCombat.precise(player);
                state.score.precise();
                rules.action(player, DanmakuCombatRules.Action.PRECISE);
                cue(player, Effect.PRECISE);
                player.sendSystemMessage(Component.translatable("challenge.reverie_dreams.combat.precise_dash", bell ? 15 : 10), true);
            }
        }
    }

    private static boolean hasRibbon(ServerPlayer player) {
        return TrinketsApi.getAttachment(player).isEquipped(RDItems.HAKUREI_RIBBON.asItem(), true);
    }

    private static void tickResources(ServerPlayer player, State s, int now) {
        var input = player.getLastClientInput();
        boolean active = s.target != null && s.blocked == 0 && armed(player);
        s.ribbon = s.target != null && hasRibbon(player);
        boolean allowed = active && s.ribbon && s.dash == null && mobile(player)
                && !player.noPhysics && !player.isInWater() && !player.isInLava() && !player.onGround();
        boolean grounded = player.onGround() && s.resources.remainingFlight() < DanmakuResources.FLIGHT_TICKS
                && mobile(player) && !player.level().noBlockCollision(player, player.getBoundingBox().move(0, -0.05, 0));
        if (s.resources.tick(SpiritComponent.of(player), grounded, allowed, input.jump())) {
            int forward = (input.forward() ? 1 : 0) - (input.backward() ? 1 : 0);
            int right = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
            Vec3 direction = dashDirection(forward, right, player.getYRot());
            Vec3 horizontal = direction == null ? Vec3.ZERO : direction.scale(input.shift() ? 0.10 : 0.23);
            player.setDeltaMovement(horizontal.x, input.shift() ? -0.08 : 0.12, horizontal.z);
            player.hurtMarked = true;
        }
        // Coalesce dense waves of grazes and flight updates to at most five per second.
        if (s.target != null && now - s.lastSync >= 4 && (s.lastSpirit != SpiritComponent.of(player).current()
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
                if (!canLock(player) || !valid(player, s.target)) {
                    unlock(player, s, now);
                } else {
                    s.blocked = player.hasLineOfSight(s.target) ? 0 : s.blocked + 1;
                    if (s.blocked >= 20) unlock(player, s, now);
                }
            }
            if (s.dash != null) {
                // Network input can arrive between ticks. Count applied impulses, not elapsed tick IDs.
                if (s.dashTicks == 0 || !armed(player) || !mobile(player) || s.blocked > 0) {
                    stopDash(player, s);
                } else {
                    if (s.dashTicks == DASH_TICKS) cue(player, Effect.DASH);
                    horizontal(player, s.dash.scale(dashSpeed(s.dashTicks)));
                    s.dashTicks--;
                }
            }
            syncMobility(player, s);
            tickResources(player, s, now);
            return s.target == null && s.airDashes == 0 && now >= s.ready && now >= s.nextSearch
                    && player.tickCount >= s.nextHitCue && player.tickCount >= s.nextHurtCue && s.resources.restored();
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
        if (bullet.getOwner() instanceof MoonbowMerchant guard && guard.getTarget() != entity) return false;
        if (!(entity instanceof ServerPlayer target)) return true;
        if (bullet.getOwner() instanceof Player shooter && !rules.allowPlayerHit(shooter, target)) return false;
        AABB box = hitbox(entity);
        if (box == entity.getBoundingBox()) return true;
        return swept(box, bullet.position(), bullet.getDeltaMovement(), bullet.getBbWidth() * 0.5);
    }

    static boolean swept(AABB box, Vec3 start, Vec3 velocity, double radius) {
        AABB expanded = box.inflate(radius);
        return expanded.contains(start) || expanded.clip(start, start.add(velocity)).isPresent();
    }
}

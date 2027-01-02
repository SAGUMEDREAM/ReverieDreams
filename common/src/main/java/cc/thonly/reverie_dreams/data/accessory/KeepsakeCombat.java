package cc.thonly.reverie_dreams.data.accessory;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.item.prop.BombItem;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.server.player.SpiritComponent;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaProtection;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class KeepsakeCombat {
    private KeepsakeCombat() {}

    static final class Combat {
        int grazes, frost, barrierUntil, hoverUntil, blinkUntil, protectedUntil, weaveTicks;
        boolean plunge;
        Vec3 barrier, dashStart;
        final List<Shot> shots = new ArrayList<>();
    }

    private static Combat combat(ServerPlayer player) {
        return AccessoryEffects.state(player).combat;
    }

    public static boolean immune(ServerPlayer player, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return player.tickCount < combat(player).protectedUntil ||
                (source.is(DamageTypes.CAMPFIRE) || source.is(DamageTypes.HOT_FLOOR)) && Keepsake.MOKOU.wornBy(player);
    }

    public static boolean preventDeath(ServerPlayer player, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || player.isSpectator()) return false;
        var timers = KeepsakeTimers.of(player);
        long now = player.level().getGameTime();
        if (Keepsake.SAKUYA.wornBy(player) && now >= timers.watchReady) {
            var spirit = SpiritComponent.of(player);
            if (spirit.spendAll()) {
                timers.watchReady = now + 6000;
                combat(player).protectedUntil = player.tickCount + 60;
                save(player, "watch");
                return true;
            }
        }
        long today = Math.floorDiv(player.level().getOverworldClockTime(), 24000L);
        if (Keepsake.SANAE.wornBy(player) && today > timers.miracleDay) {
            timers.miracleDay = today;
            if (player.getRandom().nextBoolean()) {
                save(player, "miracle");
                return true;
            }
        }
        return false;
    }

    private static void save(ServerPlayer player, String message) {
        player.setHealth(2);
        player.clearFire();
        player.sendOverlayMessage(Component.translatable("keepsake.reverie_dreams." + message));
        burst(player.level(), ParticleTypes.TOTEM_OF_UNDYING, player.position().add(0, 1, 0), 16);
    }

    public static void graze(ServerPlayer player) {
        var c = combat(player);
        if (Keepsake.REIMU.wornBy(player) && ++c.grazes >= 5) {
            c.grazes = 0;
            c.barrier = player.position();
            c.barrierUntil = player.tickCount + 40;
        }
        if (Keepsake.CIRNO.wornBy(player) && ++c.frost >= 9) {
            c.frost = 0;
            clear(player, player.position(), 3, true);
        }
    }

    private static void clear(ServerPlayer player, Vec3 origin, double radius, boolean frost) {
        var level = player.level();
        var area = AABB.ofSize(origin.add(0, 1, 0), radius * 2, 3.5, radius * 2);
        for (var shot : level.getEntitiesOfClass(BaseDanmakuEntity.class, area,
                b -> b.isAlive() && BombItem.hostile(player, b))) {
            if (shot.position().subtract(origin).horizontalDistanceSqr() > radius * radius) continue;
            burst(level, frost ? ParticleTypes.SNOWFLAKE : ParticleTypes.END_ROD, shot.position(), 3);
            if (frost) shot.freezeAndShatter();
            else shot.discard();
        }
    }

    public static void dash(ServerPlayer player) {
        var c = combat(player);
        c.dashStart = player.position().add(0, 1, 0);
        if (!player.onGround() && Keepsake.IKU.wornBy(player)) {
            c.hoverUntil = player.tickCount + (player.level().isThundering() ? 40 : 20);
        }
    }

    public static void precise(ServerPlayer player) {
        var c = combat(player);
        if (Keepsake.YUKARI.wornBy(player)) {
            c.blinkUntil = player.tickCount + 40;
            player.sendOverlayMessage(Component.translatable("keepsake.reverie_dreams.blink"));
        }
        var target = DanmakuCombat.target(player);
        if (target == null || !Keepsake.MARISA.wornBy(player)) return;
        var start = c.dashStart == null ? player.getEyePosition() : c.dashStart;
        for (int i = 0; i < 3; i++) {
            launch(player, Keepsake.MARISA, start.add((i - 1) * .5, i == 1 ? .6 : 0, 0), target, 2, i * 11);
        }
    }

    public static boolean blink(ServerPlayer player, Vec3 direction) {
        var c = combat(player);
        if (c.blinkUntil <= player.tickCount || direction.lengthSqr() < 1.0E-6
                || !Keepsake.YUKARI.wornBy(player)) return false;
        var level = player.level();
        Vec3 delta = direction.normalize().scale(3);
        var path = player.getBoundingBox().expandTowards(delta);
        if (!level.getWorldBorder().isWithinBounds(path) || !level.noCollision(player, path)
                || level.containsAnyLiquid(path)) return false;
        var to = player.position().add(delta);
        c.blinkUntil = 0;
        burst(level, ParticleTypes.PORTAL, player.position(), 10);
        player.teleportTo(to.x, to.y, to.z);
        burst(level, ParticleTypes.PORTAL, to, 10);
        return true;
    }

    public static void hit(LivingEntity target, DamageSource source, float loss) {
        if (target.isAlive() && source.is(DamageTypes.PLAYER_ATTACK)
                && source.getDirectEntity() instanceof ServerPlayer player
                && player.getMainHandItem().is(ItemTags.SWORDS) && Keepsake.YOUMU.wornBy(player)) {
            launch(player, Keepsake.YOUMU, player.position(), target, loss * .3F, 11);
        }
    }

    public static void kill(ServerPlayer player, LivingEntity victim) {
        if (!(victim instanceof Enemy) || victim.level() != player.level()) return;
        if (player.level().getGameRules().get(GameRules.MOB_DROPS) && Keepsake.SHOU.wornBy(player) && player.getRandom().nextInt(4) == 0) {
            victim.spawnAtLocation(player.level(), Items.GOLD_NUGGET);
        }
        if (Keepsake.YUYUKO.wornBy(player)) {
            var target = nearest(player, victim);
            if (target != null) launch(player, Keepsake.YUYUKO, victim.getEyePosition(), target, 4, 0);
        }
    }

    private static LivingEntity nearest(ServerPlayer player, LivingEntity origin) {
        return player.level().getEntitiesOfClass(LivingEntity.class, origin.getBoundingBox().inflate(10),
                target -> target != origin && target instanceof Enemy && allowed(player, target)
                        && target.distanceToSqr(origin) <= 100 && origin.hasLineOfSight(target))
                .stream().min(Comparator.comparingDouble(t -> t.distanceToSqr(origin))).orElse(null);
    }

    private static boolean allowed(ServerPlayer player, LivingEntity target) {
        if (target == player || !target.isAlive() || target.isSpectator() || player.isAlliedTo(target)) return false;
        if (target instanceof ServerPlayer other && (!player.canHarmPlayer(other) || ArenaProtection.isField(player.level()))) return false;
        return target.level() == player.level() && player.distanceToSqr(target) <= 40 * 40;
    }

    private static void launch(ServerPlayer player, Keepsake piece, Vec3 from, LivingEntity target, float damage, int wait) {
        var list = combat(player).shots;
        if (list.size() < 16 && allowed(player, target)) {
            list.add(new Shot(piece, target.getUUID(), from, damage, player.tickCount + wait));
        }
    }

    // Tracking effects own no entity references and never request a chunk load.
    private static final class Shot {
        final Keepsake source;
        final UUID target;
        final float damage;
        final int start;
        Vec3 pos;

        Shot(Keepsake source, UUID target, Vec3 pos, float damage, int start) {
            this.source = source;
            this.target = target;
            this.pos = pos;
            this.damage = damage;
            this.start = start;
        }

        boolean done(ServerPlayer player) {
            ServerLevel level = player.level();
            if (player.tickCount > start + 48 || !source.wornBy(player)
                    || !(level.getEntity(target) instanceof LivingEntity mob) || !allowed(player, mob)) return true;
            if (source == Keepsake.YOUMU) {
                if (player.tickCount < start) return false;
                if (player.distanceToSqr(mob) > 36 || !player.hasLineOfSight(mob)) return true;
                burst(level, ParticleTypes.SWEEP_ATTACK, mob.getEyePosition(), 1);
            } else {
                var particle = switch (source) {
                    case MARISA -> ParticleTypes.END_ROD;
                    case YUYUKO -> ParticleTypes.CHERRY_LEAVES;
                    case ALICE -> ParticleTypes.CRIT;
                    default -> ParticleTypes.ENCHANT;
                };
                burst(level, particle, pos, 2);
                if (player.tickCount < start) return false;
                Vec3 goal = mob.getBoundingBox().getCenter();
                Vec3 delta = goal.subtract(pos);
                Vec3 next = delta.lengthSqr() < 1 ? goal : pos.add(delta.normalize());
                if (level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                        .getType() != HitResult.Type.MISS) return true;
                pos = next;
                if (delta.lengthSqr() >= 1) return false;
            }
            mob.hurtServer(level, player.damageSources().indirectMagic(player, player), damage);
            return true;
        }
    }

    static void tick(ServerPlayer player) {
        var c = combat(player);
        int now = player.tickCount;
        if (!Keepsake.REIMU.wornBy(player)) {
            c.grazes = 0;
            c.barrier = null;
        }
        if (!Keepsake.CIRNO.wornBy(player)) c.frost = 0;
        if (!Keepsake.YUKARI.wornBy(player)) c.blinkUntil = 0;
        if (c.barrier != null && now < c.barrierUntil) {
            clear(player, c.barrier, 2, false);
            if (now % 3 == 0) {
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6 + now * .05;
                    burst(player.level(), ParticleTypes.END_ROD, c.barrier.add(2 * Math.cos(a), .12, 2 * Math.sin(a)), 1);
                }
            }
        }
        movement(player, c);
        var orbit = Keepsake.Slot.ORBIT.equipped(player);
        if (orbit.is(Keepsake.ALICE.item.asItem())) {
            if (c.weaveTicks < 600) {
                c.weaveTicks++;
                if (c.weaveTicks == 1 || c.weaveTicks % 200 == 0) Keepsake.showDolls(orbit, c.weaveTicks / 200);
            }
        } else c.weaveTicks = 0;
        if (now % 40 == 0 && (c.weaveTicks >= 200 || Keepsake.RAN.wornBy(player))) {
            var target = nearest(player, player);
            if (target != null) {
                if (Keepsake.RAN.wornBy(player)) volley(player, Keepsake.RAN, target, 2);
                if (c.weaveTicks >= 200) volley(player, Keepsake.ALICE, target, c.weaveTicks / 200);
            }
        }
        // A kill can queue a butterfly during this loop.
        for (int i = c.shots.size() - 1; i >= 0; i--) {
            if (c.shots.get(i).done(player)) c.shots.remove(i);
        }
    }

    private static void volley(ServerPlayer player, Keepsake source, LivingEntity target, int count) {
        for (int i = 0; i < count; i++) {
            double angle = player.tickCount * .06 + i * Math.PI * 2 / count;
            var start = player.position().add(Math.cos(angle), source == Keepsake.RAN ? .8 : 1.6, Math.sin(angle));
            launch(player, source, start, target, 2, i * 12);
        }
    }

    private static void movement(ServerPlayer player, Combat c) {
        if (player.isPassenger() || player.isFallFlying() || player.getAbilities().flying || player.isInWater()
                || player.onClimbable() || player.isSleeping()) {
            c.plunge = false;
            c.hoverUntil = 0;
            return;
        }
        var v = player.getDeltaMovement();
        if (player.onGround() || !Keepsake.IKU.wornBy(player)) c.hoverUntil = 0;
        if (player.tickCount < c.hoverUntil && player.getLastClientInput().jump()) {
            player.setDeltaMovement(v.x, .04, v.z);
            player.hurtMarked = true;
            player.resetFallDistance();
        }
        if (!Keepsake.TENSHI.wornBy(player)) c.plunge = false;
        else if (player.onGround() && c.plunge) {
            c.plunge = false;
            for (var mob : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(4),
                    m -> m instanceof Enemy && allowed(player, m) && player.hasLineOfSight(m))) {
                mob.knockback(1.4, player.getX() - mob.getX(), player.getZ() - mob.getZ());
            }
            burst(player.level(), ParticleTypes.CLOUD, player.position(), 12);
        } else if (!player.onGround() && player.isShiftKeyDown() && player.fallDistance > 1) {
            c.plunge = true;
            player.setDeltaMovement(v.x, Math.min(-1.2, v.y), v.z);
            player.hurtMarked = true;
        }
    }

    static void burst(ServerLevel level, ParticleOptions type, Vec3 point, int count) {
        level.sendParticles(type, point.x, point.y, point.z, count, .07, .07, .07, .01);
    }
}

package cc.thonly.reverie_dreams.data.accessory;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuDamageSource;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import dev.architectury.event.EventResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

import static cc.thonly.reverie_dreams.data.accessory.AccessoryEffects.*;

public final class AccessoryCombat {
    private AccessoryCombat() {}

    public static float damage(LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0) return amount;
        if (target instanceof ServerPlayer player && source.is(DamageTypeTags.IS_FIRE)
                && wearing(player, WingAccessory.UTSUHO)) amount *= .7F;
        if (source.getEntity() instanceof ServerPlayer player && player != target) {
            if (source instanceof DanmakuDamageSource && player.getHealth() < .4F * player.getMaxHealth()
                    && wearing(player, WingAccessory.FLANDRE)) amount *= 1.15F;
            if (target.isOnFire() && wearing(player, WingAccessory.UTSUHO)) amount *= 1.08F;
            if (player.level().isDarkOutside() && wearing(player, WingAccessory.REMILIA)) amount *= 1.08F;
        }
        return amount;
    }

    /** Trigger only after an actual loss of health or absorption, never on an invulnerable hit. */
    public static void hit(LivingEntity target, DamageSource source) {
        if (target instanceof ServerPlayer victim) {
            var s = state(victim);
            s.lastFight = victim.tickCount;
            s.healAt = victim.tickCount + 200;
            s.grazes = 0;
            if (victim.tickCount >= s.weaknessReady && source.getDirectEntity() instanceof LivingEntity attacker
                    && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)
                    || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) && wearing(victim, WingAccessory.LARVA)) {
                attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60));
                s.weaknessReady = victim.tickCount + 240;
            }
        }
        if (source.getEntity() instanceof ServerPlayer player && player != target) {
            var s = state(player);
            s.lastFight = player.tickCount;
            s.healAt = player.tickCount + 200;
            if (source instanceof DanmakuDamageSource && target.isAlive() && player.tickCount >= s.iceReady
                    && wearing(player, WingAccessory.CIRNO) && player.getRandom().nextFloat() < .12F) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40));
                s.iceReady = player.tickCount + 80;
            }
        }
    }

    public static EventResult death(LivingEntity target, DamageSource source) {
        if (source.getEntity() instanceof ServerPlayer killer && killer.isAlive()) KeepsakeCombat.kill(killer, target);
        if (target instanceof Enemy && source.getEntity() instanceof ServerPlayer player && player.isAlive()
                && player.level().isDarkOutside() && wearing(player, WingAccessory.REMILIA)) {
            var s = state(player);
            if (player.tickCount >= s.bloodReady && player.getHealth() < player.getMaxHealth()) {
                player.heal(1);
                s.bloodReady = player.tickCount + 100;
            }
        }
        return EventResult.pass();
    }

    public static Vec3 dash(ServerPlayer player, Vec3 direction) {
        KeepsakeCombat.dash(player);
        return wearing(player, WingAccessory.CROW_TENGU) ? direction.scale(1.1) : direction;
    }

    public static void graze(ServerPlayer player) {
        KeepsakeCombat.graze(player);
        if (!wearing(player, WingAccessory.CLOWNPIECE)) return;
        var s = state(player);
        if (player.tickCount - s.lastGraze > 60) s.grazes = 0;
        s.lastGraze = player.tickCount;
        if (++s.grazes == 5) {
            s.grazes = 0;
            s.frenzyUntil = player.tickCount + 100;
        }
    }

    public static void precise(ServerPlayer player) {
        KeepsakeCombat.precise(player);
        if (!wearing(player, WingAccessory.HATATE)) return;
        for (var enemy : enemies(player)) enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100));
    }
}

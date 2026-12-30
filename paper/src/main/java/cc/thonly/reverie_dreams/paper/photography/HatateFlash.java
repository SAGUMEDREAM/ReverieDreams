package cc.thonly.reverie_dreams.paper.photography;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuTargets;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.util.BoundingBox;

import java.util.HashSet;
import java.util.UUID;

/** Himekaidou Hatate's phone uses the same friend checks as BombItem in Common. */
final class HatateFlash {
    private HatateFlash() {}

    static void use(ServerPlayer user, InteractionHand hand) {
        var stack = user.getItemInHand(hand);
        var at = user.blockPosition();
        var area = new AABB(at.getX() - 16, at.getY() - 16, at.getZ() - 16,
                at.getX() + 16, at.getY() + 16, at.getZ() + 16);
        var shots = DanmakuModule.service();
        var seen = new HashSet<UUID>();
        user.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 15, 0, false, false));
        user.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 60, 0, false, false));
        var actor = user.getBukkitEntity();
        for (var target : user.level().getEntitiesOfClass(LivingEntity.class, area)) {
            var living = canonical(target);
            if (living == null || !seen.add(living.getUUID()) || DanmakuTargets.friendly(actor, living.getBukkitEntity()))
                continue;
            living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 1, false, false));
            living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,
                    living instanceof ServerPlayer ? 20 : 60, 0, false, false));
        }
        var bounds = new BoundingBox(area.minX, area.minY, area.minZ, area.maxX, area.maxY, area.maxZ);
        for (var shot : shots.nearby(actor.getWorld(), bounds)) {
            if (DanmakuTargets.hostile(actor, shot.owner())) shots.dispel(shot.id(), user.getUUID(), velocity -> true);
        }
        PhotographyModule.shutter(actor);
        user.getCooldowns().addCooldown(stack, 120);
        // Vanilla caps hurtWithoutBreaking at maxDamage - 1. Preserve the Mod's final explicit check too.
        if (!user.hasInfiniteMaterials()) stack.hurtWithoutBreaking(1, user);
        if (stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage()) stack.shrink(1);
    }

    private static LivingEntity canonical(LivingEntity target) {
        var npc = ReverieDreamsPlugin.getMod().getNPC().service().canonicalId(target.getBukkitEntity());
        if (npc.isEmpty() || npc.get().equals(target.getUUID())) return target;
        return Bukkit.getEntity(npc.get()) instanceof CraftEntity carrier
                && carrier.getHandle() instanceof LivingEntity living ? living : null;
    }
}

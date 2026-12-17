package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.entity.npc.AbstractNPCEntity;
import cc.thonly.reverie_dreams.registry.content.effect.RDStatusEffects;
import cc.thonly.reverie_dreams.registry.tag.RDEntityTypeTags;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import java.util.List;

public final class OfudaEffects {
    public static final List<Holder<MobEffect>> PURIFIABLE = List.of(MobEffects.POISON, MobEffects.WITHER,
            MobEffects.SLOWNESS, MobEffects.WEAKNESS, MobEffects.BLINDNESS, MobEffects.DARKNESS,
            MobEffects.NAUSEA, RDStatusEffects.MENTAL_DISORDER.builtInHolder());

    public static boolean hostile(LivingEntity target, LivingEntity owner) {
        if (!target.isAlive() || target.isInvulnerable() || target instanceof Player
                || target instanceof AbstractNPCEntity || target instanceof TamableAnimal pet && pet.isTame()
                || owner != null && (target == owner || owner.isAlliedTo(target) || target.isAlliedTo(owner))) return false;
        return target instanceof Enemy || supernatural(target);
    }

    public static boolean supernatural(LivingEntity target) {
        return target.is(EntityTypeTags.UNDEAD) || target.is(RDEntityTypeTags.YOKAI)
                || target.is(RDEntityTypeTags.YOUSEI);
    }

    public static boolean seal(ServerLevel level, LivingEntity target, LivingEntity owner) {
        if (!hostile(target, owner) || target.hasEffect(RDStatusEffects.SEAL_RESISTANCE.builtInHolder())) return false;
        if (ExorcismPaperItem.isBoss(target)) {
            if (!target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 0))) return false;
        } else if (!target.addEffect(new MobEffectInstance(RDStatusEffects.SEALED.builtInHolder(), 60))) {
            return false;
        }
        target.addEffect(new MobEffectInstance(RDStatusEffects.SEAL_RESISTANCE.builtInHolder(), 200, 0, false, false, false));
        level.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getY() + target.getBbHeight() / 2,
                target.getZ(), 16, 0.3, 0.5, 0.3, 0.02);
        return true;
    }

    public static boolean purify(LivingEntity target) {
        boolean changed = false;
        for (var effect : PURIFIABLE) changed |= target.removeEffect(effect);
        return changed;
    }

    private OfudaEffects() {}
}

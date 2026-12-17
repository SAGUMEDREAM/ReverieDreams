package cc.thonly.reverie_dreams.mixin.world;

import cc.thonly.reverie_dreams.item.weapon.MapleLeafFan;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerExplosion.class)
public abstract class MapleFanExplosionMixin {
    @WrapOperation(method = "hurtEntities", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/ExplosionDamageCalculator;getKnockbackMultiplier(Lnet/minecraft/world/entity/Entity;)F"))
    private float reverie_dreams$scaleFanKnockback(ExplosionDamageCalculator calculator, Entity target, Operation<Float> original) {
        float strength = original.call(calculator, target);
        Entity source = ((ServerExplosion) (Object) this).getDirectSourceEntity();
        if (target instanceof LivingEntity && source instanceof WindCharge charge
                && charge.entityTags().contains(MapleLeafFan.WIND_CHARGE_TAG) && target != charge.getOwner()) {
            return strength * 0.75F;
        }
        return strength;
    }
}

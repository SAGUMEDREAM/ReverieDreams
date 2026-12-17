package cc.thonly.reverie_dreams.mixin.entity;

import cc.thonly.reverie_dreams.registry.content.effect.RDStatusEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class OfudaSealMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void ofudaStopMovement(Vec3 input, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.hasEffect(RDStatusEffects.SEALED.builtInHolder())) {
            entity.setDeltaMovement(Vec3.ZERO);
            if (entity instanceof Mob mob) mob.getNavigation().stop();
            ci.cancel();
        }
    }
    @Inject(method = "randomTeleport", at = @At("HEAD"), cancellable = true)
    private void ofudaStopTeleport(double x, double y, double z, boolean particles, CallbackInfoReturnable<Boolean> cir) {
        if (((LivingEntity) (Object) this).hasEffect(RDStatusEffects.SEALED.builtInHolder())) cir.setReturnValue(false);
    }
    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void ofudaBreakOnDamage(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) ((LivingEntity) (Object) this).removeEffect(RDStatusEffects.SEALED.builtInHolder());
    }
}

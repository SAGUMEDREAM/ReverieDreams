package cc.thonly.reverie_dreams.mixin.entity;

import cc.thonly.reverie_dreams.registry.content.effect.RDMedicineEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class HerbalMedicineMixin {
    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void medicinePoisonGuard(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (effect.is(MobEffects.POISON) && entity.hasEffect(RDMedicineEffects.POISON_GUARD.builtInHolder())) cir.setReturnValue(false);
    }
    @Inject(method = "canFreeze", at = @At("HEAD"), cancellable = true)
    private void medicineWarmth(CallbackInfoReturnable<Boolean> cir) {
        if (((LivingEntity) (Object) this).hasEffect(RDMedicineEffects.WARMTH.builtInHolder())) cir.setReturnValue(false);
    }
    @Inject(method = "decreaseAirSupply", at = @At("HEAD"), cancellable = true)
    private void medicineBreath(int air, CallbackInfoReturnable<Integer> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.hasEffect(RDMedicineEffects.BREATH_RESERVE.builtInHolder()) && entity.tickCount % 2 == 0) cir.setReturnValue(air);
    }
    @Inject(method = "tick", at = @At("HEAD"))
    private void medicineCooling(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!entity.level().isClientSide() && entity.hasEffect(RDMedicineEffects.COOLING.builtInHolder()) && entity.getRemainingFireTicks() > 40)
            entity.setRemainingFireTicks(40);
    }
}

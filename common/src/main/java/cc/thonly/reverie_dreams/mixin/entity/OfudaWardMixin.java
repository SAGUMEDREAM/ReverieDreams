package cc.thonly.reverie_dreams.mixin.entity;

import cc.thonly.reverie_dreams.block.entity.PlacedOfudaBlockEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class OfudaWardMixin {
    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void ofudaProtectTarget(LivingEntity target, CallbackInfo ci) {
        if (target != null && PlacedOfudaBlockEntity.protects((Mob) (Object) this, target)) ci.cancel();
    }
    @Inject(method = "serverAiStep", at = @At("HEAD"))
    private void ofudaClearTarget(CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;
        if (mob.tickCount % 10 == 0 && mob.getTarget() != null && PlacedOfudaBlockEntity.protects(mob, mob.getTarget())) mob.setTarget(null);
    }
}

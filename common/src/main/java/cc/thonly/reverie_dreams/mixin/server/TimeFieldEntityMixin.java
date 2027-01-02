package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.time.TimeFields;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TickRateManager.class)
public abstract class TimeFieldEntityMixin {
    @Inject(method = "isEntityFrozen", at = @At("HEAD"), cancellable = true)
    private void reverie_dreams$freezeLocally(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof Player) && TimeFields.remaining(entity.level(), entity.getX(), entity.getY(), entity.getZ()) > 0
                && entity.countPlayerPassengers() == 0) cir.setReturnValue(true);
    }
}

package cc.thonly.reverie_dreams.mixin.entity;

import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class WolfSpyglassMixin {
    @Inject(method = "isScoping", at = @At("RETURN"), cancellable = true)
    private void reverieDreams$wolfScope(CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (!cir.getReturnValueZ() && self.isUsingItem() && self.getUseItem().is(RDTenguItems.SCOPE.asItem()))
            cir.setReturnValue(true);
    }
}

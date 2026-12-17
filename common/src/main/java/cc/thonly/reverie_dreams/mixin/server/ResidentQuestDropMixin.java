package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
abstract class ResidentQuestDropMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void reverieDreams$releaseReward(CallbackInfo callback) {
        var entity = (ItemEntity) (Object) this;
        ResidentPrototype.releaseReward(entity);
        if (ResidentPrototype.lockedReward(entity)) callback.cancel();
    }

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void reverieDreams$protectReward(Player player, CallbackInfo callback) {
        if (ResidentPrototype.lockedReward((ItemEntity) (Object) this)) callback.cancel();
    }

    @Inject(method = "isMergable", at = @At("HEAD"), cancellable = true)
    private void reverieDreams$preventMerge(CallbackInfoReturnable<Boolean> callback) {
        if (ResidentPrototype.lockedReward((ItemEntity) (Object) this)) callback.setReturnValue(false);
    }
}

package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ResidentQuestKillMixin {
    @Inject(method = "awardKillScore", at = @At("TAIL"))
    private void reverieDreams$countKill(Entity victim, DamageSource source, CallbackInfo callback) {
        ResidentPrototype.killed((ServerPlayer) (Object) this, victim);
    }
    @Inject(method = "die", at = @At("TAIL"))
    private void reverieDreams$resetOnDeath(DamageSource source, CallbackInfo callback) {
        ResidentPrototype.died((ServerPlayer) (Object) this);
    }
}

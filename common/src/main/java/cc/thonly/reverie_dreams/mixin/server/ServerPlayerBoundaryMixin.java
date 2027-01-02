package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoBoundary;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaProtection;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.OptionalInt;

/**
 * Ender pearls, chorus fruit and other teleports bypass the collision perimeter.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerBoundaryMixin {
    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;",
            at = @At("HEAD"), cancellable = true)
    private void reverie_dreams$protectArena(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
        var player = (ServerPlayer) (Object) this;
        if ((ArenaProtection.isArena(player.level()) || ArenaProtection.isArena(transition.newLevel()))
                && !ResidentPrototype.transferring(player)) cir.setReturnValue(null);
    }

    @ModifyVariable(
            method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;",
            at = @At("HEAD"),
            argsOnly = true
    )
    private TeleportTransition reverie_dreams$clampTeleport(TeleportTransition transition) {
        return GensokyoBoundary.clampTeleport((ServerPlayer) (Object) this, transition);
    }

    // Secondary guard for double chests, portable storage and menus opened through entities.
    @Inject(method = "openMenu", at = @At("HEAD"), cancellable = true)
    private void reverie$noFieldMenu(CallbackInfoReturnable<OptionalInt> cir) {
        if (ArenaProtection.isField(((ServerPlayer) (Object) this).level()))
            cir.setReturnValue(OptionalInt.empty());
    }

    @Inject(method = {"openHorseInventory", "openNautilusInventory"}, at = @At("HEAD"), cancellable = true)
    private void reverie$noFieldSaddleBags(CallbackInfo ci) {
        if (ArenaProtection.isField(((ServerPlayer) (Object) this).level())) ci.cancel();
    }
}

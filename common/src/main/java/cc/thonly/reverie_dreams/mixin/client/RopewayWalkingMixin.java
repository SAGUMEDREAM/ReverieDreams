package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayCabin;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayStep;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
abstract class RopewayWalkingMixin {
    @Unique private RopewayCabin reverie$deck;

    @Inject(method = "removeVehicle", at = @At("HEAD"))
    private void reverie$rememberDeck(CallbackInfo ci) {
        var player = (LocalPlayer) (Object) this;
        reverie$deck = player.getVehicle() instanceof RopewayCabin cabin ? cabin : null;
    }

    @WrapWithCondition(method = "sendPosition", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private boolean reverie$walkOnDeck(ClientPacketListener connection, Packet<?> packet) {
        if (reverie$deck == null || !(packet instanceof ServerboundMovePlayerPacket move) || !move.hasPosition())
            return true;
        var player = (LocalPlayer) (Object) this;
        if (!reverie$deck.hasStandingPlace(player) || !NetworkManager.canServerReceive(RopewayStep.TYPE)) {
            reverie$deck = null;
            return true;
        }
        NetworkManager.sendToServer(RopewayStep.from(reverie$deck, player, move));
        return false;
    }
}

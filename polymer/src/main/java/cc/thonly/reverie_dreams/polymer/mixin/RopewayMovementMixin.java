package cc.thonly.reverie_dreams.polymer.mixin;

import cc.thonly.reverie_dreams.polymer.entity.RopewayWalk;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rebase only standing passengers' positions after thread handoff, before vanilla validation. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class RopewayMovementMixin implements RopewayWalk.Connection {
    @Shadow private int awaitingTeleport;
    @Shadow private Vec3 awaitingPositionFromClient;
    @Unique private RopewayWalk reverie$walk;

    @Override public RopewayWalk reverie$getWalk() { return reverie$walk; }
    @Override public void reverie$setWalk(RopewayWalk walk) { reverie$walk = walk; }

    @Inject(method = "handleAcceptTeleportPacket", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ServerboundAcceptTeleportationPacket;getId()I", ordinal = 0))
    private void reverie$acknowledgeDeck(ServerboundAcceptTeleportationPacket packet, CallbackInfo ci) {
        if (reverie$walk == null) return;
        if (packet.getId() < 0) {
            reverie$walk.acknowledge(packet.getId());
        } else if (awaitingPositionFromClient != null && packet.getId() == awaitingTeleport) {
            awaitingPositionFromClient = reverie$walk.confirmLanding(awaitingPositionFromClient);
        }
    }

    @ModifyVariable(method = "handleMovePlayer", argsOnly = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
            shift = At.Shift.AFTER))
    private ServerboundMovePlayerPacket reverie$deckStep(ServerboundMovePlayerPacket packet) {
        return reverie$walk == null || awaitingPositionFromClient != null ? packet : reverie$walk.translate(packet);
    }
}

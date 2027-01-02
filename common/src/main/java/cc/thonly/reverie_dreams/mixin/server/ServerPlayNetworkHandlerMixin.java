package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.server.input.ServerPlayerInputManagerAccess;
import cc.thonly.reverie_dreams.util.SimplePair;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayCabin;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPlayNetworkHandlerMixin implements ResidentPrototype.ArenaConnection {
    @Shadow
    public abstract ServerPlayer getPlayer();

    @Shadow private int awaitingTeleport;
    @Unique private int reverie_dreams$entryTeleport;
    @Unique private boolean reverie_dreams$receivedLoad;

    @Override
    public void reverie_dreams$awaitArenaLoad() {
        reverie_dreams$entryTeleport = awaitingTeleport;
        reverie_dreams$receivedLoad = false;
    }

    @Override
    public boolean reverie_dreams$arenaReady() {
        return reverie_dreams$receivedLoad && !getPlayer().isChangingDimension();
    }

    // A resend changes vanilla's expected ID. The client can acknowledge the original position,
    // finish loading, then acknowledge the resend, without sending a second load packet.
    @Inject(method = "handleAcceptTeleportPacket", at = @At("TAIL"))
    private void reverie_dreams$acceptEntryPosition(ServerboundAcceptTeleportationPacket packet, CallbackInfo ci) {
        if (packet.getId() == reverie_dreams$entryTeleport) reverie_dreams$entryTeleport = -1;
    }

    // Vanilla's hasClientLoaded() can be true before the new world's loading screen closes.
    @Inject(method = "handleAcceptPlayerLoad", at = @At("TAIL"))
    private void reverie_dreams$arenaLoaded(ServerboundPlayerLoadedPacket packet, CallbackInfo ci) {
        if (reverie_dreams$entryTeleport == -1 || !getPlayer().isChangingDimension())
            reverie_dreams$receivedLoad = true;
    }

    @Inject(method = "handlePlayerInput", at = @At("TAIL"))
    public void onPlayerInput(ServerboundPlayerInputPacket packet, CallbackInfo ci) {
        ServerPlayer player = this.getPlayer();
        if (player.getVehicle() instanceof RopewayCabin cabin) cabin.recordShift(player, packet.input().shift());
        ServerPlayerInputManagerAccess.TICK_PLAYER_QUEUE.add(new SimplePair<>(player, packet));
    }

    @Inject(method = "handlePlayerCommand", at = @At("TAIL"))
    public void onClientCommand(ServerboundPlayerCommandPacket packet, CallbackInfo ci) {
        ServerPlayer player = this.getPlayer();
//        System.out.println(packet);
        ServerPlayerInputManagerAccess.TICK_PLAYER_QUEUE.add(new SimplePair<>(player, packet));
    }
}

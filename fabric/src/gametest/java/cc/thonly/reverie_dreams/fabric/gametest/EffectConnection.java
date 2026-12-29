package cc.thonly.reverie_dreams.fabric.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class EffectConnection extends Connection {
    public final List<ClientboundLevelParticlesPacket> particles = new ArrayList<>();
    public final List<ClientboundBlockEventPacket> events = new ArrayList<>();

    public EffectConnection() {
        super(PacketFlow.SERVERBOUND);
    }

    public ServerPlayer join(ServerLevel level, String name) {
        var profile = new GameProfile(UUID.randomUUID(), name);
        var cookie = CommonListenerCookie.createInitial(profile, false);
        new EmbeddedChannel(this);
        var player = new ServerPlayer(level.getServer(), level, profile, cookie.clientInformation());
        level.getServer().getPlayerList().placeNewPlayer(this, player, cookie);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return player;
    }

    @Override
    public void send(Packet<?> packet, ChannelFutureListener listener, boolean flush) {
        if (packet instanceof ClientboundLevelParticlesPacket particle) particles.add(particle);
        if (packet instanceof ClientboundBlockEventPacket event) events.add(event);
        super.send(packet, listener, flush);
    }
}

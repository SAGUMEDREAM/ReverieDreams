package cc.thonly.reverie_dreams.networking.payload;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.UUID;

public record ScreenshotMapPacket(UUID sessionId, byte[] pixels, boolean selfie) implements CustomPacketPayload {
    public ScreenshotMapPacket(UUID sessionId, byte[] pixels) {
        this(sessionId, pixels, false);
    }

    public static final Identifier ID = ReverieDreams.id("screenshot_map");
    public static final Type<ScreenshotMapPacket> PACKET_ID = new Type<>(ID);
    public static final StreamCodec<RegistryFriendlyByteBuf, ScreenshotMapPacket> CODEC = StreamCodec.ofMember(ScreenshotMapPacket::write, ScreenshotMapPacket::read);

    private static ScreenshotMapPacket read(RegistryFriendlyByteBuf buf) {
        return new ScreenshotMapPacket(buf.readUUID(), buf.readByteArray(128 * 128), buf.isReadable() && buf.readBoolean());
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(this.sessionId);
        buf.writeByteArray(this.pixels);
        if (selfie) buf.writeBoolean(true);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }
}

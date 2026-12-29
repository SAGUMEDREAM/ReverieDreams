package cc.thonly.reverie_dreams.networking.payload;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.UUID;

/** Only tracked entity IDs, never a server-supplied camera position or file path. */
public record ReporterPhotoPacket(UUID session, int reporter, int subject) implements CustomPacketPayload {
    public static final Type<ReporterPhotoPacket> TYPE = new Type<>(ReverieDreams.id("reporter_photo"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ReporterPhotoPacket> CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeUUID(packet.session);
                buf.writeVarInt(packet.reporter);
                buf.writeVarInt(packet.subject);
            },
            buf -> new ReporterPhotoPacket(buf.readUUID(), buf.readVarInt(), buf.readVarInt()));

    @Override public Type<ReporterPhotoPacket> type() { return TYPE; }
}

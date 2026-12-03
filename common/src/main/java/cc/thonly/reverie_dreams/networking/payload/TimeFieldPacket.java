package cc.thonly.reverie_dreams.networking.payload;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record TimeFieldPacket(Identifier dimension, BlockPos center, long start, long end) implements CustomPacketPayload {
    public static final Type<TimeFieldPacket> TYPE = new Type<>(ReverieDreams.id("time_field"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TimeFieldPacket> CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, TimeFieldPacket::dimension, BlockPos.STREAM_CODEC, TimeFieldPacket::center,
            ByteBufCodecs.VAR_LONG, TimeFieldPacket::start, ByteBufCodecs.VAR_LONG, TimeFieldPacket::end, TimeFieldPacket::new);
    @Override public Type<TimeFieldPacket> type() { return TYPE; }
}

package cc.thonly.reverie_dreams.networking.payload;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Optional owner-only extension. The original combat status remains wire-compatible. */
public record SpiritSnapshot(int current, int maximum, boolean reveal) implements CustomPacketPayload {
    public static final Type<SpiritSnapshot> TYPE = new Type<>(ReverieDreams.id("spirit_snapshot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpiritSnapshot> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SpiritSnapshot::current,
            ByteBufCodecs.VAR_INT, SpiritSnapshot::maximum,
            ByteBufCodecs.BOOL, SpiritSnapshot::reveal, SpiritSnapshot::new);

    @Override
    public Type<SpiritSnapshot> type() {
        return TYPE;
    }
}

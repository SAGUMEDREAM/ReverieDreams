package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Bounded snapshot sent on entry and after construction. No ownership or inventory data goes over the wire. */
public record RopewayMap(List<Track> tracks) implements CustomPacketPayload {
    public record Track(int lane, List<BlockPos> nodes) {
        static final StreamCodec<RegistryFriendlyByteBuf, Track> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Track::lane, BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(10)), Track::nodes,
                Track::new);
    }

    public static final Type<RopewayMap> TYPE = new Type<>(ReverieDreams.id("ropeway_map"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RopewayMap> CODEC = StreamCodec.composite(
            Track.CODEC.apply(ByteBufCodecs.list(RopewayNetwork.LIMIT)), RopewayMap::tracks, RopewayMap::new);

    @Override public Type<RopewayMap> type() { return TYPE; }
}

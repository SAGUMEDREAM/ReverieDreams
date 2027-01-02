package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** One return record per rider. Live cabins never persist as autonomous entities. */
final class RopewayJourneys extends SavedData {
    record Ride(UUID trip, int lane, int seat, boolean upper, BlockPos exit) {
        static final Codec<Ride> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("trip").forGetter(Ride::trip),
                Codec.intRange(0, Integer.MAX_VALUE).fieldOf("lane").forGetter(Ride::lane),
                Codec.intRange(0, RopewayCabin.CAPACITY - 1).fieldOf("seat").forGetter(Ride::seat),
                Codec.BOOL.fieldOf("upper").forGetter(Ride::upper),
                BlockPos.CODEC.fieldOf("exit").forGetter(Ride::exit)
        ).apply(i, Ride::new));
    }

    private static final Codec<RopewayJourneys> CODEC = Codec.unboundedMap(Codec.STRING, Ride.CODEC)
            .fieldOf("rides").codec().xmap(RopewayJourneys::new, data -> Map.copyOf(data.rides));
    private static final SavedDataType<RopewayJourneys> TYPE = new SavedDataType<>(ReverieDreams.id("ropeway_journeys"),
            () -> new RopewayJourneys(Map.of()), CODEC, DataFixTypes.LEVEL);

    private final Map<String, Ride> rides;

    private RopewayJourneys(Map<String, Ride> rides) {
        this.rides = new HashMap<>(rides);
    }

    static RopewayJourneys of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    Ride get(ServerPlayer player) { return rides.get(player.getStringUUID()); }

    void board(ServerPlayer player, Ride ride) {
        rides.put(player.getStringUUID(), ride);
        setDirty();
    }

    void clear(ServerPlayer player) {
        if (rides.remove(player.getStringUUID()) != null) setDirty();
    }
}

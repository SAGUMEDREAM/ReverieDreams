package cc.thonly.reverie_dreams.networking.payload;

import cc.thonly.reverie_dreams.ReverieDreams;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Optional client effects. No gameplay action depends on receiving these messages. */
public final class CombatVisuals {
    private CombatVisuals() {}

    public static void send(ServerPlayer player, CustomPacketPayload packet) {
        if (NetworkManager.canPlayerReceive(player, packet.type())) NetworkManager.sendToPlayer(player, packet);
    }

    public enum Gate { OPEN, OBSCURED, AIR_SPENT, IMMOBILE }

    public record Mobility(int target, Gate gate) implements CustomPacketPayload {
        public static final Type<Mobility> TYPE = new Type<>(ReverieDreams.id("dash_gate"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Mobility> CODEC = StreamCodec.of(
                (buf, p) -> { buf.writeVarInt(p.target); buf.writeEnum(p.gate); },
                buf -> new Mobility(buf.readVarInt(), buf.readEnum(Gate.class)));
        @Override public Type<Mobility> type() { return TYPE; }
    }

    public enum Kind { GRAZE, HIT, HEAVY, HURT, HARD_HURT }

    public record Impact(Kind kind, Vec3 position) implements CustomPacketPayload {
        public static final Type<Impact> TYPE = new Type<>(ReverieDreams.id("danmaku_impact"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Impact> CODEC = StreamCodec.of(
                (buf, p) -> { buf.writeEnum(p.kind); Vec3.STREAM_CODEC.encode(buf, p.position); },
                buf -> new Impact(buf.readEnum(Kind.class), Vec3.STREAM_CODEC.decode(buf)));
        @Override public Type<Impact> type() { return TYPE; }
    }

    public record Wave(Vec3 center, List<Vec3> fragments) implements CustomPacketPayload {
        public static final int LIMIT = 48;
        public static final Type<Wave> TYPE = new Type<>(ReverieDreams.id("bomb_wave"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Wave> CODEC = StreamCodec.composite(
                Vec3.STREAM_CODEC, Wave::center, Vec3.STREAM_CODEC.apply(ByteBufCodecs.list(LIMIT)), Wave::fragments, Wave::new);
        @Override public Type<Wave> type() { return TYPE; }
    }

    public record Result(boolean captured, int points, int grazes, int precise, int hits, int bombs) implements CustomPacketPayload {
        public static final Type<Result> TYPE = new Type<>(ReverieDreams.id("spell_result"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Result> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Result::captured, ByteBufCodecs.VAR_INT, Result::points,
                ByteBufCodecs.VAR_INT, Result::grazes, ByteBufCodecs.VAR_INT, Result::precise,
                ByteBufCodecs.VAR_INT, Result::hits, ByteBufCodecs.VAR_INT, Result::bombs, Result::new);
        @Override public Type<Result> type() { return TYPE; }
    }
}

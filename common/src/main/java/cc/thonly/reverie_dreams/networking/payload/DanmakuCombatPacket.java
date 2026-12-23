package cc.thonly.reverie_dreams.networking.payload;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DanmakuCombatPacket(Action action, int forward, int right) implements CustomPacketPayload {
    public enum Action { TOGGLE_LOCK, DASH, BOMB }

    public static final Type<DanmakuCombatPacket> INPUT = new Type<>(ReverieDreams.id("danmaku_action"));
    public static final Type<Status> SYNC = new Type<>(ReverieDreams.id("danmaku_status"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DanmakuCombatPacket> CODEC = StreamCodec.of(
            (buf, input) -> {
                buf.writeEnum(input.action);
                buf.writeVarInt(input.forward);
                buf.writeVarInt(input.right);
            },
            buf -> new DanmakuCombatPacket(buf.readEnum(Action.class), buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<DanmakuCombatPacket> type() {
        return INPUT;
    }

    public enum Effect { DASH, PRECISE, BOMB, PHASE_ONE, PHASE_TWO, PHASE_THREE, CAPTURE }

    /** One server-confirmed event. Particle positions and sounds stay client-side. */
    public record Cue(int targetId, Effect effect) implements CustomPacketPayload {
        public static final Type<Cue> TYPE = new Type<>(ReverieDreams.id("danmaku_cue"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cue> CODEC = StreamCodec.of(
                (buf, cue) -> {
                    buf.writeVarInt(cue.targetId);
                    buf.writeEnum(cue.effect);
                },
                buf -> new Cue(buf.readVarInt(), buf.readEnum(Effect.class)));

        @Override
        public Type<Cue> type() {
            return TYPE;
        }
    }

    /** Negative flightTicks means no active ribbon is equipped. */
    public record Status(int targetId, int cooldown, int spirit, int grazes, int flightTicks) implements CustomPacketPayload {
        public static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Status::targetId,
                ByteBufCodecs.VAR_INT, Status::cooldown,
                ByteBufCodecs.VAR_INT, Status::spirit,
                ByteBufCodecs.VAR_INT, Status::grazes,
                ByteBufCodecs.VAR_INT, Status::flightTicks, Status::new);

        @Override
        public Type<Status> type() {
            return SYNC;
        }
    }
}

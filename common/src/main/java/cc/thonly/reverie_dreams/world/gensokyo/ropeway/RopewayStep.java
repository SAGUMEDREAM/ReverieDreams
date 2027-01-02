package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * A walking player's frame of reference is the cabin they see. Its interpolated position
 * can be several ticks behind the server. Send only the step on that deck, not the lag.
 */
public record RopewayStep(int cabinId, Vec3 feet, float yaw, float pitch, boolean grounded,
                          boolean horizontalCollision) implements CustomPacketPayload {
    public static final Type<RopewayStep> TYPE = new Type<>(ReverieDreams.id("ropeway_step"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RopewayStep> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RopewayStep::cabinId, Vec3.STREAM_CODEC, RopewayStep::feet,
            ByteBufCodecs.FLOAT, RopewayStep::yaw, ByteBufCodecs.FLOAT, RopewayStep::pitch,
            ByteBufCodecs.BOOL, RopewayStep::grounded, ByteBufCodecs.BOOL, RopewayStep::horizontalCollision,
            RopewayStep::new);

    @Override public Type<RopewayStep> type() { return TYPE; }

    public static RopewayStep from(RopewayCabin cabin, Player rider, ServerboundMovePlayerPacket move) {
        var deck = new RopewayDeck(cabin.position(), cabin.getYRot());
        return new RopewayStep(cabin.getId(), deck.local(rider.position()), rider.getYRot(), rider.getXRot(),
                move.isOnGround(), move.horizontalCollision());
    }

    public void handle(ServerPlayer rider) {
        if (!rider.isAlive() || rider.isRemoved() || rider.isSpectator() || rider.isPassenger()
                || !Float.isFinite(yaw) || !Float.isFinite(pitch) || !RopewayDeck.validStep(feet)
                || !(rider.level().getEntity(cabinId) instanceof RopewayCabin cabin)
                || !cabin.standing(rider) || cabin.distanceToSqr(rider) > 16) return;
        var deck = new RopewayDeck(cabin.position(), cabin.getYRot());
        var target = deck.carry(feet, rider.getBbWidth(), rider.getBbHeight());
        // Keep vanilla speed, collision, position acknowledgement and movement event handling.
        rider.connection.handleMovePlayer(new ServerboundMovePlayerPacket.PosRot(target, yaw, pitch,
                grounded && Math.abs(target.y - cabin.getY()) < 1e-5, horizontalCollision));
    }
}

package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayCabin;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/** One vanilla connection, from leaving a reserved seat to remounting or leaving the cabin. */
public final class RopewayWalk {
    public interface Connection {
        RopewayWalk reverie$getWalk();
        void reverie$setWalk(RopewayWalk walk);
    }

    // Keep relative deck frames separate from vanilla's non-negative teleport counter.
    private static final AtomicInteger NEXT_ID = new AtomicInteger(Integer.MIN_VALUE);
    private static final int MAX_PENDING = 40;
    private static final Set<Relative> RESET_HEIGHT = Set.of(Relative.X, Relative.Z,
            Relative.X_ROT, Relative.Y_ROT, Relative.DELTA_X, Relative.DELTA_Z);

    private record Frame(int id, Vec3 total) {}

    private final ServerPlayer player;
    private final RopewayCabin cabin;
    private final RopewayFloor floor;
    private final ArrayDeque<Frame> pending = new ArrayDeque<>();
    private Vec3 sent = Vec3.ZERO;
    private Vec3 confirmed = Vec3.ZERO;
    private Vec3 correction = Vec3.ZERO;
    private boolean resetHeight;
    private Vec3 dismount;
    private boolean lost;
    private Vec3 origin;
    private float yaw;

    RopewayWalk(ServerPlayer player, RopewayCabin cabin, RopewayFloor floor, Vec3 landing) {
        this.player = player;
        this.cabin = cabin;
        this.floor = floor;
        dismount = landing;
        origin = cabin.position();
        yaw = cabin.getYRot();
    }

    boolean belongsTo(RopewayCabin source) {
        return cabin == source;
    }

    void open() {
        var packets = new ArrayList<Packet<? super ClientGamePacketListener>>();
        floor.spawn(origin, yaw, packets::add);
        player.connection.send(new ClientboundBundlePacket(packets));
        ((Connection) player.connection).reverie$setWalk(this);
    }

    void close() {
        var link = (Connection) player.connection;
        if (link.reverie$getWalk() != this) return;
        link.reverie$setWalk(null);
        if (!player.hasDisconnected()) floor.remove(player.connection::send);
    }

    boolean move(Vec3 displacement) {
        if (lost || pending.size() >= MAX_PENDING || player.hasDisconnected()) return false;
        // A jump belongs to the client. Carry its feet by the floor's rise alone, even when
        // the server constrained the rider's earlier position to the interior.
        Vec3 shift = new Vec3(displacement.x + correction.x, cabin.getY() - origin.y,
                displacement.z + correction.z);
        correction = Vec3.ZERO;
        boolean moved = !origin.equals(cabin.position()) || yaw != cabin.getYRot();
        if (!moved && !resetHeight && shift.lengthSqr() < 1e-12) return true;
        var packets = new ArrayList<Packet<? super ClientGamePacketListener>>(17);
        if (moved) {
            origin = cabin.position();
            yaw = cabin.getYRot();
            floor.move(origin, yaw, packets::add);
        }
        // Common already carried the server player. Send only the relative client displacement,
        // including the rider's individual arc in a turn. Preserve walking velocity and free look.
        if (resetHeight || shift.lengthSqr() >= 1e-12) {
            int id = NEXT_ID.getAndUpdate(i -> i == -2 ? Integer.MIN_VALUE : i + 1);
            sent = sent.add(shift);
            pending.addLast(new Frame(id, sent));
            // If the client actually left the floor, restore a safe absolute Y and cancel
            // downward velocity. Never add a stale vertical correction to a new jump.
            var delta = resetHeight ? new Vec3(shift.x, cabin.getY(), shift.z) : shift;
            packets.add(new ClientboundPlayerPositionPacket(id,
                    new PositionMoveRotation(delta, Vec3.ZERO, 0, 0), resetHeight ? RESET_HEIGHT : Relative.ALL));
            resetHeight = false;
        }
        player.connection.send(new ClientboundBundlePacket(packets));
        return true;
    }

    public void acknowledge(int id) {
        // A vanilla client processes these in order, before its corresponding position report.
        var next = pending.peekFirst();
        if (next != null && next.id == id) confirmed = pending.removeFirst().total;
    }

    /** Vanilla confirms a dismount with an absolute snap. The aisle has moved since then. */
    public Vec3 confirmLanding(Vec3 awaiting) {
        boolean ours = awaiting.equals(dismount) && cabin.hasStandingPlace(player);
        dismount = null;
        return ours ? player.position() : awaiting;
    }

    public ServerboundMovePlayerPacket translate(ServerboundMovePlayerPacket packet) {
        if (!packet.hasPosition() || !cabin.hasStandingPlace(player)) return packet;
        Vec3 reported = new Vec3(packet.getX(0), packet.getY(0), packet.getZ(0));
        // A report in flight predates some deck movements. Apply only those not seen by the
        // client yet. Doing this with absolute timestamps or ping estimates fails under jitter.
        Vec3 now = reported.add(sent.subtract(confirmed));
        if (!Double.isFinite(now.x) || !Double.isFinite(now.y) || !Double.isFinite(now.z)) return packet;
        if (now.distanceToSqr(cabin.position()) > 16) {
            // A stale report cannot displace the rider into the void. Reclaim the reserved seat.
            lost = true;
            return new ServerboundMovePlayerPacket.Rot(packet.getYRot(player.getYRot()),
                    packet.getXRot(player.getXRot()), player.onGround(), packet.horizontalCollision());
        }
        var target = cabin.constrainStep(player, now);
        correction = target.subtract(now);
        resetHeight = Math.abs(correction.y) > .01;
        boolean grounded = Math.abs(target.y - cabin.getY()) < 1e-5 && player.getDeltaMovement().y <= 0;
        return new ServerboundMovePlayerPacket.PosRot(target, packet.getYRot(player.getYRot()),
                packet.getXRot(player.getXRot()), grounded, packet.horizontalCollision());
    }
}

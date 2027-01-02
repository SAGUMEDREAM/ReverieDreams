package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayCabin;
import eu.pb4.polymer.virtualentity.api.VirtualEntityUtils;
import eu.pb4.polymer.virtualentity.api.data.EntityData;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** Client-only floor and ceiling. One cabin owns the IDs, shared by all standing riders. */
public final class RopewayFloor {
    // Centres of the four quadrants of the largest legal foot-centre area (1.54 by 2.04).
    private static final double X = .385;
    private static final double Z = .510;
    private static final List<SynchedEntityData.DataValue<?>> SHELL_DATA = List.of(
            SynchedEntityData.DataValue.create(EntityData.FLAGS, (byte) (1 << EntityData.INVISIBLE_FLAG_INDEX)),
            SynchedEntityData.DataValue.create(EntityData.SILENT, true),
            SynchedEntityData.DataValue.create(EntityData.NO_GRAVITY, true));

    private record Support(double x, double y, double z, int display, int shell) {
        Support(double x, double y, double z) {
            this(x, y, z, VirtualEntityUtils.requestEntityId(), VirtualEntityUtils.requestEntityId());
        }
    }

    private final Support[] supports = new Support[8];
    private Vec3 lastOrigin;
    private float lastYaw;
    private final List<Packet<ClientGamePacketListener>> motion = new ArrayList<>(16);

    public RopewayFloor() {
        // Let vanilla stop a jump locally. A delayed downward correction after landing can
        // otherwise push a client inside the floor, where collisions no longer catch it.
        int i = 0;
        for (double y : new double[]{-1, RopewayCabin.INTERIOR_HEIGHT}) {
            supports[i++] = new Support(-X, y, -Z);
            supports[i++] = new Support(X, y, -Z);
            supports[i++] = new Support(-X, y, Z);
            supports[i++] = new Support(X, y, Z);
        }
    }

    public void spawn(Vec3 origin, float yaw, Consumer<Packet<ClientGamePacketListener>> send) {
        update(origin, yaw, true, send);
    }

    public void move(Vec3 origin, float yaw, Consumer<Packet<ClientGamePacketListener>> send) {
        // Each connection owns its own bundle, but all walkers see the same geometry.
        if (!origin.equals(lastOrigin) || yaw != lastYaw) {
            motion.clear();
            update(origin, yaw, false, motion::add);
            lastOrigin = origin;
            lastYaw = yaw;
        }
        motion.forEach(send);
    }

    private void update(Vec3 origin, float yaw, boolean initial, Consumer<Packet<ClientGamePacketListener>> send) {
        double angle = Math.toRadians(yaw);
        double cos = Math.cos(angle), sin = Math.sin(angle);
        for (var pad : supports) {
            var feet = origin.add(pad.x * cos - pad.z * sin, pad.y, pad.x * sin + pad.z * cos);
            var position = new PositionMoveRotation(feet, Vec3.ZERO, 0, 0);
            if (initial) {
                // A default block display is air, with zero height and zero interpolation.
                send.accept(add(pad.display, EntityType.BLOCK_DISPLAY, feet));
                send.accept(add(pad.shell, EntityType.SHULKER, feet));
                send.accept(new ClientboundSetEntityDataPacket(pad.shell, SHELL_DATA));
                send.accept(VirtualEntityUtils.createClientboundSetPassengersPacket(pad.display, new int[]{pad.shell}));
            } else {
                send.accept(new ClientboundEntityPositionSyncPacket(pad.display, position, false));
            }
            // A shulker keeps fractional coordinates only while mounted. Sync it after mounting
            // and after each display move so the player's physics need not wait for rideTick.
            send.accept(new ClientboundEntityPositionSyncPacket(pad.shell, position, false));
        }
    }

    private static ClientboundAddEntityPacket add(int id, EntityType<?> type, Vec3 pos) {
        return new ClientboundAddEntityPacket(id, UUID.randomUUID(), pos.x, pos.y, pos.z, 0, 0, type, 0, Vec3.ZERO, 0);
    }

    public void remove(Consumer<Packet<ClientGamePacketListener>> send) {
        var ids = new int[supports.length * 2];
        int i = 0;
        for (var pad : supports) {
            ids[i++] = pad.shell;
            ids[i++] = pad.display;
        }
        send.accept(new ClientboundRemoveEntitiesPacket(ids));
    }
}

package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.polymer.entity.bridge.PolymerHolderEntity;
import cc.thonly.reverie_dreams.polymer.helper.PolymerEntityHelper;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayCabin;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayPath;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.VirtualEntityUtils;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.data.InteractionEntityData;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.Consumer;

/** One clickable server entity and four separately positioned vanilla mounts. */
public final class RopewayCabinImpl extends ElementHolder implements PolymerEntity, PolymerHolderEntity, RopewayCabin.DeckSync {
    private final RopewayCabin source;
    private final BlockDisplayElement[] seats = new BlockDisplayElement[RopewayCabin.CAPACITY];
    private final int[] passengers = new int[RopewayCabin.CAPACITY];
    private final ItemDisplayElement[] doors = new ItemDisplayElement[2];
    private final ItemDisplayElement[] steps = new ItemDisplayElement[2];
    private ItemDisplayElement body;
    private ItemDisplayElement trolley;
    private RopewayFloor floor;
    private int doorTick;
    private boolean red;
    private boolean right;

    public static void register() {
        RopewayCables.register();
        PolymerResourcePackUtils.RESOURCE_PACK_AFTER_INITIAL_CREATION_EVENT.register(RopewayModels::export);
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof RopewayCabin && PolymerEntity.get(entity) instanceof RopewayCabinImpl proxy)
                proxy.destroy();
        });
        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            // The rider may spawn later than the four seats in a new viewer's tracking range.
            if (entity.getVehicle() instanceof RopewayCabin cabin
                    && PolymerEntity.get(cabin) instanceof RopewayCabinImpl proxy
                    && proxy.getWatchingPlayers().contains(player.connection)) {
                int seat = cabin.seatOf(entity);
                if (seat >= 0) player.connection.send(proxy.mount(seat, entity.getId()));
            }
        });
    }

    public RopewayCabinImpl(RopewayCabin source) {
        this.source = source;
        source.setDeckSync(this);
        PolymerEntityHelper.addEntityHolderModel(this, source);
    }

    @Override public boolean prepare(ServerPlayer player, Vec3 landing) {
        if (body == null || !getWatchingPlayers().contains(player.connection)
                || ((RopewayWalk.Connection) player.connection).reverie$getWalk() != null) return false;
        if (floor == null) floor = new RopewayFloor();
        new RopewayWalk(player, source, floor, landing).open();
        return true;
    }

    @Override public void unseat(int seat) {
        if (seats[seat] != null) sendPacket(mount(seat, 0));
        passengers[seat] = 0;
    }

    @Override public boolean carry(ServerPlayer player, Vec3 displacement) {
        var walk = walk(player.connection);
        return walk != null && walk.move(displacement);
    }

    @Override public void leave(ServerPlayer player) {
        var walk = walk(player.connection);
        if (walk != null) walk.close();
    }

    @Override public boolean stopWatching(ServerGamePacketListenerImpl viewer) {
        var walk = walk(viewer);
        if (walk != null) walk.close();
        return super.stopWatching(viewer);
    }

    private RopewayWalk walk(ServerGamePacketListenerImpl viewer) {
        var walk = ((RopewayWalk.Connection) viewer).reverie$getWalk();
        return walk != null && walk.belongsTo(source) ? walk : null;
    }

    @Override public EntityType<?> getPolymerEntityType(PacketContext context) { return EntityType.INTERACTION; }

    @Override public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data, ServerPlayer player, boolean initial) {
        data.removeIf(value -> value.id() >= InteractionEntityData.WIDTH.id());
        if (!initial) return;
        data.add(SynchedEntityData.DataValue.create(InteractionEntityData.WIDTH, source.getBbWidth()));
        data.add(SynchedEntityData.DataValue.create(InteractionEntityData.HEIGHT, source.getBbHeight()));
        data.add(SynchedEntityData.DataValue.create(InteractionEntityData.RESPONSE, true));
    }

    @Override public void onCreated() {
        if (source.isRemoved() || body != null) return;
        for (int i = 0; i < seats.length; i++) {
            // Interaction is suitable for clicks but has no movement interpolation. Empty displays
            // share the cabin's two-tick interpolation so the camera stays with the moving floor.
            var seat = new BlockDisplayElement(Blocks.AIR.defaultBlockState());
            seat.setTeleportDuration(2);
            seats[i] = addElement(seat);
        }
        red = source.lane() == 0;
        body = part("body" + suffix());
        for (int i = 0; i < 2; i++) {
            doors[i] = part("door" + suffix());
            steps[i] = part("step");
        }
        trolley = part("trolley");
        doorTick = source.doorsOpen() ? 6 : 0;
        onTick();
        EntityAttachment.ofTicking(this, source);
    }

    private String suffix() { return red ? "_red" : "_teal"; }

    private ItemDisplayElement part(String name) {
        var display = RopewayModels.display(name);
        display.setViewRange(3);
        display.setTeleportDuration(2);
        display.setInterpolationDuration(2);
        display.setScale(new Vector3f(RopewayModels.SCALE));
        return addElement(display);
    }

    private ClientboundSetPassengersPacket mount(int seat, int id) {
        return VirtualEntityUtils.createClientboundSetPassengersPacket(seats[seat].getEntityId(),
                id == 0 ? new int[0] : new int[]{id});
    }

    private int rider(int seat) {
        for (var rider : source.getPassengers()) if (source.seatOf(rider) == seat) return rider.getId();
        return 0;
    }

    @Override public void startWatchingExtraPackets(ServerGamePacketListenerImpl viewer,
                                                    Consumer<Packet<ClientGamePacketListener>> send) {
        // ElementHolder has already queued every seat's spawn and dimensions.
        for (int i = 0; i < seats.length; i++) {
            int id = rider(i);
            if (id != 0) send.accept(mount(i, id));
        }
    }

    @Override protected void onTick() {
        float yaw = source.getYRot();
        for (int i = 0; i < seats.length; i++) {
            // A vanilla display has zero height, so compensate for the player's attachment point.
            seats[i].setOffset(RopewayCabin.seatOffset(i, yaw).add(Avatar.DEFAULT_VEHICLE_ATTACHMENT));
            int id = rider(i);
            if (passengers[i] != id) {
                sendPacket(mount(i, id));
                passengers[i] = id;
            }
        }
        if (red != (source.lane() == 0)) {
            red = source.lane() == 0;
            body.setItem(RopewayModels.item("body" + suffix()));
            for (var door : doors) door.setItem(RopewayModels.item("door" + suffix()));
        }
        doorTick = Math.clamp(doorTick + (source.doorsOpen() ? 1 : -1), 0, 6);
        if (source.doorsOpen()) right = source.opensRight(yaw);
        float progress = doorTick / 6f;
        float slide = progress * progress * (3 - 2 * progress);
        float angle = -yaw * Mth.DEG_TO_RAD;
        // ItemDisplayRenderer applies its own half turn around Y.
        body.setLeftRotation(new Quaternionf().rotationY(angle + Mth.PI));
        body.startInterpolationIfDirty();
        for (int side = 0; side < 2; side++) {
            float open = (side == 0) == right ? slide : 0;
            float turn = angle + side * Mth.PI;
            var rotation = new Quaternionf().rotationY(turn + Mth.PI);
            doors[side].setLeftRotation(rotation);
            doors[side].setTranslation(new Vector3f(0, 0, open).rotateY(turn));
            doors[side].startInterpolationIfDirty();
            steps[side].setLeftRotation(rotation);
            steps[side].setTranslation(new Vector3f(-1.25f, 0, 0).rotateY(turn));
            steps[side].setScale(open == 0 ? new Vector3f() : new Vector3f(open, 1, 1).mul(RopewayModels.SCALE));
            steps[side].startInterpolationIfDirty();
        }
        var path = source.path();
        double s = source.distanceAlong();
        float pitch = 0;
        if (path != null) {
            var direction = path.cable(s + .375).subtract(path.cable(s - .375));
            pitch = (float) Math.atan2(direction.y, direction.horizontalDistance());
        }
        trolley.setTranslation(new Vector3f(0, (float) RopewayPath.HANGER, 0));
        trolley.setLeftRotation(new Quaternionf().rotationY(angle).rotateX(-pitch).rotateY(Mth.PI));
        trolley.startInterpolationIfDirty();
    }
}

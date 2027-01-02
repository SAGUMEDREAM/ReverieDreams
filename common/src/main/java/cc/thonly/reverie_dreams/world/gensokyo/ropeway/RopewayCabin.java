package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** A visible projection of a service run. The service owns its lifetime, never the chunk. */
public final class RopewayCabin extends Entity {
    public static final int CAPACITY = 4;
    public static final double INTERIOR_HEIGHT = RopewayDeck.CEILING;

    /** Connections without the native walking predictor need the floor before dismounting. */
    public interface DeckSync {
        boolean prepare(ServerPlayer player, Vec3 landing);
        void unseat(int seat);
        boolean carry(ServerPlayer player, Vec3 displacement);
        void leave(ServerPlayer player);
    }

    private static final EntityDataAccessor<Integer> LANE = SynchedEntityData.defineId(RopewayCabin.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DISTANCE = SynchedEntityData.defineId(RopewayCabin.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> UPPER = SynchedEntityData.defineId(RopewayCabin.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(RopewayCabin.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RIGHT_DOOR = SynchedEntityData.defineId(RopewayCabin.class, EntityDataSerializers.BOOLEAN);
    private static final List<EntityDataAccessor<Integer>> SEATS = List.of(
            SynchedEntityData.defineId(RopewayCabin.class, EntityDataSerializers.INT),
            SynchedEntityData.defineId(RopewayCabin.class, EntityDataSerializers.INT),
            SynchedEntityData.defineId(RopewayCabin.class, EntityDataSerializers.INT),
            SynchedEntityData.defineId(RopewayCabin.class, EntityDataSerializers.INT));

    private final InterpolationHandler interpolation = new InterpolationHandler(this, 2);
    private final boolean[] held = new boolean[CAPACITY];
    private final boolean[] stopRequested = new boolean[CAPACITY];
    // A standing traveller keeps the same seat id, but is no longer a vanilla passenger.
    private final ServerPlayer[] standing = new ServerPlayer[CAPACITY];
    private DeckSync deckSync;
    private List<AABB> panels;
    private Vec3 panelOrigin;
    private float panelYaw;
    private int panelDoor;
    private int localStandingSeat = -1;
    private RopewayPath path;
    private ServerPlayer boarding;
    private Vec3 exit;
    private int lastDoorTick;
    private int doorTick;

    public RopewayCabin(EntityType<? extends RopewayCabin> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LANE, 0);
        builder.define(DISTANCE, 0F);
        builder.define(UPPER, false);
        builder.define(OPEN, false);
        builder.define(RIGHT_DOOR, false);
        for (var seat : SEATS) builder.define(seat, -1);
    }

    public int lane() { return entityData.get(LANE); }
    public double distanceAlong() { return entityData.get(DISTANCE); }
    public boolean upper() { return entityData.get(UPPER); }
    public boolean doorsOpen() { return entityData.get(OPEN); }
    public float doorProgress(float partialTick) {
        return (lastDoorTick + partialTick * (doorTick - lastDoorTick)) / 6F;
    }

    @Override public InterpolationHandler getInterpolation() { return interpolation; }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity other) { return !isRemoved(); }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }
    @Override protected boolean canAddPassenger(Entity passenger) { return boarding == passenger; }

    @Override
    protected AABB makeBoundingBox(Vec3 at) {
        // Broad phase encloses the diagonal of the rotated body, including the floor below the origin.
        return new AABB(at.x - 2, at.y - .125, at.z - 2, at.x + 2, at.y + RopewayDeck.ROOF, at.z + 2);
    }

    public boolean opensRight(float yaw) {
        return entityData.get(RIGHT_DOOR);
    }

    /** Server-side alignment, assigned before the first tracking packet. */
    public RopewayPath path() { return path; }

    public void setDeckSync(DeckSync sync) {
        deckSync = sync;
    }

    /** Use the same walkable area for client steps and the movement of the cabin itself. */
    public Vec3 constrainStep(ServerPlayer player, Vec3 feet) {
        var deck = new RopewayDeck(position(), getYRot());
        return deck.carry(deck.local(feet), player.getBbWidth(), player.getBbHeight());
    }

    public List<AABB> collisionPanels() {
        int door = doorsOpen() ? (opensRight(getYRot()) ? -1 : 1) : 0;
        if (panels == null || panelOrigin != position() || panelYaw != getYRot() || panelDoor != door) {
            panelOrigin = position();
            panelYaw = getYRot();
            panelDoor = door;
            panels = List.copyOf(new RopewayDeck(panelOrigin, panelYaw).panels(door));
        }
        return panels;
    }

    void align(int lane, RopewayPath path, double distance, boolean upper, boolean open, Vec3 exitPoint) {
        this.path = path;
        entityData.set(LANE, lane);
        entityData.set(DISTANCE, (float) distance);
        entityData.set(UPPER, upper);
        entityData.set(OPEN, open);
        Vec3 old = position();
        float yaw = getYRot();
        setPos(path.floor(distance));
        setYRot(path.yaw(distance));
        if (open) entityData.set(RIGHT_DOOR, new RopewayDeck(position(), getYRot()).local(exitPoint).x < 0);
        carry(old, yaw);
        for (Entity passenger : getPassengers()) positionRider(passenger);
    }

    private void carry(Vec3 old, float oldYaw) {
        if (old.distanceToSqr(position()) > 16) return;
        boolean moved = !old.equals(position()) || oldYaw != getYRot();
        if (!moved && (deckSync == null || occupants() == getPassengers().size())) return;
        float turn = Mth.wrapDegrees(getYRot() - oldYaw);
        if (turn != 0) {
            for (var rider : getPassengers()) {
                rider.setYRot(rider.getYRot() + turn);
                rider.yRotO += turn;
            }
        }
        var from = new RopewayDeck(old, oldYaw);
        var to = new RopewayDeck(position(), getYRot());
        if (!level().isClientSide()) {
            for (int seat = 0; seat < standing.length; seat++) {
                var rider = standing[seat];
                if (rider == null || !hasStandingPlace(rider)) continue;
                var before = rider.position();
                if (moved) carryStanding(rider, from, to);
                if (deckSync != null && !deckSync.carry(rider, rider.position().subtract(before))) {
                    // Lost tracking or a stalled connection must not leave the rider over open air.
                    if (!seat(rider, seat)) RopewayService.emergency(rider);
                }
            }
        }
        if (!moved) return;
        // Only the local player predicts the platform. Remote players already interpolate
        // their authoritative positions. Also support players who landed on the roof.
        for (var player : level().players()) {
            if (player.isPassenger() || player.isSpectator()
                    || player.distanceToSqr(old) > 16 || level().isClientSide() && !player.isLocalPlayer()) continue;
            int seat = seatOf(player);
            if (seat >= 0) {
                if (level().isClientSide()) {
                    if (localStandingSeat != seat) {
                        localStandingSeat = seat;
                        moveOnDeck(player, to.aisle(seat), true);
                    } else carryStanding(player, from, to);
                }
            } else if (!player.getAbilities().flying) {
                var offset = from.local(player.position());
                if (from.supports(offset)) moveOnDeck(player, to.world(offset.x, offset.y, offset.z), true);
            }
        }
    }

    private static void carryStanding(Player player, RopewayDeck from, RopewayDeck to) {
        var local = from.local(player.position());
        if (local.lengthSqr() > 16 || player.isSpectator()) return;
        Vec3 feet = to.carry(local, player.getBbWidth(), player.getBbHeight());
        moveOnDeck(player, feet, local.y <= 1e-5 && player.getDeltaMovement().y <= 0);
    }

    private static void moveOnDeck(Player player, Vec3 feet, boolean supported) {
        player.setPos(feet);
        if (supported) {
            player.resetFallDistance();
            player.verticalCollisionBelow = true;
            player.setOnGround(true);
        }
        // This displacement belongs to the platform. The next movement packet starts here.
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.connection.resetPosition();
    }

    boolean waitingForBoarding() {
        var deck = new RopewayDeck(position(), getYRot());
        for (var player : level().players()) {
            if (player.isSpectator() || player.isPassenger() || player.distanceToSqr(this) > 9) continue;
            var feet = deck.local(player.position());
            if (Math.abs(feet.x) > 1.25 || Math.abs(feet.z) > 1.5 || feet.y < -.1 || feet.y >= RopewayDeck.CEILING)
                continue;
            if (player instanceof ServerPlayer rider && !standing(rider)) {
                if (tickCount % 40 == 0) RopewayService.tell(rider, occupants() == CAPACITY ? "full" : "ready", CAPACITY - occupants());
                return true;
            }
        }
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 hit) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer rider)) return InteractionResult.SUCCESS;
        return RopewayService.board(rider, this) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
    }

    boolean seat(ServerPlayer rider, int index) {
        if (isRemoved() || boarding != null || rider.isPassenger()
                || entityData.get(SEATS.get(index)) != -1 && standing[index] != rider) return false;
        boarding = rider;
        entityData.set(SEATS.get(index), rider.getId());
        try {
            // The seat is still reserved. Do not apply the vanilla 60-tick boarding cooldown twice.
            boolean returning = standing[index] == rider;
            if (!rider.startRiding(this, returning, true)) return false;
            if (returning) finishStanding(rider, index);
            held[index] = rider.getLastClientInput().shift();
            positionRider(rider);
            return true;
        } finally {
            boarding = null;
            if (!hasPassenger(rider) && standing[index] == null) entityData.set(SEATS.get(index), -1);
        }
    }

    public int occupants() {
        int count = 0;
        for (var seat : SEATS) if (entityData.get(seat) != -1) count++;
        return count;
    }

    List<ServerPlayer> travellers() {
        var players = new ArrayList<ServerPlayer>(CAPACITY);
        for (var rider : getPassengers()) if (rider instanceof ServerPlayer player) players.add(player);
        for (var rider : standing) if (rider != null) players.add(rider);
        return players;
    }

    boolean standing(ServerPlayer player) {
        int seat = seatOf(player);
        return seat >= 0 && standing[seat] == player;
    }

    public boolean hasStandingPlace(Player player) {
        return !isRemoved() && level() == player.level() && !player.isPassenger() && !player.isSpectator()
                && player.distanceToSqr(this) <= 16 && seatOf(player) >= 0;
    }

    boolean stand(ServerPlayer player) {
        int seat = seatOf(player);
        if (seat < 0 || !hasPassenger(player)) return false;
        var landing = new RopewayDeck(position(), getYRot()).aisle(seat);
        if (deckSync != null && !deckSync.prepare(player, landing)) return false;
        standing[seat] = player;
        release(player, landing);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        return true;
    }

    void leaveDeck(ServerPlayer player) {
        int seat = seatOf(player);
        if (seat < 0 || standing[seat] != player) return;
        finishStanding(player, seat);
        entityData.set(SEATS.get(seat), -1);
    }

    private void finishStanding(ServerPlayer player, int seat) {
        standing[seat] = null;
        if (deckSync != null) deckSync.leave(player);
    }

    public int seatOf(Entity passenger) {
        for (int i = 0; i < CAPACITY; i++) {
            if (entityData.get(SEATS.get(i)) == passenger.getId()) return i;
        }
        return -1;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (level().isClientSide()) {
            if (passenger instanceof Player player && player.isLocalPlayer()) localStandingSeat = -1;
            return;
        }
        int seat = seatOf(passenger);
        if (seat >= 0) {
            // A vanilla client ignores position packets until the virtual seat is empty.
            if (deckSync != null) deckSync.unseat(seat);
            held[seat] = false;
            stopRequested[seat] = false;
            if (standing[seat] != passenger) entityData.set(SEATS.get(seat), -1);
        }
    }

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        int seat = seatOf(rider);
        // The passenger list and synchronized seat ids can arrive in separate packets.
        if (seat < 0) seat = Math.max(0, getPassengers().indexOf(rider));
        // Minecraft draws the seated hip above the rider origin. Keep the eyes below the lintel.
        Vec3 offset = seatOffset(seat, getYRot());
        if (rider instanceof Player player) faceSeat(player, seat);
        move.accept(rider, getX() + offset.x, getY() + offset.y, getZ() + offset.z);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        int seat = seatOf(passenger);
        if (seat >= 0 && passenger instanceof Player player && hasPassenger(player)) {
            faceSeat(player, seat);
            if (player.isLocalPlayer()) player.yHeadRotO = player.getYHeadRot();
        }
    }

    public static Vec3 seatOffset(int seat, float yaw) {
        return new Vec3((seat & 1) == 0 ? -.59 : .59, -.10, seat < 2 ? -.73 : .73)
                .yRot((float) -Math.toRadians(yaw));
    }

    private void faceSeat(Player player, int seat) {
        float body = RopewayDeck.facing(getYRot(), seat);
        float yaw = RopewayDeck.limitLook(player.getYRot(), body);
        player.yRotO += yaw - player.getYRot();
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.yHeadRotO = RopewayDeck.limitLook(player.yHeadRotO, body);
        player.setYBodyRot(body);
        player.yBodyRotO = body;
    }

    /** A short press and its release can both arrive between two vehicle ticks. */
    public void recordShift(ServerPlayer rider, boolean pressed) {
        int seat = seatOf(rider);
        if (seat < 0) return;
        if (pressed && !held[seat]) stopRequested[seat] = true;
        held[seat] = pressed;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            var old = position();
            float yaw = getYRot();
            interpolation.interpolate();
            carry(old, yaw);
            lastDoorTick = doorTick;
            doorTick = Math.clamp(doorTick + (doorsOpen() ? 1 : -1), 0, 6);
            return;
        }
        // The vehicle ticks before Player.rideTick, which would otherwise dismount into the air.
        for (Entity passenger : getPassengers()) {
            if (!(passenger instanceof ServerPlayer rider)) continue;
            int seat = seatOf(rider);
            boolean pressed = rider.isShiftKeyDown() || rider.getLastClientInput().shift();
            if (rider.isShiftKeyDown()) rider.setShiftKeyDown(false);
            if (seat >= 0 && held[seat] != pressed) recordShift(rider, pressed);
            if (seat < 0 || !stopRequested[seat]) continue;
            stopRequested[seat] = false;
            RopewayService.requestStop(rider, this);
        }
    }

    void release(ServerPlayer player, Vec3 landing) {
        exit = landing;
        try {
            player.stopRiding();
        } finally {
            exit = null;
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        return exit != null ? exit : rider.position();
    }

    // 26.1.2 requires a serializable entity type even for startRiding. Prevent both actual
    // persistence paths: chunks and the sole rider's RootVehicle save / logout transfer.
    // countPlayerPassengers() and the vanilla passenger list still report the actual riders.
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hasExactlyOnePlayerPassenger() { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
}

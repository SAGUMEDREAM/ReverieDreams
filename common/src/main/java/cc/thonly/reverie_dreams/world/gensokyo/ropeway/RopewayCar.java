package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayService.tell;

/** The authoritative schedule of one track. Only an occupied or visible car needs an entity. */
final class RopewayCar implements AutoCloseable {
    private static final int BOARDING_TICKS = 200;
    private static final int DOOR_TICKS = 6;
    private final RopewayService service;
    private final ServerLevel level;
    private final int lane;
    private final RopewayPath path;
    private final RopewayLine line;
    private final List<BlockPos> checkpoints;
    private final RopewayMotion motion;
    private RopewayCabin cabin;
    private RopewayLoads loads;
    private UUID trip = UUID.randomUUID();
    private boolean called;
    private boolean moving;
    private boolean aborting;
    private int countdown = BOARDING_TICKS;
    private int opening;
    private int stalled;
    private double clearance;
    private boolean blocked;
    private boolean doorwayOccupied;

    RopewayCar(RopewayService service, ServerLevel level, int lane, RopewayLine line, RopewayPath path, boolean atEnd) {
        this.service = service;
        this.level = level;
        this.lane = lane;
        this.line = line;
        this.path = path;
        checkpoints = line == null ? RopewayStations.checkpoints() : line.checkpoints();
        motion = new RopewayMotion(path, atEnd);
    }

    RopewayPath path() { return path; }

    BlockPos exit(boolean upper) {
        return line == null ? RopewayStations.exit(upper, lane) : line.button(upper).above();
    }

    boolean canReplace() {
        return !occupied() && !moving && !called && !aborting && (cabin == null || !cabin.waitingForBoarding());
    }

    private boolean installed(boolean upper) {
        return line == null ? RopewayStations.installed(level, upper) : RopewaySurvey.installed(level, line.button(upper));
    }

    private boolean checkpointsReady() {
        if (line == null) return checkpoints.stream().allMatch(p -> RopewayStations.present(level, p));
        return line.readyForDeparture(p -> RopewaySurvey.installed(level, p), p -> RopewaySurvey.supportInstalled(level, p));
    }

    boolean parked(boolean upper) {
        return !aborting && !moving && !called && countdown >= 0 && motion.upper() == upper;
    }
    boolean inbound(boolean upper) { return (moving || called || occupied()) && motion.upper() != upper; }
    boolean occupied() { return cabin != null && cabin.occupants() > 0; }
    boolean owns(RopewayCabin entity) { return cabin == entity; }
    int seats() { return cabin == null ? RopewayCabin.CAPACITY : RopewayCabin.CAPACITY - cabin.occupants(); }

    boolean standing(ServerPlayer player) {
        return cabin != null && !cabin.isRemoved() && cabin.standing(player) && cabin.distanceToSqr(player) <= 16;
    }

    void leaveDeck(ServerPlayer player) {
        if (cabin != null) cabin.leaveDeck(player);
    }

    void call() { called = true; }

    void status(ServerPlayer player) {
        if (stalled != 0) tell(player, blocked ? "blocked" : "waiting");
        else tell(player, "eta", motion.secondsLeft() + (!called && !moving ? (countdown + 19) / 20 : 0));
    }

    boolean board(ServerPlayer rider) {
        if (moving || called || !installed(motion.upper()) || !showCabin()) {
            tell(rider, "unavailable");
            return false;
        }
        if (seats() == 0) {
            tell(rider, "full");
            return false;
        }
        if (!cabin.doorsOpen() || !service.available(rider) || !clear(path.bounds(motion.distance()))) {
            tell(rider, "unavailable");
            return false;
        }
        for (int seat = 0; seat < RopewayCabin.CAPACITY; seat++) {
            if (!cabin.seat(rider, seat)) continue;
            service.boarded(rider, new RopewayJourneys.Ride(trip, lane, seat, motion.upper(),
                    exit(motion.upper())));
            return true;
        }
        tell(rider, "unavailable");
        return false;
    }

    boolean rejoin(ServerPlayer rider, RopewayJourneys.Ride ride) {
        return !aborting && !called && trip.equals(ride.trip()) && showCabin()
                && cabin.seat(rider, ride.seat());
    }

    void tick() {
        if (cabin != null && cabin.isRemoved()) cabin = null;
        if (aborting) {
            abort();
        } else if (moving) {
            run();
        } else if (called || occupied()) {
            dispatch();
        } else if (countdown != BOARDING_TICKS || loads != null) {
            reset(motion.upper());
        } else if (level.getGameTime() % 10 != lane % 10) {
            return;
        }
        if (occupied() || visible()) showCabin();
        else hideCabin();
    }

    private void dispatch() {
        if (!called && seats() > 0 && countdown > 0 && loads == null) {
            if (countdown % 20 == 0) report("countdown", countdown / 20, seats());
            countdown--;
            return;
        }
        // A walk-in must be able to board or step back out before the doors close.
        doorwayOccupied = cabin != null && cabin.waitingForBoarding();
        if (doorwayOccupied) {
            releaseLoads();
            countdown = 0;
            return;
        }
        // Keep the same bounded inspection tickets through door closure. Check the blocks only
        // at departure so removing a support during the last six ticks cannot start a trip.
        if (countdown >= 0) {
            if (loads == null) loads = RopewayLoads.inspect(level, checkpoints);
            var state = loads.state();
            if (state == RopewayLoads.State.PENDING) {
                if (level.getGameTime() % 40 == 0) report("waiting");
                return;
            }
            if (state != RopewayLoads.State.READY) {
                report("unavailable");
                abort();
                return;
            }
            countdown = 0;
        }
        if (--countdown > -DOOR_TICKS) return;
        if (!checkpointsReady()) {
            report("unavailable");
            abort();
            return;
        }
        releaseLoads();
        moving = true;
        called = false;
        if (cabin != null) {
            for (var player : cabin.travellers()) RopewayStations.departing(player, line != null || motion.upper());
        }
    }

    private void run() {
        if (motion.remaining() == 0) {
            unload();
            return;
        }
        if (occupied()) {
            prefetch();
            if (level.getGameTime() % 5 == 0 || clearance <= 0 || stalled > 0) scan();
        } else {
            releaseLoads();
            clearance = motion.remaining();
        }
        double travel = motion.step(clearance);
        // Recheck the exact swept box every tick, including blocks placed after the lookahead scan.
        if (travel > 0 && cabin != null) {
            var sweep = path.sweep(motion.distance(), motion.ahead(travel));
            if (!clear(sweep)) {
                // Empty cars continue virtually beyond the last ticking chunk. Never load their route.
                if (occupied()) travel = 0;
                else hideCabin();
            }
        }
        if (travel <= 0) {
            motion.brake();
            if (stalled++ % 40 == 0) report(blocked ? "blocked" : "waiting");
            if (stalled >= 600) abort();
            return;
        }
        stalled = 0;
        clearance -= travel;
        motion.advance(travel);
    }

    private void prefetch() {
        if (loads != null) {
            var state = loads.state();
            if (state == RopewayLoads.State.PENDING) return;
            releaseLoads();
        }
        if (level.getGameTime() % 20 == 0) loads = RopewayLoads.ahead(level, path, motion);
    }

    private void scan() {
        double reach = Math.min(motion.remaining(), motion.brakingDistance() + 6);
        clearance = motion.remaining();
        for (double offset = 0; offset < reach; offset += 1.5) {
            double next = Math.min(reach, offset + 1.5);
            if (!clear(path.bounds(motion.ahead(next)))) {
                clearance = offset;
                return;
            }
        }
    }

    private boolean clear(AABB box) {
        blocked = false;
        for (int x = (int) Math.floor(box.minX) >> 4; x <= (int) Math.floor(box.maxX) >> 4; x++) {
            for (int z = (int) Math.floor(box.minZ) >> 4; z <= (int) Math.floor(box.maxZ) >> 4; z++) {
                var pos = new BlockPos(x << 4, (int) box.minY, z << 4);
                if (!level.hasChunkAt(pos) || !level.isPositionEntityTicking(pos)) return false;
            }
        }
        blocked = !level.noBlockCollision(cabin, box);
        return !blocked;
    }

    private void unload() {
        boolean upper = !motion.upper();
        if (occupied()) {
            if (!installed(upper)) {
                abort();
                return;
            }
            if (opening < DOOR_TICKS) {
                opening++;
                return;
            }
            for (var player : cabin.travellers()) service.land(player, upper, true);
            if (occupied()) {
                if (stalled++ % 40 == 0) report("blocked");
                if (stalled >= 600) abort();
                return;
            }
        }
        reset(upper);
    }

    private void abort() {
        aborting = true;
        releaseLoads();
        if (occupied()) {
            for (var player : cabin.travellers()) service.rescue(player);
        }
        if (!occupied()) {
            hideCabin();
            reset(motion.upper());
        }
    }

    private void reset(boolean upper) {
        releaseLoads();
        motion.dock(upper);
        if (line != null) service.dock(lane, upper);
        trip = UUID.randomUUID();
        moving = called = blocked = aborting = doorwayOccupied = false;
        opening = 0;
        stalled = 0;
        clearance = 0;
        countdown = BOARDING_TICKS;
    }

    private boolean visible() {
        var position = path.floor(motion.distance());
        if (!level.isPositionEntityTicking(BlockPos.containing(position))) return false;
        for (var player : level.players()) {
            if (player.distanceToSqr(position) < 128 * 128) return true;
        }
        return false;
    }

    private boolean showCabin() {
        if (cabin != null && cabin.isRemoved()) cabin = null;
        boolean upper = opening > 0 ? !motion.upper() : motion.upper();
        boolean open = !aborting && (!called || doorwayOccupied) && (opening > 0 || !moving && countdown >= 0)
                && installed(upper);
        if (!occupied() && !moving && !called && !open && countdown >= 0) {
            hideCabin();
            return false;
        }
        if (cabin == null) {
            if (!clear(path.bounds(motion.distance()))) return false;
            var entity = new RopewayCabin(RDEntityTypes.ROPEWAY_CABIN.value(), level);
            align(entity, upper, open);
            if (!level.addFreshEntity(entity)) return false;
            cabin = entity;
        } else {
            align(cabin, upper, open);
        }
        return true;
    }

    private void align(RopewayCabin entity, boolean upper, boolean open) {
        entity.align(lane, path, motion.distance(), upper, open, open ? Vec3.atCenterOf(exit(upper)) : Vec3.ZERO);
    }

    private void report(String key, Object... args) {
        if (cabin == null) return;
        for (var player : cabin.travellers()) tell(player, key, args);
    }

    private void hideCabin() {
        if (cabin == null) return;
        cabin.discard();
        cabin = null;
    }

    private void releaseLoads() {
        if (loads == null) return;
        loads.close();
        loads = null;
    }

    @Override public void close() {
        releaseLoads();
        hideCabin();
    }
}

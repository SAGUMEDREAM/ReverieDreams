package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server-thread dispatch and per-passenger recovery for fixed and player-built tracks. */
public final class RopewayService {
    private static final Map<MinecraftServer, RopewayService> SERVICES = new HashMap<>();
    private final ServerLevel level;
    private final Map<Integer, RopewayCar> cars = new LinkedHashMap<>();
    private final Map<BlockPos, RopewayLine> anchors = new HashMap<>();
    private final RopewayNetwork network;
    private final RopewayBuilder builder;
    private List<RopewayPath> paths;
    private RopewayMap map;
    private final RopewayJourneys journeys;
    private final Map<UUID, ServerPlayer> active = new HashMap<>();
    private final Map<UUID, Return> returns = new HashMap<>();

    private record Return(BlockPos exit, RopewayLoads request, boolean alternate, long retryAt) {
        void close() {
            if (request != null) request.close();
        }
    }

    private RopewayService(ServerLevel level) {
        this.level = level;
        this.journeys = RopewayJourneys.of(level);
        network = RopewayNetwork.of(level);
        builder = new RopewayBuilder(this, network);
        for (int i = 0; i < 2; i++) {
            cars.put(i, new RopewayCar(this, level, i, null, RopewayPath.of(i), i == 1));
        }
        for (var entry : network.all()) index(entry, entry.line().path());
        snapshot();
    }

    public static List<RopewayPath> paths(ServerLevel level) {
        var service = get(level);
        return service == null ? List.of() : service.paths;
    }

    static RopewayBuilder builder(ServerPlayer player) {
        var service = get(player.level());
        return service == null ? null : service.builder;
    }

    private void index(RopewayNetwork.Installation entry, RopewayPath path) {
        var line = entry.line();
        cars.put(line.id(), new RopewayCar(this, level, line.id(), line, path, entry.atEnd()));
        for (var block : line.checkpoints()) anchors.put(block, line);
    }

    private void snapshot() {
        paths = cars.values().stream().map(RopewayCar::path).toList();
        map = new RopewayMap(network.all().stream().map(RopewayNetwork.Installation::line)
                .map(line -> new RopewayMap.Track(line.id(), line.nodes())).toList());
    }

    private void sync(ServerPlayer player) {
        if (NetworkManager.canPlayerReceive(player, RopewayMap.TYPE)) NetworkManager.sendToPlayer(player, map);
    }

    List<RopewayPath> except(int id) {
        return cars.entrySet().stream().filter(e -> e.getKey() != id).map(e -> e.getValue().path()).toList();
    }

    List<BlockPos> protectedExits(int except) {
        var exits = new ArrayList<BlockPos>();
        for (var entry : cars.entrySet()) {
            if (entry.getKey() == except) continue;
            int width = entry.getKey() < 2 ? 2 : 1;
            for (int x = 0; x < width; x++) {
                for (int z = 0; z < width; z++) {
                    exits.add(entry.getValue().exit(false).offset(x, 0, z));
                    exits.add(entry.getValue().exit(true).offset(x, 0, z));
                }
            }
        }
        return exits;
    }

    RopewayLine lineAt(BlockPos block) {
        return anchors.get(block);
    }

    boolean reserved(BlockPos block, int id) {
        var line = lineAt(block);
        return line != null && line.id() != id || RopewayStations.button(false).equals(block)
                || RopewayStations.button(true).equals(block) || RopewayStations.STALL.equals(block);
    }

    boolean busy(int id) {
        var car = cars.get(id);
        return car != null && !car.canReplace();
    }

    void dock(int lane, boolean upper) {
        network.dock(lane, upper);
    }

    void replace(int id, RopewayNetwork.Installation replacement, RopewayPath path) {
        var previous = network.get(id);
        if (replacement == null) network.remove(id);
        else network.install(replacement);
        if (previous != null) {
            for (var block : previous.line().checkpoints()) anchors.remove(block);
            cars.remove(id).close();
        }
        if (replacement != null) index(replacement, path);
        snapshot();
        level.players().forEach(this::sync);
    }

    public static boolean useStation(ServerPlayer player, BlockPos button) {
        return useStation(player, button, false);
    }

    static boolean useStation(ServerPlayer player, BlockPos button, boolean offhand) {
        var service = get(player.level());
        if (service == null) return false;
        var line = service.lineAt(button);
        if (line == null || line.supports().contains(button)) return false;
        if (offhand) return true;
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || !button.closerToCenterThan(player.position(), 6)
                || !player.level().mayInteract(player, button) || player.containerMenu != player.inventoryMenu) return false;
        if (!RopewaySurvey.installed(player.level(), button)) {
            player.sendSystemMessage(Component.literal("请检查站台的錾制铜块和上方两格净空。"), true);
            return true;
        }
        var car = service.cars.get(line.id());
        boolean upper = button.equals(line.end());
        if (car.parked(upper)) {
            if (player.isShiftKeyDown()) tell(player, "ready", car.seats());
            else car.board(player);
        } else if (car.inbound(upper)) car.status(player);
        else if (car.parked(!upper) && !car.occupied()) {
            car.call();
            tell(player, "called");
        } else tell(player, "waiting");
        return true;
    }

    private static RopewayService get(ServerLevel level) {
        if (!GensokyoWorlds.isGensokyo(level) || GensokyoWorlds.getLevel(level.getServer()) != level
                || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)
                || !GensokyoChunkGenerator.DEFAULT_MAP.equals(generator.mapId())) return null;
        return SERVICES.computeIfAbsent(level.getServer(), server -> new RopewayService(level));
    }

    public static void tick(MinecraftServer server) {
        var service = SERVICES.get(server);
        if (service == null) {
            if (server.getTickCount() % 10 != 0) return;
            var level = GensokyoWorlds.getLevel(server);
            if (level == null || level.players().isEmpty()) return;
            service = get(level);
            if (service == null) return;
        }
        service.builder.tick(service.level);
        for (var rider : List.copyOf(service.active.values())) service.maintain(rider);
        for (var car : service.cars.values()) car.tick();
    }

    private static boolean atStation(ServerPlayer player, boolean upper) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger()
                && RopewayStations.button(upper).closerToCenterThan(player.position(), 6)
                && RopewayStations.installed(player.level(), upper);
    }

    public static boolean call(ServerPlayer player, boolean upper) {
        var service = get(player.level());
        if (service == null || !atStation(player, upper)) return false;
        for (int lane = 0; lane < 2; lane++) {
            var car = service.cars.get(lane);
            if (!car.parked(upper) || car.seats() == 0) continue;
            tell(player, "ready", car.seats());
            return true;
        }
        for (int lane = 0; lane < 2; lane++) {
            var car = service.cars.get(lane);
            if (!car.inbound(upper)) continue;
            car.status(player);
            return true;
        }
        for (int lane = 0; lane < 2; lane++) {
            var car = service.cars.get(lane);
            if (!car.parked(!upper) || car.occupied()) continue;
            car.call();
            tell(player, "called");
            return true;
        }
        tell(player, "waiting");
        return true;
    }

    /** A station interaction returns false only when the caller should request a car instead. */
    public static boolean board(ServerPlayer player, boolean upper) {
        var service = get(player.level());
        if (service == null || !atStation(player, upper)) return false;
        for (int lane = 0; lane < 2; lane++) {
            var car = service.cars.get(lane);
            if (!car.parked(upper) || car.seats() == 0) continue;
            car.board(player);
            return true;
        }
        return false;
    }

    static boolean board(ServerPlayer player, RopewayCabin cabin) {
        var service = get(player.level());
        if (service == null || player.isSpectator() || !player.isAlive() || cabin.distanceToSqr(player) > 36) return false;
        var car = service.cars.get(cabin.lane());
        if (car == null || !car.owns(cabin)) return false;
        if (car.standing(player)) {
            if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
                service.rescue(player);
                return true;
            }
            var ride = service.journeys.get(player);
            return ride != null && !service.returns.containsKey(player.getUUID()) && car.rejoin(player, ride);
        }
        return cabin.doorsOpen() && car.parked(cabin.upper()) && car.board(player);
    }

    boolean available(ServerPlayer player) {
        return player.level() == level && player.isAlive() && !player.isPassenger() && !player.isVehicle()
                && !player.isSpectator() && !player.isSleeping() && player.containerMenu == player.inventoryMenu
                && journeys.get(player) == null;
    }

    void boarded(ServerPlayer rider, RopewayJourneys.Ride ride) {
        journeys.board(rider, ride);
        active.put(rider.getUUID(), rider);
        tell(rider, "board");
        if (ride.lane() < 2) RopewayStations.boarded(rider, ride.upper());
    }

    static void requestStop(ServerPlayer player, RopewayCabin cabin) {
        var service = SERVICES.get(player.level().getServer());
        var car = service == null ? null : service.cars.get(cabin.lane());
        if (car == null || !car.owns(cabin) || player.isSpectator()
                || service.returns.containsKey(player.getUUID())) return;
        if (cabin.doorsOpen() && car.parked(cabin.upper())) {
            if (!service.land(player, cabin.upper(), false)) tell(player, "blocked");
        } else if (cabin.stand(player)) {
            tell(player, "stay");
        } else {
            tell(player, "unavailable");
        }
    }

    boolean land(ServerPlayer rider, boolean upper, boolean arrived) {
        var ride = journeys.get(rider);
        if (ride == null || returns.containsKey(rider.getUUID())) return false;
        var exit = cars.get(ride.lane()).exit(upper);
        // Assign different standing places before searching neighbouring platform blocks.
        var point = ride.lane() < 2 ? exit.offset(ride.seat() % 2, 0, ride.seat() / 2) : exit;
        if (!moveTo(rider, point, 0) && !moveTo(rider, exit, 1)) return false;
        if (arrived) {
            tell(rider, "arrive");
            if (ride.lane() < 2) RopewayStations.arrived(rider, upper);
        }
        return true;
    }

    private boolean moveTo(ServerPlayer player, BlockPos point, int radius) {
        // findSafeLanding reads the surrounding chunks synchronously. Never ask it to generate one.
        int edge = radius + 1;
        if (!level.hasChunkAt(point.offset(-edge, 0, -edge)) || !level.hasChunkAt(point.offset(edge, 0, edge))
                || !level.hasChunkAt(point.offset(-edge, 0, edge)) || !level.hasChunkAt(point.offset(edge, 0, -edge)))
            return false;
        var spot = DreamTravel.findSafeLanding(player, level, point, radius).orElse(null);
        if (spot == null || (radius <= 1 && Math.abs(spot.y - point.getY()) > 1)) return false;
        if (player.getVehicle() instanceof RopewayCabin cabin) cabin.release(player, spot);
        if (!player.teleportTo(level, spot.x, spot.y, spot.z, Set.of(), player.getYRot(), player.getXRot(), true))
            return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        forget(player);
        return true;
    }

    /** Only the owner can trigger their own emergency return. Other seats keep travelling. */
    public static void emergency(ServerPlayer player) {
        var service = SERVICES.get(player.level().getServer());
        if (service == null || service.active.get(player.getUUID()) != player || player.level() != service.level) {
            tell(player, "no_ride");
            return;
        }
        service.rescue(player);
    }

    void rescue(ServerPlayer player) {
        var ride = journeys.get(player);
        if (ride == null || returns.containsKey(player.getUUID())) return;
        returns.put(player.getUUID(), new Return(ride.exit(), RopewayLoads.rescue(level, ride.exit()), false, 0));
        tell(player, "waiting");
    }

    private void maintain(ServerPlayer player) {
        var ride = journeys.get(player);
        if (player.hasDisconnected()) {
            detach(player);
            return;
        }
        if (ride == null || player.level() != level || !player.isAlive() || player.isRemoved() || player.isSpectator()
                || player.isPassenger() && !(player.getVehicle() instanceof RopewayCabin)) {
            forget(player);
            return;
        }
        var recovery = returns.get(player.getUUID());
        if (recovery == null) {
            var car = cars.get(ride.lane());
            if (car != null && (player.getVehicle() instanceof RopewayCabin cabin && car.owns(cabin)
                    || car.standing(player))) return;
            // An unexpected loss of the vehicle must not leave a player falling. Respect external teleports.
            if (!nearLine(player, ride)) {
                forget(player);
                return;
            }
            rescue(player);
            return;
        }
        if (!player.isPassenger()) {
            player.resetFallDistance();
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
        }
        if (recovery.request() == null) {
            if (level.getGameTime() >= recovery.retryAt()) {
                var request = RopewayLoads.rescue(level, recovery.exit());
                returns.put(player.getUUID(), new Return(recovery.exit(), request, false, 0));
            }
            return;
        }
        var state = recovery.request().state();
        if (state == RopewayLoads.State.PENDING) return;
        if (state == RopewayLoads.State.READY && moveTo(player, recovery.exit(), 4)) {
            tell(player, "rescued");
            return;
        }
        recovery.close();
        // A destroyed platform must not strand a passenger in midair. Try the other end
        // and retain the record if neither landing is currently safe.
        if (!recovery.alternate()) {
            var car = cars.get(ride.lane());
            var next = car == null ? ride.exit() : car.exit(!ride.upper());
            returns.put(player.getUUID(), new Return(next, RopewayLoads.rescue(level, next), true, 0));
        } else {
            returns.put(player.getUUID(), new Return(ride.exit(), null, false, level.getGameTime() + 100));
            tell(player, "unavailable");
        }
    }

    private boolean nearLine(ServerPlayer player, RopewayJourneys.Ride ride) {
        var car = cars.get(ride.lane());
        if (car == null) return false;
        var path = car.path();
        for (double s = 0; s < path.length(); s += 4) {
            if (player.distanceToSqr(path.floor(s)) <= 36) return true;
        }
        return false;
    }

    public static void join(ServerPlayer player) {
        var service = get(player.level());
        if (service == null) return;
        service.sync(player);
        var ride = service.journeys.get(player);
        if (ride == null) return;
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()
                || ride.lane() < 2 && !service.nearLine(player, ride)) {
            service.forget(player);
            return;
        }
        service.active.put(player.getUUID(), player);
        var car = service.cars.get(ride.lane());
        if (car != null && service.nearLine(player, ride) && car.rejoin(player, ride)) tell(player, "rejoin");
        else service.rescue(player);
    }

    static void changedLevel(ServerPlayer player) {
        var service = SERVICES.get(player.level().getServer());
        if (service != null) service.builder.cancel(player);
        var destination = get(player.level());
        if (destination != null) destination.sync(player);
    }

    public static void quit(ServerPlayer player) {
        var service = SERVICES.get(player.level().getServer());
        if (service == null) return;
        service.builder.cancel(player);
        if (service.active.get(player.getUUID()) != player) return;
        if (!player.isAlive() || player.isSpectator() || player.level() != service.level) service.forget(player);
        else service.detach(player);
    }

    private void detach(ServerPlayer player) {
        active.remove(player.getUUID());
        for (var car : cars.values()) car.leaveDeck(player);
        var request = returns.remove(player.getUUID());
        if (request != null) request.close();
    }

    private void forget(ServerPlayer player) {
        detach(player);
        journeys.clear(player);
    }

    public static void stop(MinecraftServer server) {
        var service = SERVICES.remove(server);
        if (service == null) return;
        service.builder.close();
        for (var recovery : service.returns.values()) recovery.close();
        for (var car : service.cars.values()) car.close();
    }

    static void tell(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(RopewayStations.text(key, args), true);
    }
}

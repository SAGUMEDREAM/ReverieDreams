package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.kyori.adventure.text.Component;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Gate progression is personal. A traveller cannot borrow the caster's first crossing. */
final class BoundaryTravel implements Listener {
    private static final NamespacedKey VISITS = Ids.namespacedKey("gap/visits");
    private static final NamespacedKey LAND = Ids.namespacedKey("gensokyo");
    private static final NamespacedKey CROSSED = Ids.namespacedKey("torii/crossed");
    private static final NamespacedKey INSTALLED = Ids.namespacedKey("torii/statue_installed");
    private static final NamespacedKey GATE_RETURN = Ids.namespacedKey("torii/exit");
    private static final NamespacedKey SOURCE_WORLD = Ids.namespacedKey("boundary/world");
    private static final NamespacedKey SOURCE = Ids.namespacedKey("boundary/pos");
    private record Opening(Block source, long expires, Map<UUID, Vector> previous) {}
    private final Map<Torii, Opening> active = new HashMap<>();
    private final GapRifts rifts;

    BoundaryTravel(JavaPlugin plugin) { rifts = new GapRifts(plugin); }

    static World land() {
        var world = Bukkit.getWorld(LAND);
        if (world != null) return world;
        var plugin = Bukkit.getPluginManager().getPlugin("ReverieDreamsWorld");
        if (plugin == null || !plugin.isEnabled() || !plugin.getConfig().getBoolean("enabled")) return null;
        String name = plugin.getConfig().getString("world-name");
        return name == null || name.isBlank() ? null : Bukkit.getWorld(name);
    }

    private static World home() { return Bukkit.getWorlds().getFirst(); }

    static boolean crossed(Player player) {
        return player.getPersistentDataContainer().getOrDefault(CROSSED, PersistentDataType.BYTE, (byte) 0) == 1;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void joined(PlayerJoinEvent event) {
        mark(event.getPlayer(), event.getPlayer().getWorld());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void changed(PlayerChangedWorldEvent event) {
        mark(event.getPlayer(), event.getFrom(), event.getPlayer().getWorld());
    }

    private static void mark(Player player, World... worlds) {
        var data = player.getPersistentDataContainer();
        var type = PersistentDataType.LIST.strings();
        var visits = new ArrayList<>(data.getOrDefault(VISITS, type, List.of()));
        var size = visits.size();
        for (var world : worlds) {
            String id = world.getKey().toString();
            if (!visits.contains(id)) visits.add(id);
        }
        if (visits.size() != size) data.set(VISITS, type, visits);
    }

    static boolean visited(Player player, World world) {
        return player.getWorld() == world || world == land() && crossed(player)
                || player.getPersistentDataContainer().getOrDefault(VISITS, PersistentDataType.LIST.strings(), List.of())
                        .contains(world.getKey().toString());
    }

    boolean single(Block source, Block target, String name) {
        return rifts.single(source, target, name);
    }

    private static void message(Player player, String key) {
        player.sendActionBar(Component.translatable("gate.reverie_dreams." + key));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void pillar(PlayerInteractEvent event) {
        var player = event.getPlayer();
        var block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND || block == null
                || block.getType() != Material.STRIPPED_MANGROVE_LOG || !player.getInventory().getItemInMainHand().isEmpty()) return;
        if (activate(player, block, false)) event.setCancelled(true);
    }

    // A statue is a custom CE block. Its behavior runs only after CE permits the interaction.
    boolean activate(Player player, Block block, boolean statue) {
        if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR || player.isSneaking()
                || player.getWorld() != block.getWorld()
                || player.getLocation().toBlockLocation().distanceSquared(block.getLocation()) > 64) return false;
        var item = player.getInventory().getItemInMainHand();
        var land = land();
        if (!statue && block.getWorld() != land) return false;
        if (land == null || land == home() || block.getWorld() != land && block.getWorld() != home()) {
            message(player, "unavailable");
            return true;
        }
        Torii gate;
        if (block.getWorld() == land) {
            gate = Torii.hakurei(land);
            if (gate == null) { message(player, "unavailable"); return true; }
            if (!statue && (!gate.pillar(block) || BoundaryStatue.present(gate.statue(), false))) return false;
            if (statue && !gate.statue().equals(block)) { message(player, "shrine"); return true; }
            if (!gate.intact()) { message(player, "frame"); return true; }
        } else {
            gate = Torii.near(block);
            if (gate == null) { message(player, "frame"); return true; }
            if (!BoundaryStatue.present(block, true)) {
                if (item.getType() != Material.COPPER_INGOT && (item.isEmpty()
                        || !Ids.key("copper_coin").equals(CraftEngineItems.getCustomItemId(item)))) {
                    message(player, "offering");
                    return true;
                }
                if (!BoundaryStatue.light(block)) { message(player, "blocked"); return true; }
                if (player.getGameMode() != GameMode.CREATIVE) player.getInventory().setItemInMainHand(item.subtract());
            }
        }
        active.put(gate, new Opening(block, block.getWorld().getGameTime() + 600, new HashMap<>()));
        block.getWorld().playSound(gate.foot(), Sound.BLOCK_BELL_USE, SoundCategory.BLOCKS, 1, 1.35f);
        shimmer(gate);
        message(player, "open");
        return true;
    }

    private static void shimmer(Torii gate) {
        var center = gate.foot().add(0, 1.4, 0);
        double spread = gate.shrine() ? 1.1 : .6;
        boolean alongX = gate.normal().getModX() == 0;
        center.getWorld().spawnParticle(Particle.END_ROD, center, 14, alongX ? spread : .05, .8, alongX ? .05 : spread, .01);
    }

    void tick() {
        for (var gate : List.copyOf(active.keySet())) {
            var opening = active.get(gate);
            if (opening != null && !update(gate, opening)) active.remove(gate, opening);
        }
        rifts.tick();
    }

    private boolean update(Torii gate, Opening opening) {
        var level = gate.center().getWorld();
        if (level.getGameTime() >= opening.expires || !gate.loaded() || !opening.source.getLocation().isChunkLoaded()
                || !gate.shrine() && !BoundaryStatue.present(opening.source, true) || !gate.intact()) return false;
        if (level.getGameTime() % 5 == 0) shimmer(gate);
        var next = new HashMap<UUID, Vector>();
        var center = gate.foot().add(0, .5, 0);
        for (var player : level.getNearbyPlayers(center, 8)) {
            if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR || player.isInsideVehicle()
                    || !player.getPassengers().isEmpty() || player.getLocation().distanceSquared(center) > 64) continue;
            var current = player.getLocation().toVector();
            var previous = opening.previous.get(player.getUniqueId());
            if (!gate.crossed(previous, current)) {
                next.put(player.getUniqueId(), current);
                continue;
            }
            if (!(gate.shrine() ? leave(player) : enter(player, gate, opening.source, previous))) message(player, "blocked");
        }
        opening.previous.clear();
        opening.previous.putAll(next);
        return true;
    }

    private static boolean ensureStatue(Torii gate) {
        var statue = gate.statue();
        var world = statue.getWorld();
        var data = world.getPersistentDataContainer();
        if (data.has(INSTALLED, PersistentDataType.BYTE)) return true;
        if (!BoundaryStatue.present(statue, false) && (!statue.getType().isAir()
                || !world.getWorldBorder().isInside(statue.getLocation()) || !Landing.floor(statue.getRelative(BlockFace.DOWN))
                || !BoundaryStatue.install(statue, gate.right()))) return false;
        data.set(INSTALLED, PersistentDataType.BYTE, (byte) 1);
        return true;
    }

    private static boolean enter(Player player, Torii departure, Block source, Vector previous) {
        var gate = Torii.hakurei(land());
        if (gate == null) return false;
        var exit = departure.center().getRelative(departure.normal(), departure.distance(previous) < 0 ? -2 : 2);
        var safe = Landing.gate(player, gate.entrance(), 1);
        if (safe == null || !gate.intact() || !ensureStatue(gate)) return false;
        safe.setDirection(gate.normal().getDirection());
        if (!move(player, safe)) return false;
        var data = player.getPersistentDataContainer();
        data.set(CROSSED, PersistentDataType.BYTE, (byte) 1);
        data.set(GATE_RETURN, PersistentDataType.INTEGER_ARRAY, new int[]{source.getX(), source.getY(), source.getZ(),
                exit.getX(), exit.getY(), exit.getZ()});
        player.sendMessage(Component.translatable("gate.reverie_dreams.arrival"));
        return true;
    }

    private static boolean leave(Player player) {
        var data = player.getPersistentDataContainer();
        var home = home();
        var record = data.get(GATE_RETURN, PersistentDataType.INTEGER_ARRAY);
        Location safe = null;
        if (record != null && record.length == 6 && valid(home, record[0], record[1], record[2])
                && valid(home, record[3], record[4], record[5])
                && BoundaryStatue.present(home.getBlockAt(record[0], record[1], record[2]), true))
            safe = Landing.gate(player, home.getBlockAt(record[3], record[4], record[5]), 2);
        boolean fallback = safe == null;
        var spawn = player.getRespawnLocation();
        if (safe == null && spawn != null && spawn.getWorld() == home) safe = Landing.gate(player, spawn.getBlock(), 3);
        if (safe == null) safe = Landing.gate(player, home.getSpawnLocation().getBlock(), 8);
        if (safe == null) return false;
        safe.setYaw(player.getYaw());
        if (!move(player, safe)) return false;
        data.remove(GATE_RETURN);
        if (fallback) message(player, "fallback");
        return true;
    }

    private static boolean move(Player player, Location target) {
        if (!player.teleport(target)) return false;
        player.setVelocity(new Vector());
        player.setFallDistance(0);
        player.setPortalCooldown(10);
        return true;
    }

    static boolean valid(World world, int x, int y, int z) {
        return y >= world.getMinHeight() && y < world.getMaxHeight() && world.getWorldBorder().isInside(new Location(world, x, y, z));
    }

    private static boolean reject(Player player, String key) {
        player.sendMessage(Component.translatable("item.reverie_dreams.boundary_ofuda." + key));
        return false;
    }

    boolean open(Player player, Block clicked, BlockFace face) {
        var land = land();
        var world = player.getWorld();
        if (land == null) return reject(player, "disabled");
        Block target;
        if (world == land) {
            target = returnPoint(player, land);
        } else {
            if (!crossed(player)) { message(player, "cross_first"); return false; }
            var gate = Torii.hakurei(land);
            if (gate == null) return reject(player, "no_destination");
            var landing = Landing.gate(player, gate.entrance(), 1);
            if (landing == null) return reject(player, "no_destination");
            target = landing.getBlock();
        }
        if (target == null) return reject(player, "no_destination");
        if (target.getWorld() == world) return reject(player, "already_home");
        var source = portalSpace(clicked, face);
        if (source == null || !rifts.pair(source, target)) return reject(player, "no_space");
        if (world != land) {
            var data = player.getPersistentDataContainer();
            data.set(SOURCE_WORLD, PersistentDataType.STRING, world.getKey().toString());
            var at = player.getLocation();
            data.set(SOURCE, PersistentDataType.INTEGER_ARRAY, new int[]{at.getBlockX(), at.getBlockY(), at.getBlockZ()});
        }
        world.playSound(source.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1f, .8f);
        player.sendMessage(Component.translatable("item.reverie_dreams.boundary_ofuda.opened"));
        return true;
    }

    private static Block returnPoint(Player player, World land) {
        var data = player.getPersistentDataContainer();
        var name = data.get(SOURCE_WORLD, PersistentDataType.STRING);
        var key = name == null ? null : NamespacedKey.fromString(name);
        var world = key == null ? null : Bukkit.getWorld(key);
        var pos = data.get(SOURCE, PersistentDataType.INTEGER_ARRAY);
        Block base;
        if (world == null || world == land || pos == null || pos.length != 3 || !valid(world, pos[0], pos[1], pos[2])) {
            world = home();
            base = world.getSpawnLocation().getBlock();
        } else base = world.getBlockAt(pos[0], pos[1], pos[2]);
        for (int dy = 0; dy <= 2; dy++) {
            var candidate = base.getRelative(0, dy, 0);
            if (openLanding(candidate)) return candidate;
        }
        var spawn = world.getSpawnLocation().getBlock();
        if (openLanding(spawn)) return spawn;
        var surface = world.getHighestBlockAt(base.getLocation(), HeightMap.MOTION_BLOCKING_NO_LEAVES).getRelative(BlockFace.UP);
        return openLanding(surface) ? surface : null;
    }

    private static boolean openLanding(Block block) {
        return Landing.floor(block.getRelative(BlockFace.DOWN)) && block.getType().isAir()
                && block.getRelative(BlockFace.UP).getType().isAir();
    }

    private static Block portalSpace(Block clicked, BlockFace face) {
        var against = clicked.getRelative(face);
        for (var pos : List.of(against, against.getRelative(BlockFace.UP), clicked.getRelative(BlockFace.UP), clicked)) {
            if (pos.getY() >= pos.getWorld().getMinHeight() && pos.getY() + 1 < pos.getWorld().getMaxHeight()
                    && pos.isReplaceable() && pos.getRelative(BlockFace.UP).isReplaceable()) return pos;
        }
        return null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void unload(WorldUnloadEvent event) {
        active.keySet().removeIf(gate -> gate.center().getWorld() == event.getWorld());
        rifts.unload(event.getWorld());
    }

    void close() {
        active.clear();
        rifts.close();
    }
}

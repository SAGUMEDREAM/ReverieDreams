package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.npc.NPCMode;
import cc.thonly.reverie_dreams.paper.npc.NPCService;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.Dispenser;
import org.bukkit.block.TrialSpawner;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

final class EggPlayerChecks implements Listener {
    private static final String NS = "reverie_dreams:";
    private enum Hook { NONE, USE, CARRIER, MOUNT, SWAP, DISPENSE }
    private final NPCService npcs = ReverieDreamsPlugin.getMod().getNPC().service();
    private final PlayerSmokeChecks tests;
    private final JavaPlugin plugin;
    private final Player player;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable done;
    private final Block ground, dispenser, cage, trial;
    private final Set<UUID> before = new HashSet<>();
    private final NamespacedKey saved;
    private Hook hook = Hook.NONE;
    private int checks;
    private SpawnReason reason;
    private double height;

    EggPlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable done) {
        this.tests = tests;
        this.plugin = plugin;
        this.player = player;
        actions = new ProbeActions(tests, player, restart);
        this.restart = restart;
        this.done = done;
        var world = player.getWorld();
        ground = world.getBlockAt(9, 141, 7);
        dispenser = world.getBlockAt(10, 142, 9);
        cage = world.getBlockAt(5, 142, 9);
        trial = world.getBlockAt(6, 142, 6);
        saved = new NamespacedKey(plugin, "egg-test");
    }

    void start() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        player.getInventory().setHeldItemSlot(4);
        actions.arrive(() -> {
            before.addAll(npcs.loadedIds());
            if (restart) {
                var uuid = UUID.fromString(player.getPersistentDataContainer().get(saved, PersistentDataType.STRING));
                verify(uuid, "reimu");
                spawners();
                spawnFromCage();
            } else {
                denied(List.of(Hook.USE, Hook.CARRIER, Hook.MOUNT, Hook.SWAP));
            }
        });
    }

    private void denied(List<Hook> hooks) {
        if (hooks.isEmpty()) { survival(); return; }
        hook = hooks.getFirst();
        checks = 0;
        int avatars = player.getWorld().getEntitiesByClass(Mannequin.class).size();
        actions.click(egg("reimu", 2), ground, 1, 4, () -> {
            var actual = player.getInventory().getItemInMainHand();
            check(checks == 1 && added().isEmpty() && player.getWorld().getEntitiesByClass(Mannequin.class).size() == avatars
                    && (hook == Hook.SWAP ? actual.getType() == Material.COBBLESTONE : actual.equals(egg("reimu", 2))),
                    "rollback " + hook + " hooks=" + checks + " new=" + added() + " item=" + actual.getType());
            hook = Hook.NONE;
            denied(hooks.subList(1, hooks.size()));
        });
    }

    @EventHandler(priority = EventPriority.LOW)
    public void block(PlayerInteractEvent event) {
        if (hook == Hook.USE && ground.equals(event.getClickedBlock())) {
            checks++;
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void carrier(CreatureSpawnEvent event) {
        if (!(event.getEntity() instanceof Wolf)) return;
        reason = event.getSpawnReason();
        height = event.getLocation().getY();
        if (hook == Hook.CARRIER) { checks++; event.setCancelled(true); }
        if (hook == Hook.SWAP) {
            checks++;
            player.getInventory().setItemInMainHand(new ItemStack(Material.COBBLESTONE));
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void seat(EntityMountEvent event) {
        if (hook == Hook.MOUNT && event.getEntity() instanceof Mannequin && event.getMount() instanceof Wolf) {
            checks++;
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void dispense(BlockDispenseEvent event) {
        if (hook == Hook.DISPENSE && event.getBlock().equals(dispenser)) {
            checks++;
            event.setCancelled(true);
        }
    }

    private void survival() {
        actions.click(egg("reimu", 2), ground, 1, 5, () -> {
            UUID id = spawned("reimu", SpawnReason.SPAWNER_EGG);
            check(player.getInventory().getItemInMainHand().equals(egg("reimu", 1)) && height == 142, "one item, floor y=" + height);
            player.getPersistentDataContainer().set(saved, PersistentDataType.STRING, id.toString());
            var lower = ground.getWorld().getBlockAt(9, 142, 9);
            lower.setType(Material.STONE_SLAB);
            player.getInventory().setItemInMainHand(ItemStack.empty());
            player.getInventory().setItemInOffHand(egg("marisa", 1));
            actions.click(null, lower, 1, true, 4, () -> {
                spawned("marisa", SpawnReason.SPAWNER_EGG);
                check(player.getInventory().getItemInOffHand().isEmpty() && height == 142.5, "offhand slab y=" + height);
                creative();
            });
        });
    }

    private void creative() {
        player.setGameMode(GameMode.CREATIVE);
        actions.click(egg("sakuya", 1), player.getWorld().getBlockAt(5, 141, 7), 1, 4, () -> {
            spawned("sakuya", SpawnReason.SPAWNER_EGG);
            check(player.getInventory().getItemInMainHand().equals(egg("sakuya", 1)), "creative keeps egg");
            player.setGameMode(GameMode.SURVIVAL);
            var water = player.getWorld().getBlockAt(7, 142, 9);
            for (var side : List.of(BlockFace.NORTH, BlockFace.WEST, BlockFace.EAST, BlockFace.SOUTH))
                water.getRelative(side).setType(Material.GLASS, false);
            water.setType(Material.WATER, false);
            actions.steer("idle", 0, 17, 3, () -> {
                var source = player.rayTraceBlocks(4.5, FluidCollisionMode.SOURCE_ONLY);
                var solid = player.rayTraceBlocks(4.5);
                check(source != null && water.equals(source.getHitBlock()) && solid != null
                        && water.getRelative(BlockFace.SOUTH).equals(solid.getHitBlock()),
                        "source before glass, source=" + source + " solid=" + solid);
                actions.use(egg("cirno", 1), 5, () -> {
                    spawned("cirno", SpawnReason.SPAWNER_EGG);
                    check(height == 142 && water.isLiquid() && player.getInventory().getItemInMainHand().isEmpty(),
                            "source water y=" + height);
                    dispenser();
                });
            });
        });
    }

    private void dispenser() {
        dispenser.setType(Material.DISPENSER);
        var facing = (Directional) dispenser.getBlockData();
        facing.setFacing(BlockFace.NORTH);
        dispenser.setBlockData(facing);
        var launcher = (Dispenser) dispenser.getState();
        var inventory = launcher.getInventory();
        inventory.setItem(3, egg("flandre", 2));
        hook = Hook.DISPENSE;
        checks = 0;
        launcher.dispense();
        check(checks == 1 && inventory.getItem(3).equals(egg("flandre", 2)) && added().isEmpty(), "cancelled dispenser");
        hook = Hook.NONE;
        launcher.dispense();
        tests.next(3, () -> {
            spawned("flandre", SpawnReason.DISPENSE_EGG);
            check(egg("flandre", 1).equals(inventory.getItem(3)), "exact dispenser slot");
            configure();
        });
    }

    private void configure() {
        cage.setType(Material.SPAWNER);
        var state = (CreatureSpawner) cage.getState();
        state.setDelay(18000);
        check(state.update(), "initial delay");
        actions.click(egg("rumia", 1), cage, 1, 4, () -> {
            check(player.getInventory().getItemInMainHand().isEmpty() && added().isEmpty(), "spawner consumed without spawning");
            trial.setType(Material.TRIAL_SPAWNER);
            actions.click(egg("koakuma", 1), trial, 1, 4, () -> {
                check(player.getInventory().getItemInMainHand().isEmpty() && added().isEmpty(), "trial consumed without spawning");
                spawners();
                finish();
            });
        });
    }

    private void spawners() {
        var state = (CreatureSpawner) cage.getState();
        check(state.getSpawnedType() == EntityType.WOLF && state.getPotentialSpawns().size() == 1
                && state.getSpawnedEntity().getAsString().contains("rd.egg." + NS + "rumia"), "spawner role, restart=" + restart);
        var both = (TrialSpawner) trial.getState();
        for (var config : List.of(both.getNormalConfiguration(), both.getOminousConfiguration())) {
            check(config.getSpawnedEntity().getAsString().contains("rd.egg." + NS + "koakuma"),
                    "trial configuration, restart=" + restart);
        }
    }

    private void spawnFromCage() {
        for (int x = 3; x <= 6; x++) for (int z = 8; z <= 11; z++) {
            cage.getWorld().getBlockAt(x, 141, z).setType(Material.STONE, false);
        }
        var state = (CreatureSpawner) cage.getState();
        state.setMinSpawnDelay(800);
        state.setMaxSpawnDelay(1200);
        state.setSpawnCount(1);
        state.setMaxNearbyEntities(64);
        state.setSpawnRange(1);
        state.setDelay(1);
        check(state.update(), "activate ordinary spawner");
        waitForNPC(30);
    }

    private void waitForNPC(int remaining) {
        tests.next(3, () -> {
            if (added().isEmpty() && remaining > 0) { waitForNPC(remaining - 1); return; }
            spawned("rumia", SpawnReason.SPAWNER);
            actions.click(new ItemStack(Material.WOLF_SPAWN_EGG), cage, 1, 4, () -> {
                var state = (CreatureSpawner) cage.getState();
                check(state.getPotentialSpawns().isEmpty(), "vanilla replacement cleared NPC potential");
                state.setDelay(1);
                reason = null;
                check(state.update(), "activate vanilla spawner");
                waitForWolf(30);
            });
        });
    }

    private void waitForWolf(int remaining) {
        tests.next(3, () -> {
            if (reason == null && remaining > 0) { waitForWolf(remaining - 1); return; }
            check(reason == SpawnReason.SPAWNER && added().isEmpty(), "vanilla wolf stays vanilla, reason=" + reason);
            finish();
        });
    }

    private Set<UUID> added() {
        var result = new HashSet<>(npcs.loadedIds());
        result.removeAll(before);
        return result;
    }

    private UUID spawned(String name, SpawnReason expected) {
        var added = added();
        check(added.size() == 1 && reason == expected, name + " exact one, reason=" + reason + " added=" + added);
        UUID id = added.iterator().next();
        before.add(id);
        verify(id, name);
        return id;
    }

    private void verify(UUID id, String name) {
        var info = npcs.inspect(id);
        var role = npcs.roles().stream().filter(r -> r.id().equals(NS + name)).findFirst().orElseThrow();
        check(info.roleId().equals(role.id()) && info.skinId().equals(role.skinId()) && info.mode() == NPCMode.NORMAL
                && info.ownerId() == null && Bukkit.getEntity(info.avatarId()) instanceof Mannequin avatar
                && avatar.getVehicle() == Bukkit.getEntity(id) && role.displayName().equals(avatar.customName()),
                name + " role, skin, normal, owner, name and mount");
        ((Wolf) Bukkit.getEntity(id)).setAI(false);
    }

    private void finish() {
        check(npcs.skinStatus().contains("submissions=0"), "no uploads");
        HandlerList.unregisterAll(this);
        done.run();
    }

    private static ItemStack egg(String role, int amount) {
        var item = CraftEngineItems.byId(NS + "redirecting/" + role + "_spawn_egg").buildBukkitItem();
        item.setAmount(amount);
        return item;
    }

    private void check(boolean ok, String message) { tests.check(ok, "Egg " + message); }
}

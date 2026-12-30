package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import net.kyori.adventure.text.Component;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Optional, disposable loopback client. Menu events originate on the server against a real open view. */
final class PlayerSmokeChecks implements Listener {
    private static final String NS = "reverie_dreams:";
    private static final String KOSUZU = NS + "motoori_kosuzu";
    private static final List<String> GEAR = List.of("star_oni_horn", "flandre_wings", "nine_fox_tails");
    private static final Component RENAME = Component.text("Probe wings");
    private final JavaPlugin plugin;
    private final boolean restart;
    private final ArrayList<String> checks = new ArrayList<>();
    private final YamlConfiguration result = new YamlConfiguration();
    private Player player;
    private Location platform;
    private Location altar;
    private UUID npc;
    private boolean finished;

    private PlayerSmokeChecks(JavaPlugin plugin, boolean restart) {
        this.plugin = plugin;
        this.restart = restart;
    }

    static void install(JavaPlugin plugin, boolean restart) {
        if (Files.isRegularFile(Path.of("probe-player.enabled")) && "127.0.0.1".equals(Bukkit.getIp()))
            Bukkit.getPluginManager().registerEvents(new PlayerSmokeChecks(plugin, restart), plugin);
    }

    @EventHandler
    public void join(PlayerJoinEvent event) {
        var joining = event.getPlayer();
        if (player != null || !"RDLocalProbe".equals(joining.getName()) || joining.getAddress() == null
                || !joining.getAddress().getAddress().isLoopbackAddress()) return;
        player = joining;
        next(8, this::start);
    }

    void next(int ticks, Runnable work) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (finished) return;
            try {
                if (!player.isOnline()) throw new AssertionError("Player disconnected");
                work.run();
            } catch (Throwable failure) {
                finish(failure);
            }
        }, ticks);
    }

    void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
        checks.add(message);
    }

    private void start() {
        var mod = ReverieDreamsPlugin.getMod();
        check(mod.getWardrobe() != null && mod.getNPC().service().skinStatus().contains("mode=CACHE_ONLY"),
                "Loopback fixture has upload disabled");
        var world = Bukkit.getWorlds().getFirst();
        platform = new Location(world, 7.5, 142, 7.5);
        altar = platform.clone().add(5, .5, 0);
        for (int x = 5; x <= 10; x++) for (int z = 6; z <= 9; z++)
            world.getBlockAt(x, 141, z).setType(Material.STONE, false);
        player.setGameMode(GameMode.SURVIVAL);
        player.setInvulnerable(true);
        check(player.teleport(platform), "Player moved onto private test platform");
        next(8, this::dress);
    }

    private void dress() {
        var inventory = player.getInventory();
        if (!restart) {
            inventory.clear();
            inventory.setChestplate(new ItemStack(Material.ELYTRA));
            for (int i = 0; i < GEAR.size(); i++) {
                var item = item(GEAR.get(i));
                if (i == 1) item.editMeta(meta -> meta.displayName(RENAME));
                inventory.setItem(i, item);
            }
        }
        check(player.performCommand("touhou wardrobe") && topSize() == 9, "Wardrobe command opens nine slots");
        for (int i = 0; i < GEAR.size(); i++) {
            if (!restart) {
                int raw = 36 + i;
                check(player.getOpenInventory().convertSlot(raw) == i, "Hotbar view index " + i);
                click(raw, ClickType.LEFT);
            }
            check(has(top(1 + 2 * i), GEAR.get(i)) && empty(inventory.getItem(i)),
                    (restart ? "Restored " : "Equipped ") + GEAR.get(i) + " exactly once");
        }
        check(inventory.getChestplate() != null && inventory.getChestplate().getType() == Material.ELYTRA,
                "Vanilla chest equipment untouched");
        next(8, () -> {
            checkWorn(restart ? 19 : 35);
            click(3, ClickType.RIGHT);
            next(6, this::toggle);
        });
    }

    private void toggle() {
        checkWorn(restart ? 35 : 19);
        var inventory = player.getInventory();
        if (restart) {
            for (int i = 0; i < GEAR.size(); i++) {
                click(1 + i * 2, ClickType.LEFT);
                check(has(inventory.getItem(i), GEAR.get(i)) && top(1 + i * 2).getType() == Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                        "Unequipped one " + GEAR.get(i));
                click(1 + i * 2, ClickType.LEFT);
            }
            check(empty(inventory.getItem(3)) && RENAME.equals(inventory.getItem(1).getItemMeta().displayName()),
                    "No duplicate refunds and custom name survived restart");
            player.closeInventory();
            next(5, () -> {
                checkWorn(0);
                afterGear();
            });
            return;
        }
        for (int i = 0; i < 36; i++) inventory.setItem(i, new ItemStack(Material.STONE));
        click(3, ClickType.LEFT);
        check(has(top(3), GEAR.get(1)) && inventory.contains(Material.STONE, 36), "Full inventory cannot lose or duplicate wings");
        inventory.remove(Material.STONE);
        player.closeInventory();
        var stacks = new ArrayList<ItemStack>();
        for (int i = 0; i < 8; i++) stacks.add(item("ofuda"));
        stacks.add(item("wing_blank"));
        ReverieDreamsPlugin.getMod().getWardrobe().ritual(altar, NS + GEAR.get(1), stacks);
        next(8, this::gather);
    }

    private void gather() {
        var parts = ritualParts();
        check(parts.size() == 9 && parts.stream().noneMatch(Entity::isPersistent)
                && parts.stream().filter(d -> has(d.getItemStack(), "ofuda")).count() == 8
                && parts.stream().anyMatch(d -> has(d.getItemStack(), "wing_blank")), "Ritual has eight orbiting items and one blank");
        var module = ReverieDreamsPlugin.getMod().getNPC();
        npc = module.service().spawnRole(KOSUZU, platform.clone().add(1, 0, 0));
        check(module.service().recruit(npc, player.getUniqueId()), "Recruited Kosuzu");
        module.service().stay(npc, player.getUniqueId());
        module.interaction().openInventory(player, npc);
        check(topSize() == 27, "Companion opens storage");
        click(25, ClickType.RIGHT);
        next(4, this::choose);
    }

    private void choose() {
        var service = ReverieDreamsPlugin.getMod().getNPC().service();
        check(topSize() == 27 && top(4).getType() == Material.WHITE_BANNER && top(13).getType() == Material.RED_BANNER,
                "Stay right click opens companion outfit menu");
        click(13, ClickType.LEFT);
        check(service.inspect(npc).skinId().equals(KOSUZU + "_variant_no_apron"), "Outfit menu selects variant");
        next(18, () -> {
            var parts = ritualParts();
            check(parts.size() == 1 && has(parts.getFirst().getItemStack(), "wing_blank"), "Wings gathered into blank");
            next(26, this::reveal);
        });
    }

    private void reveal() {
        var parts = ritualParts();
        check(parts.size() == 16 && parts.stream().allMatch(part -> worn(part, "flandre_wings/") && !part.isPersistent()),
                "Ritual reveals sixteen original bones");
        var service = ReverieDreamsPlugin.getMod().getNPC().service();
        var avatar = Bukkit.getEntity(service.inspect(npc).avatarId());
        check(avatar != null && avatar.getTrackedBy().contains(player) && !avatar.isPersistent(), "Connected player tracks temporary avatar");
        click(4, ClickType.LEFT);
        check(service.inspect(npc).skinId().equals(KOSUZU), "White banner restores original outfit");
        var wolf = Bukkit.getEntity(npc);
        var far = platform.clone().add(0, 36, 0);
        far.clone().subtract(0, 1, 0).getBlock().setType(Material.STONE);
        check(wolf != null && wolf.teleport(far), "Companion moved out of range");
        next(31, this::done);
    }

    private void done() {
        check(ritualParts().isEmpty(), "Ritual removed all displays after eighty ticks");
        check(topSize() != 27, "Outfit view closes outside 32 blocks");
        var service = ReverieDreamsPlugin.getMod().getNPC().service();
        String status = service.skinStatus();
        result.set("skins", status);
        check(status.contains("mode=CACHE_ONLY") && status.contains("submissions=0") && status.contains("failures=0")
                && !status.contains("lookups=0"), "Connected viewer reads sealed assets without uploading");
        var avatar = Bukkit.getEntity(service.inspect(npc).avatarId());
        if (avatar != null) avatar.remove();
        var carrier = Bukkit.getEntity(npc);
        if (carrier != null) carrier.remove();
        checkWorn(19);
        afterGear();
    }

    private void afterGear() {
        if (Files.isRegularFile(Path.of("probe-gates.enabled")))
            new OfudaSmokeChecks(this, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-weapons.enabled")))
            new WeaponPlayerChecks(this, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-beverage.enabled")))
            new BeveragePlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-selector.enabled")))
            new SkinSelectorChecks(this, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-rice.enabled")))
            new RicePlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-appetite.enabled")))
            new AppetitePlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-plate.enabled")))
            new PlatePlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-cuisine.enabled")))
            new CuisinePlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-eggs.enabled")))
            new EggPlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-wool.enabled")))
            new WoolPlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-building.enabled")))
            new BuildingPlayerChecks(this, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-rewards.enabled")))
            new StructurePlayerChecks(this, plugin, player, restart, () -> finish(null)).start(restart);
        else if (Files.isRegularFile(Path.of("probe-pattern.enabled")))
            new PatternPlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-medicine.enabled")))
            new MedicinePlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-workshop.enabled")))
            new WorkshopPlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-fan.enabled")))
            new FanPlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-cape.enabled")))
            new CapePlayerChecks(this, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-combat.enabled")))
            new CombatPlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-apple.enabled")))
            new BadApplePlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-graze.enabled")))
            new GrazePlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-photo.enabled")))
            new PhotoPlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-broom.enabled")))
            new BroomPlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-bagua.enabled")))
            new BaguaPlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-relics.enabled")))
            new MalletDecoyChecks(this, plugin, player, restart, () -> finish(null)).start();
        else if (Files.isRegularFile(Path.of("probe-tridents.enabled")))
            new TridentPlayerChecks(this, plugin, player, restart, () -> finish(null)).start();
        else finish(null);
    }

    private List<ItemDisplay> ritualParts() {
        return List.copyOf(altar.getWorld().getNearbyEntitiesByType(ItemDisplay.class, altar, .75));
    }

    private void checkWorn(int count) {
        var parts = player.getWorld().getNearbyEntitiesByType(ItemDisplay.class, player.getLocation(), 1.5)
                .stream().filter(part -> worn(part, "")).toList();
        check(parts.size() == count && parts.stream().allMatch(part -> !part.isPersistent() && player.canSee(part)),
                "Expected " + count + " visible temporary wardrobe parts, found " + parts.size());
    }

    private static boolean worn(ItemDisplay display, String name) {
        var model = display.getItemStack().getItemMeta().getItemModel();
        return model != null && model.toString().startsWith(NS + "worn/" + name);
    }

    private static ItemStack item(String id) { return CraftEngineItems.byId(NS + id).buildBukkitItem(); }

    private static boolean empty(ItemStack stack) { return stack == null || stack.isEmpty(); }

    private static boolean has(ItemStack stack, String id) {
        if (empty(stack) || stack.getAmount() != 1) return false;
        var key = CraftEngineItems.getCustomItemId(stack);
        return key != null && (NS + id).equals(key.asString());
    }

    private int topSize() { return player.getOpenInventory().getTopInventory().getSize(); }
    private ItemStack top(int index) { return player.getOpenInventory().getTopInventory().getItem(index); }

    void click(int raw, ClickType type) {
        var view = player.getOpenInventory();
        var event = new InventoryClickEvent(view, raw >= topSize() ? InventoryType.SlotType.QUICKBAR : InventoryType.SlotType.CONTAINER,
                raw, type, type.isRightClick() ? InventoryAction.PICKUP_HALF : InventoryAction.PICKUP_ALL);
        Bukkit.getPluginManager().callEvent(event);
        check(event.isCancelled(), "Protected inventory click " + raw + " " + type);
    }

    private void finish(Throwable error) {
        finished = true;
        result.set("status", error == null ? "PASS" : "FAIL");
        result.set("checks", checks);
        if (error != null) {
            result.set("failure", error.toString());
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Player probe failed", error);
        }
        var target = Path.of("probe-player-" + (restart ? "restart" : "initial") + ".yml");
        var pending = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            result.save(pending.toFile());
            Files.move(pending, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException write) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Unable to write player marker", write);
        }
    }
}

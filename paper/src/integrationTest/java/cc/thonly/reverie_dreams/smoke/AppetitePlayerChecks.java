package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.npc.NPCModule;
import cc.thonly.reverie_dreams.paper.npc.NPCNutrition.Snapshot;
import cc.thonly.reverie_dreams.paper.npc.NPCService;
import cc.thonly.reverie_dreams.paper.npc.NPCWorkMode;
import cc.thonly.reverie_dreams.paper.plate.PlateController;
import cc.thonly.reverie_dreams.paper.plate.PlateModule;
import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.TranslatableComponent;
import net.minecraft.core.BlockPos;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Test actual goal scheduling, competing consumers and persisted state with one loopback owner. */
final class AppetitePlayerChecks implements Listener {
    private static final String NS = "reverie_dreams:";
    private static final Path FIXTURE = Path.of("probe-appetite-owner.txt");
    private static final UUID BELL = new UUID(32, 1);
    private final PlayerSmokeChecks checks;
    private final Player player;
    private final World world;
    private final JavaPlugin plugin;
    private final UUID owner;
    private final boolean restart;
    private final Runnable done;
    private final NPCModule module = ReverieDreamsPlugin.getMod().getNPC();
    private final NPCService service = module.service();
    private final List<UUID> created = new ArrayList<>();
    private final boolean griefing;
    private final Difficulty difficulty;
    private Snapshot seed;
    private UUID injured, starving, snacker, ordinary, yuyuko, swapped, held, first, second, walker;
    private final List<String> route = new ArrayList<>();
    private PlateController shared, reserved;
    private ItemStack archive;

    AppetitePlayerChecks(PlayerSmokeChecks checks, JavaPlugin plugin, Player player, boolean restart, Runnable done) {
        this.checks = checks;
        this.player = player;
        this.plugin = plugin;
        this.world = player.getWorld();
        owner = player.getUniqueId();
        this.restart = restart;
        this.done = done;
        griefing = world.getGameRuleValue(GameRules.MOB_GRIEFING);
        difficulty = world.getDifficulty();
    }

    void start() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        var actions = new ProbeActions(checks, player, restart);
        player.getInventory().setHeldItemSlot(4);
        actions.arrive(() -> {
            if (restart) { resume(); return; }
            world.setDifficulty(Difficulty.NORMAL);
            world.setGameRule(GameRules.MOB_GRIEFING, false);
            for (int x = 1; x <= 14; x++) for (int z = 1; z <= 14; z++)
                world.getBlockAt(x, 141, z).setType(Material.STONE, false);
            shared = plate(9, 8, true);
            reserved = plate(2, 3, true);
            check(reserved.serve(new ItemStack(Material.APPLE), BELL, null), "unassigned order reserved");
            var milk = CraftEngineItems.byId(NS + "beverage/milk").buildBukkitItem();
            actions.click(milk, block(9, 8), 1, 6, this::prepare);
        });
    }

    private void prepare() {
        check(shared.drink() != null && shared.serve(new ItemStack(Material.BREAD), null, null), "paired bread and milk");
        injured = spawn("reimu", 3, 6, null, true);
        check(food(injured).equals(new Snapshot(20, 20, 0)), "new companion starts fed");
        check(Bukkit.getMobGoals().getAllGoals(body(injured)).size() >= 9, "Paper goal adapter recognises both native meal goals");
        body(injured).setHealth(18);
        starving = spawn("reimu", 2, 2, new Snapshot(0, 0, 0), true);
        body(starving).setHealth(11);
        snacker = spawn("reimu", 6, 7, new Snapshot(9, 1, 1.25f), true);
        var contents = inventory(snacker);
        contents[0] = new ItemStack(Material.CARROT);
        contents[22] = new ItemStack(Material.APPLE);
        contents[23] = new ItemStack(Material.BREAD, 2);
        service.storeInventory(snacker, owner, contents);
        ordinary = spawn("reimu", 5, 3, new Snapshot(16, 2, 0), true);
        yuyuko = spawn("yuyuko", 7, 3, new Snapshot(16, 2, 0), true);
        swapped = spawn("reimu", 9, 3, new Snapshot(8, 0, 0), true);
        for (var id : List.of(ordinary, yuyuko, swapped)) place(id, 3, Material.APPLE);
        held = spawn("reimu", 13, 10, new Snapshot(7, 0, 0), true);
        place(held, 18, Material.APPLE);
        body(held).addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, 35, 2));
        first = spawn("reimu", 9, 7, new Snapshot(8, 1, 0), true);
        second = spawn("reimu", 9, 9, new Snapshot(8, 1, 0), true);
        module.interaction().openInventory(player, snacker);
        tooltip(9, 1);
        checks.next(24, this::duringMeal);
    }

    private void duringMeal() {
        check(body(injured).getHealth() == 19 && food(injured).saturation() == 19, "20 injured ticks consume one saturation");
        check(body(starving).getHealth() == 10 && reserved.dish() != null, "starvation damage to half health");
        check(Math.abs(food(held).exhaustion() - .2f) < .001, "amplifier two sampled after twenty ticks");
        check(food(snacker).food() == 9 && inventory(snacker)[23].getAmount() == 2, "no early hand debit");
        place(swapped, 3, Material.DIAMOND);
        checks.next(55, this::afterMeal);
    }

    private void afterMeal() {
        var hand = inventory(snacker);
        check(food(snacker).equals(new Snapshot(14, 7, 1.25f)) && hand[23].getAmount() == 1
                && hand[22].getType() == Material.APPLE && hand[0].getType() == Material.CARROT,
                "reverse slot order and rounded saturation " + food(snacker));
        check(player.getOpenInventory().getTopInventory().getItem(23).equals(hand[23])
                && body(snacker).getEquipment().getItemInOffHand().equals(hand[23]), "open window and equipment refreshed");
        tooltip(14, 7);
        check(food(ordinary).food() == 16 && !inventory(ordinary)[3].isEmpty()
                && food(yuyuko).food() == 20 && inventory(yuyuko)[3].isEmpty(), "only Yuyuko snacks above threshold");
        check(food(swapped).food() == 8 && inventory(swapped)[3].getType() == Material.DIAMOND,
                "replacement during chewing untouched");
        check(food(held).food() == 7 && inventory(held)[18].getType() == Material.APPLE
                && body(held).getLocation().distanceSquared(center(13, 10)) < .01, "armour skipped and stay forbids navigation");
        check(shared.dish() != null && food(first).food() == 8 && food(second).food() == 8, "mobGriefing off preserves serving");
        check(reserved.isUnassignedDish(BELL) && food(starving).food() == 0, "no stealing from restaurant");
        check(body(injured).getHealth() == 20 && food(injured).saturation() == 18, "ten tick second heal");
        world.setGameRule(GameRules.MOB_GRIEFING, true);
        checks.click(24, ClickType.RIGHT);
        checks.next(8, this::working);
    }

    private void working() {
        var work = player.getOpenInventory().getTopInventory();
        check(NPCWorkMode.values().length == 12 && work.getItem(10).getType() == Material.CAMPFIRE
                && work.getItem(11).getType() == Material.CAKE && work.getItem(12).getType() == Material.HONEY_BOTTLE
                && work.getItem(13).getType() == Material.CAMPFIRE, "source modes and settings do not overlap");
        checks.click(11, ClickType.LEFT);
        check(!module.ai().inspectWork(snacker).working(), "unavailable work cannot activate");
        player.closeInventory();
        check(shared.dish() == null && shared.drink() != null && food(first).food() + food(second).food() == 21
                && Math.max(food(first).food(), food(second).food()) == 13, "one plate winner and milk preserved "
                + food(first) + " / " + food(second));
        check(reserved.isUnassignedDish(BELL) && body(starving).getHealth() == 10, "protected despite griefing on");
        place(swapped, 2, Material.BREAD);
        var soup = CraftEngineItems.byId(NS + "cuisine/seafood_miso_soup").buildBukkitItem();
        var target = plate(8, 13, true);
        check(target.serve(soup, null, null), "custom food served");
        walker = spawn("reimu", 2, 13, new Snapshot(6, 1, 0), false);
        watchWalk(target, soup, 0);
    }

    private void watchWalk(PlateController target, ItemStack soup, int ticks) {
        var npc = body(walker);
        var path = npc.getPathfinder().getCurrentPath();
        route.add(ticks + "t x=" + Math.round(100 * npc.getX()) / 100.0 + (npc.isOnGround() ? " ground" : " air")
                + (path == null ? " idle" : " path=" + path.getNextPointIndex() + "/" + path.getPoints().size()
                + " end=" + path.getFinalPoint()));
        // A fresh carrier can first request its path before it is grounded. Include one
        // native 100-tick path retry, the six-block walk and the entire 40-tick meal.
        if (target.dish() == null || ticks >= 220) {
            afterWalk(target, soup);
        } else checks.next(20, () -> watchWalk(target, soup, ticks + 20));
    }

    private void afterWalk(PlateController target, ItemStack soup) {
        var component = soup.getData(DataComponentTypes.FOOD);
        check(target.dish() == null && body(walker).getLocation().distanceSquared(center(8, 13)) < 4
                && food(walker).food() == Math.min(20, 6 + component.nutrition()),
                "free NPC navigates to food " + body(walker).getLocation() + " " + food(walker) + " " + route);
        check(inventory(swapped)[2].isEmpty() && inventory(swapped)[3].getType() == Material.DIAMOND
                && food(swapped).food() == 13, "new food invalidates empty inventory search");
        check(body(starving).getHealth() == 10 && reserved.isUnassignedDish(BELL), "no excess damage or reserved meal loss");
        body(ordinary).setHealth(0);
        check(archive != null && service.isArchive(archive)
                && archive.getPersistentDataContainer().get(Ids.namespacedKey("npc/nutrition"), PersistentDataType.INTEGER) == 16
                && archive.getPersistentDataContainer().get(Ids.namespacedKey("npc/saturation"), PersistentDataType.INTEGER) == 2
                && service.inspectArchive(archive).inventory()[3].getType() == Material.APPLE, "archive captures nutrition and food");
        var drops = SmokeProbe.archivesFor(world, ordinary);
        check(drops.size() == 1 && archive.equals(drops.getFirst().getItemStack()), "one matching appetite archive drop");
        drops.getFirst().setPickupDelay(32767);
        try { Files.write(FIXTURE, List.of(snacker.toString(), ordinary.toString())); }
        catch (IOException e) { throw new UncheckedIOException(e); }
        created.remove(snacker);
        finish();
    }

    private void resume() {
        try {
            var ids = Files.readAllLines(FIXTURE);
            snacker = UUID.fromString(ids.getFirst());
            ordinary = UUID.fromString(ids.getLast());
        }
        catch (IOException e) { throw new UncheckedIOException(e); }
        created.add(snacker);
        var drops = SmokeProbe.archivesFor(world, ordinary);
        check(drops.size() == 1 && drops.getFirst().getItemStack().getAmount() == 1
                && drops.getFirst().getItemStack().getPersistentDataContainer()
                .get(Ids.namespacedKey("npc/nutrition"), PersistentDataType.INTEGER) == 16
                && service.inspectArchive(drops.getFirst().getItemStack()).inventory()[3].getType() == Material.APPLE,
                "companion archive retained beside the independent restart fixture");
        drops.getFirst().remove();
        check(food(snacker).equals(new Snapshot(14, 7, 1.25f)) && inventory(snacker)[23].getAmount() == 1,
                "nutrition, saturation, fractional exhaustion and remaining bread survive restart");
        check(plate(2, 3, false).isUnassignedDish(BELL) && plate(9, 8, false).dish() == null
                && plate(9, 8, false).drink() != null, "loaded index restores reservations and paired cup only");
        module.interaction().openInventory(player, snacker);
        tooltip(14, 7);
        player.closeInventory();
        finish();
    }

    private void finish() {
        List<UUID> avatars = new ArrayList<>();
        for (var id : created) {
            var entity = Bukkit.getEntity(id);
            if (entity != null && !entity.isDead()) {
                avatars.add(service.inspect(id).avatarId());
                entity.remove();
            }
        }
        world.setGameRule(GameRules.MOB_GRIEFING, griefing);
        world.setDifficulty(difficulty);
        HandlerList.unregisterAll(this);
        checks.next(2, () -> {
            check(created.stream().noneMatch(service.loadedIds()::contains), "removed carriers released");
            check(avatars.stream().allMatch(id -> Bukkit.getEntity(id) == null), "no orphaned mannequins");
            done.run();
        });
    }

    private void tooltip(int food, int saturation) {
        var lore = player.getOpenInventory().getTopInventory().getItem(24).getItemMeta().lore();
        check(lore != null && lore.size() == 4 && lore.get(1).toString().contains(food + " / 20.0")
                && lore.get(2).toString().contains(saturation + " / 20.0")
                && lore.get(0) instanceof TranslatableComponent title && title.key().equals("gui.npc.info.food"),
                "nutrition tooltip " + food + " / " + saturation);
    }

    private Block block(int x, int z) { return world.getBlockAt(x, 142, z); }
    private Location center(int x, int z) { return block(x, z).getLocation().add(.5, 0, .5); }

    private PlateController plate(int x, int z, boolean create) {
        var at = block(x, z);
        if (create) check(CraftEngineBlocks.place(at.getLocation(), Ids.key("plate"), false), "place " + x + "," + z);
        var plate = PlateModule.controllerAt(at);
        check(plate != null && plate.available() && plate == PlateModule.loadedAt(world, BlockPos.asLong(x, 142, z)),
                "loaded plate " + x + "," + z);
        return plate;
    }

    private UUID spawn(String role, int x, int z, Snapshot saved, boolean stay) {
        seed = saved;
        UUID id;
        try { id = service.spawnRole(NS + role, center(x, z)); }
        finally { seed = null; }
        created.add(id);
        if (stay) {
            check(service.recruit(id, owner), "recruit " + x + "," + z);
            service.stay(id, owner);
        }
        if (saved != null) check(saved.equals(food(id)), "restore initial values " + x + "," + z);
        return id;
    }

    private void place(UUID id, int slot, Material type) {
        var items = inventory(id);
        items[slot] = new ItemStack(type);
        service.storeInventory(id, owner, items);
    }

    private Wolf body(UUID id) { return (Wolf) Bukkit.getEntity(id); }
    private Snapshot food(UUID id) { return module.ai().inspectNutrition(id); }
    private ItemStack[] inventory(UUID id) { return service.getInventory(id, owner); }
    private void check(boolean ok, String message) { checks.check(ok, "Appetite " + message); }

    @EventHandler(ignoreCancelled = true)
    public void initialize(CreatureSpawnEvent event) {
        if (seed == null || !(event.getEntity() instanceof Wolf wolf) || !service.isNPC(wolf)) return;
        var pdc = wolf.getPersistentDataContainer();
        pdc.set(Ids.namespacedKey("npc/nutrition"), PersistentDataType.INTEGER, seed.food());
        pdc.set(Ids.namespacedKey("npc/saturation"), PersistentDataType.INTEGER, seed.saturation());
        pdc.set(Ids.namespacedKey("npc/exhaustion"), PersistentDataType.FLOAT, seed.exhaustion());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void death(EntityDeathEvent event) {
        if (event.getEntity().getUniqueId().equals(ordinary))
            archive = event.getDrops().stream().filter(service::isArchive).findFirst().orElse(null);
    }
}

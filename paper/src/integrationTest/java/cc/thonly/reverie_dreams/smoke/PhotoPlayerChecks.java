package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.util.Ids;
import net.kyori.adventure.text.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Cow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule.id;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.damage;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;
import static io.papermc.paper.datacomponent.DataComponentTypes.DAMAGE;
import static io.papermc.paper.datacomponent.DataComponentTypes.MAX_DAMAGE;
import static io.papermc.paper.datacomponent.DataComponentTypes.REPAIRABLE;
import static org.bukkit.persistence.PersistentDataType.BYTE_ARRAY;
import static org.bukkit.persistence.PersistentDataType.INTEGER;

final class PhotoPlayerChecks implements Listener {
    private static final String PHONE = "himekaidou_hatates_phone";
    private static final NamespacedKey FOV = Ids.namespacedKey("fov");
    private static final NamespacedKey FIRST = Ids.namespacedKey("test_photo");
    private static final NamespacedKey PIXELS = Ids.namespacedKey("test_pixels");
    private static final Component TITLE = Component.text("The red post");
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ProbeActions actions;
    private final PlayerInventory inventory;
    private final boolean restart;
    private final Runnable complete;
    private final World world;
    private final Location base;
    private boolean cancel;
    private String interaction;
    private String incoming;
    private int width;
    private ItemStack first;
    private ItemStack second;
    private Player guest;
    private Cow target;
    private Cow far;
    private Wolf pet;
    private UUID own, ally, hostile, orphan, outside, enemyPlayer;

    PhotoPlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.actions = new ProbeActions(tests, player, restart);
        this.inventory = player.getInventory();
        this.restart = restart;
        this.complete = complete;
        this.world = player.getWorld();
        this.base = new Location(world, 7.5, 210, 6.5, 0, 0);
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    void start() {
        if (restart) {
            inventory.setHeldItemSlot(8);
            tests.next(4, this::restore);
            return;
        }
        inventory.setHeldItemSlot(0);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
            world.getBlockAt(x, 209, z).setType(Material.STONE, false);
        for (int y = 210; y < 218; y++) {
            for (int x = 0; x < 16; x++) world.getBlockAt(x, y, 15).setType(Material.BLUE_CONCRETE, false);
            world.getBlockAt(7, y, 13).setType(Material.RED_CONCRETE, false);
        }
        check(player.teleport(base), "test platform");
        var camera = item("tengu_camera");
        var phone = item(PHONE);
        var album = item("photo_album");
        for (var tool : List.of(camera, phone))
            check(tool.getMaxStackSize() == 1 && tool.getData(MAX_DAMAGE) == 250 && damage(tool) == 0
                    && tool.hasData(REPAIRABLE), "durable iron repairable " + id(tool));
        check(album.getMaxStackSize() == 1 && !CraftItemStack.asNMSCopy(album).getItem().canFitInsideContainerItems(),
                "native non-nesting album");
        tests.next(5, () -> actions.use(camera, 8, this::film));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void cancelOnce(PlayerInteractEvent event) {
        if (event.getPlayer() == player) incoming = event.useInteractedBlock() + "/" + event.useItemInHand();
        if (cancel && event.getPlayer() == player && event.getAction().isRightClick()) {
            cancel = false;
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void observe(PlayerInteractEvent event) {
        if (event.getPlayer() == player && event.getAction().isRightClick())
            interaction = event.getAction() + "/" + event.getHand() + "/" + event.useItemInHand();
    }

    private void film() {
        check(maps().isEmpty() && !player.getPersistentDataContainer().has(Ids.namespacedKey("taking_photo")),
                "survival requires blank film");
        inventory.setItem(4, item("empty_photo").asQuantity(2));
        cancel = true;
        actions.use(null, 9, () -> {
            check(!cancel && maps().isEmpty() && !player.getPersistentDataContainer().has(Ids.namespacedKey("taking_photo")),
                    "cancelled shutter has no effect");
            fill();
            actions.use(null, 8, () -> {
                inventory.remove(Material.COBBLESTONE);
                check(maps().isEmpty() && !player.getPersistentDataContainer().has(Ids.namespacedKey("taking_photo")),
                        "full inventory rejected before allocating a map");
                check(id(inventory.getItem(4)).equals("reverie_dreams:empty_photo")
                        && inventory.getItem(4).getAmount() == 2 && !player.hasCooldown(held()),
                        "two CE blanks available");
                actions.click(null, world.getBlockAt(7, 209, 8), 1, 5, () -> awaitPrint(100, this::focus));
            });
        });
    }

    private void awaitPrint(int left, Runnable next) {
        if (!maps().isEmpty()) {
            check(maps().size() == 1, "one print per shot");
            next.run();
            return;
        }
        if (left == 0) check(false, "map missing after 100 ticks");
        tests.next(2, () -> awaitPrint(left - 2, next));
    }

    private void focus() {
        first = maps().getFirst().clone();
        inventory.remove(Material.FILLED_MAP);
        first.editMeta(meta -> meta.displayName(TITLE));
        width = verifyPixels(first);
        check(inventory.getItem(4).getAmount() == 2 && damage(held()) == 0 && !player.hasCooldown(held()),
                "two blanks retained, no wear or cooldown");
        actions.input("sneak", 3, () -> actions.use(null, 4, () -> {
            check(fov(held()) == 76, "75 to 76");
            var camera = held();
            camera.editPersistentDataContainer(p -> p.set(FOV, INTEGER, 109));
            actions.use(camera, 4, () -> actions.use(null, 4, () -> {
                check(fov(held()) == 110, "110 clamps");
                actions.input("stand", 3, this::creative);
            }));
        }));
    }

    private void creative() {
        player.setGameMode(GameMode.CREATIVE);
        inventory.setItem(4, null);
        inventory.setItemInOffHand(held().clone());
        inventory.setItemInMainHand(null);
        actions.useOffHand(5, () -> awaitPrint(100, this::album));
    }

    private void album() {
        second = maps().getFirst().clone();
        inventory.remove(Material.FILLED_MAP);
        int zoom = verifyPixels(second);
        check(zoom > width * 1.5 && number(first) != number(second),
                "creative off-hand 110 zoom " + width + " to " + zoom);
        inventory.setItem(7, inventory.getItemInOffHand());
        inventory.setItemInOffHand(first.asQuantity(2));
        actions.use(item("photo_album"), 4, () -> {
            check(photos(held()).equals(List.of(first)) && first.equals(inventory.getItemInOffHand()),
                    "creative still splits one named map");
            player.setGameMode(GameMode.SURVIVAL);
            inventory.setItemInMainHand(second);
            var album = item("photo_album");
            inventory.setItemInOffHand(album);
            actions.useOffHand(4, this::offhand);
        });
    }

    private void offhand() {
        check(held().isEmpty() && photos(inventory.getItemInOffHand()).equals(List.of(second)),
                "off-hand album takes main-hand photo");
        inventory.setItemInMainHand(inventory.getItemInOffHand());
        inventory.setItemInOffHand(first);
        actions.use(null, 4, () -> {
            check(inventory.getItemInOffHand().isEmpty() && photos(held()).equals(List.of(second, first)),
                    "append and clear other hand");
            actions.click(null, world.getBlockAt(7, 209, 8), 1, 5, () -> {
                check(world.getBlockAt(7, 210, 8).isEmpty() && photos(held()).equals(List.of(first, second)),
                        "rotate on block without placing carrier " + world.getBlockAt(7, 210, 8).getType()
                                + " ids=" + photos(held()).stream().map(this::number).toList());
                actions.input("sneak", 3, this::full);
            });
        });
    }

    private void full() {
        fill();
        actions.use(null, 4, () -> {
            check(photos(held()).equals(List.of(first, second)) && maps().isEmpty(), "full inventory preserves FIFO");
            inventory.remove(Material.COBBLESTONE);
            actions.use(null, 4, () -> {
                check(photos(held()).equals(List.of(second)) && maps().equals(List.of(first)), "withdraw exact first print");
                inventory.remove(Material.FILLED_MAP);
                actions.input("stand", 3, this::capacity);
            });
        });
    }

    private void capacity() {
        var contents = new ArrayList<net.minecraft.world.item.ItemStack>();
        contents.add(CraftItemStack.asNMSCopy(second));
        for (int i = 1; i < 26; i++) contents.add(CraftItemStack.asNMSCopy(first));
        var album = CraftItemStack.asNMSCopy(held());
        album.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
        inventory.setItemInOffHand(first);
        actions.use(CraftItemStack.asBukkitCopy(album), 4, () -> {
            check(photos(held()).size() == 27 && inventory.getItemInOffHand().isEmpty(), "last slot accepted");
            inventory.setItemInOffHand(second);
            actions.use(null, 4, () -> {
                var stored = photos(held());
                check(stored.size() == 27 && stored.getFirst().equals(first) && stored.getLast().equals(second)
                        && second.equals(inventory.getItemInOffHand()), "full album rotates and preserves offered photo");
                inventory.setItem(8, held().clone());
                inventory.setItemInMainHand(null);
                inventory.setItemInOffHand(null);
                var data = player.getPersistentDataContainer();
                data.set(FIRST, INTEGER, number(first));
                data.set(PIXELS, BYTE_ARRAY, map(first).colors.clone());
                flash();
            });
        });
    }

    private void flash() {
        guest = Bukkit.getPlayerExact("RDGuest");
        check(guest != null && guest.getAddress().getAddress().isLoopbackAddress()
                && guest.teleport(base.clone().add(4, 0, 0)), "second loopback player");
        target = cow(15, 15);
        far = cow(17, 0);
        pet = world.spawn(base.clone().add(-3, 0, 2), Wolf.class, wolf -> {
            wolf.setOwner(player);
            wolf.setAI(false);
        });
        own = projectile(player, 2);
        hostile = projectile(target, 4);
        orphan = projectile(null, 6);
        ally = projectile(pet, 8);
        outside = projectile(target, 18);
        enemyPlayer = projectile(guest, 10);
        var phone = item(PHONE);
        cancel = true;
        actions.use(phone, 4, () -> {
            check(!cancel && damage(held()) == 0 && !player.hasCooldown(held()) && live(hostile)
                    && !target.hasPotionEffect(PotionEffectType.GLOWING), "cancelled flash is atomic");
            actions.use(null, 3, this::effects);
        });
    }

    private Cow cow(int x, int z) {
        return world.spawn(base.clone().add(x, 0, z), Cow.class, body -> {
            body.setAI(false);
            body.setGravity(false);
        });
    }

    private UUID projectile(LivingEntity owner, int x) {
        var service = DanmakuModule.service();
        var bullet = service.rules().create("amulet", "red");
        var spec = new DanmakuService.LaunchSpec(service.rules().properties(bullet).withDamage(0), .001f, 0, 0, false);
        var key = service.launchOne(owner, bullet, base.clone().add(x, 6, -3), 0, 0, spec);
        check(key != null, "projectile marker " + x);
        return key;
    }

    private boolean live(UUID key) {
        return DanmakuModule.service().snapshots().stream().anyMatch(shot -> shot.id().equals(key));
    }

    private void effects() {
        effect(player, PotionEffectType.BLINDNESS, 15, 0);
        effect(player, PotionEffectType.NIGHT_VISION, 60, 0);
        effect(target, PotionEffectType.BLINDNESS, 60, 0);
        effect(target, PotionEffectType.GLOWING, 100, 1);
        effect(guest, PotionEffectType.BLINDNESS, 20, 0);
        effect(guest, PotionEffectType.GLOWING, 100, 1);
        check(!player.hasPotionEffect(PotionEffectType.GLOWING) && !pet.hasPotionEffect(PotionEffectType.GLOWING)
                && !far.hasPotionEffect(PotionEffectType.GLOWING), "own pet and outside target unaffected");
        check(!live(hostile) && !live(enemyPlayer) && live(own) && live(ally) && live(orphan) && live(outside),
                "only hostile owner in box cleared");
        for (var shot : List.of(own, ally, orphan, outside)) DanmakuModule.service().cancel(shot);
        int cd = player.getCooldown(held());
        check(cd >= 110 && cd <= 120 && damage(held()) == 1, "120 cooldown remaining=" + cd + ", wear one");
        actions.use(null, 4, () -> {
            check(damage(held()) == 1 && player.getCooldown(held()) < cd, "cooldown rejects repeat flash");
            tests.next(player.getCooldown(held()) + 2, this::teammate);
        });
    }

    private void effect(LivingEntity entity, PotionEffectType type, int duration, int amplifier) {
        var active = entity.getPotionEffect(type);
        check(active != null && active.getDuration() >= duration - 9 && active.getDuration() <= duration
                && active.getAmplifier() == amplifier && !active.hasParticles(),
                entity.getType() + " " + type.getKey() + " duration " + (active == null ? "-" : active.getDuration()));
    }

    private void teammate() {
        var team = Bukkit.getScoreboardManager().getMainScoreboard().registerNewTeam("photo_allies");
        team.addEntry(player.getName());
        team.addEntry(guest.getName());
        team.setAllowFriendlyFire(true);
        var shot = projectile(guest, 5);
        var phone = held();
        phone.setData(DAMAGE, 249);
        inventory.setItemInOffHand(phone);
        inventory.setItemInMainHand(null);
        actions.useOffHand(4, () -> {
            var used = inventory.getItemInOffHand();
            check(id(used).equals("reverie_dreams:" + PHONE) && damage(used) == 249 && player.hasCooldown(used),
                    "survival off-hand native wear retains last durability");
            check(live(shot) && !guest.hasPotionEffect(PotionEffectType.GLOWING)
                    && target.hasPotionEffect(PotionEffectType.GLOWING), "teammate and their shot exempt");
            DanmakuModule.service().cancel(shot);
            team.unregister();
            player.setCooldown(used, 0);
            player.setGameMode(GameMode.CREATIVE);
            inventory.setItemInOffHand(null);
            actions.use(item(PHONE), 4, this::save);
        });
    }

    private void save() {
        check(damage(held()) == 0 && player.hasCooldown(held()), "creative still gets cooldown without wear");
        target.remove();
        far.remove();
        pet.remove();
        player.setGameMode(GameMode.SURVIVAL);
        inventory.setItemInMainHand(null);
        check(inventory.getChestplate() != null && inventory.getChestplate().getType() == Material.ELYTRA
                && number(photos(inventory.getItem(8)).getFirst()) == number(first), "album in slot 8 for restart");
        finish();
    }

    private void restore() {
        var data = player.getPersistentDataContainer();
        var stored = photos(held());
        check(stored.size() == 27 && fov(inventory.getItem(7)) == 110, "capacity and lens setting survive restart");
        var top = stored.getFirst();
        check(number(top) == data.get(FIRST, INTEGER) && number(top) != number(stored.getLast())
                && TITLE.equals(top.getItemMeta().displayName()), "order, original ID and name restored");
        var map = map(top);
        check(map.locked && Arrays.equals(map.colors, data.get(PIXELS, BYTE_ARRAY)),
                "all 16384 locked pixels persisted on map " + number(top));
        actions.input("sneak", 3, () -> actions.use(null, 4, () -> {
            check(photos(held()).size() == 26 && maps().equals(List.of(top)), "post-restart withdrawal once");
            actions.input("stand", 3, this::finish);
        }));
    }

    private void finish() {
        HandlerList.unregisterAll(this);
        complete.run();
    }

    private int verifyPixels(ItemStack photo) {
        var map = map(photo);
        var red = MapColor.COLOR_RED.getPackedId(MapColor.Brightness.NORMAL);
        var blue = MapColor.COLOR_BLUE.getPackedId(MapColor.Brightness.NORMAL);
        int start = 64 * 128;
        int redPixels = 0;
        for (int i = start; i < start + 128; i++) if (map.colors[i] == red) redPixels++;
        check(map.locked && map.colors.length == 16384 && map.colors[start + 64] == red
                        && map.colors[start + 12] == blue && map.colors[start + 115] == blue,
                "locked " + number(photo) + " foreground spans " + redPixels + " pixels, center="
                        + Byte.toUnsignedInt(map.colors[start + 64]) + " left=" + Byte.toUnsignedInt(map.colors[start + 12]));
        return redPixels;
    }

    private int number(ItemStack photo) {
        return CraftItemStack.asNMSCopy(photo).get(DataComponents.MAP_ID).id();
    }

    private MapItemSavedData map(ItemStack photo) {
        var key = CraftItemStack.asNMSCopy(photo).get(DataComponents.MAP_ID);
        return ((CraftPlayer) player).getHandle().level().getMapData(key);
    }

    private void fill() {
        while (inventory.firstEmpty() >= 0) inventory.setItem(inventory.firstEmpty(), new ItemStack(Material.COBBLESTONE, 64));
    }

    private int fov(ItemStack camera) {
        return camera.getPersistentDataContainer().getOrDefault(FOV, INTEGER, -1);
    }

    private ItemStack held() { return inventory.getItemInMainHand(); }

    private List<ItemStack> photos(ItemStack album) {
        return CraftItemStack.asNMSCopy(album).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                .nonEmptyItemCopyStream().map(CraftItemStack::asBukkitCopy).toList();
    }

    private List<ItemStack> maps() {
        return Arrays.stream(inventory.getStorageContents())
                .filter(stack -> stack != null && stack.getType() == Material.FILLED_MAP).toList();
    }

    private void check(boolean ok, String note) {
        if (!ok) note += " [held=" + id(held()) + ",other=" + id(inventory.getItemInOffHand())
                + ",sneak=" + player.isSneaking() + ",maps=" + maps().size() + ",free=" + inventory.firstEmpty()
                + ",fov=" + fov(held()) + ",cancel=" + cancel + ",from=" + incoming + ",last=" + interaction
                + ",shutter=" + player.getPersistentDataContainer().has(Ids.namespacedKey("taking_photo"))
                + ",film=" + id(inventory.getItem(4)) + ",cd=" + player.getCooldown(held()) + "]";
        tests.check(ok, "Photo " + note);
    }
}

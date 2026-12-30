package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.item.prop.BadAppleItemBehaviour;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;

import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;

final class BadApplePlayerChecks implements Listener {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ProbeActions actions;
    private final PlayerInventory inventory;
    private final boolean restart;
    private final Runnable complete;
    private final BadAppleItemBehaviour playback = ReverieDreamsPlugin.getMod().getBadApple();
    private final ItemStack apple = item("bad_apple");
    private Player guest;
    private boolean reject = true;
    private int attempts;

    BadApplePlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.actions = new ProbeActions(tests, player, restart);
        inventory = player.getInventory();
        this.restart = restart;
        this.complete = complete;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void consume(PlayerItemConsumeEvent event) {
        if (event.getPlayer() != player || !apple.isSimilar(event.getItem())) return;
        attempts++;
        if (reject) event.setCancelled(true);
    }

    void start() {
        check(playback.canStart(player) && !playback.playing(player), "decoded, no stale playback");
        check(apple.getMaxStackSize() == 16 && "EPIC".equals(String.valueOf(apple.getData(DataComponentTypes.RARITY))),
                "16-stack epic food");
        var food = apple.getData(DataComponentTypes.FOOD);
        check(food != null && food.nutrition() == 4 && food.saturation() == 9.6f && food.canAlwaysEat(),
                "golden apple nutrition");
        if (restart) {
            check(apple.equals(inventory.getItem(8)), "remaining apple still present after disconnect");
            finish();
            return;
        }
        inventory.setHeldItemSlot(0);
        guest = Bukkit.getPlayerExact("RDGuest");
        check(guest != null && guest.getAddress().getAddress().isLoopbackAddress(), "two loopback players");
        var world = player.getWorld();
        for (int x = 5; x <= 10; x++) for (int z = 5; z <= 8; z++)
            world.getBlockAt(x, 209, z).setType(Material.STONE, false);
        check(player.teleport(new Location(world, 6.5, 210, 6.5)) &&
                guest.teleport(new Location(world, 8.5, 210, 6.5)), "within range of supporting block sound");
        guest.setGameMode(GameMode.SURVIVAL);
        player.setFoodLevel(20);
        player.setSaturation(0);
        tests.next(6, () -> actions.use(apple.asQuantity(2), 38, this::cancelled));
    }

    private void cancelled() {
        check(attempts == 1 && !playback.playing(player) && held().getAmount() == 2 && !player.hasCooldown(apple),
                "cancelled consume leaves stack and cooldown untouched");
        reject = false;
        actions.use(null, 36, this::started);
    }

    private void started() {
        int cooldown = player.getCooldown(apple);
        check(attempts == 2 && playback.playing(player) && !playback.canStart(player) && held().equals(apple)
                && !playback.playing(guest), "one apple consumed at full hunger, delay already reserved");
        check(cooldown > 0 && cooldown <= 15 && !player.hasCooldown(Material.PAPER), "dedicated cooldown " + cooldown);
        check(player.getSaturation() > 9 && !player.hasPotionEffect(PotionEffectType.REGENERATION)
                && !player.hasPotionEffect(PotionEffectType.ABSORPTION), "no golden apple potion effects");
        tests.next(17, () -> actions.use(null, 36, this::repeat));
    }

    private void repeat() {
        check(!player.hasCooldown(apple) && playback.playing(player) && attempts == 2 && held().equals(apple),
                "playing blocks a second full use after cooldown");
        guest.getInventory().setItemInMainHand(apple.clone());
        actions.guestUse(guest, 53, this::both);
    }

    private void both() {
        check(playback.playing(player) && playback.playing(guest) && guest.getInventory().getItemInMainHand().isEmpty(),
                "independent concurrent playbacks");
        actions.stopVideo(false, true, 4, () -> {
            check(playback.playing(player) && playback.playing(guest), "other uid cannot stop either viewer");
            actions.stopVideo(false, false, 4, () -> {
                check(playback.canStart(player) && playback.playing(guest), "return affects only the sender");
                actions.stopVideo(true, false, 4, this::offhand);
            });
        });
    }

    private void offhand() {
        check(playback.canStart(guest), "guest return");
        inventory.setItem(8, held());
        inventory.setItemInMainHand(null);
        inventory.setItemInOffHand(apple.clone());
        player.setGameMode(GameMode.CREATIVE);
        actions.useOffHand(37, () -> {
            check(playback.playing(player) && player.hasCooldown(apple) && inventory.getItemInOffHand().equals(apple),
                    "creative offhand starts and cools without consuming");
            inventory.setItemInOffHand(null);
            player.setGameMode(GameMode.SURVIVAL);
            tests.next(18, this::finish);
        });
    }

    private ItemStack held() { return inventory.getItemInMainHand(); }

    private void finish() {
        HandlerList.unregisterAll(this);
        complete.run();
    }

    private void check(boolean passed, String message) {
        if (!passed) message += " [attempts=" + attempts + ",held=" + held().getAmount()
                + ",cooldown=" + player.getCooldown(apple) + ",playing=" + playback.playing(player)
                + ",guest=" + (guest != null && playback.playing(guest)) + ",saturation=" + player.getSaturation() + "]";
        tests.check(passed, "Bad Apple " + message);
    }
}

package cc.thonly.reverie_dreams.paper.food;

import cc.thonly.reverie_dreams.paper.util.Ids;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Ticks with the player, not wall time. A successful rescue precedes the vanilla totem check. */
final class KanjuProtection implements Listener {
    private static final NamespacedKey WORLD = Ids.namespacedKey("kanju_world");
    private static final NamespacedKey POINT = Ids.namespacedKey("kanju_point");
    private static final NamespacedKey TICKS = Ids.namespacedKey("kanju_ticks");
    private final Set<UUID> active = new HashSet<>();
    private final JavaPlugin plugin;

    KanjuProtection(JavaPlugin plugin) { this.plugin = plugin; }

    void enable() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        for (var player : Bukkit.getOnlinePlayers()) restore(player);
    }

    void disable() {
        HandlerList.unregisterAll(this);
        active.clear();
    }

    private void restore(Player player) {
        int ticks = remaining(player);
        if (ticks > 0 && ticks <= KanjuPotion.DURATION) active.add(player.getUniqueId());
    }

    private static int remaining(Player player) {
        return player.getPersistentDataContainer().getOrDefault(TICKS, PersistentDataType.INTEGER, 0);
    }

    private static void erase(Player player) {
        var data = player.getPersistentDataContainer();
        data.remove(WORLD);
        data.remove(POINT);
        data.remove(TICKS);
    }

    void tick() {
        if (active.isEmpty()) return;
        var iterator = active.iterator();
        while (iterator.hasNext()) {
            var player = Bukkit.getPlayer(iterator.next());
            if (player == null || !player.isOnline()) {
                iterator.remove();
                continue;
            }
            if (Bukkit.getServer().getServerTickManager().isFrozen(player)) continue;
            int left = remaining(player) - 1;
            if (left <= 0) {
                erase(player);
                iterator.remove();
            } else player.getPersistentDataContainer().set(TICKS, PersistentDataType.INTEGER, left);
        }
    }

    @EventHandler public void join(PlayerJoinEvent event) { restore(event.getPlayer()); }
    @EventHandler public void quit(PlayerQuitEvent event) { active.remove(event.getPlayer().getUniqueId()); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void drink(PlayerItemConsumeEvent event) {
        var player = event.getPlayer();
        if (KanjuPotion.isKanju(event.getItem())) {
            var at = player.getLocation();
            var data = player.getPersistentDataContainer();
            data.set(WORLD, PersistentDataType.STRING, player.getWorld().getKey().toString());
            data.set(POINT, PersistentDataType.INTEGER_ARRAY, new int[]{at.getBlockX(), at.getBlockY(), at.getBlockZ()});
            data.set(TICKS, PersistentDataType.INTEGER, KanjuPotion.DURATION);
            active.add(player.getUniqueId());
        } else if (event.getItem().getType() == Material.MILK_BUCKET) clear(player);
    }

    void clear(Player player) {
        if (active.remove(player.getUniqueId())) erase(player);
    }

    private Location anchor(Player player) {
        if (!active.contains(player.getUniqueId()) || remaining(player) <= 0) return null;
        var data = player.getPersistentDataContainer();
        var name = data.get(WORLD, PersistentDataType.STRING);
        var pos = data.get(POINT, PersistentDataType.INTEGER_ARRAY);
        if (name == null || pos == null || pos.length != 3) return null;
        var key = NamespacedKey.fromString(name);
        var world = key == null ? null : Bukkit.getWorld(key);
        if (world == null || pos[1] < world.getMinHeight() || pos[1] >= world.getMaxHeight()) return null;
        var at = new Location(world, pos[0] + .5, pos[1], pos[2] + .5, player.getYaw(), player.getPitch());
        return world.getWorldBorder().isInside(at) ? at : null;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void deferTotem(EntityResurrectEvent event) {
        // Paper consumes the totem and applies its effects after this event. Keep both hands intact.
        if (event.getEntity() instanceof Player player && anchor(player) != null) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void revive(PlayerDeathEvent event) {
        var player = event.getEntity();
        var at = anchor(player);
        if (at == null) return;
        event.setReviveHealth(player.getAttribute(Attribute.MAX_HEALTH).getValue());
        event.setCancelled(true);
        active.remove(player.getUniqueId());
        erase(player);
        // CraftBukkit restores health after the death event has returned.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || player.isDead()) return;
            player.teleport(at);
            var world = player.getWorld();
            var where = player.getLocation();
            world.playSound(where, Sound.ENTITY_PLAYER_HURT, SoundCategory.NEUTRAL, 1, 1);
            world.playSound(where, Sound.ENTITY_PLAYER_DEATH, SoundCategory.NEUTRAL, 1, 1);
            world.playSound(where, Sound.ITEM_TOTEM_USE, SoundCategory.NEUTRAL, 1, 1);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void death(PlayerDeathEvent event) {
        if (active.remove(event.getEntity().getUniqueId())) erase(event.getEntity());
    }
}

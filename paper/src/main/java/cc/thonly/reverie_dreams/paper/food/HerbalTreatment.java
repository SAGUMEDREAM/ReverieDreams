package cc.thonly.reverie_dreams.paper.food;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.kyori.adventure.text.Component;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityAirChangeEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Vanilla handles the entire 40-tick use, statistics and inventory exchange. Only successful finishes apply. */
final class HerbalTreatment implements Listener {
    private static final List<PotionEffectType> IMPAIRMENTS = List.of(PotionEffectType.BLINDNESS,
            PotionEffectType.DARKNESS, PotionEffectType.NAUSEA);
    private static final Map<HerbalMedicine, NamespacedKey> KEYS = new EnumMap<>(HerbalMedicine.class);
    private static final NamespacedKey OUR_LOCK = Ids.namespacedKey("medicine/locked_freezing");

    static {
        for (var kind : HerbalMedicine.values()) {
            if (kind.ticks() > 0) KEYS.put(kind, Ids.namespacedKey("medicine/" + kind.id().split(":")[1]));
        }
    }

    private final Set<UUID> active = new HashSet<>();

    void enable(JavaPlugin plugin) {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getOnlinePlayers().forEach(this::restore);
    }

    void disable() {
        HandlerList.unregisterAll(this);
        Bukkit.getOnlinePlayers().forEach(this::unlock);
        active.clear();
    }

    private static HerbalMedicine identify(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        var custom = CraftEngineItems.getCustomItemId(stack);
        return custom == null ? null : HerbalMedicine.fromId(custom.asString());
    }

    static int remaining(Player player, HerbalMedicine kind) {
        var key = KEYS.get(kind);
        if (key == null) return 0;
        var data = player.getPersistentDataContainer();
        if (!data.has(key, PersistentDataType.INTEGER)) return 0;
        int value = data.getOrDefault(key, PersistentDataType.INTEGER, 0);
        return value > 0 && value <= kind.ticks() ? value : 0;
    }

    private void restore(Player player) {
        if (remaining(player, HerbalMedicine.WARMING) > 0) warm(player);
        else unlock(player);
        if (KEYS.keySet().stream().anyMatch(kind -> remaining(player, kind) > 0)) active.add(player.getUniqueId());
    }

    private static void warm(Player player) {
        player.setFreezeTicks(0);
        if (!player.isFreezeTickingLocked()) {
            player.lockFreezeTicks(true);
            player.getPersistentDataContainer().set(OUR_LOCK, PersistentDataType.BOOLEAN, true);
        }
    }

    private void unlock(Player player) {
        var data = player.getPersistentDataContainer();
        if (!data.has(OUR_LOCK)) return;
        data.remove(OUR_LOCK);
        player.lockFreezeTicks(false);
    }

    void clear(Player player) {
        unlock(player);
        KEYS.values().forEach(player.getPersistentDataContainer()::remove);
        active.remove(player.getUniqueId());
    }

    @EventHandler public void join(PlayerJoinEvent event) { restore(event.getPlayer()); }
    @EventHandler public void quit(PlayerQuitEvent event) {
        unlock(event.getPlayer());
        active.remove(event.getPlayer().getUniqueId());
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void death(PlayerDeathEvent event) { clear(event.getEntity()); }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void totem(EntityResurrectEvent event) {
        if (event.getEntity() instanceof Player player) clear(player);
    }

    private boolean denied(Player player, HerbalMedicine medicine, boolean notify) {
        if (medicine != HerbalMedicine.SALVE && medicine != HerbalMedicine.CLARITY) return false;
        var max = player.getAttribute(Attribute.MAX_HEALTH);
        String reason = medicine.denial(max != null && player.getHealth() < max.getValue(),
                remaining(player, HerbalMedicine.SALVE) > 0, IMPAIRMENTS.stream().anyMatch(player::hasPotionEffect));
        if (reason != null && notify) player.sendActionBar(Component.translatable("message.reverie_dreams.medicine." + reason));
        return reason != null;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void use(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick() || event.useItemInHand() == Event.Result.DENY) return;
        var target = event.getClickedBlock();
        boolean notify = target == null || event.getPlayer().isSneaking() || !target.getType().isInteractable();
        if (denied(event.getPlayer(), identify(event.getItem()), notify)) event.setUseItemInHand(Event.Result.DENY);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void check(PlayerItemConsumeEvent event) {
        if (denied(event.getPlayer(), identify(event.getItem()), false)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void consume(PlayerItemConsumeEvent event) {
        var player = event.getPlayer();
        var item = event.getItem();
        var medicine = identify(item);
        if (medicine == null) {
            if (item.getType() == Material.MILK_BUCKET && !CraftEngineItems.isCustomItem(item)) clear(player);
            return;
        }
        if (denied(player, medicine, false)) return;
        switch (medicine) {
            case SALVE, DIVING -> { }
            case ANTIDOTE -> player.removePotionEffect(PotionEffectType.POISON);
            case CLARITY -> IMPAIRMENTS.forEach(player::removePotionEffect);
            case WARMING -> warm(player);
            case COOLING -> player.setFireTicks(0);
        }
        if (medicine.ticks() > 0) {
            player.getPersistentDataContainer().set(KEYS.get(medicine), PersistentDataType.INTEGER, medicine.ticks());
            active.add(player.getUniqueId());
        }
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_BUNDLE_INSERT, SoundCategory.PLAYERS, .7f, 1.1f);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void poison(EntityPotionEffectEvent event) {
        if (event.getNewEffect() != null && event.getModifiedType().equals(PotionEffectType.POISON)
                && event.getEntity() instanceof Player player && remaining(player, HerbalMedicine.ANTIDOTE) > 0) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void air(EntityAirChangeEvent event) {
        if (event.getEntity() instanceof Player player && player.isUnderWater()
                && HerbalMedicine.reserveAir(player.getTicksLived(), player.getRemainingAir(), event.getAmount())
                && remaining(player, HerbalMedicine.DIVING) > 0) {
            event.setCancelled(true);
        }
    }

    void tick() {
        if (active.isEmpty()) return;
        for (UUID id : List.copyOf(active)) {
            var player = Bukkit.getPlayer(id);
            if (player == null || !player.isOnline()) {
                active.remove(id);
                continue;
            }
            if (player.isDead() || Bukkit.getServer().getServerTickManager().isFrozen(player)) continue;
            boolean keep = false;
            for (var kind : KEYS.keySet()) {
                int ticks = remaining(player, kind);
                if (ticks == 0) continue;
                if (kind == HerbalMedicine.SALVE && HerbalMedicine.recovers(ticks)) player.heal(1);
                if (kind == HerbalMedicine.COOLING && player.getFireTicks() > 40) player.setFireTicks(40);
                if (kind == HerbalMedicine.WARMING && player.getFreezeTicks() > 0) player.setFreezeTicks(0);
                if (!player.isInvisible() && ThreadLocalRandom.current().nextInt(10) == 0) {
                    player.getWorld().spawnParticle(Particle.ENTITY_EFFECT, player.getLocation().add(0, 1, 0),
                            1, .25, .5, .25, .0, Color.fromRGB(kind.color()));
                }
                var data = player.getPersistentDataContainer();
                if (ticks == 1) {
                    data.remove(KEYS.get(kind));
                    if (kind == HerbalMedicine.WARMING) unlock(player);
                } else {
                    data.set(KEYS.get(kind), PersistentDataType.INTEGER, ticks - 1);
                    keep = true;
                }
            }
            if (!keep) active.remove(id);
        }
    }
}

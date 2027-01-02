package cc.thonly.reverie_dreams.paper.food;

import cc.thonly.reverie_dreams.paper.util.Ids;
import com.google.gson.JsonParser;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import org.bukkit.Material;
import org.bukkit.craftbukkit.entity.CraftLivingEntity;
import org.bukkit.craftbukkit.potion.CraftPotionEffectType;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Applies only effects/bonuses absent from the native CE consumable component. */
@SuppressWarnings("deprecation")
public final class FoodConsumptionModule implements Listener {
    public static final NamespacedKey FOOD_OVERRIDE = new NamespacedKey("reverie_dreams", "food_properties");
    public static final NamespacedKey DRINK_OVERRIDE = new NamespacedKey("reverie_dreams", "beverage_properties");
    private static final NamespacedKey ALCOHOL_PROTECTION = new NamespacedKey("reverie_dreams", "anti_alcohol_ticks");
    private static final NamespacedKey TIPSY_LEVEL = Ids.namespacedKey("tipsy_level");
    private static final NamespacedKey TIPSY_TICKS = Ids.namespacedKey("tipsy_ticks");
    private final JavaPlugin plugin;
    private final FoodRules rules;
    private final KanjuProtection kanju;
    private final HerbalTreatment herbs = new HerbalTreatment();
    private final Map<UUID, AlcoholState> alcohol = new HashMap<>();
    private BukkitTask ticker;

    public FoodConsumptionModule(JavaPlugin plugin) {
        this.plugin = plugin;
        this.kanju = new KanjuProtection(plugin);
        var resource = plugin.getResource("migration/food-domain.json");
        if (resource == null) throw new IllegalStateException("Missing food domain rules");
        try (var reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
            rules = new FoodRules(JsonParser.parseReader(reader).getAsJsonObject());
        } catch (Exception failure) {
            throw new IllegalStateException("Cannot load food domain rules", failure);
        }
    }

    public void enable() {
        kanju.enable();
        herbs.enable(plugin);
        Bukkit.getPluginManager().registerEvents(this, plugin);
        for (var world : Bukkit.getWorlds()) for (LivingEntity entity : world.getLivingEntities()) restore(entity);
        ticker = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            kanju.tick();
            herbs.tick();
            var iterator = alcohol.entrySet().iterator();
            while (iterator.hasNext()) {
                var entry = iterator.next();
                var entity = Bukkit.getEntity(entry.getKey());
                if (!(entity instanceof LivingEntity living) || !living.isValid()) {
                    iterator.remove();
                    continue;
                }
                if (!living.isTicking() || Bukkit.getServer().getServerTickManager().isFrozen(living)) continue;
                var next = entry.getValue().tick();
                if (next.equals(AlcoholState.EMPTY)) iterator.remove();
                else entry.setValue(next);
                // Keep persisted clocks in sync, including the tick one of the statuses expires.
                persist(living, next);
            }
        }, 1L, 1L);
    }

    public void disable() {
        herbs.disable();
        kanju.disable();
        if (ticker != null) ticker.cancel();
        alcohol.clear();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        ItemStack consumed = event.getItem().clone();
        UUID id = event.getPlayer().getUniqueId();
        // Let vanilla finish the base food components before applying property effects.
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null && player.isOnline() && !player.isDead()) apply(player, consumed);
        });
    }

    public FoodRules.Plan apply(LivingEntity entity, ItemStack consumed) {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Food effects require the owning server thread");
        var custom = CraftEngineItems.getCustomItemId(consumed);
        String id = custom == null ? consumed.getType().getKey().toString() : custom.asString();
        if (custom == null && consumed.getType() == Material.MILK_BUCKET) {
            clearCustom(entity);
            setAlcohol(entity, AlcoholState.EMPTY);
        }
        var before = alcoholState(entity);
        var plan = rules.plan(id, override(consumed, FOOD_OVERRIDE), override(consumed, DRINK_OVERRIDE),
                consumed.hasData(DataComponentTypes.FOOD), before.protectionTicks() > 0,
                ThreadLocalRandom.current());
        var cup = plan.drink() ? new BeverageConsumeContext(before) : null;
        for (var effect : plan.effects()) {
            var type = PotionEffectType.getByKey(NamespacedKey.fromString(effect.id()));
            if (type == null) throw new IllegalStateException("Unknown source food effect: " + effect.id());
            if (!effect.drink()) {
                entity.addPotionEffect(new PotionEffect(type, effect.duration(), effect.amplifier(), false, true, true));
                continue;
            }
            var instance = new MobEffectInstance(CraftPotionEffectType.bukkitToMinecraftHolder(type),
                    effect.duration(), effect.amplifier());
            if (effect.negative()) cup.addNegative(instance);
            else cup.addPositive(instance);
        }
        var user = ((CraftLivingEntity) entity).getHandle();
        if (plan.clearFire()) user.clearFire();
        if (plan.fireTicks() > 0) entity.setFireTicks(plan.fireTicks());
        if (cup != null) {
            cup.addTipsy(plan.tipsyLevels(), plan.tipsyBaseTicks());
            BeverageSpecialEffects.apply(id, (ServerLevel) user.level(), user, cup);
            cup.applyTo(user, () -> clearCustom(entity), next -> {
                setAlcohol(entity, next);
                if (entity instanceof Player player && !next.equals(before) && !next.equals(AlcoholState.EMPTY))
                    feedback(player, next);
            });
        }
        return plan;
    }

    private void clearCustom(LivingEntity entity) {
        entity.getPersistentDataContainer().remove(BeverageConsumeContext.DISORDER);
        if (entity instanceof Player player) {
            herbs.clear(player);
            kanju.clear(player);
        }
    }

    /** Unmodified clients have no registry entries for the Mod's custom effect icons. */
    private static void feedback(Player player, AlcoholState state) {
        var line = Component.text();
        if (state.level() > 0) {
            line.append(Component.translatable("effect.reverie_dreams.tipsy").fallback("Tipsy"))
                    .append(Component.text(" " + List.of("", "I", "II", "III", "IV").get(state.level())))
                    .append(Component.text("  " + clock(state.tipsyTicks())));
        }
        if (state.protectionTicks() > 0) {
            if (state.level() > 0) line.append(Component.text("  ·  "));
            line.append(Component.translatable("effect.reverie_dreams.anti_alcohol").fallback("Alcohol Resistance"))
                    .append(Component.text("  " + clock(state.protectionTicks())));
        }
        player.sendActionBar(line.build());
    }

    private static String clock(int ticks) {
        int seconds = (ticks + 19) / 20;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    public int medicineTicks(Player player, HerbalMedicine kind) {
        return HerbalTreatment.remaining(player, kind);
    }

    public int protectionTicks(LivingEntity entity) { return alcoholState(entity).protectionTicks(); }

    public AlcoholState alcoholState(LivingEntity entity) {
        var active = alcohol.get(entity.getUniqueId());
        return active != null ? active : read(entity);
    }

    private void setAlcohol(LivingEntity entity, AlcoholState state) {
        if (state.equals(AlcoholState.EMPTY)) alcohol.remove(entity.getUniqueId());
        else alcohol.put(entity.getUniqueId(), state);
        persist(entity, state);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) { restore(event.getPlayer()); }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) { alcohol.remove(event.getPlayer().getUniqueId()); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) { setAlcohol(event.getEntity(), AlcoholState.EMPTY); }

    @EventHandler
    public void onLoad(EntitiesLoadEvent event) {
        for (var entity : event.getEntities()) if (entity instanceof LivingEntity living) restore(living);
    }

    @EventHandler
    public void onUnload(EntitiesUnloadEvent event) {
        for (var entity : event.getEntities()) alcohol.remove(entity.getUniqueId());
    }

    private void restore(LivingEntity entity) {
        var state = read(entity);
        if (!state.equals(AlcoholState.EMPTY)) alcohol.put(entity.getUniqueId(), state);
    }

    private static AlcoholState read(LivingEntity entity) {
        var pdc = entity.getPersistentDataContainer();
        return new AlcoholState(pdc.getOrDefault(ALCOHOL_PROTECTION, PersistentDataType.INTEGER, 0),
                pdc.getOrDefault(TIPSY_LEVEL, PersistentDataType.INTEGER, 0),
                pdc.getOrDefault(TIPSY_TICKS, PersistentDataType.INTEGER, 0));
    }

    private static void persist(LivingEntity entity, AlcoholState state) {
        var pdc = entity.getPersistentDataContainer();
        if (state.protectionTicks() > 0) pdc.set(ALCOHOL_PROTECTION, PersistentDataType.INTEGER, state.protectionTicks());
        else pdc.remove(ALCOHOL_PROTECTION);
        if (state.tipsyTicks() > 0) {
            pdc.set(TIPSY_LEVEL, PersistentDataType.INTEGER, state.level());
            pdc.set(TIPSY_TICKS, PersistentDataType.INTEGER, state.tipsyTicks());
        } else {
            pdc.remove(TIPSY_LEVEL);
            pdc.remove(TIPSY_TICKS);
        }
    }

    private List<String> override(ItemStack item, NamespacedKey key) {
        if (!item.hasItemMeta()) return List.of();
        String json = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (json == null || json.isBlank()) return List.of();
        try {
            List<String> values = new ArrayList<>();
            for (var value : JsonParser.parseString(json).getAsJsonArray()) values.add(value.getAsString());
            return values;
        } catch (RuntimeException invalid) {
            plugin.getSLF4JLogger().warn("Ignoring invalid {} on consumed custom item", key);
            return List.of();
        }
    }
}

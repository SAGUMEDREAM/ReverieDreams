package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.food.AlcoholState;
import cc.thonly.reverie_dreams.paper.food.FoodConsumptionModule;
import cc.thonly.reverie_dreams.paper.util.Ids;
import com.google.gson.JsonParser;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import static org.bukkit.potion.PotionEffectType.ABSORPTION;
import static org.bukkit.potion.PotionEffectType.BLINDNESS;
import static org.bukkit.potion.PotionEffectType.DOLPHINS_GRACE;
import static org.bukkit.potion.PotionEffectType.FIRE_RESISTANCE;
import static org.bukkit.potion.PotionEffectType.GLOWING;
import static org.bukkit.potion.PotionEffectType.HASTE;
import static org.bukkit.potion.PotionEffectType.HERO_OF_THE_VILLAGE;
import static org.bukkit.potion.PotionEffectType.HUNGER;
import static org.bukkit.potion.PotionEffectType.INVISIBILITY;
import static org.bukkit.potion.PotionEffectType.JUMP_BOOST;
import static org.bukkit.potion.PotionEffectType.LEVITATION;
import static org.bukkit.potion.PotionEffectType.LUCK;
import static org.bukkit.potion.PotionEffectType.MINING_FATIGUE;
import static org.bukkit.potion.PotionEffectType.NAUSEA;
import static org.bukkit.potion.PotionEffectType.NIGHT_VISION;
import static org.bukkit.potion.PotionEffectType.POISON;
import static org.bukkit.potion.PotionEffectType.REGENERATION;
import static org.bukkit.potion.PotionEffectType.RESISTANCE;
import static org.bukkit.potion.PotionEffectType.SATURATION;
import static org.bukkit.potion.PotionEffectType.SLOWNESS;
import static org.bukkit.potion.PotionEffectType.SLOW_FALLING;
import static org.bukkit.potion.PotionEffectType.SPEED;
import static org.bukkit.potion.PotionEffectType.STRENGTH;
import static org.bukkit.potion.PotionEffectType.UNLUCK;
import static org.bukkit.potion.PotionEffectType.WATER_BREATHING;
import static org.bukkit.potion.PotionEffectType.WEAKNESS;

final class BeveragePlayerChecks implements Listener {
    private static final String PREFIX = "reverie_dreams:beverage/";
    private final FoodConsumptionModule food = ReverieDreamsPlugin.getMod().getFood();
    private final PlayerSmokeChecks checks;
    private final JavaPlugin plugin;
    private final Player player;
    private final World world;
    private final boolean restart;
    private final Runnable done;
    private final ProbeActions actions;
    private final Difficulty difficulty;
    private final long time;
    private final boolean rain, thunder;
    private boolean deny;
    private int consumed;

    BeveragePlayerChecks(PlayerSmokeChecks checks, JavaPlugin plugin, Player player, boolean restart, Runnable done) {
        this.checks = checks;
        this.plugin = plugin;
        this.player = player;
        this.restart = restart;
        this.done = done;
        world = player.getWorld();
        difficulty = world.getDifficulty();
        time = world.getFullTime();
        rain = world.hasStorm();
        thunder = world.isThundering();
        actions = new ProbeActions(checks, player, restart);
    }

    void start() {
        player.getInventory().setHeldItemSlot(4);
        Bukkit.getPluginManager().registerEvents(this, plugin);
        world.setDifficulty(Difficulty.NORMAL);
        actions.arrive(() -> {
            if (restart) { resume(); return; }
            world.setStorm(false);
            world.setThundering(false);
            world.setFullTime(6000);
            checks.next(4, this::day);
        });
    }

    private Sheep subject() {
        return world.spawn(new Location(world, 12.5, 303, 15.5), Sheep.class, sheep -> {
            sheep.setAI(false);
            sheep.setGravity(false);
            sheep.setPersistent(false);
            sheep.setHealth(2);
        });
    }

    private void day() {
        int count = 0;
        var failures = new ArrayList<String>();
        try (var stream = ReverieDreamsPlugin.getMod().getResource("migration/food-domain.json");
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var items = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("items");
            for (var id : items.keySet()) if (id.startsWith(PREFIX)) {
                var name = id.substring(PREFIX.length());
                var stack = item(name);
                var lore = stack.getItemMeta().lore();
                check(lore != null && lore.toString().contains("item.tooltip.beverage.effect." + name)
                        && lore.toString().contains("item.tooltip.beverage.alcohol.") && lore.toString().contains("stack_hint"),
                        name + " actual CE tooltip");
                var s = subject();
                try {
                    if (name.equals("red_grapefruit_juice")) s.setFireTicks(120);
                    if (name.equals("winter_brew")) s.setFreezeTicks(60);
                    if (name.equals("gyokuro_tea") || name.equals("komeiji_ice_cream"))
                        s.getPersistentDataContainer().set(Ids.namespacedKey("mental_disorder_until"),
                                PersistentDataType.LONG, world.getGameTime() + 200);
                    var plan = food.apply(s, stack);
                    var status = food.alcoholState(s);
                    boolean special = switch (name) {
                        case "green_tea" -> effect(s, RESISTANCE, 300, 0);
                        case "scarlet_devil_mansion_black_tea" -> effect(s, SLOW_FALLING, 600, 0);
                        case "gyokuro_tea" -> effect(s, NIGHT_VISION, 900, 0) && !disorder(s);
                        case "coffee" -> effect(s, HASTE, 900, 1) && !s.hasPotionEffect(MINING_FATIGUE) && !s.hasPotionEffect(SLOWNESS);
                        case "affgado" -> !s.hasPotionEffect(HUNGER) && !s.hasPotionEffect(MINING_FATIGUE);
                        case "satellite_iced_coffee" -> effect(s, FIRE_RESISTANCE, 700, 0);
                        case "milk" -> status.equals(new AlcoholState(1800, 0, 0));
                        case "red_grapefruit_juice" -> effect(s, REGENERATION, 300, 0);
                        case "soda" -> effect(s, SPEED, 600, 0) && effect(s, JUMP_BOOST, 450, 1);
                        case "qi_health" -> effect(s, REGENERATION, 400, 0) && !s.hasPotionEffect(HUNGER);
                        case "moon_rocket" -> s.getVelocity().getY() > .44 && effect(s, SLOW_FALLING, 300, 0);
                        case "iceberg_maple_frozen_lemon" -> s.hasPotionEffect(ABSORPTION) || effect(s, REGENERATION, 200, 0);
                        case "big_popsicle" -> s.getHealth() == 4 && effect(s, FIRE_RESISTANCE, 600, 0);
                        case "paleo_creamy_smoothie" -> effect(s, SATURATION, 1, 0) && !s.hasPotionEffect(HUNGER);
                        case "fairy_rain" -> s.getHealth() == 6 && effect(s, REGENERATION, 240, 1);
                        case "komeiji_ice_cream" -> effect(s, GLOWING, 400, 0) && !disorder(s);
                        case "mango_pomelo_sago" -> effect(s, LUCK, 2400, 1);
                        case "fruity_high_ball" -> effect(s, SPEED, 500, 1) && !s.hasPotionEffect(MINING_FATIGUE);
                        case "fruity_sour" -> effect(s, REGENERATION, 420, 0) && !s.hasPotionEffect(SLOWNESS);
                        case "qi" -> effect(s, NAUSEA, 30, 0) && effect(s, NIGHT_VISION, 700, 0);
                        case "beer" -> effect(s, REGENERATION, 420, 0) && effect(s, NAUSEA, 60, 0);
                        case "qilin" -> status.equals(new AlcoholState(400, 1, 1200)) && !s.hasPotionEffect(NAUSEA);
                        case "space_beer" -> effect(s, JUMP_BOOST, 900, 1);
                        case "scarlet_devil" -> s.getHealth() == 5 && effect(s, NIGHT_VISION, 900, 0);
                        case "winter_brew" -> effect(s, REGENERATION, 620, 0) && s.getFreezeTicks() == 0;
                        case "drunk_actor" -> effect(s, SPEED, 550, 1);
                        case "daughter_of_the_sea" -> effect(s, WATER_BREATHING, 1800, 0);
                        case "mojito_burst_ball" -> s.getHealth() == 4 && !s.hasPotionEffect(UNLUCK);
                        case "blessing_wind" -> effect(s, SLOW_FALLING, 800, 0) && !s.hasPotionEffect(SLOWNESS);
                        case "sun_moon_star" -> effect(s, HASTE, 900, 0) && effect(s, SPEED, 900, 0);
                        case "plum_wine" -> status.level() == 2 && effect(s, ABSORPTION, 600, 0);
                        case "gods_wheat" -> effect(s, SATURATION, 2, 0);
                        case "otter_festival" -> effect(s, DOLPHINS_GRACE, 700, 0);
                        case "sparrow_sake" -> effect(s, JUMP_BOOST, 600, 0);
                        case "red_mist" -> effect(s, INVISIBILITY, 500, 0);
                        case "negroni" -> !s.hasPotionEffect(MINING_FATIGUE) && effect(s, RESISTANCE, 800, 0);
                        case "fourteenth_night" -> effect(s, NIGHT_VISION, 900, 0) && !s.hasPotionEffect(REGENERATION);
                        case "daiginjo" -> effect(s, RESISTANCE, 350, 0);
                        case "ordinary_fitness_tea" -> effect(s, SPEED, 700, 1);
                        case "tengu_dance" -> effect(s, SLOW_FALLING, 900, 0);
                        case "dawn" -> !s.hasPotionEffect(BLINDNESS) && !s.hasPotionEffect(ABSORPTION);
                        case "godfather" -> !s.hasPotionEffect(SLOWNESS) && effect(s, ABSORPTION, 900, 1);
                        case "fire_rat_fur" -> effect(s, FIRE_RESISTANCE, 1800, 0) && s.getFireTicks() == 40;
                        case "demon_slayer" -> status.level() == 3 && effect(s, NAUSEA, 200, 0);
                        case "heaven_and_earth_are_useless" -> effect(s, LEVITATION, 40, 0) && !s.hasPotionEffect(BLINDNESS);
                        case "demonic_coffee" -> effect(s, FIRE_RESISTANCE, 900, 0);
                        default -> throw new AssertionError("Unverified beverage " + name);
                    };
                    if (plan.drink() && special) check(true, name + " " + status);
                    else failures.add(name + " " + status + " " + s.getActivePotionEffects() + " health=" + s.getHealth()
                            + " fire=" + s.getFireTicks() + " velocity=" + s.getVelocity());
                } finally { s.remove(); }
                count++;
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        check(count == 46 && failures.isEmpty(), "all drink callbacks and tooltips " + failures);
        stacking();
        world.setFullTime(18000);
        checks.next(4, this::night);
    }

    private void stacking() {
        var s = subject();
        try {
            food.apply(s, item("beer"));
            check(food.alcoholState(s).equals(new AlcoholState(0, 1, 900)), "one low-alcohol cup");
            food.apply(s, item("beer"));
            check(food.alcoholState(s).equals(new AlcoholState(0, 2, 1100))
                    && effect(s, REGENERATION, 840, 0), "active and single-cup effects stack");
            food.apply(s, item("sun_moon_star"));
            check(food.alcoholState(s).equals(new AlcoholState(0, 3, 1400))
                    && effect(s, NAUSEA, 150, 0) && effect(s, WEAKNESS, 75, 0), "third stage increases penalties by 25 percent");
            food.apply(s, item("beer"));
            check(food.alcoholState(s).equals(new AlcoholState(0, 4, 1600))
                    && effect(s, NAUSEA, 200, 0) && effect(s, WEAKNESS, 120, 0) && effect(s, BLINDNESS, 80, 0),
                    "fourth stage minimum penalties");
            food.apply(s, item("demon_slayer"));
            check(effect(s, REGENERATION, 1760, 0) && s.getPotionEffect(STRENGTH).getAmplifier() == 1,
                    "demon slayer special branch for a previously tipsy subject");
            food.apply(s, item("gyokuro_tea"));
            check(food.alcoholState(s).equals(new AlcoholState(0, 2, 1800)), "tea lowers stage without losing duration");
            food.apply(s, item("soda"));
            check(food.alcoholState(s).equals(new AlcoholState(0, 1, 1800)) && !s.hasPotionEffect(NAUSEA),
                    "soda sobers one level and clears existing nausea");
            food.apply(s, item("milk"));
            check(s.getActivePotionEffects().isEmpty() && food.alcoholState(s).equals(new AlcoholState(1800, 0, 0)),
                    "milk clears effects before granting protection");
            food.apply(s, item("beer"));
            check(food.alcoholState(s).equals(new AlcoholState(1800, 0, 0)) && !s.hasPotionEffect(NAUSEA)
                    && effect(s, MINING_FATIGUE, 60, 0) && effect(s, SLOWNESS, 60, 0),
                    "alcohol protection leaves unrelated negatives intact");
            food.apply(s, item("milk"));
            s.addPotionEffect(new PotionEffect(HASTE, 400, 2, true, false, false));
            food.apply(s, item("coffee"));
            check(effect(s, HASTE, 850, 2) && s.getPotionEffect(HASTE).hasParticles() && !s.getPotionEffect(HASTE).isAmbient(),
                    "higher active amplifier retained, lower duration halved");
            for (int i = 0; i < 12; i++) food.apply(s, item("coffee"));
            check(effect(s, HASTE, 6000, 2), "five-minute duration limit");
            s.removePotionEffect(HASTE);
            s.addPotionEffect(new PotionEffect(HASTE, PotionEffect.INFINITE_DURATION, 0));
            food.apply(s, item("coffee"));
            check(effect(s, HASTE, PotionEffect.INFINITE_DURATION, 1), "infinite duration kept while upgrading");
            // Every coffee contributes 200 ticks of Speed I via the refreshing tag.
            check(effect(s, SPEED, 2800, 0), "fourteen refreshing cups before overriding green tea");
            var overridden = item("green_tea");
            overridden.editMeta(meta -> meta.getPersistentDataContainer().set(FoodConsumptionModule.DRINK_OVERRIDE,
                    PersistentDataType.STRING, "[\"reverie_dreams:sweet\",\"reverie_dreams:sweet\"]"));
            var plan = food.apply(s, overridden);
            check(plan.effects().size() == 2 && effect(s, SPEED, 1600, 1) && effect(s, HUNGER, 100, 0)
                    && effect(s, RESISTANCE, 300, 0),
                    "overrides deduplicated, previous speed halved, special applied once " + s.getActivePotionEffects());
            var fresh = subject();
            try {
                food.apply(fresh, overridden);
                check(effect(fresh, SPEED, 200, 1) && effect(fresh, HUNGER, 100, 0) && effect(fresh, RESISTANCE, 300, 0),
                        "explicit property overrides on a fresh subject " + fresh.getActivePotionEffects());
            } finally { fresh.remove(); }
        } finally { s.remove(); }
        var afflicted = subject();
        try {
            afflicted.addPotionEffect(new PotionEffect(POISON, 400, 0));
            afflicted.getPersistentDataContainer().set(Ids.namespacedKey("mental_disorder_until"),
                    PersistentDataType.LONG, world.getGameTime() + 100);
            food.apply(afflicted, item("heaven_and_earth_are_useless"));
            check(!disorder(afflicted) && !afflicted.hasPotionEffect(POISON) && effect(afflicted, ABSORPTION, 800, 1)
                    && effect(afflicted, REGENERATION, 700, 0), "counts and clears both vanilla and Paper negatives");
        } finally { afflicted.remove(); }
    }

    private void night() {
        var s = subject();
        try {
            food.apply(s, item("fourteenth_night"));
            check(effect(s, NIGHT_VISION, 1800, 0) && effect(s, LUCK, 1200, 1)
                    && effect(s, REGENERATION, 1000, 1) && effect(s, ABSORPTION, 900, 1),
                    "full moon at " + world.getFullTime() + " " + s.getActivePotionEffects());
            food.apply(s, item("beer"));
            check(effect(s, HERO_OF_THE_VILLAGE, 1200, 0), "night beer");
            food.apply(s, item("daiginjo"));
            check(effect(s, RESISTANCE, 700, 1), "night daiginjo");
            food.apply(s, item("scarlet_devil"));
            check(s.getHealth() == 8, "night heal");
        } finally { s.remove(); }
        world.setFullTime(23500);
        checks.next(4, this::dawn);
    }

    private void dawn() {
        var s = subject();
        try {
            food.apply(s, item("dawn"));
            check(effect(s, ABSORPTION, 900, 1) && !s.hasPotionEffect(BLINDNESS), "dawn absorbs and cancels blindness");
        } finally { s.remove(); }
        player.clearActivePotionEffects();
        player.setFoodLevel(20);
        deny = true;
        actions.use(item("beer"), 40, () -> {
            check(consumed == 1 && held().isSimilar(item("beer")) && food.alcoholState(player).level() == 0,
                    "cancelled real drink retains item and no tipsy state");
            deny = false;
            actions.use(item("beer"), 40, this::firstDrink);
        });
    }

    private void firstDrink() {
        var state = food.alcoholState(player);
        check(consumed == 2 && held().getType() == Material.GLASS_BOTTLE && state.level() == 1
                && state.tipsyTicks() > 865 && state.tipsyTicks() <= 900 && player.hasPotionEffect(NAUSEA),
                "real drink once at full nutrition with bottle " + state);
        player.getInventory().setItemInMainHand(null);
        player.getInventory().setItemInOffHand(item("qilin"));
        actions.useOffHand(40, () -> {
            var both = food.alcoholState(player);
            check(consumed == 3 && player.getInventory().getItemInOffHand().getType() == Material.GLASS_BOTTLE
                    && both.level() == 2 && both.tipsyTicks() > 1370 && both.tipsyTicks() <= 1400
                    && both.protectionTicks() > 370 && both.protectionTicks() <= 400, "offhand Qilin clocks " + both);
            finish();
        });
    }

    private void resume() {
        var before = food.alcoholState(player);
        check(before.level() == 2 && before.protectionTicks() > 0 && before.protectionTicks() < 400
                && before.tipsyTicks() - before.protectionTicks() == 1000, "both clocks survived player rejoin " + before);
        actions.use(item("milk"), 40, () -> {
            var after = food.alcoholState(player);
            check(consumed == 1 && held().getType() == Material.GLASS_BOTTLE && after.level() == 0
                    && after.tipsyTicks() == 0 && after.protectionTicks() > 1760 && after.protectionTicks() <= 1800,
                    "real beverage milk replaces pre-existing clocks " + after);
            actions.use(new ItemStack(Material.MILK_BUCKET), 40, () -> {
                check(consumed == 2 && held().getType() == Material.BUCKET
                        && food.alcoholState(player).equals(new AlcoholState(0, 0, 0)), "vanilla milk resets both statuses");
                finish();
            });
        });
    }

    private void finish() {
        HandlerList.unregisterAll(this);
        world.setFullTime(time);
        world.setStorm(rain);
        world.setThundering(thunder);
        world.setDifficulty(difficulty);
        done.run();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void consume(PlayerItemConsumeEvent event) {
        if (event.getPlayer() != player) return;
        consumed++;
        if (deny) event.setCancelled(true);
    }

    private static boolean disorder(LivingEntity entity) {
        return entity.getPersistentDataContainer().has(Ids.namespacedKey("mental_disorder_until"));
    }
    private static boolean effect(LivingEntity subject, PotionEffectType type, int ticks, int amplifier) {
        var actual = subject.getPotionEffect(type);
        return actual != null && actual.getDuration() == ticks && actual.getAmplifier() == amplifier;
    }
    private ItemStack held() { return player.getInventory().getItemInMainHand(); }
    private static ItemStack item(String name) { return CraftEngineItems.byId(PREFIX + name).buildBukkitItem(); }
    private void check(boolean condition, String message) { checks.check(condition, "Drink " + message); }
}

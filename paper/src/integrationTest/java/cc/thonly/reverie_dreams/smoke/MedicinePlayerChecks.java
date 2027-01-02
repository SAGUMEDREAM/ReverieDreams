package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.food.HerbalMedicine;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.ANTIDOTE;
import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.CLARITY;
import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.COOLING;
import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.DIVING;
import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.SALVE;
import static cc.thonly.reverie_dreams.paper.food.HerbalMedicine.WARMING;
import static cc.thonly.reverie_dreams.smoke.SmokeProbe.matches;

/** A real native consumer and ticks on the server. Only the fixture prepares injuries and ingredients. */
final class MedicinePlayerChecks implements Listener {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final World world;
    private final PlayerInventory inventory;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable done;
    private final EnumMap<HerbalMedicine, ItemStack> results = new EnumMap<>(HerbalMedicine.class);
    private final List<Integer> pulses = new ArrayList<>();
    private boolean blockStart, blockFinish, rejected;
    private int finishes;

    MedicinePlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable done) {
        this.tests = tests;
        this.player = player;
        this.world = player.getWorld();
        this.inventory = player.getInventory();
        this.actions = new ProbeActions(tests, player, restart);
        this.restart = restart;
        this.done = done;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler public void denyStart(PlayerInteractEvent event) {
        if (blockStart && event.getPlayer() == player && event.getAction().isRightClick()) {
            event.setCancelled(true);
            rejected = true;
        }
    }

    @EventHandler public void denyFinish(PlayerItemConsumeEvent event) {
        if (event.getPlayer() != player) return;
        finishes++;
        if (blockFinish) {
            event.setCancelled(true);
            rejected = true;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void heal(EntityRegainHealthEvent event) {
        if (event.getEntity() == player && event.getAmount() == 1 && left(SALVE) > 0) pulses.add(left(SALVE));
    }

    void start() {
        inventory.setHeldItemSlot(4);
        world.setDifficulty(Difficulty.NORMAL);
        world.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION, false);
        player.setFoodLevel(20);
        player.setSaturation(10);
        for (int x = 4; x <= 10; x++) for (int z = 4; z <= 10; z++) {
            world.getBlockAt(x, 209, z).setType(Material.STONE, false);
        }
        check(player.teleport(new Location(world, 6.5, 210, 6.5)), "private platform");
        actions.arrive(restart ? this::restore : this::recipes);
    }

    private void recipes() {
        craft(SALVE, "herbal_powder", "slime_ball");
        craft(ANTIDOTE, "herbal_powder", "charcoal");
        craft(CLARITY, "herbal_powder", "amethyst_shard");
        craft(WARMING, "dried_herbs", "blaze_powder");
        craft(COOLING, "herbal_powder", "clay_ball", "kelp");
        craft(DIVING, "herbal_powder", "dried_herbs", "kelp");
        player.setHealth(player.getAttribute(Attribute.MAX_HEALTH).getValue());
        actions.use(made(SALVE), 8, () -> {
            check(!player.hasActiveItem() && full(SALVE) && left(SALVE) == 0, "full health denied");
            actions.use(made(CLARITY), 8, () -> {
                check(!player.hasActiveItem() && full(CLARITY), "clear senses denied");
                blockStart = true;
                actions.use(made(WARMING), 8, this::cancelled);
            });
        });
    }

    private void craft(HerbalMedicine kind, String... ingredients) {
        var matrix = new ItemStack[9];
        for (int i = 0; i < ingredients.length; i++) {
            String id = ingredients[i];
            matrix[8 - 3 * i] = id.equals("herbal_powder") || id.equals("dried_herbs")
                    ? CraftEngineItems.byId("reverie_dreams:" + id).buildBukkitItem()
                    : ItemStack.of(Material.matchMaterial("minecraft:" + id));
        }
        var result = Bukkit.craftItem(matrix, world);
        check(matches(result, kind.id(), 2) && result.getMaxStackSize() == 16, "shapeless pair " + kind);
        var use = result.getData(DataComponentTypes.CONSUMABLE);
        check(use != null && use.consumeSeconds() == 2 && !use.hasConsumeParticles() && use.consumeEffects().isEmpty()
                && use.animation() == (kind == SALVE || kind == COOLING ? ItemUseAnimation.BRUSH : ItemUseAnimation.EAT)
                && !result.hasData(DataComponentTypes.FOOD), "native use " + kind + " " + use);
        results.put(kind, result);
    }

    private void cancelled() {
        check(rejected && !player.hasActiveItem() && full(WARMING) && left(WARMING) == 0, "cancelled start");
        blockStart = rejected = false;
        player.setHealth(10);
        actions.use(made(SALVE), 10, () -> {
            check(player.hasActiveItem() && player.getActiveItemRemainingTime() + player.getActiveItemUsedTime() == 40
                    && full(SALVE) && left(SALVE) == 0, "native 40-tick use");
            actions.input("release", 35, () -> {
                check(!player.hasActiveItem() && finishes == 0 && full(SALVE) && left(SALVE) == 0, "early release");
                blockFinish = true;
                actions.use(made(SALVE), 46, () -> {
                    check(rejected && full(SALVE) && player.getHealth() == 10 && left(SALVE) == 0, "cancelled finish");
                    blockFinish = rejected = false;
                    actions.use(made(SALVE), 10, this::conditionChanged);
                });
            });
        });
    }

    private void conditionChanged() {
        check(player.hasActiveItem(), "valid start while injured");
        player.setHealth(player.getAttribute(Attribute.MAX_HEALTH).getValue());
        tests.next(40, () -> {
            check(!player.hasActiveItem() && finishes == 2 && full(SALVE) && left(SALVE) == 0, "healed before completion");
            player.setHealth(10);
            player.setFoodLevel(7);
            actions.use(made(SALVE), 46, this::recovery);
        });
    }

    private void recovery() {
        check(one(SALVE) && left(SALVE) > 140 && player.getHealth() == 11 && player.getFoodLevel() == 7,
                "first pulse and one charge at low hunger " + state());
        actions.use(null, 8, () -> {
            check(!player.hasActiveItem() && one(SALVE) && left(SALVE) < 160, "no stacking");
            tests.next(164, () -> {
                check(pulses.equals(List.of(160, 120, 80, 40)) && player.getHealth() == 14 && left(SALVE) == 0,
                        "four pulses " + pulses + " " + state());
                player.setFoodLevel(20);
                clarity();
            });
        });
    }

    private void clarity() {
        afflict(PotionEffectType.SLOWNESS);
        afflict(PotionEffectType.DARKNESS);
        actions.use(made(CLARITY), 10, () -> {
            check(player.hasActiveItem(), "darkness qualifies");
            player.removePotionEffect(PotionEffectType.DARKNESS);
            tests.next(40, () -> {
                check(full(CLARITY) && has(PotionEffectType.SLOWNESS), "senses cleared before finish");
                afflict(PotionEffectType.BLINDNESS);
                afflict(PotionEffectType.DARKNESS);
                afflict(PotionEffectType.NAUSEA);
                actions.use(made(CLARITY), 46, () -> {
                    check(one(CLARITY) && !has(PotionEffectType.BLINDNESS) && !has(PotionEffectType.DARKNESS)
                            && !has(PotionEffectType.NAUSEA) && has(PotionEffectType.SLOWNESS), "selective clarity");
                    antidote();
                });
            });
        });
    }

    private void antidote() {
        afflict(PotionEffectType.POISON);
        inventory.setItemInOffHand(made(ANTIDOTE));
        actions.useOffHand(46, () -> {
            check(matches(inventory.getItemInOffHand(), ANTIDOTE.id(), 1) && one(CLARITY)
                    && left(ANTIDOTE) > 280 && !has(PotionEffectType.POISON) && has(PotionEffectType.SLOWNESS),
                    "offhand poison cleanse " + state());
            afflict(PotionEffectType.POISON);
            afflict(PotionEffectType.WEAKNESS);
            check(!has(PotionEffectType.POISON) && has(PotionEffectType.WEAKNESS), "blocks poison only");
            inventory.setItemInOffHand(null);
            player.setGameMode(GameMode.CREATIVE);
            actions.use(made(COOLING), 46, () -> {
                check(full(COOLING) && left(COOLING) > 1180, "creative medicine, no charge");
                player.setGameMode(GameMode.SURVIVAL);
                milkThenWarm();
            });
        });
    }

    private void milkThenWarm() {
        blockFinish = true;
        actions.use(ItemStack.of(Material.MILK_BUCKET), 40, () -> {
            check(rejected && left(COOLING) > 0 && left(ANTIDOTE) > 0 && hand().getType() == Material.MILK_BUCKET,
                    "cancelled milk keeps effects");
            blockFinish = rejected = false;
            actions.use(null, 40, () -> {
                check(left(COOLING) == 0 && left(ANTIDOTE) == 0 && hand().getType() == Material.BUCKET, "milk clears both");
                afflict(PotionEffectType.POISON);
                check(has(PotionEffectType.POISON), "no immunity after milk");
                player.removePotionEffect(PotionEffectType.POISON);
                player.lockFreezeTicks(true);
                player.setFreezeTicks(110);
                actions.use(made(WARMING), 46, () -> {
                    check(player.getFreezeTicks() == 0 && one(WARMING) && left(WARMING) > 3580, "thaw while third party owns lock");
                    actions.use(ItemStack.of(Material.MILK_BUCKET), 40, () -> {
                        check(left(WARMING) == 0 && player.isFreezeTickingLocked(), "external freeze lock remains");
                        player.lockFreezeTicks(false);
                        player.setFreezeTicks(130);
                        actions.use(made(WARMING), 46, this::warm);
                    });
                });
            });
        });
    }

    private void warm() {
        check(one(WARMING) && player.isFreezeTickingLocked() && player.getFreezeTicks() == 0
                && left(WARMING) > 3580, "thaw and own lock " + state());
        player.setFreezeTicks(10);
        player.setFireTicks(260);
        actions.use(made(COOLING), 46, () -> {
            check(one(COOLING) && player.getFireTicks() <= 0 && left(COOLING) > 1180
                    && player.getFreezeTicks() == 0 && !has(PotionEffectType.FIRE_RESISTANCE), "extinguish without resistance");
            player.setHealth(20);
            player.setInvulnerable(false);
            player.setNoDamageTicks(0);
            player.setFireTicks(200);
            tests.next(4, () -> {
                check(player.getFireTicks() > 0 && player.getFireTicks() <= 40 && player.getHealth() < 20,
                        "burning still hurts, ticks=" + player.getFireTicks() + " " + state());
                player.setFireTicks(0);
                actions.use(made(DIVING), 46, this::diving);
            });
        });
    }

    private void diving() {
        check(one(DIVING) && left(DIVING) > 2380 && !has(PotionEffectType.WATER_BREATHING), "reserve air " + state());
        for (int x = 5; x <= 7; x++) for (int z = 5; z <= 7; z++) {
            for (int y = 210; y <= 212; y++) world.getBlockAt(x, y, z).setType(Material.WATER, false);
        }
        tests.next(10, () -> {
            check(player.isUnderWater(), "submerged");
            int start = player.getRemainingAir();
            tests.next(40, () -> {
                check(player.isUnderWater() && start - player.getRemainingAir() == 20,
                        "40 ticks use 20 oxygen, before=" + start + " after=" + player.getRemainingAir());
                player.setNoDamageTicks(0);
                player.setRemainingAir(1);
                double before = player.getHealth();
                tests.next(48, () -> {
                    check(player.getHealth() < before, "drowning still applies " + state());
                    player.setInvulnerable(true);
                    player.setRemainingAir(player.getMaximumAir());
                    check(player.teleport(new Location(world, 9.5, 210, 9.5)), "out of water");
                    actions.arrive(this::save);
                });
            });
        });
    }

    private void save() {
        check(left(WARMING) > 3300 && left(COOLING) > 1000 && left(DIVING) > 2250, "active before save " + state());
        inventory.setItem(8, hand().clone());
        inventory.setItemInMainHand(null);
        HandlerList.unregisterAll(this);
        done.run();
    }

    private void restore() {
        check(matches(inventory.getItem(8), DIVING.id(), 1), "one remaining pill on restart");
        check(left(WARMING) > 0 && left(WARMING) < 3600 && player.isFreezeTickingLocked()
                        && left(COOLING) > 0 && left(COOLING) < 1200 && left(DIVING) > 0 && left(DIVING) < 2400,
                "three timers and lock restored " + state());
        int ticks = left(WARMING);
        tests.next(20, () -> {
            check(left(WARMING) == ticks - 20, "online clock resumed by 20");
            actions.use(ItemStack.of(Material.MILK_BUCKET), 40, () -> {
                check(!player.isFreezeTickingLocked() && left(WARMING) == 0 && left(COOLING) == 0
                                && left(DIVING) == 0 && hand().getType() == Material.BUCKET,
                        "milk releases owned lock and clears three timers");
                HandlerList.unregisterAll(this);
                done.run();
            });
        });
    }

    private void afflict(PotionEffectType type) { player.addPotionEffect(new PotionEffect(type, 650, 0)); }
    private boolean has(PotionEffectType type) { return player.hasPotionEffect(type); }
    private int left(HerbalMedicine kind) { return ReverieDreamsPlugin.getMod().getFood().medicineTicks(player, kind); }
    private ItemStack made(HerbalMedicine kind) { return results.get(kind).clone(); }
    private ItemStack hand() { return inventory.getItemInMainHand(); }
    private boolean one(HerbalMedicine kind) { return matches(hand(), kind.id(), 1); }
    private boolean full(HerbalMedicine kind) { return matches(hand(), kind.id(), 2); }
    private String state() {
        return "hp=" + player.getHealth() + " timers=" + List.of(left(SALVE), left(ANTIDOTE), left(WARMING), left(COOLING), left(DIVING));
    }
    private void check(boolean value, String message) { tests.check(value, "Medicine " + message); }
}

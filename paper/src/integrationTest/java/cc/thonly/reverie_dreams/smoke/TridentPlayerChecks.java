package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import net.kyori.adventure.text.Component;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Guardian;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerRiptideEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.List;

import static cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule.id;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.damage;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.max;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.plan;
import static io.papermc.paper.datacomponent.DataComponentTypes.CONSUMABLE;
import static io.papermc.paper.datacomponent.DataComponentTypes.DAMAGE;
import static io.papermc.paper.datacomponent.DataComponentTypes.KINETIC_WEAPON;
import static io.papermc.paper.datacomponent.DataComponentTypes.MINIMUM_ATTACK_CHARGE;
import static io.papermc.paper.datacomponent.DataComponentTypes.PIERCING_WEAPON;
import static io.papermc.paper.datacomponent.DataComponentTypes.WEAPON;

final class TridentPlayerChecks implements Listener {
    private static final String GUNGNIR = "reverie_dreams:gungnir";
    private static final String NUE = "reverie_dreams:nue_trident";
    private static final String FLIGHT = "reverie_dreams:gungnir_throwing";
    private static final Component NAME = Component.text("Final throw");
    private final PlayerSmokeChecks tests;
    private final JavaPlugin plugin;
    private final Player player;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable complete;
    private final World world;
    private final Location center;
    private final Difficulty difficulty;
    private int launches;
    private boolean cancelNext;
    private Vector spin;

    TridentPlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.plugin = plugin;
        this.player = player;
        this.restart = restart;
        actions = new ProbeActions(tests, player, restart);
        this.complete = complete;
        world = player.getWorld();
        center = new Location(world, 7.5, 160, 7.5, 0, 0);
        difficulty = world.getDifficulty();
    }

    void start() {
        player.getInventory().setHeldItemSlot(0);
        if (restart) {
            tests.next(4, this::restored);
            return;
        }
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        world.setDifficulty(Difficulty.NORMAL);
        player.getInventory().clear();
        player.getInventory().setChestplate(new ItemStack(Material.ELYTRA));
        for (int x = 6; x <= 8; x++) for (int z = 6; z <= 14; z++)
            world.getBlockAt(x, 159, z).setType(Material.STONE, false);
        for (int x = 6; x <= 8; x++) for (int y = 160; y <= 162; y++)
            world.getBlockAt(x, y, 14).setType(Material.STONE, false);
        check(player.teleport(center), "positioned");
        var weapons = SpecialWeaponsModule.service();
        var gungnir = weapons.create(GUNGNIR);
        var nue = weapons.create(NUE);
        var kinetic = gungnir.getData(KINETIC_WEAPON);
        check(max(gungnir) == 1561 && kinetic != null && kinetic.delayTicks() == 10
                && kinetic.damageConditions().maxDurationTicks() == 325 && kinetic.damageMultiplier() == 1.3f
                && gungnir.getData(MINIMUM_ATTACK_CHARGE) == 1f && gungnir.hasData(PIERCING_WEAPON), "source kinetic spear");
        check(max(nue) == 450 && nue.getData(CONSUMABLE).consumeSeconds() == 3600
                && nue.getData(WEAPON).itemDamagePerAttack() == 2, "mining trident with source use duration and melee wear");
        player.getInventory().setItemInMainHand(nue);
        tests.next(23, this::guardian);
    }

    @EventHandler
    public void launch(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof Trident shot) || !player.equals(shot.getShooter())) return;
        launches++;
        if (cancelNext) {
            event.setCancelled(true);
            cancelNext = false;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void spun(PlayerRiptideEvent event) {
        if (player.equals(event.getPlayer())) spin = event.getVelocity().clone();
    }

    private void guardian() {
        var guardian = world.spawn(center.clone().add(0, 0, 2), Guardian.class, mob -> {
            mob.setAI(false);
            mob.setGravity(false);
            mob.setSilent(true);
            mob.getAttribute(Attribute.ARMOR).setBaseValue(0);
        });
        try {
            double hp = guardian.getHealth();
            player.attack(guardian);
            check(Math.abs(hp - guardian.getHealth() - 14) < .01 && damage(held()) == 2,
                    "guardian bonus and two melee wear, health delta " + (hp - guardian.getHealth()));
        } finally {
            guardian.remove();
        }
        actions.use(null, 2, () -> {
            check(player.hasActiveItem() && player.getActiveItemUsedTime() < 10, "early charge");
            actions.input("release", 3, () -> {
                check(!player.hasActiveItem() && damage(held()) == 2 && launches == 0, "short use stays in hand");
                cancelNext = true;
                actions.use(null, 13, () -> actions.input("release", 4, this::cancelled));
            });
        });
    }

    private void cancelled() {
        check(!cancelNext && launches == 1 && shots().isEmpty() && damage(held()) == 2 && count(NUE) == 1,
                "cancelled launch leaves one unchanged trident, launches=" + launches);
        var finalUse = held().clone();
        finalUse.editMeta(meta -> meta.displayName(NAME));
        finalUse.setData(DAMAGE, 449);
        actions.use(finalUse, 13, () -> actions.input("release", 7, this::landed));
    }

    private void landed() {
        var shot = only();
        var pickup = shot.getItemStack();
        check(held().isEmpty() && count(NUE) == 0 && shot.isInBlock() && player.equals(shot.getShooter())
                && !shot.isVisibleByDefault() && id(pickup).equals(NUE)
                && shot.getPickupStatus() == AbstractArrow.PickupStatus.ALLOWED, "survival in-ground projectile, hand empty");
        check(damage(pickup) == 450 && WeaponMaintenance.disabled(pickup)
                && NAME.equals(pickup.getItemMeta().displayName()), "last throw retains named broken item");
        check(displays(NUE).size() == 1, "one grounded Nue display");
        collect(shot, () -> {
            check(count(NUE) == 1 && shots().isEmpty() && displays(NUE).isEmpty(), "one pickup and no residual display");
            var worn = find(NUE).clone();
            var plan = plan(worn, new ItemStack(Material.NETHERITE_INGOT));
            check(WeaponMaintenance.disabled(worn) && NAME.equals(worn.getItemMeta().displayName())
                    && plan != null && damage(plan.output()) == 337 && NAME.equals(plan.output().getItemMeta().displayName()),
                    "picked-up item repairs by 113 and keeps its name");
            player.getInventory().remove(worn);
            player.getInventory().setItem(7, worn);
            check(player.teleport(center), "returned to launch platform");
            var loyal = item("nue_trident");
            loyal.addUnsafeEnchantment(Enchantment.LOYALTY, 3);
            actions.use(loyal, 13, () -> actions.input("release", 3, this::returning));
        });
    }

    private void returning() {
        var shot = only();
        check(shot.getLoyaltyLevel() == 3 && shot.hasGlint() && count(NUE) == 1, "loyalty 3 and glint on native projectile");
        tests.next(48, () -> {
            check(shots().isEmpty() && count(NUE) == 2 && displays(NUE).isEmpty(),
                    "loyalty returned one item, inventory count=" + count(NUE));
            check(held().getEnchantmentLevel(Enchantment.LOYALTY) == 3 && damage(held()) == 1, "loyal trident preserved");
            var riptide = item("nue_trident");
            riptide.addUnsafeEnchantment(Enchantment.RIPTIDE, 2);
            actions.use(riptide, 4, this::dry);
        });
    }

    private void dry() {
        check(!player.hasActiveItem() && !player.isInWaterOrRain() && damage(held()) == 0, "riptide cannot charge when dry");
        var wet = held().clone();
        player.getInventory().setItemInMainHand(null);
        player.getInventory().setItemInOffHand(wet);
        center.getBlock().setType(Material.WATER, false);
        tests.next(6, () -> {
            var grace = player.getPotionEffect(PotionEffectType.DOLPHINS_GRACE);
            check(player.isInWater() && grace != null && grace.getAmplifier() == 0 && grace.getDuration() > 10,
                    "Dolphin's Grace while held underwater in offhand");
            player.getInventory().setItemInOffHand(null);
            actions.use(wet, 6, this::leaveWater);
        });
    }

    private void leaveWater() {
        center.getBlock().setType(Material.AIR, false);
        tests.next(8, () -> {
            check(!player.isInWaterOrRain() && player.hasActiveItem() && player.getActiveItemUsedTime() >= 10,
                    "charge survives leaving water");
            actions.input("release", 2, () -> {
                check(spin == null && !player.isRiptiding() && !player.hasActiveItem() && damage(held()) == 0,
                        "dry release does not spin or charge wear");
                center.getBlock().setType(Material.WATER, false);
                tests.next(4, () -> actions.use(null, 6, this::backToWater));
            });
        });
    }

    private void backToWater() {
        center.getBlock().setType(Material.AIR, false);
        tests.next(5, () -> {
            check(!player.isInWaterOrRain() && player.hasActiveItem(), "second charge still active on dry land");
            center.getBlock().setType(Material.WATER, false);
            tests.next(4, () -> actions.input("release", 2, this::riptide));
        });
    }

    private void riptide() {
        check(spin != null && Math.abs(spin.length() - 2.25) < .001 && player.isRiptiding()
                && damage(held()) == 1 && count(NUE) == 2 && shots().isEmpty(), "riptide II spins without spawning a trident");
        center.getBlock().setType(Material.AIR, false);
        player.setVelocity(new Vector());
        check(player.teleport(center), "back from water");
        tests.next(25, () -> {
            check(!player.isRiptiding() && !player.hasPotionEffect(PotionEffectType.DOLPHINS_GRACE), "temporary water effects ended");
            player.setGameMode(GameMode.CREATIVE);
            player.setRotation(180, -35);
            actions.use(item("gungnir"), 2, () -> actions.input("swap", 2, this::tooEarly));
        });
    }

    private void tooEarly() {
        check(player.hasActiveItem() && id(held()).equals(GUNGNIR) && player.getInventory().getItemInOffHand().isEmpty()
                && shots().isEmpty(), "F before charge does not swap or throw");
        tests.next(20, () -> actions.input("swap", 2, this::creative));
    }

    private void creative() {
        var shot = only();
        check(shot.getPickupStatus() == AbstractArrow.PickupStatus.CREATIVE_ONLY && !player.hasActiveItem()
                && count(GUNGNIR) == 1 && damage(held()) == 0, "creative keeps an unworn spear and cannot duplicate by pickup");
        var blades = displays(FLIGHT);
        check(!shot.isInBlock() && blades.size() == 2 && blades.stream().allMatch(display -> !display.isPersistent()
                && display.getBrightness() != null && display.getBrightness().getBlockLight() == 15
                && Math.abs(display.getTransformation().getScale().x - 1.25f) < .0001), "two full-bright in-flight blades");
        shot.remove();
        player.setGameMode(GameMode.SURVIVAL);
        player.setRotation(0, 0);
        actions.use(item("gungnir"), 22, () -> actions.input("release", 4, () -> {
            check(!player.hasActiveItem() && shots().isEmpty() && displays(FLIGHT).isEmpty() && count(GUNGNIR) == 1
                    && damage(held()) == 0, "letting go does not throw");
            actions.use(null, 23, () -> actions.input("swap", 7, this::save));
        }));
    }

    private void save() {
        var shot = only();
        check(id(shot.getItemStack()).equals(GUNGNIR) && damage(shot.getItemStack()) == 1 && shot.isInBlock()
                && displays(FLIGHT).size() == 1 && displays(FLIGHT).getFirst().getBrightness() == null
                && count(GUNGNIR) == 0 && count(NUE) == 1, "one dim grounded spear with wear, released hand");
        HandlerList.unregisterAll(this);
        world.setDifficulty(difficulty);
        complete.run();
    }

    private void restored() {
        var shot = only();
        var saved = player.getInventory().getItem(7);
        check(count(NUE) == 1 && WeaponMaintenance.disabled(saved) && NAME.equals(saved.getItemMeta().displayName()),
                "depleted trident kept its name through restart");
        check(count(GUNGNIR) == 0 && shot.isInBlock() && shot.getPickupStatus() == AbstractArrow.PickupStatus.ALLOWED
                && id(shot.getItemStack()).equals(GUNGNIR) && damage(shot.getItemStack()) == 1
                && player.getUniqueId().equals(shot.getOwnerUniqueId()), "spear identity, owner and wear after restart");
        check(!shot.isVisibleByDefault() && displays(FLIGHT).size() == 1 && displays(NUE).isEmpty(),
                "one reconstructed spear visual after reload");
        collect(shot, () -> {
            check(count(GUNGNIR) == 1 && damage(find(GUNGNIR)) == 1 && shots().isEmpty() && displays(FLIGHT).isEmpty(),
                    "original owner recovers exactly one spear after restart");
            complete.run();
        });
    }

    private void collect(Trident shot, Runnable after) {
        var at = shot.getLocation();
        at.setY(center.getY());
        at.subtract(0, 0, .4);
        check(player.teleport(at), "stood at projectile");
        tests.next(10, after);
    }

    private Trident only() {
        var all = shots();
        check(all.size() == 1, "exactly one projectile, found " + all.size());
        return all.getFirst();
    }

    private List<Trident> shots() {
        return world.getNearbyEntitiesByType(Trident.class, center, 32).stream()
                .filter(s -> NUE.equals(id(s.getItemStack())) || GUNGNIR.equals(id(s.getItemStack()))).toList();
    }

    private List<ItemDisplay> displays(String type) {
        return world.getNearbyEntitiesByType(ItemDisplay.class, center, 32).stream()
                .filter(display -> id(display.getItemStack()).equals(type)).toList();
    }

    private ItemStack held() { return player.getInventory().getItemInMainHand(); }

    private int count(String type) {
        int amount = 0;
        for (var item : player.getInventory()) if (type.equals(id(item))) amount += item.getAmount();
        return amount;
    }

    private ItemStack find(String type) {
        for (var item : player.getInventory()) if (type.equals(id(item))) return item;
        throw new AssertionError("Cannot find " + type);
    }

    private void check(boolean success, String message) {
        if (!success) message += " [hand=" + id(held()) + ", damage=" + damage(held()) + ", in use="
                + player.hasActiveItem() + ", held ticks=" + player.getActiveItemUsedTime() + ", launches=" + launches
                + ", projectiles=" + shots().size() + ", Nue=" + count(NUE) + ", Gungnir=" + count(GUNGNIR) + "]";
        tests.check(success, "Thrown " + message);
    }
}

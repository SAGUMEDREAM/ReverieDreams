package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Cow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.damage;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.max;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.plan;
import static io.papermc.paper.datacomponent.DataComponentTypes.DAMAGE;
import static io.papermc.paper.datacomponent.DataComponentTypes.REPAIRABLE;
import static io.papermc.paper.datacomponent.DataComponentTypes.TOOL;
import static io.papermc.paper.datacomponent.DataComponentTypes.WEAPON;

final class MalletDecoyChecks implements Listener {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable complete;
    private final Location at;
    private final Difficulty difficulty;
    private final JavaPlugin plugin;
    private Cow victim;
    private boolean critical;
    private double smash;

    MalletDecoyChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.plugin = plugin;
        this.player = player;
        this.restart = restart;
        this.complete = complete;
        actions = new ProbeActions(tests, player, restart);
        at = new Location(player.getWorld(), 7.5, 160, 7.5);
        difficulty = at.getWorld().getDifficulty();
    }

    void start() {
        player.getInventory().setHeldItemSlot(0);
        if (restart) {
            check(size(player, .9), "size persisted through restart");
            var remaining = player.getInventory().getItem(8);
            check(remaining != null && remaining.getAmount() == 2
                    && "reverie_dreams:cursed_decoy_doll".equals(SpecialWeaponsModule.id(remaining)),
                    "the two remaining decoys persisted separately from wardrobe refunds");
            actions.input("sneak", 2, () -> actions.use(item("manpozuchi"), 4, () -> {
                check(size(player, .8) && damage(held()) == 1, "next shrink step survived a relog");
                actions.input("stand", 2, complete);
            }));
            return;
        }
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        var world = at.getWorld();
        world.setDifficulty(Difficulty.NORMAL);
        player.getInventory().clear();
        player.getInventory().setChestplate(new ItemStack(Material.ELYTRA));
        // ExtensionSmokeChecks stores its paddy and crops at z=0 and z=2 across the restart.
        for (int x = 1; x <= 14; x++) for (int z = 4; z <= 14; z++)
            world.getBlockAt(x, 159, z).setType(Material.STONE, false);
        check(player.teleport(at), "positioned");
        var hammer = SpecialWeaponsModule.service().create("manpozuchi");
        var tool = hammer.getData(TOOL);
        check(hammer.getType() == Material.MACE && max(hammer) == 59 && tool != null && tool.rules().size() == 2
                        && !tool.canDestroyBlocksInCreative() && tool.damagePerBlock() == 1
                        && hammer.getData(WEAPON).itemDamagePerAttack() == 2
                        && hammer.getData(REPAIRABLE).types().values().stream().anyMatch(type -> type.key().asString().equals("minecraft:gold_ingot")),
                "mace with wooden pickaxe components and gold repair");
        victim = cow(0, 2);
        actions.use(hammer, 3, () -> {
            check(size(player, 1) && damage(held()) == 0, "standing leaves size and wear unchanged");
            actions.input("sneak", 3, () -> actions.interact(null, victim, 4, this::firstHit));
        });
    }

    private Cow cow(double x, double z) {
        return at.getWorld().spawn(at.clone().add(x, 0, z), Cow.class, mob -> {
            mob.setAI(false);
            mob.setSilent(true);
            mob.getAttribute(Attribute.MAX_HEALTH).setBaseValue(150);
            mob.setHealth(150);
        });
    }

    private void firstHit() {
        check(size(victim, 1) && damage(held()) == 1, "first entity use stores 0.9 and applies 1.0");
        actions.interact(null, victim, 4, () -> {
            check(size(victim, .9) && size(player, 1) && damage(held()) == 2, "target scale changed independently");
            victim.remove();
            player.setGameMode(GameMode.CREATIVE);
            shrink(1);
        });
    }

    private void shrink(int count) {
        actions.use(null, 3, () -> {
            double expected = count == 10 ? 1 : 1 - (count - 1) * .1;
            check(size(player, expected) && damage(held()) == 2, "creative cycle step " + count + " size " + expected);
            if (count < 10) shrink(count + 1);
            else {
                player.setGameMode(GameMode.SURVIVAL);
                actions.input("stand", 3, () -> smash(12, 0, this::highFall));
            }
        });
    }

    private void highFall() {
        smash(28, 0, () -> smash(20, 2, this::lastUse));
    }

    private void smash(int blocks, int density, Runnable after) {
        victim = cow(0, 2);
        var neighbor = cow(1.2, 2);
        var hammer = item("manpozuchi");
        if (density != 0) hammer.addUnsafeEnchantment(Enchantment.DENSITY, density);
        player.getInventory().setItemInMainHand(hammer);
        check(player.teleport(at), "positioned for smash");
        tests.next(24, () -> {
            smash = 0;
            player.setFallDistance(blocks);
            player.attack(victim);
            double expected = (4.5 + 26 + density * 6) * (critical ? 1.5 : 1);
            check(Math.abs(smash - expected) < .01 && Math.abs(150 - victim.getHealth() - expected) < .01,
                    "smash " + blocks + " density " + density + " capped " + expected + " dealt " + smash
                            + " HP " + victim.getHealth());
            check(player.getFallDistance() == 0 && damage(held()) == 2 && neighbor.getVelocity().getX() > 1
                            && neighbor.getVelocity().getY() > .5, "knockback and fall reset with pickaxe attack wear");
            victim.remove();
            neighbor.remove();
            after.run();
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void hit(EntityDamageByEntityEvent event) {
        if (!event.getDamager().equals(player) || !event.getEntity().equals(victim)
                || event.getDamageSource().getDamageType() != DamageType.MACE_SMASH) return;
        smash = event.getDamage();
        critical = event.isCritical();
    }

    private void lastUse() {
        HandlerList.unregisterAll(this);
        var hammer = item("manpozuchi");
        hammer.setData(DAMAGE, 58);
        actions.input("sneak", 2, () -> actions.use(hammer, 3, () -> {
            check(WeaponMaintenance.disabled(held()) && damage(held()) == 59 && size(player, 1), "last use keeps a disabled mallet");
            var repair = plan(held(), new ItemStack(Material.GOLD_INGOT));
            check(repair != null && damage(repair.output()) == 44, "gold repairs fifteen durability");
            actions.use(item("manpozuchi"), 3, () -> {
                check(size(player, .9) && damage(held()) == 1, "shrink memory belongs to entity across item changes");
                actions.input("stand", 2, () -> new DecoyChecks(tests, actions, player, at, () -> {
                    at.getWorld().setDifficulty(difficulty);
                    complete.run();
                }).start());
            });
        }));
    }

    private boolean size(LivingEntity target, double expected) {
        return Math.abs(target.getAttribute(Attribute.SCALE).getBaseValue() - expected) < 1e-6;
    }

    private ItemStack held() { return player.getInventory().getItemInMainHand(); }

    private void check(boolean ok, String detail) {
        if (!ok) detail += " [held=" + SpecialWeaponsModule.id(held()) + ", wear=" + damage(held())
                + ", size=" + player.getAttribute(Attribute.SCALE).getBaseValue() + ", sneaking=" + player.isSneaking() + "]";
        tests.check(ok, "Mallet " + detail);
    }
}

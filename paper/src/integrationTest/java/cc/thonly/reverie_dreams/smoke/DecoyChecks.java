package cc.thonly.reverie_dreams.smoke;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Husk;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.Collection;
import java.util.List;

import static cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule.id;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;

final class DecoyChecks {
    private final PlayerSmokeChecks tests;
    private final ProbeActions actions;
    private final Player player;
    private final Location center;
    private final Block floor;
    private final Runnable complete;
    private final ItemStack dolls = item("cursed_decoy_doll").asQuantity(3);
    private Mannequin body;
    private Cow angry, idle, blocked;
    private Husk attacker;
    private Creeper enemy;
    private Wolf pet;

    DecoyChecks(PlayerSmokeChecks tests, ProbeActions actions, Player player, Location at, Runnable complete) {
        this.tests = tests;
        this.actions = actions;
        this.player = player;
        this.complete = complete;
        center = at.clone().add(0, 0, 2);
        floor = center.getBlock().getRelative(0, -1, 0);
    }

    void start() {
        // The wardrobe fixture deliberately makes its player invulnerable. Mob.asValidTarget
        // discards such a player before the decoy ever has a chance to redirect anything.
        player.setInvulnerable(false);
        check(player.teleport(center.clone().subtract(0, 0, 2)), "positioned for block interaction");
        center.getBlock().getRelative(0, 1, 0).setType(Material.STONE, false);
        actions.click(dolls, floor, 1, 4, () -> {
            check(count() == 3 && bodies().isEmpty() && !player.hasCooldown(dolls), "blocked headroom is free");
            center.getBlock().getRelative(0, 1, 0).setType(Material.AIR, false);
            angry = mob(Cow.class, 2, 1);
            angry.setTarget(player);
            idle = mob(Cow.class, 0, 2);
            blocked = mob(Cow.class, -4, 0);
            blocked.setTarget(player);
            for (int height = 0; height < 3; height++)
                center.getBlock().getRelative(-2, height, 0).setType(Material.STONE, false);
            check(player.equals(angry.getTarget()) && player.equals(blocked.getTarget()),
                    "both mobs have an attackable owner as their starting target");
            pet = mob(Wolf.class, 0, 3);
            pet.setOwner(player);
            pet.setTarget(angry);
            // Zombie.HurtByTargetGoal alerts nearby husks including disabled AI. Use an
            // unrelated hostile species to keep the idle enemy out of that group alert.
            enemy = mob(Creeper.class, 2, -1);
            attacker = mob(Husk.class, 3, 0);
            attacker.getAttribute(Attribute.MOVEMENT_SPEED).setBaseValue(0);
            attacker.damage(1, player);
            attacker.setVelocity(new Vector());
            attacker.setTarget(null);
            attacker.setAI(true);
            actions.click(null, floor, 1, 4, this::placed);
        });
    }

    private void placed() {
        var spawned = bodies();
        check(count() == 2 && spawned.size() == 1 && displays().size() == 1 && player.getCooldown(dolls) > 380
                && player.getCooldown(dolls) <= 400, "survival consumed one doll, spawned once, 400 tick cooldown");
        body = spawned.iterator().next();
        check(body.isInvisible() && !body.isInvulnerable() && !body.isPersistent() && !body.isCollidable()
                && body.getLocation().distanceSquared(center) < .01, "living decoy above clicked block");
        var outline = displays().getFirst();
        check(!outline.isPersistent() && outline.getItemDisplayTransform() == ItemDisplay.ItemDisplayTransform.FIXED
                && Math.abs(outline.getTransformation().getScale().x - 1.25f) < .0001
                && Math.abs(outline.getTransformation().getTranslation().y - .15f) < .0001, "original display transform");
        check(effect(PotionEffectType.INVISIBILITY, 160) && effect(PotionEffectType.SPEED, 200), "escape buff durations");
        player.setCooldown(dolls, 0);
        actions.click(null, floor.getRelative(1, 0, 0), 1, 12, this::taunt);
    }

    private void taunt() {
        check(count() == 2 && !player.hasCooldown(dolls) && bodies().size() == 1, "owner limit works without cooldown");
        check(enemy.getTarget() == null, "idle hostile has not joined a group retaliation");
        check(body.equals(angry.getTarget()) && player.equals(blocked.getTarget()) && idle.getTarget() == null
                        && !body.equals(pet.getTarget()),
                "taunt filters active=" + angry.getTarget() + " blocked=" + blocked.getTarget()
                        + " idle=" + idle.getTarget() + " pet=" + pet.getTarget() + " enemy=" + enemy.getTarget()
                        + " sight=" + angry.hasLineOfSight(body) + "/" + blocked.hasLineOfSight(body));
        check(body.equals(attacker.getTarget()), "AI attacker remembers the decoy instead of the player, target=" + attacker.getTarget());
        double petHealth = pet.getHealth();
        double attackerHealth = attacker.getHealth();
        double hp = player.getHealth();
        body.damage(100, enemy);
        tests.next(4, () -> {
            check(bodies().isEmpty() && displays().isEmpty(), "death removes both entities");
            check(angry.getHealth() == 4 && enemy.getHealth() == 14 && attacker.getHealth() == attackerHealth - 6,
                    "single six-point magic burst after death, mob HP " + angry.getHealth() + "/" + enemy.getHealth());
            check(enemy.getPotionEffect(PotionEffectType.GLOWING).getDuration() > 190
                    && enemy.getPotionEffect(PotionEffectType.WEAKNESS).getDuration() > 90, "glowing and weakness");
            check(idle.getHealth() == 10 && blocked.getHealth() == 10 && pet.getHealth() == petHealth
                    && player.getHealth() == hp && !player.hasPotionEffect(PotionEffectType.WEAKNESS), "non-targets unaffected");
            for (var mob : List.of(angry, idle, blocked, attacker, enemy, pet)) mob.remove();
            player.setGameMode(GameMode.CREATIVE);
            enemy = mob(Creeper.class, 2, 2);
            actions.click(null, floor, 1, 290, this::timeout);
        });
    }

    private void timeout() {
        check(count() == 2 && bodies().size() == 1 && displays().size() == 1 && enemy.getHealth() == 20,
                "creative decoy remains intact just before timeout");
        tests.next(16, () -> {
            check(bodies().isEmpty() && displays().isEmpty() && enemy.getHealth() == 14, "one timeout burst after 300 ticks");
            enemy.remove();
            player.setGameMode(GameMode.SURVIVAL);
            player.setInvulnerable(true);
            // Slots 0..3 are the restart wardrobe's equip/refund sentinels.
            var inventory = player.getInventory();
            check(inventory.getItem(8) == null && inventory.getHeldItemSlot() == 0, "reserved slot available for restart");
            inventory.setItem(8, inventory.getItemInMainHand());
            inventory.setItemInMainHand(null);
            complete.run();
        });
    }

    private boolean effect(PotionEffectType type, int duration) {
        var effect = player.getPotionEffect(type);
        return effect != null && effect.getAmplifier() == 0 && effect.getDuration() > duration - 16 && effect.getDuration() <= duration;
    }

    private <T extends Mob> T mob(Class<T> type, int x, int z) {
        return center.getWorld().spawn(center.clone().add(x, 0, z), type, mob -> {
            mob.setAI(false);
            if (mob instanceof Husk husk) husk.setAdult();
            mob.setSilent(true);
            mob.setPersistent(false);
            mob.setRemoveWhenFarAway(false);
            mob.getEquipment().clear();
            mob.getAttribute(Attribute.ARMOR).setBaseValue(0);
        });
    }

    private Collection<Mannequin> bodies() {
        return center.getWorld().getNearbyEntitiesByType(Mannequin.class, center, 3);
    }

    private List<ItemDisplay> displays() {
        return center.getWorld().getNearbyEntitiesByType(ItemDisplay.class, center, 3).stream()
                .filter(display -> id(display.getItemStack()).equals("reverie_dreams:holder/cursed_decoy_display")).toList();
    }

    private int count() {
        var held = player.getInventory().getItemInMainHand();
        return id(held).equals(id(dolls)) ? held.getAmount() : -1;
    }

    private void check(boolean ok, String detail) {
        if (!ok) detail += " [dolls=" + count() + ", cooldown=" + player.getCooldown(dolls) + ", bodies=" + bodies().size()
                + ", displays=" + displays().size() + "]";
        tests.check(ok, "Decoy " + detail);
    }
}

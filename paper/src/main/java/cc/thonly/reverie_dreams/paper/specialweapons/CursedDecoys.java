package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.ofuda.OfudaModule;
import cc.thonly.reverie_dreams.paper.util.Ids;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import net.kyori.adventure.text.Component;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.tag.DamageTypeTags;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A disposable living target with a separate, non-persistent FIXED item model. */
final class CursedDecoys implements Listener {
    static final String ID = Ids.MOD_ID + ":cursed_decoy_doll";
    static final String DISPLAY = Ids.MOD_ID + ":holder/cursed_decoy_display";
    private final Map<UUID, Decoy> active = new HashMap<>();

    InteractionResult place(Player player, EquipmentSlot hand, Block clicked) {
        var held = player.getInventory().getItem(hand).clone();
        if (!player.isOnline() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR
                || player.hasCooldown(held) || !ID.equals(SpecialWeaponsModule.id(held)))
            return InteractionResult.FAIL;
        var world = player.getWorld();
        var area = player.getBoundingBox().expand(64);
        for (var decoy : active.values()) {
            var body = decoy.body;
            if (decoy.owner.equals(player.getUniqueId()) && body.isValid() && body.getWorld().equals(world)
                    && area.overlaps(body.getBoundingBox())) return InteractionResult.FAIL;
        }
        if (clicked.getY() + 2 >= world.getMaxHeight() || !clicked.getRelative(0, 1, 0).isReplaceable()
                || !clicked.getRelative(0, 2, 0).isReplaceable()) {
            player.sendMessage(Component.translatable("message.reverie_dreams.cursed_decoy.no_space"));
            return InteractionResult.FAIL;
        }
        var model = SpecialWeaponsModule.service().create(DISPLAY);
        if (model == null) return InteractionResult.FAIL;
        var at = clicked.getLocation().add(.5, 1, .5);
        at.setYaw(player.getYaw());
        var body = world.spawn(at, Mannequin.class, entity -> {
            entity.setPersistent(false);
            entity.setCollidable(false);
            entity.setInvisible(true);
            entity.setDescription(null);
            entity.setCustomNameVisible(false);
            entity.setCanPickupItems(false);
            entity.getAttribute(Attribute.STEP_HEIGHT).setBaseValue(0);
        });
        if (!body.isValid()) return InteractionResult.FAIL;
        ItemDisplay display = null;
        try {
            display = world.spawn(origin(at), ItemDisplay.class, entity -> {
                entity.setPersistent(false);
                entity.setItemStack(model);
                entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                entity.setTransformation(new Transformation(new Vector3f(0, .15f, 0), new Quaternionf(),
                        new Vector3f(1.25f), new Quaternionf()));
                entity.setTeleportDuration(1);
            });
            if (!display.isValid() || !body.isValid() || !held.equals(player.getInventory().getItem(hand)))
                return InteractionResult.FAIL;
            active.put(body.getUniqueId(), new Decoy(player.getUniqueId(), body, display));
        } finally {
            if (!active.containsKey(body.getUniqueId())) {
                body.remove();
                if (display != null) display.remove();
            }
        }
        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 160, 0, false, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 0, false, true, true));
        player.setCooldown(held, 400);
        if (player.getGameMode() != GameMode.CREATIVE)
            player.getInventory().setItem(hand, held.getAmount() == 1 ? null : held.asQuantity(held.getAmount() - 1));
        player.swingHand(hand);
        world.spawnParticle(Particle.SOUL, at.add(0, .9, 0), 16, .4, .5, .4, .02);
        world.playSound(at, Sound.PARTICLE_SOUL_ESCAPE, SoundCategory.PLAYERS, .8f, .9f);
        return InteractionResult.SUCCESS_AND_CANCEL;
    }

    private static Location origin(Location at) {
        // CursedDecoyRenderer doesn't apply the owner's yaw to the display.
        var origin = at.clone();
        origin.setYaw(0);
        origin.setPitch(0);
        return origin;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void fire(EntityDamageEvent event) {
        if (active.containsKey(event.getEntity().getUniqueId())
                && DamageTypeTags.IS_FIRE.isTagged(event.getDamageSource().getDamageType())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void interact(PlayerInteractEntityEvent event) {
        if (active.containsKey(event.getRightClicked().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void interactAt(PlayerInteractAtEntityEvent event) { interact(event); }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void died(EntityDeathEvent event) {
        var decoy = active.remove(event.getEntity().getUniqueId());
        if (decoy == null) return;
        event.setDroppedExp(0);
        event.getDrops().clear();
        decoy.detonate();
    }

    @EventHandler
    public void unload(EntitiesUnloadEvent event) {
        if (active.isEmpty()) return;
        for (var entity : event.getEntities()) {
            var decoy = active.remove(entity.getUniqueId());
            if (decoy != null) decoy.discard();
        }
    }

    @EventHandler
    public void tick(ServerTickEndEvent event) {
        if (active.isEmpty()) return;
        for (var decoy : List.copyOf(active.values())) {
            var body = decoy.body;
            if (!body.isValid() || !decoy.display.isValid() || !body.getWorld().equals(decoy.display.getWorld())) {
                active.remove(body.getUniqueId());
                decoy.discard();
                continue;
            }
            var at = origin(body.getLocation());
            if (!at.equals(decoy.display.getLocation())) decoy.display.teleport(at);
            if (body.getFireTicks() > 0) body.setFireTicks(0);
            if (++decoy.age % 10 == 0) decoy.taunt();
            if (decoy.age >= 300 && active.remove(body.getUniqueId(), decoy)) decoy.detonate();
        }
    }

    void disable() {
        for (var decoy : active.values()) decoy.discard();
        active.clear();
    }

    private static boolean eligible(Mob mob) {
        return mob.isValid() && !mob.isDead() && !(mob instanceof Tameable pet && pet.isTamed())
                && !OfudaModule.isBoss(mob);
    }

    private static final class Decoy {
        private final UUID owner;
        private final Mannequin body;
        private final ItemDisplay display;
        private int age;

        Decoy(UUID owner, Mannequin body, ItemDisplay display) {
            this.owner = owner;
            this.body = body;
            this.display = display;
        }

        void taunt() {
            var player = Bukkit.getPlayer(owner);
            var at = body.getLocation().add(0, .9, 0);
            var world = body.getWorld();
            world.spawnParticle(Particle.SOUL, at, 3, .35, .55, .35, .01);
            if (player == null) return;
            for (var entity : world.getNearbyEntities(body.getBoundingBox().expand(16))) {
                if (entity instanceof Mob mob && eligible(mob) && MobHostility.hostileTo(mob, player)
                        && mob.hasLineOfSight(body)) MobHostility.taunt(mob, body);
            }
        }

        void detonate() {
            try {
                var player = Bukkit.getPlayer(owner);
                var world = body.getWorld();
                var source = player == null ? DamageSource.builder(DamageType.MAGIC).build()
                        : DamageSource.builder(DamageType.INDIRECT_MAGIC).withCausingEntity(player).withDirectEntity(player).build();
                for (var entity : world.getNearbyEntities(body.getBoundingBox().expand(4))) {
                    if (!(entity instanceof Mob mob) || !eligible(mob)
                            || !(mob instanceof Enemy || MobHostility.hostileTo(mob, body))) continue;
                    mob.damage(6, source);
                    if (mob.isDead()) continue;
                    mob.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 200, 0));
                    mob.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 0));
                }
                var at = body.getLocation().add(0, .9, 0);
                world.spawnParticle(Particle.SOUL_FIRE_FLAME, at, 32, .6, .7, .6, .03);
                world.spawnParticle(Particle.ENCHANT, at, 24, .6, .7, .6, .05);
                world.playSound(at, Sound.PARTICLE_SOUL_ESCAPE, SoundCategory.PLAYERS, 1, .85f);
            } finally {
                discard();
            }
        }

        void discard() {
            display.remove();
            body.remove();
        }
    }
}

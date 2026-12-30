package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.util.Ids;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import net.kyori.adventure.text.Component;
import net.minecraft.world.entity.EntityType;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.PlayerLeashEntityEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Owner-only flight, recovery and reattachment. An ordinary client sees an invisible unsaddled carrier. */
final class MagicBrooms implements Listener {
    static final String ID = Ids.MOD_ID + ":magic_broom";
    static final String DISPLAY = Ids.MOD_ID + ":holder/magic_broom_display";
    private static final NamespacedKey FLIGHT = Ids.namespacedKey("touhou_people_can_fly");
    private final Map<UUID, BroomRide> rides = new HashMap<>();

    static boolean handles(String id) { return ID.equals(id) || DISPLAY.equals(id); }

    InteractionResult place(Player player, EquipmentSlot hand, Block clicked, BlockFace face) {
        var held = player.getInventory().getItem(hand).clone();
        if (!ID.equals(SpecialWeaponsModule.id(held)) || held.getAmount() != 1
                || player.isDead() || player.getGameMode() == GameMode.SPECTATOR || player.hasCooldown(held)
                || CraftItemStack.asNMSCopy(held).isBroken() || clicked.getY() + 1 >= clicked.getWorld().getMaxHeight())
            return InteractionResult.FAIL;
        var level = ((CraftWorld) clicked.getWorld()).getHandle();
        var handle = new net.minecraft.world.entity.animal.pig.Pig(EntityType.PIG, level);
        handle.setPos(clicked.getX() + .5, clicked.getY() + 1, clicked.getZ() + .5);
        var pig = (Pig) handle.getBukkitEntity();
        var ride = BroomRide.create(pig, player, held);
        if (!level.noCollision(handle, handle.getBoundingBox())
                || !new EntityPlaceEvent(pig, player, clicked, face, hand).callEvent()
                || !level.addFreshEntity(handle, CreatureSpawnEvent.SpawnReason.CUSTOM)) return InteractionResult.FAIL;
        boolean accepted = false;
        try {
            if (!pig.isValid() || !ride.updateDisplay() || !pig.isValid() || !player.isOnline()
                    || !held.equals(player.getInventory().getItem(hand))) return InteractionResult.FAIL;
            if (player.getGameMode() != GameMode.CREATIVE) player.getInventory().setItem(hand, null);
            rides.put(pig.getUniqueId(), ride);
            accepted = true;
        } finally {
            if (!accepted) {
                pig.remove();
                ride.clear();
            }
        }
        player.swingHand(hand);
        return InteractionResult.SUCCESS_AND_CANCEL;
    }

    private static boolean marked(Entity entity) {
        return entity instanceof Pig pig && BroomRide.marked(pig);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void interact(PlayerInteractEntityEvent event) {
        var body = event.getRightClicked();
        if (!marked(body)) return;
        event.setCancelled(true); // Do not let the pig consume food or a saddle.
        var player = event.getPlayer();
        var ride = rides.get(body.getUniqueId());
        if (ride == null || !body.isEmpty() || player.isSneaking() || player.isInsideVehicle()
                || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) return;
        if (!ride.permits(player)) {
            player.sendMessage(Component.translatable("message.reverie_dreams.magic_broom.not_owner"));
            return;
        }
        if (!body.addPassenger(player)) return;
        player.getPersistentDataContainer().set(FLIGHT, PersistentDataType.BYTE, (byte) 1);
        var advancement = Bukkit.getAdvancement(FLIGHT);
        if (advancement != null && advancement.getCriteria().contains("riding_broom"))
            player.getAdvancementProgress(advancement).awardCriteria("riding_broom");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void interactAt(PlayerInteractAtEntityEvent event) { interact(event); }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void mounting(EntityMountEvent event) {
        var pig = event.getMount();
        if (!marked(pig)) return;
        var ride = rides.get(pig.getUniqueId());
        if (!(event.getEntity() instanceof Player player) || ride == null || !ride.permits(player)
                || pig.getPassengers().stream().anyMatch(other -> !other.equals(player))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void dismount(EntityDismountEvent event) {
        var ride = rides.get(event.getDismounted().getUniqueId());
        if (ride != null) ride.dismount();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void damage(EntityDamageEvent event) {
        if (!marked(event.getEntity())) return;
        var ride = rides.get(event.getEntity().getUniqueId());
        if (ride == null || ride.returning() || event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            event.setCancelled(true);
            return;
        }
        var source = event.getDamageSource();
        if (!(source.getCausingEntity() instanceof Player player)) return;
        if (!ride.permits(player)) {
            event.setCancelled(true);
        } else if (player.isSneaking() && player.equals(source.getDirectEntity())) {
            event.setCancelled(true);
            ride.recover();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void death(EntityDeathEvent event) {
        if (!marked(event.getEntity())) return;
        var ride = rides.get(event.getEntity().getUniqueId());
        event.getDrops().clear();
        event.setDroppedExp(0);
        if (ride != null && !ride.returning()) event.getDrops().add(ride.item());
    }

    @EventHandler(ignoreCancelled = true)
    public void transform(EntityTransformEvent event) {
        if (marked(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void leash(PlayerLeashEntityEvent event) {
        if (marked(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler
    public void tick(ServerTickEndEvent event) {
        if (rides.isEmpty()) return;
        for (var entry : List.copyOf(rides.entrySet())) {
            if (!entry.getValue().tick() && rides.remove(entry.getKey(), entry.getValue())) entry.getValue().clear();
        }
    }

    void restore() {
        for (var world : Bukkit.getWorlds()) world.getEntitiesByClass(Pig.class).forEach(this::track);
    }

    private void track(Pig pig) {
        if (!BroomRide.marked(pig) || rides.containsKey(pig.getUniqueId())) return;
        try {
            rides.put(pig.getUniqueId(), BroomRide.restore(pig));
        } catch (IllegalArgumentException failure) {
            Bukkit.getLogger().warning("Cannot restore magic broom " + pig.getUniqueId() + ": " + failure.getMessage());
        }
    }

    @EventHandler
    public void load(EntitiesLoadEvent event) {
        for (var entity : event.getEntities()) if (entity instanceof Pig pig) track(pig);
    }

    @EventHandler
    public void unload(EntitiesUnloadEvent event) {
        for (var entity : event.getEntities()) {
            if (!(entity instanceof Pig)) continue;
            var ride = rides.remove(entity.getUniqueId());
            if (ride != null) ride.clear();
        }
    }

    void disable() {
        rides.values().forEach(BroomRide::clear);
        rides.clear();
    }
}

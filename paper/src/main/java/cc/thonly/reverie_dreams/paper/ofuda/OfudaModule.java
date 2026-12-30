package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.event.entity.EntityMoveEvent;
import net.momirealms.craftengine.core.block.behavior.BlockBehaviors;
import net.momirealms.craftengine.core.item.behavior.ItemBehaviors;
import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

public final class OfudaModule implements Listener {
    private static boolean registered;
    private static OfudaModule instance;
    final PaperProjectiles projectiles = new PaperProjectiles();
    final BoundaryTravel travel;
    final GapDialog gapDialog = new GapDialog();
    private final Set<Mob> targeting = Collections.newSetFromMap(new WeakHashMap<>());
    private BukkitTask task;

    private OfudaModule(JavaPlugin plugin) { travel = new BoundaryTravel(plugin); }

    public static void registerTypes() {
        if (registered) return;
        ItemBehaviors.register(Ids.key("gap_ball"), (pack, path, id, section) -> new GapBall());
        ItemBehaviors.register(Ids.key("ofuda_item"), (pack, path, id, section) -> new OfudaItem(id));
        ItemBehaviors.register(Ids.key("ofuda_block_item"), (pack, path, id, section) -> new OfudaBlockItem(id));
        BlockBehaviors.register(Ids.key("placed_ofuda"), (block, section) -> new OfudaBlock(block));
        BlockBehaviors.register(Ids.key("boundary_statue"), (block, section) -> new BoundaryStatue(block));
        registered = true;
    }

    public static void enable(JavaPlugin plugin) {
        if (instance != null) return;
        instance = new OfudaModule(plugin);
        Bukkit.getPluginManager().registerEvents(instance, plugin);
        Bukkit.getPluginManager().registerEvents(instance.projectiles, plugin);
        Bukkit.getPluginManager().registerEvents(instance.travel, plugin);
        Bukkit.getPluginManager().registerEvents(instance.gapDialog, plugin);
        instance.task = Bukkit.getScheduler().runTaskTimer(plugin, instance::tick, 1, 1);
    }

    public static void disable() {
        if (instance == null) return;
        instance.task.cancel();
        HandlerList.unregisterAll(instance);
        HandlerList.unregisterAll(instance.travel);
        HandlerList.unregisterAll(instance.gapDialog);
        HandlerList.unregisterAll(instance.projectiles);
        instance.travel.close();
        instance.projectiles.clear();
        instance.targeting.clear();
        instance = null;
    }

    public static boolean isSupernatural(LivingEntity entity) { return OfudaEffects.supernatural(entity); }

    public static boolean isBoss(LivingEntity entity) { return OfudaEffects.boss(entity); }

    static OfudaModule instance() { return instance; }
    static boolean enabled() { return instance != null; }

    private void tick() {
        projectiles.tick();
        travel.tick();
        if (Bukkit.getCurrentTick() % 10 != 0 || targeting.isEmpty()) return;
        // A target can walk into a ward after acquisition, even while the attacker remains outside.
        targeting.removeIf(mob -> !mob.isValid() || mob.getTarget() == null);
        if (!OfudaController.hasWards()) return;
        for (var mob : List.copyOf(targeting)) {
            var target = mob.getTarget();
            if (target != null && protectedTarget(mob, target)) mob.setTarget(null);
        }
    }

    private static boolean protectedTarget(Mob mob, LivingEntity target) {
        return OfudaController.hasWards() && OfudaEffects.hostile(mob, target)
                && !OfudaEffects.boss(mob) && OfudaController.protects(target.getLocation());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void protect(EntityTargetLivingEntityEvent event) {
        if (event.getEntity() instanceof Mob mob && event.getTarget() != null && protectedTarget(mob, event.getTarget()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void track(EntityTargetLivingEntityEvent event) {
        if (event.getEntity() instanceof Mob mob) {
            if (event.getTarget() != null) targeting.add(mob);
            else targeting.remove(mob);
        }
    }

    @EventHandler public void load(EntitiesLoadEvent event) {
        for (var entity : event.getEntities()) if (entity instanceof Mob mob && mob.getTarget() != null) targeting.add(mob);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void move(EntityMoveEvent event) {
        if (!event.hasChangedPosition() || !OfudaEffects.sealed(event.getEntity())) return;
        event.setCancelled(true);
        event.getEntity().setVelocity(new Vector());
        if (event.getEntity() instanceof Mob mob) mob.getPathfinder().stopPathfinding();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void teleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof LivingEntity living && OfudaEffects.sealed(living)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void damage(EntityDamageEvent event) {
        if (event.getEntity() instanceof LivingEntity living && event.getFinalDamage() > 0 && OfudaEffects.sealed(living))
            OfudaEffects.release(living);
    }
}

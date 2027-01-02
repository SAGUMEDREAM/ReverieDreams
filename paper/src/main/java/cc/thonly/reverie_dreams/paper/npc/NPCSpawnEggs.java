package cc.thonly.reverie_dreams.paper.npc;

import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.event.block.BlockPreDispenseEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.Bukkit;
import org.bukkit.Effect;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameEvent;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Dispenser;
import org.bukkit.block.data.Directional;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** The redirect entity in the Mod only lives one tick. Paper creates the resulting companion directly. */
final class NPCSpawnEggs implements Listener {
    private final NPCService service;
    private final Map<Key, NPCRole> eggs = new HashMap<>();
    private final Set<UUID> used = new HashSet<>();
    private int tick;

    NPCSpawnEggs(NPCService service) {
        this.service = service;
        for (var role : service.roles()) {
            String name = role.id().substring(Ids.MOD_ID.length() + 1);
            eggs.put(Ids.key("redirecting/" + name + "_spawn_egg"), role);
        }
    }

    private NPCRole identify(ItemStack stack) {
        return stack == null || stack.isEmpty() ? null : eggs.get(CraftEngineItems.getCustomItemId(stack));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void use(PlayerInteractEvent event) {
        var hand = event.getHand();
        var player = event.getPlayer();
        boolean air = event.getAction() == Action.RIGHT_CLICK_AIR;
        if (hand == null || (!air && event.getAction() != Action.RIGHT_CLICK_BLOCK)
                || event.useItemInHand() == Event.Result.DENY || player.getGameMode() == GameMode.SPECTATOR) return;
        var role = identify(event.getItem());
        if (role == null) return;
        var inventory = player.getInventory();
        var held = inventory.getItem(hand).clone();
        if (identify(held) != role || player.hasCooldown(held)) return;
        var handle = ((CraftPlayer) player).getHandle();
        Block block = event.getClickedBlock();
        BlockFace face = event.getBlockFace();
        // Paper's use-item packet first traces without fluids. A block behind the source can
        // therefore be marked DENY while the item is still usable. Never use that solid block.
        boolean liquidUse = air || event.useInteractedBlock() == Event.Result.DENY;
        if (liquidUse) {
            var hit = player.rayTraceBlocks(handle.blockInteractionRange(), FluidCollisionMode.SOURCE_ONLY);
            if (hit == null || hit.getHitBlock() == null || !hit.getHitBlock().isLiquid()) return;
            block = hit.getHitBlock();
            face = hit.getHitBlockFace();
        } else if (block == null) return;
        boolean spawner = block.getType() == Material.SPAWNER || block.getType() == Material.TRIAL_SPAWNER;
        if (!liquidUse && !spawner && block.getType().isInteractable() && !player.isSneaking()) return;
        var level = ((CraftWorld) block.getWorld()).getHandle();
        var pos = position(block);
        if (face == null || !face.isCartesian() || !level.mayInteract(handle, pos)
                || !handle.mayUseItemAt(pos, Direction.valueOf(face.name()), handle.getItemInHand(
                hand == EquipmentSlot.HAND
                        ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND))) return;
        event.setCancelled(true);
        // Both hands and the air-use packet can follow one physical click on the neutral carrier.
        int now = Bukkit.getCurrentTick();
        if (tick != now) { tick = now; used.clear(); }
        if (!used.add(player.getUniqueId())) return;
        boolean creative = player.getGameMode() == GameMode.CREATIVE;
        if (spawner) {
            if (!NPCSpawners.change(block, role)) return;
            if (!creative) inventory.setItem(hand, held.subtract());
            block.getWorld().sendGameEvent(player, GameEvent.BLOCK_CHANGE, block.getLocation().toVector());
        } else {
            boolean adjacent = !liquidUse && !block.getCollisionShape().getBoundingBoxes().isEmpty();
            var target = adjacent ? block.getRelative(face) : block;
            var location = location(target, !liquidUse, adjacent && face == BlockFace.UP);
            if (location == null || !service.spawnFromEgg(role, location, SpawnReason.SPAWNER_EGG, () -> {
                if (!player.isOnline() || !held.equals(inventory.getItem(hand))) return false;
                if (!creative) inventory.setItem(hand, held.subtract());
                return true;
            })) return;
            target.getWorld().sendGameEvent(player, GameEvent.ENTITY_PLACE, target.getLocation().toVector());
        }
        player.swingHand(hand);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void dispense(BlockPreDispenseEvent event) {
        var block = event.getBlock();
        if (block.getType() != Material.DISPENSER) return;
        var role = identify(event.getItemStack());
        if (role == null) return;
        // Cancel before vanilla splits the stack. Keep the normal protection/cancellation hook.
        event.setCancelled(true);
        int slot = event.getSlot();
        var inventory = ((Dispenser) block.getState(false)).getInventory();
        var item = inventory.getItem(slot);
        if (identify(item) != role) return;
        var held = item.clone();
        var face = ((Directional) block.getBlockData()).getFacing();
        var target = block.getRelative(face);
        var location = location(target, face != BlockFace.UP, false);
        if (location == null) return;
        var hook = new BlockDispenseEvent(block, held.asOne(), new Vector());
        if (!hook.callEvent() || !hook.getItem().equals(held.asOne()) || !held.equals(inventory.getItem(slot))) return;
        if (service.spawnFromEgg(role, location, SpawnReason.DISPENSE_EGG, () -> {
            if (block.getType() != Material.DISPENSER || !held.equals(inventory.getItem(slot))) return false;
            inventory.setItem(slot, held.subtract());
            return true;
        })) {
            block.getWorld().sendGameEvent(null, GameEvent.ENTITY_PLACE, block.getLocation().toVector());
            block.getWorld().playEffect(block.getLocation(), Effect.CLICK1, 0);
            block.getWorld().playEffect(block.getLocation(), Effect.SMOKE, face);
        }
    }

    private static BlockPos position(Block block) {
        return new BlockPos(block.getX(), block.getY(), block.getZ());
    }

    private static Location location(Block block, boolean align, boolean above) {
        var world = block.getWorld();
        var pos = position(block);
        var level = ((CraftWorld) world).getHandle();
        var location = block.getLocation().add(.5, 0, .5);
        if (!level.isInWorldBounds(pos) || !world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)
                || !world.getWorldBorder().isInside(location)) return null;
        if (align) {
            // EntityType.getYOffset with the redirecting Mob's default dimensions, including lower slabs.
            var space = new AABB(pos).expandTowards(0, above ? -1 : 0, 0);
            var box = EntityType.PLAYER.getDimensions()
                    .makeBoundingBox(location.getX(), pos.getY() + 1, location.getZ());
            double delta = Shapes.collide(Direction.Axis.Y, box, level.getCollisions(null, space), above ? -2 : -1);
            location.add(0, 1 + delta, 0);
        }
        location.setYaw(ThreadLocalRandom.current().nextFloat() * 360 - 180);
        return location;
    }
}

package cc.thonly.reverie_dreams.paper.photography;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.minecraft.world.InteractionHand;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.WeakHashMap;

public final class PhotographyModule implements Listener {
    private static PhotographyModule instance;
    private final TenguCamera camera;
    private final BukkitTask task;
    private final Map<Player, Integer> lastUse = new WeakHashMap<>();

    private PhotographyModule(JavaPlugin plugin) {
        camera = new TenguCamera(plugin.getLogger());
        task = Bukkit.getScheduler().runTaskTimer(plugin, camera::tick, 1, 1);
    }

    public static void enable(JavaPlugin plugin) {
        if (instance != null) return;
        instance = new PhotographyModule(plugin);
        Bukkit.getPluginManager().registerEvents(instance, plugin);
    }

    public static void disable() {
        if (instance == null) return;
        HandlerList.unregisterAll(instance);
        instance.task.cancel();
        instance.camera.clear();
        instance = null;
    }

    static void shutter(Player player) {
        var at = player.getLocation().getBlock().getLocation().add(.5, .5, .5);
        player.getWorld().playSound(at, Ids.MOD_ID + ":photo", SoundCategory.PLAYERS, 1, 1);
    }

    // Use a shulker base for native non-nesting while preventing the carrier from becoming a real block.
    private static boolean album(ItemStack stack) {
        return stack.getType() == Material.SHULKER_BOX
                && Ids.key("photo_album").equals(CraftEngineItems.getCustomItemId(stack));
    }

    @EventHandler(ignoreCancelled = true)
    public void place(BlockPlaceEvent event) {
        if (album(event.getItemInHand())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void dispense(BlockDispenseEvent event) {
        if (album(event.getItem())) event.setCancelled(true);
    }

    // RIGHT_CLICK_AIR may already have DENY on the block. Only the item result determines cancellation.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void interact(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick() || event.useItemInHand() == Event.Result.DENY
                || event.getHand() == null || !event.hasItem()) return;
        var player = (CraftPlayer) event.getPlayer();
        if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) return;
        var key = CraftEngineItems.getCustomItemId(event.getItem());
        if (key == null || !key.namespace().equals(Ids.MOD_ID)) return;
        String id = key.value();
        if (!id.equals("tengu_camera") && !id.equals("photo_album") && !id.equals("himekaidou_hatates_phone")) return;
        var block = event.getClickedBlock();
        if (block != null && !player.isSneaking() && block.getType().isInteractable()
                && event.useInteractedBlock() != Event.Result.DENY) return;
        var slot = event.getHand();
        var held = player.getInventory().getItem(slot);
        event.setCancelled(true);
        if (held.getAmount() != 1 || !held.equals(event.getItem()) || player.hasCooldown(held)) return;

        // One vanilla click can send a block packet followed by item use and a second hand.
        int tick = Bukkit.getCurrentTick();
        if (lastUse.getOrDefault(player, -1) == tick) return;
        var hand = slot == EquipmentSlot.HAND
                ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        boolean consumed = switch (id) {
            case "tengu_camera" -> camera.use(player, slot);
            case "photo_album" -> PhotoAlbum.use(player.getHandle(), hand);
            case "himekaidou_hatates_phone" -> {
                HatateFlash.use(player.getHandle(), hand);
                yield true;
            }
            default -> false;
        };
        if (consumed) lastUse.put(player, tick);
    }
}

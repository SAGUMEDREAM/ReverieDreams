package cc.thonly.reverie_dreams.paper.workshop;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.momirealms.craftengine.bukkit.api.BukkitAdaptor;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.bukkit.plugin.BukkitCraftEngine;
import net.momirealms.craftengine.core.block.behavior.BlockBehaviors;
import net.momirealms.craftengine.core.entity.player.InteractionHand;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import net.momirealms.craftengine.core.world.BlockPos;
import net.momirealms.craftengine.libraries.antigrieflib.Flag;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class WorkshopModule implements Listener {
    private static final Set<WorkshopController> LOADED = new HashSet<>();
    private static final Set<WorkshopController> CHANGED = new HashSet<>();
    private static WorkshopModule instance;
    private static boolean registered;

    private final WorkshopRecipes recipes = new WorkshopRecipes();
    private final JavaPlugin plugin;
    private final BukkitTask ticker;

    private WorkshopModule(JavaPlugin plugin) {
        this.plugin = plugin;
        ticker = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
    }

    public static void registerTypes() {
        if (registered) return;
        BlockBehaviors.register(Ids.key("workshop"), WorkshopBlockBehavior.FACTORY);
        registered = true;
    }

    public static void enable(JavaPlugin plugin) {
        if (instance != null) return;
        instance = new WorkshopModule(plugin);
        Bukkit.getPluginManager().registerEvents(instance, plugin);
        CHANGED.addAll(LOADED);
    }

    public static void disable() {
        if (instance == null) return;
        instance.ticker.cancel();
        HandlerList.unregisterAll(instance);
        instance = null;
        for (var station : List.copyOf(LOADED)) station.onUnload();
        CHANGED.clear();
    }

    static boolean enabled() { return instance != null; }
    static void loaded(WorkshopController host) {
        LOADED.add(host);
        queueRender(host);
    }
    static void queueRender(WorkshopController host) { CHANGED.add(host); }

    static void unloaded(WorkshopController host) {
        CHANGED.remove(host);
        LOADED.remove(host);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof WorkshopMenu menu
                    && menu.host() == host) player.closeInventory();
        }
    }

    public static WorkshopController controllerAt(Block block) {
        WorkshopController.requireThread();
        if (!block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) return null;
        var entity = BukkitAdaptor.adapt(block.getWorld()).storageWorld().getBlockEntityAtIfLoaded(
                new BlockPos(block.getX(), block.getY(), block.getZ()));
        return entity == null ? null : entity.controller.get(WorkshopController.class, 0);
    }

    private void tick() {
        // Wait until CE has finished placing/loading its block before spawning any displays.
        if (!CHANGED.isEmpty()) {
            var queued = List.copyOf(CHANGED);
            CHANGED.clear();
            queued.forEach(WorkshopController::render);
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof WorkshopMenu menu)) continue;
            if (!valid(player, menu.host())) player.closeInventory();
            else if (player.getTicksLived() % 10 == 0) menu.refreshStatus();
        }
    }

    static boolean valid(Player player, WorkshopController host) {
        if (!host.available() || !player.isOnline() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) return false;
        var center = host.location();
        return player.getWorld() == center.getWorld() && player.getLocation().distanceSquared(center) <= 64
                && controllerAt(center.getBlock()) == host
                && BukkitCraftEngine.instance().antiGriefProvider().test(player, Flag.OPEN_CONTAINER, center);
    }

    static List<WorkshopRecipes.Recipe> recipes(WorkshopKind kind) { return instance.recipes.recipes(kind); }

    static WorkshopRecipes.Recipe recipe(WorkshopKind kind, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        var custom = CraftEngineItems.getCustomItemId(stack);
        String id = custom == null ? stack.getType().getKey().toString() : custom.asString();
        return instance.recipes.match(kind, id);
    }

    static ItemStack build(String id, int count) {
        if (id.startsWith("minecraft:")) {
            var material = Material.matchMaterial(id);
            return material == null || !material.isItem() ? null : ItemStack.of(material, count);
        }
        var definition = CraftEngineItems.byId(id);
        return definition == null ? null : definition.buildBukkitItem().asQuantity(count);
    }

    static InteractionResult interact(Player player, InteractionHand hand, WorkshopController host) {
        if (!valid(player, host)) return InteractionResult.FAIL;
        EquipmentSlot slot = hand == InteractionHand.OFF_HAND ? EquipmentSlot.OFF_HAND : EquipmentSlot.HAND;
        var held = player.getInventory().getItem(slot);
        boolean canBuild = ((CraftPlayer) player).getHandle().mayBuild();
        if (held != null && !held.isEmpty()) {
            if (!canBuild || recipe(host.kind(), held) == null) return InteractionResult.PASS;
            if (!host.insert(held)) return InteractionResult.FAIL;
            if (player.getGameMode() != GameMode.CREATIVE) {
                player.getInventory().setItem(slot, held.getAmount() == 1 ? null : held.asQuantity(held.getAmount() - 1));
            }
            transfer(host, false);
        } else if (canBuild && (player.isSneaking() || host.item(4) != null)) {
            var item = host.take();
            if (item != null) {
                player.getInventory().addItem(item).values().forEach(leftover ->
                        player.getWorld().dropItemNaturally(player.getLocation(), leftover));
                transfer(host, true);
            }
        } else if (canBuild && !host.kind().tray() && host.item(0) != null) {
            host.grind();
        } else {
            new WorkshopMenu(player, host, 0).open();
            host.sound(Sound.ITEM_BOOK_PAGE_TURN, .35f, 1);
        }
        return InteractionResult.SUCCESS_AND_CANCEL;
    }

    private static void transfer(WorkshopController host, boolean taking) {
        Sound sound = !host.kind().tray() ? Sound.BLOCK_STONE_PLACE
                : taking ? Sound.ITEM_BUNDLE_REMOVE_ONE : Sound.ITEM_BUNDLE_INSERT;
        host.sound(sound, .35f, taking ? 1.1f : .95f);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void click(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof WorkshopMenu menu)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= menu.getInventory().getSize() || menu.getInventory().getItem(slot) == null) return;
        switch (event.getClick()) {
            case LEFT, RIGHT -> Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.getOpenInventory().getTopInventory().getHolder() == menu) menu.click(slot);
            });
            default -> { }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof WorkshopMenu) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void move(InventoryMoveItemEvent event) {
        if (event.getSource().getHolder() instanceof WorkshopMenu
                || event.getDestination().getHolder() instanceof WorkshopMenu) event.setCancelled(true);
    }

    private static boolean protect(Block block) {
        var host = controllerAt(block);
        return host != null && host.quarantined();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void breaking(BlockBreakEvent event) {
        if (protect(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void explode(BlockExplodeEvent event) { event.blockList().removeIf(WorkshopModule::protect); }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void explode(EntityExplodeEvent event) { event.blockList().removeIf(WorkshopModule::protect); }
}

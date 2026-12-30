package cc.thonly.reverie_dreams.paper.wardrobe;

import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Slot;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Owner-only accessory inventory. Normal armour, elytra and the offhand are not consumed as slots. */
public final class WardrobeModule implements Listener {
    private final Map<UUID, CombatCharm> capes = new HashMap<>();
    private final Map<UUID, WardrobeRenderer> outfits = new HashMap<>();
    private final Map<Location, WingRitual> rituals = new HashMap<>();
    private WearableCatalog catalog;
    private JavaPlugin plugin;
    private BukkitTask task;

    public void enable(JavaPlugin plugin) {
        this.plugin = plugin;
        catalog = new WearableCatalog();
        Bukkit.getPluginManager().registerEvents(this, plugin);
        for (var player : Bukkit.getOnlinePlayers()) restore(player);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 2L);
    }

    public void disable() {
        if (task != null) task.cancel();
        for (var player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Menu) player.closeInventory();
        }
        outfits.values().forEach(WardrobeRenderer::close);
        outfits.clear();
        capes.clear();
        rituals.values().forEach(WingRitual::close);
        rituals.clear();
        HandlerList.unregisterAll(this);
    }

    private void tick() {
        for (var id : List.copyOf(outfits.keySet())) {
            var player = Bukkit.getPlayer(id);
            if (player == null) { remove(id); continue; }
            try { outfits.get(id).update(player); }
            catch (RuntimeException error) {
                remove(id);
                plugin.getLogger().warning("Stopped wearable displays for " + id + " (" + error.getClass().getSimpleName() + ")");
            }
        }
        rituals.entrySet().removeIf(entry -> {
            try { if (entry.getValue().tick()) return false; }
            catch (RuntimeException failure) { plugin.getLogger().warning("Unable to render altar ritual at " + entry.getKey()); }
            entry.getValue().close();
            return true;
        });
    }

    /** A short visual only. It cannot affect the committed recipe or expose stacks as drops. */
    public void ritual(Location center, String recipe, List<ItemStack> ingredients) {
        var piece = catalog.find(recipe);
        cancelRitual(center);
        if (piece == null || piece.slot() != Slot.WINGS) return;
        rituals.put(center.clone(), new WingRitual(plugin, center, piece, ingredients));
    }

    public void cancelRitual(Location center) {
        var prior = rituals.remove(center);
        if (prior != null) prior.close();
    }

    public CombatCharm activeCape(Player player) {
        return capes.getOrDefault(player.getUniqueId(), CombatCharm.NONE);
    }

    private void updateCape(Player player, WardrobeInventory state) {
        if (state.cape() == CombatCharm.NONE) capes.remove(player.getUniqueId());
        else capes.put(player.getUniqueId(), state.cape());
    }

    private void remove(UUID id) {
        var previous = outfits.remove(id);
        if (previous != null) previous.close();
    }

    private void refresh(Player player, WardrobeInventory state) {
        remove(player.getUniqueId());
        updateCape(player, state);
        var renderer = new WardrobeRenderer(plugin, state);
        if (!renderer.empty()) outfits.put(player.getUniqueId(), renderer);
    }

    private WardrobeInventory read(Player player) {
        try { return WardrobeInventory.read(player.getPersistentDataContainer(), catalog); }
        catch (RuntimeException failure) {
            capes.remove(player.getUniqueId());
            plugin.getLogger().warning("Preserved unreadable wardrobe for " + player.getUniqueId());
            player.sendMessage(text("unavailable", "饰品数据暂不可用，已保留原数据"));
            return null;
        }
    }

    private void restore(Player player) {
        var state = read(player);
        if (state != null) refresh(player, state);
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) { restore(event.getPlayer()); }
    @EventHandler public void onQuit(PlayerQuitEvent event) {
        var id = event.getPlayer().getUniqueId();
        capes.remove(id);
        remove(id);
    }
    @EventHandler public void onWorld(PlayerChangedWorldEvent event) { restore(event.getPlayer()); }
    @EventHandler public void onRespawn(PlayerRespawnEvent event) { restore(event.getPlayer()); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        var outfit = outfits.get(event.getPlayer().getUniqueId());
        if (outfit != null) outfit.close();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        var player = event.getEntity();
        remove(player.getUniqueId());
        capes.remove(player.getUniqueId());
        if (event.getKeepInventory()) return;
        var state = read(player);
        if (state == null) return;
        var drops = new ArrayList<ItemStack>();
        for (var slot : Slot.values()) {
            var item = state.item(slot);
            if (item != null && !item.containsEnchantment(Enchantment.VANISHING_CURSE)) drops.add(item);
        }
        event.getDrops().addAll(drops);
        WardrobeInventory.clear(player.getPersistentDataContainer());
    }

    private static boolean allowed(Player player) {
        return player.isOnline() && !player.isDead() && player.getGameMode() != GameMode.SPECTATOR;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_AIR
                || event.useItemInHand() == Event.Result.DENY) return;
        var player = event.getPlayer();
        var slot = catalog.slot(WardrobeInventory.id(event.getItem()));
        if (slot == null || !allowed(player)) return;
        event.setCancelled(true);
        var state = read(player);
        if (state == null) return;
        if (player.isSneaking() || state.item(slot) != null) open(player);
        else exchange(player, state, slot, player.getInventory().getHeldItemSlot());
    }

    public void open(Player player) {
        if (!allowed(player)) return;
        var state = read(player);
        if (state == null) return;
        var menu = new Menu(player.getUniqueId());
        menu.render(state);
        player.openInventory(menu.inventory);
    }

    /** Swap the physical stack at exactly one storage index. No cursor operations or generated refunds. */
    private WardrobeInventory exchange(Player player, WardrobeInventory state, Slot slot, int index) {
        if (index < 0 || index >= 36) {
            player.sendActionBar(text("full", "请先腾出一个背包空位"));
            return state;
        }
        var inventory = player.getInventory();
        var replacement = inventory.getItem(index);
        var old = state.item(slot);
        WardrobeInventory next;
        try { next = state.replace(slot, replacement, player.getGameMode() == GameMode.CREATIVE); }
        catch (IllegalArgumentException blocked) { return state; }
        var pdc = player.getPersistentDataContainer();
        next.store(pdc);
        try { inventory.setItem(index, old); }
        catch (RuntimeException failed) {
            state.store(pdc);
            throw failed;
        }
        if (slot == Slot.CAPE) updateCape(player, next);
        else refresh(player, next);
        player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_LEATHER, .7f, 1);
        return next;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void click(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !allowed(player) || !menu.owner.equals(player.getUniqueId())
                || player.getOpenInventory().getTopInventory().getHolder() != menu
                || !WardrobeInventory.empty(event.getCursor())) return;
        if (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT
                && event.getClick() != ClickType.SHIFT_LEFT && event.getClick() != ClickType.SHIFT_RIGHT) return;
        int raw = event.getRawSlot();
        var state = read(player);
        if (state == null) return;
        if (raw >= 9) {
            int index = event.getSlot();
            if (index < 0 || index >= 36 || !player.getInventory().equals(event.getClickedInventory())) return;
            var slot = catalog.slot(WardrobeInventory.id(player.getInventory().getItem(index)));
            if (slot != null) state = exchange(player, state, slot, index);
        } else {
            if (raw == 8) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline() && player.getOpenInventory().getTopInventory().getHolder() == menu) player.closeInventory();
                });
                return;
            }
            var slot = Slot.at(raw);
            if (slot == null) return;
            if (event.getClick().isRightClick()) {
                if (slot == Slot.CAPE) return;
                state = state.toggle(slot);
                state.store(player.getPersistentDataContainer());
                refresh(player, state);
            } else if (state.item(slot) != null) state = exchange(player, state, slot, player.getInventory().firstEmpty());
        }
        menu.render(state);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu) event.setCancelled(true);
    }

    private static Component text(String key, String fallback) {
        return Component.translatable("gui.reverie_dreams.paper.wardrobe." + key).fallback(fallback);
    }

    private static final class Menu implements InventoryHolder {
        final UUID owner;
        final Inventory inventory;

        Menu(UUID owner) {
            this.owner = owner;
            inventory = Bukkit.createInventory(this, 9, text("title", "饰品"));
        }

        void render(WardrobeInventory state) {
            var help = new ItemStack(Material.BOOK);
            help.editMeta(meta -> meta.displayName(text("equip", "点击背包中的饰品穿戴或替换")));
            inventory.setItem(0, help);
            for (var slot : Slot.values()) {
                var item = state.item(slot);
                var label = Component.translatable(slot.translation).fallback(slot.label);
                boolean empty = item == null;
                if (empty) item = new ItemStack(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
                item.editMeta(meta -> {
                    var lore = new ArrayList<Component>();
                    if (empty) meta.displayName(label);
                    else {
                        lore.add(label.color(NamedTextColor.AQUA));
                        lore.add(text("take", "左键卸下"));
                    }
                    if (slot != Slot.CAPE) lore.add(state.visible(slot) ? text("hide", "右键隐藏") : text("show", "右键显示"));
                    meta.lore(lore);
                });
                inventory.setItem(slot.menuIndex(), item);
            }
            var close = new ItemStack(Material.BARRIER);
            close.editMeta(meta -> meta.displayName(Component.translatable("gui.close").fallback("关闭")));
            inventory.setItem(8, close);
        }

        @Override public Inventory getInventory() { return inventory; }
    }
}

package cc.thonly.reverie_dreams.paper.npc;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.UUID;

/** Read-only icon inventory. Slot mapping and ownership follow NPCOutfitGui and NPCSimpleEntity. */
final class NPCOutfitMenu extends NPCInteraction.Menu {
    private static final List<Material> COLORS = List.of(Material.RED_BANNER, Material.ORANGE_BANNER,
            Material.YELLOW_BANNER, Material.LIME_BANNER, Material.LIGHT_BLUE_BANNER, Material.BLUE_BANNER,
            Material.PURPLE_BANNER);
    final UUID npc;
    private final NPCRole role;
    private final NPCService service;
    private NPCOutfit displayed;
    private int page;

    private NPCOutfitMenu(Player player, UUID npc, NPCRole role, NPCService service) {
        super(player.getUniqueId());
        this.npc = npc;
        this.role = role;
        this.service = service;
    }

    static void open(JavaPlugin plugin, NPCService service, Player player, UUID npc) {
        NPCRole role;
        try { role = service.roleOf(service.carrier(npc)); }
        catch (IllegalArgumentException | IllegalStateException gone) { return; }
        var menu = new NPCOutfitMenu(player, npc, role, service);
        if (!menu.valid(player)) return;
        menu.inventory = Bukkit.createInventory(menu, 27, text("title", "%s的衣装", role.displayName()));
        menu.render();
        player.openInventory(menu.inventory);
        plugin.getServer().getScheduler().runTaskTimer(plugin, task -> {
            if (!menu.current(player)) task.cancel();
            else if (!menu.valid(player)) {
                task.cancel();
                player.closeInventory();
            } else if (!menu.displayed.equals(service.selected(service.carrier(npc)))) menu.render();
        }, 1L, 1L);
    }

    private boolean current(Player player) {
        return player.isOnline() && player.getOpenInventory().getTopInventory().getHolder() == this;
    }

    private boolean valid(Player player) {
        if (!player.isOnline() || player.isDead() || !owner.equals(player.getUniqueId()) || role.outfits().size() <= 1)
            return false;
        try {
            var wolf = service.carrier(npc);
            return service.roleOf(wolf) == role && owner.equals(service.ownerId(wolf))
                    && player.getWorld() == wolf.getWorld() && player.getLocation().distanceSquared(wolf.getLocation()) <= 1024;
        } catch (IllegalArgumentException | IllegalStateException gone) { return false; }
    }

    private static Component text(String key, String fallback, Component... args) {
        return Component.translatable("gui.npc.outfit." + key, args).fallback(fallback);
    }

    private void icon(int slot, Material material, Component label, Component lore, boolean selected) {
        var item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.displayName(label);
            if (lore != null) meta.lore(List.of(lore));
            if (selected) meta.setEnchantmentGlintOverride(true);
        });
        inventory.setItem(slot, item);
    }

    private int pages() { return Math.ceilDiv(role.outfits().size() - 1, COLORS.size()); }

    static int optionIndex(int size, int page, int slot) {
        if (slot == 4) return 0;
        int start = 1 + page * COLORS.size();
        int count = Math.min(COLORS.size(), size - start);
        int offset = slot - 10 - (COLORS.size() - count) / 2;
        return offset >= 0 && offset < count ? start + offset : -1;
    }

    private void render() {
        inventory.clear();
        displayed = service.selected(service.carrier(npc));
        icon(2, Material.ARMOR_STAND, text("current", "当前穿着 %s", displayed.name()), null, false);
        icon(6, Material.BOOK, text("page", "第 %s / %s 页", Component.text(page + 1), Component.text(pages())),
                text("count", "共 %s 套，含默认外观", Component.text(role.outfits().size())), false);
        for (int slot = 4; slot <= 16; slot++) {
            int index = optionIndex(role.outfits().size(), page, slot);
            if (index < 0) continue;
            var choice = role.outfits().get(index);
            boolean selected = choice.equals(displayed);
            var lore = selected ? text("selected", "正在穿着").color(NamedTextColor.GREEN)
                    : index == 0 ? text("restore", "点击恢复默认外观") : text("wear", "点击换上");
            icon(slot, index == 0 ? Material.WHITE_BANNER : COLORS.get((index - 1) % COLORS.size()),
                    choice.name(), lore, selected);
        }
        if (page > 0) icon(18, Material.ARROW, Component.translatable("gui.npc.page.previous").fallback("上一页"), null, false);
        if (page + 1 < pages()) icon(26, Material.ARROW, Component.translatable("gui.npc.page.next").fallback("下一页"), null, false);
        icon(22, Material.ARROW, text("back", "返回伙伴菜单"), null, false);
    }

    void click(JavaPlugin plugin, NPCInteraction parent, Player player, int slot) {
        if (!current(player) || !valid(player)) return;
        if (slot == 22) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (current(player) && valid(player)) parent.openInventory(player, npc);
            });
            return;
        }
        if (!displayed.equals(service.selected(service.carrier(npc)))) {
            render();
            return;
        }
        if (slot == 18 && page > 0) page--;
        else if (slot == 26 && page + 1 < pages()) page++;
        else {
            int index = optionIndex(role.outfits().size(), page, slot);
            if (index < 0) return;
            var choice = role.outfits().get(index);
            if (choice.equals(displayed)) return;
            service.equipOutfit(npc, owner, choice.id());
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1, 1);
        render();
    }
}

package cc.thonly.reverie_dreams.gui.entity;

import cc.thonly.reverie_dreams.data.skin.NPCSkinSet;
import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.gui.PlayerHeadInfo;
import cc.thonly.reverie_dreams.registry.content.skin.NPCSkinSets;
import cc.thonly.reverie_dreams.util.sound.SoundEventPlayUtils;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/** The server owns the choices. A click never supplies a role, texture path or skin ID. */
public final class NPCOutfitGui extends SimpleGui {
    private static final List<Item> BANNERS = List.of(Items.RED_BANNER, Items.ORANGE_BANNER,
            Items.YELLOW_BANNER, Items.LIME_BANNER, Items.LIGHT_BLUE_BANNER, Items.BLUE_BANNER, Items.PURPLE_BANNER);
    private final ServerPlayer owner;
    private final NPCSimpleEntity npc;
    private final NPCSkinSet outfits;
    private int page;
    private SkinType displayed;

    private NPCOutfitGui(ServerPlayer owner, NPCSimpleEntity npc, NPCSkinSet outfits) {
        super(MenuType.GENERIC_9x3, owner, false);
        this.owner = owner;
        this.npc = npc;
        this.outfits = outfits;
        setTitle(text("title", npc.getDisplayName()));
        render();
    }

    private static Component text(String key, Object... arguments) {
        return Component.translatable("gui.npc.outfit." + key, arguments);
    }

    public static boolean available(ServerPlayer player, BaseNPCLikeEntity target) {
        return target instanceof NPCSimpleEntity npc && npc.canChangeOutfit(player)
                && NPCSkinSets.forRole(npc.getRoleType()) != null;
    }

    private static Component current(NPCSkinSet set, SkinType skin) {
        var choice = set.find(skin);
        return text("current", choice == null ? text("custom") : choice.name());
    }

    public static GuiElementBuilder button(ServerPlayer player, BaseNPCLikeEntity target, SimpleGui parent) {
        var npc = (NPCSimpleEntity) target;
        var set = NPCSkinSets.forRole(npc.getRoleType());
        return new GuiElementBuilder(Items.LEATHER_CHESTPLATE)
                .setItemName(text("button").copy().withStyle(ChatFormatting.AQUA))
                .setLore(List.of(current(set, npc.getSkinType()), text("count", set.choices().size())))
                .setCallback((slot, click, input, gui) -> {
                    if (!npc.canChangeOutfit(player) || NPCSkinSets.forRole(npc.getRoleType()) != set) return;
                    SoundEventPlayUtils.playUISound(player, 1.0f, 1.0f);
                    new NPCOutfitGui(player, npc, set).open();
                });
    }

    private boolean valid() {
        return npc.canChangeOutfit(owner) && NPCSkinSets.forRole(npc.getRoleType()) == outfits;
    }

    @Override
    public void onTick() {
        super.onTick();
        if (!valid()) {
            close();
        } else if (displayed != npc.getSkinType()) {
            render();
        }
    }

    private void render() {
        for (int slot = 0; slot < size; slot++) clearSlot(slot);
        displayed = npc.getSkinType();
        var choices = outfits.choices();
        int width = BANNERS.size();
        int pages = Math.max(1, Math.ceilDiv(choices.size() - 1, width));
        int start = 1 + page * width;
        int count = Math.min(width, choices.size() - start);
        setSlot(2, new GuiElementBuilder(Items.ARMOR_STAND).setItemName(current(outfits, displayed)));
        setSlot(4, option(Items.WHITE_BANNER, choices.getFirst()));
        setSlot(6, new GuiElementBuilder(Items.BOOK).setItemName(text("page", page + 1, pages))
                .setLore(List.of(text("count", choices.size()))));
        for (int i = 0; i < count; i++) {
            setSlot(10 + (width - count) / 2 + i, option(BANNERS.get(i), choices.get(start + i)));
        }
        if (page > 0) setSlot(18, navigation(false));
        if (page + 1 < pages) setSlot(26, navigation(true));
        setSlot(22, new GuiElementBuilder(Items.ARROW).setItemName(text("back"))
                .setCallback((slot, click, input, gui) -> {
                    if (valid()) new NPCGui(owner, npc).open();
                }));
    }

    private GuiElementBuilder navigation(boolean forward) {
        int destination = page + (forward ? 1 : -1);
        return new GuiElementBuilder(Items.PLAYER_HEAD)
                .setProfileSkinTexture(forward ? PlayerHeadInfo.GUI_NEXT_PAGE : PlayerHeadInfo.GUI_PREVIOUS_PAGE)
                .setItemName(Component.translatable(forward ? "gui.npc.page.next" : "gui.npc.page.previous"))
                .setCallback((slot, click, input, gui) -> {
                    if (!valid()) return;
                    page = destination;
                    SoundEventPlayUtils.playUISound(owner, 1.0f, 1.0f);
                    render();
                });
    }

    private GuiElementBuilder option(Item icon, NPCSkinSet.Choice choice) {
        var button = new GuiElementBuilder(icon).setItemName(choice.name());
        if (choice.skin() == displayed) {
            return button.glow().setLore(List.of(text("selected").copy().withStyle(ChatFormatting.GREEN)));
        }
        boolean reset = choice.skin() == outfits.role().getSkinType();
        return button.setLore(List.of(text(reset ? "restore" : "wear")))
                .setCallback((slot, click, input, gui) -> {
                    if (NPCSkinSets.forRole(npc.getRoleType()) != outfits || !npc.tryEquipOutfit(owner, choice.skin())) return;
                    SoundEventPlayUtils.playUISound(owner, 1.0f, 1.0f);
                    render();
                });
    }
}

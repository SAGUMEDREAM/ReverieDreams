package cc.thonly.reverie_dreams.creative_tab.content;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashSet;
import java.util.Set;

public final class AccessoryCreativeTab implements ItemGroupContentHelper {
    public static final ResourceKey<CreativeModeTab> ITEM_GROUP_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ReverieDreams.id("01_item_group_accessories"));
    public static final String TITLE_KEY = "item_group.touhou.accessories";

    public static void bootstrap() {
        ItemGroupContentHelper.registerGroup(ITEM_GROUP_KEY, builder -> new CreativeModeTab.Builder(CreativeModeTab.Row.TOP, 0)
                .icon(() -> new ItemStack(RDItems.HAKUREI_RIBBON.asItem()))
                .title(Component.translatable(TITLE_KEY))
                .displayItems((parameters, output) -> getItems().forEach(output::accept)));
    }

    public static Set<Item> getItems() {
        Set<Item> items = new LinkedHashSet<>();
        items.add(RDItems.HAKUREI_RIBBON.asItem());
        items.add(RDItems.TENGU_CHARM.asItem());
        items.add(RDItems.GRAZE_BELL.asItem());
        items.add(RDTenguItems.MANTLE.asItem());
        items.add(RDItems.KOGASA_UMBRELLA_OPEN.asItem());
        WingAccessory.ALL.forEach(wing -> items.add(wing.item().asItem()));
        Adornment.ALL.forEach(piece -> items.add(piece.item.asItem()));
        Keepsake.ALL.forEach(piece -> items.add(piece.item.asItem()));
        return items;
    }
}

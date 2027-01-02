package cc.thonly.reverie_dreams.registry.content.item;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.item.prop.PhotoAlbum;
import cc.thonly.reverie_dreams.item.prop.WashiKiteItem;
import cc.thonly.reverie_dreams.item.prop.BunbunmaruItem;
import cc.thonly.reverie_dreams.registry.delegate.ItemDelegate;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import java.util.List;

import static cc.thonly.reverie_dreams.registry.content.item.RDItems.registerItem;

public final class RDTenguItems {
    public static final ItemDelegate WET_PAPER = registerItem("wet_washi", Item::new, new Item.Properties());
    public static final ItemDelegate NEWSPAPER = registerItem("bunbunmaru", BunbunmaruItem::new, new Item.Properties().stacksTo(16));
    public static final ItemDelegate KITE = registerItem("washi_kite", WashiKiteItem::new, new Item.Properties().stacksTo(1));
    public static final ItemDelegate ALBUM = registerItem("photo_album", PhotoAlbum::new, new Item.Properties().stacksTo(1));
    public static final ItemDelegate SCOPE = registerItem("wolf_spyglass", SpyglassItem::new, new Item.Properties().stacksTo(1));
    public static final ItemDelegate MANTLE = registerItem("tengu_hagoromo", Item::new,
            new Item.Properties().durability(320).repairable(Items.FEATHER).rarity(Rarity.RARE));
    public static final ItemDelegate GETA = registerItem("tengu_geta", Item::new, new Item.Properties()
            .equippable(EquipmentSlot.FEET).durability(196).repairable(Items.BAMBOO)
            .attributes(ItemAttributeModifiers.builder()
                    .add(Attributes.MOVEMENT_SPEED, new AttributeModifier(ReverieDreams.id("geta_speed"), 0.12,
                            AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.FEET)
                    .add(Attributes.STEP_HEIGHT, new AttributeModifier(ReverieDreams.id("geta_step"), 0.5,
                            AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET).build()));
    public static final List<ItemDelegate> ALL = List.of(WET_PAPER, ALBUM, SCOPE, MANTLE, GETA, NEWSPAPER, KITE);
    public static void initialize() {}
    private RDTenguItems() {}
}

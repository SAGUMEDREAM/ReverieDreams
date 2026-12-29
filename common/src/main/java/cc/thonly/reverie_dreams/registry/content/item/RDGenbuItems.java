package cc.thonly.reverie_dreams.registry.content.item;

import cc.thonly.reverie_dreams.item.prop.GenbuDevice;
import cc.thonly.reverie_dreams.registry.delegate.ItemDelegate;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.EnumMap;
import java.util.Map;

public final class RDGenbuItems {
    public static final Map<GenbuDevice.Type, ItemDelegate> CATALOG;

    static {
        var items = new EnumMap<GenbuDevice.Type, ItemDelegate>(GenbuDevice.Type.class);
        for (var type : GenbuDevice.Type.values()) {
            var settings = new Item.Properties().durability(type == GenbuDevice.Type.KIT ? 24 : 180)
                    .rarity(type.tier == 2 ? Rarity.RARE : Rarity.UNCOMMON);
            switch (type) {
                case ARM, JET, CLOAK -> settings.equippable(EquipmentSlot.CHEST);
                case GOGGLES, REBREATHER -> settings.equippable(EquipmentSlot.HEAD);
                default -> { }
            }
            items.put(type, RDItems.registerItem(type.id(), p -> new GenbuDevice(p, type), settings));
        }
        CATALOG = Map.copyOf(items);
    }

    public static void initialize() {}
    private RDGenbuItems() {}
}

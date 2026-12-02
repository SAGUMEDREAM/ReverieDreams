package cc.thonly.reverie_dreams.registry.content.item;

import cc.thonly.reverie_dreams.item.medicine.HerbalMedicineItem;
import cc.thonly.reverie_dreams.item.medicine.HerbalMedicineItem.Kind;
import cc.thonly.reverie_dreams.registry.delegate.ItemDelegate;
import net.minecraft.world.item.Item;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.network.chat.Component;
import java.util.List;

public final class RDMedicineItems {
    public static final ItemDelegate HERBAL_SALVE = register("herbal_salve", Kind.SALVE);
    public static final ItemDelegate ANTIDOTE_POWDER = register("antidote_powder", Kind.ANTIDOTE);
    public static final ItemDelegate CLARITY_PILL = register("clarity_pill", Kind.CLARITY);
    public static final ItemDelegate WARMING_MEDICINE = register("warming_medicine", Kind.WARMING);
    public static final ItemDelegate COOLING_SALVE = register("cooling_salve", Kind.COOLING);
    public static final ItemDelegate DIVING_PILL = register("diving_pill", Kind.DIVING);
    public static final List<ItemDelegate> ALL = List.of(HERBAL_SALVE, ANTIDOTE_POWDER, CLARITY_PILL, WARMING_MEDICINE, COOLING_SALVE, DIVING_PILL);
    private static ItemDelegate register(String id, Kind kind) {
        var properties = new Item.Properties().stacksTo(16)
                .component(DataComponents.LORE, new ItemLore(List.of(
                        Component.translatable("tooltip.reverie_dreams." + id))));
        return RDItems.registerItem(id, p -> new HerbalMedicineItem(p, kind), properties);
    }
    public static void initialize() {}
    private RDMedicineItems() {}
}

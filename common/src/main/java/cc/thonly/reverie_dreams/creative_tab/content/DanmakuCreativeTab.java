package cc.thonly.reverie_dreams.creative_tab.content;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class DanmakuCreativeTab implements ItemGroupContentHelper {
    public static final ResourceKey<CreativeModeTab> BULLET_ITEM_GROUP_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ReverieDreams.id("02_item_group_bullet"));

    public static void bootstrap() {
        ItemGroupContentHelper.registerGroup(DanmakuCreativeTab.BULLET_ITEM_GROUP_KEY, builder -> new CreativeModeTab.Builder(CreativeModeTab.Row.TOP, 0)
                .icon(RDItems.DANMAKU::createStack)
                .title(Component.translatable("item_group.touhou.bullet"))
                .displayItems(DanmakuCreativeTab::displayItems));
    }

    private static void displayItems(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        List<Identifier> shapeOrder = List.of(
                // Round, pointed and distinctive shapes each fill one row of white samples.
                DanmakuTypes.BALL, DanmakuTypes.PELLET, DanmakuTypes.MEDIUM_ORB,
                DanmakuTypes.HIGHLIGHT_ORB, DanmakuTypes.LIGHT_ORB, DanmakuTypes.BUBBLE,
                DanmakuTypes.OVAL, DanmakuTypes.FIREBALL, DanmakuTypes.FIREBALL_GLOWY,

                DanmakuTypes.RICE, DanmakuTypes.NEEDLE, DanmakuTypes.BULLET,
                DanmakuTypes.ARROWHEAD, DanmakuTypes.ARROW, DanmakuTypes.KUNAI,
                DanmakuTypes.THROWING_KNIFE, DanmakuTypes.ICICLE, DanmakuTypes.WATER_DROP,

                DanmakuTypes.AMULET, DanmakuTypes.YIN_YANG, DanmakuTypes.STAR,
                DanmakuTypes.HEART, DanmakuTypes.NOTE, DanmakuTypes.LEAF,
                DanmakuTypes.BUTTERFLY, DanmakuTypes.SAKURA_PETAL, DanmakuTypes.BACILLUS
        ).stream().map(DanmakuType::getId).toList();
        var types = BuiltInRegistryProviders.DANMAKU_TYPE.values().stream()
                .filter(type -> !type.isDeleteFromList())
                .sorted(Comparator.comparingInt(type -> {
                    int index = shapeOrder.indexOf(type.getId());
                    return index < 0 ? shapeOrder.size() : index;
                }))
                .toList();

        List<ItemStackTemplate> remainingColors = new ArrayList<>();
        for (DanmakuType type : types) {
            for (var pair : type.getColorPairs().get()) {
                if (pair.getA() == Items.WHITE_DYE) {
                    output.accept(pair.getB().create());
                } else {
                    remainingColors.add(pair.getB());
                }
            }
        }
        remainingColors.forEach(template -> output.accept(template.create()));
    }
}

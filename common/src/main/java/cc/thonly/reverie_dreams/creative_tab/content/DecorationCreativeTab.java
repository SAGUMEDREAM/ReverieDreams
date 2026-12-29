package cc.thonly.reverie_dreams.creative_tab.content;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.bundle.DecorativeBlockBundle;
import cc.thonly.reverie_dreams.block.bundle.WoodBundle;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.registry.content.block.RDBambooForestBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDDeadwoodBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseHomeBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseLivingBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseShrineBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDLandmarkBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDSulfurBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoolBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class DecorationCreativeTab implements ItemGroupContentHelper {
    public static final ResourceKey<CreativeModeTab> ITEM_GROUP_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ReverieDreams.id("01_item_group_decoration"));

    public static void bootstrap() {
        ItemGroupContentHelper.registerGroup(ITEM_GROUP_KEY, builder -> new CreativeModeTab.Builder(CreativeModeTab.Row.TOP, 0)
                .icon(() -> new ItemStack(RDBlocks.CHOCHIN.asItem()))
                .title(Component.translatable("item_group.decoration_item_group"))
                .displayItems((parameters, output) -> getItems().forEach(output::accept)));
    }

    /** Leaves are shared with their existing tabs; other entries also define general-tab exclusions. */
    public static Set<Item> getItems() {
        Set<Item> items = new LinkedHashSet<>();

        // Five rows fill the first screen with building details and everyday furnishings.
        add(items, RDBlocks.DIRT_PATH_SLAB);
        add(items, RDBlocks.SHIKKUI_BLOCK, RDBlocks.SHIKKUI_STAIRS, RDBlocks.SHIKKUI_SLAB, RDBlocks.SHIKKUI_WALL,
                RDJapaneseLivingBlocks.TIMBER_WHITE_WALL, RDJapaneseLivingBlocks.TIMBER_WHITE_WALL_HORIZONTAL,
                RDJapaneseLivingBlocks.TIMBER_WHITE_WALL_CROSS, RDBlocks.RANMA, RDBlocks.MUSHIKO_MADO);
        add(items, RDBlocks.KAWARA_TILES, RDBlocks.KAWARA_TILES_STAIRS, RDBlocks.KAWARA_TILES_SLAB,
                RDBlocks.TATAMI_BLOCK, RDBlocks.TATAMI, RDBlocks.TATAMI_CORNER, RDBlocks.ENGAWA,
                RDJapaneseHomeBlocks.SHOJI_DOOR, RDBlocks.SHOJI_PANE);
        add(items, RDBlocks.FUSUMA_DOOR, RDBlocks.SUDARE, RDBlocks.BYOBU,
                RDBlocks.NOREN_INDIGO, RDBlocks.NOREN_WHITE, RDBlocks.NOREN_RED,
                RDBlocks.NOREN_BLACK, RDBlocks.NOREN_BROWN, RDBlocks.NOREN_GREEN);
        add(items, RDBlocks.TABLE, RDBlocks.CHAIR, RDBlocks.CHABUDAI, RDBlocks.TEA_SET,
                RDJapaneseHomeBlocks.KOTATSU, RDJapaneseLivingBlocks.IRORI, RDJapaneseLivingBlocks.JIZAIKAGI,
                RDJapaneseHomeBlocks.HIBACHI, RDBlocks.ANDON);
        add(items, RDJapaneseLivingBlocks.FUTON, RDJapaneseLivingBlocks.FOLDED_FUTON,
                RDJapaneseLivingBlocks.OSHIIRE, RDJapaneseLivingBlocks.TANSU, RDBlocks.CUPBOARD,
                RDBlocks.WOODEN_BOX.chestBlock(), RDBlocks.SILVER_CHEST_BLOCK.chestBlock(),
                RDBlocks.CHOCHIN, RDJapaneseLivingBlocks.WIND_CHIME);

        // Living room and study.
        add(items, RDBlocks.KAKEJIKU, RDJapaneseSet2Blocks.get(WorkshopKind.FLOWER_VASE),
                RDJapaneseSet2Blocks.get(WorkshopKind.SAKURA_BYOBU),
                RDJapaneseSet2Blocks.get(WorkshopKind.FUMIZUKUE), RDJapaneseSet2Blocks.get(WorkshopKind.SUZURI),
                RDJapaneseSet2Blocks.get(WorkshopKind.SCROLL_RACK), RDJapaneseSet2Blocks.get(WorkshopKind.BOOK_STACK),
                RDJapaneseSet2Blocks.get(WorkshopKind.BOOK_BOX));
        add(items, RDBlocks.XIANGQI_BOARD, RDBlocks.CHESS_BOARD, RDBlocks.GO_BOARD,
                RDBlocks.MUSIC_BLOCK, RDBlocks.RECORD_PLAYER, RDBlocks.WHEEL_CHAIR, RDBlocks.ZABUTON);
        RDBlocks.ZABUTONS.values().forEach(block -> items.add(block.asItem()));

        // Shop, food preparation and apothecary.
        add(items, RDJapaneseSet2Blocks.get(WorkshopKind.CONNECTED_COUNTER),
                RDJapaneseSet2Blocks.get(WorkshopKind.MERCHANDISE_SHELF), RDJapaneseSet2Blocks.get(WorkshopKind.SHOP_BENCH),
                RDJapaneseSet2Blocks.get(WorkshopKind.INGREDIENT_BASKET), RDJapaneseSet2Blocks.get(WorkshopKind.STONE_MILL),
                RDJapaneseSet2Blocks.get(WorkshopKind.SAKE_CASK_RACK));
        add(items, RDJapaneseSet2Blocks.get(WorkshopKind.MEDICINE_CABINET), RDJapaneseSet2Blocks.get(WorkshopKind.YAGEN),
                RDJapaneseSet2Blocks.get(WorkshopKind.HERB_DRYING_TRAY), RDJapaneseSet2Blocks.get(WorkshopKind.MEDICINE_JAR_RACK));

        // Shrine fixtures and their offerings.
        add(items, RDJapaneseLivingBlocks.SHRINE_BELL, RDJapaneseLivingBlocks.BELL_ROPE,
                RDJapaneseShrineBlocks.SHIMENAWA, RDJapaneseShrineBlocks.GOHEI,
                RDJapaneseShrineBlocks.SAISEN_BAKO, RDBlocks.CASH_BOX_BLOCK, RDJapaneseShrineBlocks.OMIKUJI_RACK,
                RDJapaneseSet2Blocks.get(WorkshopKind.EMA_RACK), RDWorkshopItems.EMA,
                RDJapaneseSet2Blocks.get(WorkshopKind.OFUDA_RACK), RDWorkshopItems.OFUDA,
                RDJapaneseSet2Blocks.get(WorkshopKind.OMAMORI_CABINET), RDWorkshopItems.OMAMORI,
                RDJapaneseSet2Blocks.get(WorkshopKind.KOMAINU_A), RDJapaneseSet2Blocks.get(WorkshopKind.KOMAINU_UN),
                RDJapaneseShrineBlocks.INCENSE_BURNER, RDJapaneseShrineBlocks.JIZO_STATUE,
                RDJapaneseShrineBlocks.BOUNDARY_STATUE, RDJapaneseShrineBlocks.HOKORA,
                RDJapaneseHomeBlocks.KAMIDANA, RDJapaneseHomeBlocks.BUTSUDAN);

        // Garden paths, bridges and lanterns.
        add(items, RDJapaneseSet2Blocks.get(WorkshopKind.VERMILION_RAILING),
                RDJapaneseSet2Blocks.get(WorkshopKind.TAIKO_BRIDGE_APPROACH),
                RDJapaneseSet2Blocks.get(WorkshopKind.TAIKO_BRIDGE_RISE), RDJapaneseSet2Blocks.get(WorkshopKind.TAIKO_BRIDGE_CROWN),
                RDBlocks.STONE_LANTERN, RDJapaneseShrineBlocks.YUKIMI_LANTERN, RDBlocks.RAKED_GRAVEL,
                RDBlocks.STEPPING_STONE, RDBlocks.TSUKUBAI, RDBlocks.YOTSUME_GAKI, RDBlocks.BAMBOO_FENCE);

        // Keep new workshop registrations accessible until they have a scene placement.
        RDJapaneseSet2Blocks.ALL.forEach(block -> items.add(block.asItem()));
        add(items, RDBlocks.ANTI_COLLISION_BARREL, RDBlocks.NETHERWORLD_BARRIER);

        // Building materials, grouped by family.
        for (WoodBundle wood : WoodBundle.INSTANCES) {
            add(items, wood.log());
            if (wood == RDWoodBlocks.SPIRITUAL_BUNDLE) add(items, RDWoodBlocks.BLESSED_SPIRITUAL_LOG);
            add(items, wood.wood(), wood.strippedLog(), wood.strippedWood(),
                    wood.planks(), wood.stairs(), wood.slab(), wood.fence(), wood.fenceGate(),
                    wood.door(), wood.trapdoor(), wood.button(), wood.pressurePlate());
        }
        for (DecorativeBlockBundle stone : DecorativeBlockBundle.INSTANCES) {
            stone.stream().forEach(block -> items.add(block.asItem()));
        }
        for (RDWoolBlocks.Family wool : RDWoolBlocks.FAMILIES) {
            add(items, wool.slab(), wool.stairs());
        }
        // Natural scenery.
        items.addAll(getLeaves());
        add(items, RDLandmarkBlocks.PURPLE_CHERRY_PETALS, RDLandmarkBlocks.CLOVER_PATCH,
                RDLandmarkBlocks.RED_SPIDER_LILY, RDLandmarkBlocks.SHORT_SUNFLOWER, RDLandmarkBlocks.GARDEN_SUNFLOWER);
        RDBambooForestBlocks.ALL.forEach(block -> items.add(block.asItem()));
        RDDeadwoodBlocks.SPLINTERED_LOGS.values().forEach(block -> items.add(block.asItem()));
        RDSulfurBlocks.ALL.forEach(block -> items.add(block.asItem()));
        return Collections.unmodifiableSet(items);
    }

    static Set<Item> getLeaves() {
        Set<Item> leaves = new LinkedHashSet<>();
        for (WoodBundle wood : WoodBundle.INSTANCES) {
            add(leaves, wood.leaves());
            if (wood.fruitLeaves() != null) add(leaves, wood.fruitLeaves());
        }
        add(leaves, RDLandmarkBlocks.PURPLE_CHERRY_LEAVES);
        return leaves;
    }

    private static void add(Set<Item> items, ItemLike... entries) {
        for (ItemLike entry : entries) items.add(entry.asItem());
    }
}

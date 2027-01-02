package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import java.util.List;
import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.bonus;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.book;

final class MagicForestHomeLoot {
    private record Gift(String id, String name, int x, int y, int z, ItemLike first, ItemLike second, ItemLike third) {}
    private record Home(String id, List<Gift> gifts) {
        String path() { return "gensokyo/" + id; }
        ResourceKey<LootTable> key(Gift g) { return ChestLootTableProvider.getKey(path()+"/"+g.id); }
    }
    private static final List<Home> HOMES = List.of(
        new Home("margatroid_residence", List.of(
            new Gift("doll_fabric","人偶裁衣材料",36,2,28,Items.WHITE_WOOL,Items.STRING,Items.BLUE_DYE),
            new Gift("doll_joints","人偶关节零件",42,2,16,Items.COPPER_INGOT,Items.IRON_NUGGET,Items.STICK),
            new Gift("doll_paint","人偶上色材料",48,3,26,Items.RED_DYE,Items.BLUE_DYE,Items.BRUSH),
            new Gift("thread_spools","操偶丝线",48,3,21,Items.STRING,Items.LEAD,Items.SPIDER_EYE),
            new Gift("patterns","人偶工房样纸",40,3,42,Items.PAPER,Items.BOOK,Items.INK_SAC)))
    );

    static void generateLoot(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> out,
                             HolderLookup.Provider registries) {
        out.accept(kirisame("field_samples"), LootTable.lootTable()
                .withPool(supplies(Items.RED_MUSHROOM, 2, 4))
                .withPool(supplies(Items.BROWN_MUSHROOM, 2, 4))
                .withPool(supplies(Items.GLASS_BOTTLE, 2, 3))
                .withPool(supplies(RDBlocks.BLUE_MUSHROOM.asBlock(), 1, 3))
                .withPool(supplies(RDBlocks.PURPLE_MUSHROOM.asBlock(), 1, 3))
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(RDCuisineItems.ROASTED_MUSHROOMS).setWeight(4))
                        .add(LootItem.lootTableItem(RDCuisineItems.MILKY_MUSHROOM_SOUP).setWeight(3))
                        .add(LootItem.lootTableItem(RDCuisineItems.SECRET_MUSHROOM_CASSEROLE))));
        out.accept(kirisame("brew_stock"), LootTable.lootTable()
                .withPool(supplies(Items.FERMENTED_SPIDER_EYE, 1, 2))
                .withPool(supplies(Items.SUGAR, 3, 6))
                .withPool(supplies(Items.GLOWSTONE_DUST, 2, 4))
                .withPool(supplies(Items.NETHER_WART, 2, 4))
                .withPool(supplies(Items.BLAZE_POWDER, 1, 2))
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.GOLDEN_CARROT).setWeight(4))
                        .add(LootItem.lootTableItem(Items.GLISTERING_MELON_SLICE).setWeight(3))
                        .add(LootItem.lootTableItem(Items.GHAST_TEAR))));
        out.accept(kirisame("experiment_notes"), LootTable.lootTable()
                .withPool(supplies(Items.BOOK, 2, 4))
                .withPool(supplies(Items.PAPER, 5, 10))
                .withPool(supplies(Items.INK_SAC, 2, 4))
                .withPool(supplies(RDItems.EXORCISM_PAPER, 2, 4))
                .withPool(bonus(Items.WRITABLE_BOOK, .5F))
                .withPool(book(registries, 16, 26)));
        out.accept(kirisame("star_experiments"), LootTable.lootTable()
                .withPool(supplies(Items.FIREWORK_STAR, 2, 4))
                .withPool(supplies(Items.GLOWSTONE_DUST, 3, 6))
                .withPool(supplies(Items.GUNPOWDER, 4, 8))
                .withPool(supplies(RDItems.POWER, 1, 3))
                .withPool(supplies(RDItems.FAIRY_DUST, 2, 4))
                .withPool(bonus(RDItems.BOMB_FRAGMENT, .4F))
                .withPool(bonus(RDItems.DANMAKU_CORE, .18F)));
        out.accept(kirisame("optical_parts"), LootTable.lootTable()
                .withPool(supplies(Items.AMETHYST_SHARD, 3, 6))
                .withPool(supplies(Items.COPPER_INGOT, 2, 5))
                .withPool(supplies(Items.GLASS, 4, 8))
                .withPool(supplies(Items.QUARTZ, 2, 4))
                .withPool(supplies(RDItems.SILVER_INGOT, 1, 2))
                .withPool(bonus(Items.SPYGLASS, .25F))
                .withPool(bonus(Items.DIAMOND, .12F)));

        for (Home home : HOMES) for (Gift g : home.gifts)
            out.accept(home.key(g), LootTable.lootTable()
                    .withPool(ChestLootTableProvider.supplies(g.first,1,2))
                    .withPool(ChestLootTableProvider.supplies(g.second,1,2)
                            .when(LootItemRandomChanceCondition.randomChance(.75F)))
                    .withPool(ChestLootTableProvider.supplies(g.third,1,1)
                            .when(LootItemRandomChanceCondition.randomChance(.4F))));
    }

    private static ResourceKey<LootTable> kirisame(String id) {
        return ChestLootTableProvider.getKey("gensokyo/kirisame_residence/" + id);
    }
}

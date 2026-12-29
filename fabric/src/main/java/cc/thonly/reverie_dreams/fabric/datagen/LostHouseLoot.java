package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.bonus;

/** The tea chest is unique. Shared stores in the outbuildings give small portions. */
final class LostHouseLoot {
    private LostHouseLoot() {}

    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        output.accept(key("tea_keepsake"), LootTable.lootTable()
                .withPool(supplies(RDBeverageItems.GREEN_TEA, 1, 1))
                .withPool(supplies(RDCuisineItems.MOCHI, 1, 2))
                .withPool(supplies(Items.FLOWER_POT, 1, 1))
                .withPool(bonus(RDItems.SILVER_COIN, 0.15F)));
        output.accept(key("hearth"), LootTable.lootTable()
                .withPool(supplies(RDCuisineItems.RICE_BALL, 1, 2))
                .withPool(supplies(Items.COOKED_SALMON, 1, 2))
                .withPool(bonus(RDIngredientItems.TOFU, 0.4F)));

        // Raw fish in the creek house can be used to tame the village cats.
        output.accept(key("creek"), LootTable.lootTable()
                .withPool(supplies(Items.COD, 1, 2))
                .withPool(bonus(Items.SALMON, 0.5F))
                .withPool(bonus(Items.STRING, 0.4F))
                .withPool(bonus(RDIngredientItems.TROUT, 0.15F)));
        output.accept(key("grain"), LootTable.lootTable()
                .withPool(supplies(RDIngredientItems.RICE, 1, 2))
                .withPool(bonus(RDIngredientItems.STICKY_RICE, 0.2F)));
        output.accept(key("seed_stock"), LootTable.lootTable()
                .withPool(supplies(Items.WHEAT_SEEDS, 1, 2))
                .withPool(bonus(RDIngredientItems.SOYBEAN, 0.35F)));
        output.accept(key("hunter"), LootTable.lootTable()
                .withPool(supplies(Items.ARROW, 2, 5))
                .withPool(bonus(Items.LEATHER, 0.5F))
                .withPool(bonus(Items.RABBIT_HIDE, 0.35F)));
    }

    private static ResourceKey<LootTable> key(String name) {
        return ChestLootTableProvider.getKey("gensokyo/lost_house/" + name);
    }
}

package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.ABANDONED_ALTAR_CHEST;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.BAMBOO_FOREST_BBQ_CHEST;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.DREAM_CHEST;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MINI_BAR_CHEST;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.OUTER_SHRINE_CHEST;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.SAKURAZUKA_CHEST;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.getKey;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;

final class ExplorationChestLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, HolderLookup.Provider registries) {
        output.accept(getKey("gensokyo/tanuki_feast/supper"), LootTable.lootTable()
                .withPool(supplies(RDCuisineItems.RICE_BALL, 2, 4))
                .withPool(supplies(RDCuisineItems.ROASTED_MUSHROOMS, 1, 2))
                .withPool(GensokyoWonderLoot.bonus(RDCuisineItems.GLUTINOUS_RICE_BALLS, .5F)));

        output.accept(DREAM_CHEST,
                LootTable.lootTable()
                         .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(3, 7))
                                           .add(LootItem.lootTableItem(RDItems.DREAM_CRYSTAL_FRAGMENT).setWeight(25))
                                           .add(LootItem.lootTableItem(RDItems.POWER).setWeight(15).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 7))))
                                           .add(LootItem.lootTableItem(RDItems.POINT).setWeight(15).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 7))))

                                           .add(LootItem.lootTableItem(Items.GOLD_INGOT).setWeight(15))
                                           .add(LootItem.lootTableItem(Items.COPPER_INGOT).setWeight(15))
                                           .add(LootItem.lootTableItem(Items.DIAMOND).setWeight(8))
                                           .add(LootItem.lootTableItem(RDItems.DREAM_PILLOW).setWeight(8))
                                           .add(LootItem.lootTableItem(RDItems.DREAM_SPEAR).setWeight(2))
                                           .add(LootItem.lootTableItem(Items.GOLDEN_SWORD).apply(SetItemCountFunction.setCount(ConstantValue.exactly(1.0F))))
                                           .add(
                                                   LootItem.lootTableItem(RDItems.DREAM_CHESTPLATE)
                                                           .apply(SetItemCountFunction.setCount(ConstantValue.exactly(1.0F)))
                                                           .apply(EnchantRandomlyFunction.randomApplicableEnchantment(registries))
                                           )
                                           .add(
                                                   LootItem.lootTableItem(RDItems.DREAM_HELMET)
                                                           .apply(SetItemCountFunction.setCount(ConstantValue.exactly(1.0F)))
                                                           .apply(EnchantRandomlyFunction.randomApplicableEnchantment(registries))
                                           )
                                           .add(
                                                   LootItem.lootTableItem(RDItems.DREAM_LEGGINGS)
                                                           .apply(SetItemCountFunction.setCount(ConstantValue.exactly(1.0F)))
                                                           .apply(EnchantRandomlyFunction.randomApplicableEnchantment(registries))
                                           )
                                           .add(
                                                   LootItem.lootTableItem(RDItems.DREAM_BOOTS)
                                                           .apply(SetItemCountFunction.setCount(ConstantValue.exactly(1.0F)))
                                                           .apply(EnchantRandomlyFunction.randomApplicableEnchantment(registries))
                                           )

                                           .add(LootItem.lootTableItem(Items.BOOK)
                                                        .apply(EnchantRandomlyFunction.randomApplicableEnchantment(registries))
                                                        .setWeight(10))

                                           .add(LootItem.lootTableItem(RDItems.UPGRADED_HEALTH).setWeight(5))
                                           .add(LootItem.lootTableItem(RDItems.BOMB).setWeight(6))
                         )
        );

        output.accept(OUTER_SHRINE_CHEST,
                LootTable.lootTable()
                         .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(6, 10))
                                           .add(LootItem.lootTableItem(Items.APPLE).setWeight(15))
                                           .add(LootItem.lootTableItem(Items.BREAD).setWeight(15))
                                           .add(LootItem.lootTableItem(Items.GLOW_BERRIES).setWeight(15)
                                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 6))))

                                           .add(LootItem.lootTableItem(RDItems.UPGRADED_HEALTH_FRAGMENT).setWeight(10))
                                           .add(LootItem.lootTableItem(RDItems.EXORCISM_PAPER).setWeight(10))
                                           .add(LootItem.lootTableItem(Items.GOLD_INGOT).apply(SetItemCountFunction.setCount(UniformGenerator.between(4.0F, 9.0F))))
                                           .add(LootItem.lootTableItem(Items.IRON_INGOT).apply(SetItemCountFunction.setCount(UniformGenerator.between(4.0F, 9.0F))))
                                           .add(LootItem.lootTableItem(Items.GOLDEN_SWORD).apply(SetItemCountFunction.setCount(ConstantValue.exactly(1.0F))))
                                           .add(LootItem.lootTableItem(Items.STRING).apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 6.0F))))
                                           .add(LootItem.lootTableItem(Items.LEATHER).apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                                           .add(LootItem.lootTableItem(Items.ARROW).apply(SetItemCountFunction.setCount(UniformGenerator.between(5.0F, 17.0F))))

                                           .add(LootItem.lootTableItem(Items.GOLD_NUGGET).setWeight(10))
                                           .add(LootItem.lootTableItem(RDItems.POINT).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 7))))
                         )
        );

        output.accept(ABANDONED_ALTAR_CHEST,
                LootTable.lootTable()
                         .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(2, 4))
                                           .add(LootItem.lootTableItem(Items.ROTTEN_FLESH).setWeight(20))
                                           .add(LootItem.lootTableItem(Items.BONE).setWeight(20))
                                           .add(LootItem.lootTableItem(Items.LEATHER).setWeight(14))
                                           .add(LootItem.lootTableItem(Items.STRING).setWeight(15))

                                           .add(LootItem.lootTableItem(RDItems.EXORCISM_PAPER).setWeight(10))
                                           .add(LootItem.lootTableItem(RDItems.BOMB).setWeight(10))

                                           .add(LootItem.lootTableItem(Items.GOLD_INGOT).setWeight(10))
                                           .add(LootItem.lootTableItem(Items.DIAMOND).setWeight(5).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4))))
                         )
                         .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 3))
                                           .add(LootItem.lootTableItem(RDItems.COPPER_COIN).setWeight(20))
                                           .add(LootItem.lootTableItem(RDItems.SILVER_COIN).setWeight(10))
                                           .add(LootItem.lootTableItem(RDItems.SILVER_COIN).setWeight(5).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                           .add(LootItem.lootTableItem(RDItems.POINT).setWeight(3).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 6))))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 3))
                                           .add(LootItem.lootTableItem(RDItems.UPGRADED_HEALTH).setWeight(2))
                                           .add(LootItem.lootTableItem(RDItems.BOMB).setWeight(3))
                                           .add(LootItem.lootTableItem(Items.STONE_SWORD).setWeight(3))
                                           .add(LootItem.lootTableItem(Items.STONE_SWORD).setWeight(3))
                                           .add(LootItem.lootTableItem(Items.ENCHANTED_BOOK)
                                                        .apply(EnchantRandomlyFunction.randomApplicableEnchantment(registries))
                                                        .setWeight(2))
                                           .add(LootItem.lootTableItem(RDItems.BOMB_FRAGMENT).setWeight(15))
                         )
        );

        var miniBarPool = LootPool.lootPool().setRolls(UniformGenerator.between(4, 6))
                                  .add(LootItem.lootTableItem(RDItems.POINT).setWeight(3).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 7))))
                                  .add(LootItem.lootTableItem(Items.EMERALD).setWeight(5).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4))));
        for (var drinkItem : RDBeverageItems.BEVERAGE_ITEMS) {
            miniBarPool.add(LootItem.lootTableItem(drinkItem).setWeight(10));
        }
        output.accept(MINI_BAR_CHEST, LootTable.lootTable().withPool(miniBarPool));

        var foodPool = LootPool.lootPool().setRolls(UniformGenerator.between(2, 4));
        for (var item : RDCuisineItems.CUISINE_ITEMS) {
            foodPool.add(LootItem.lootTableItem(item).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))));
        }

        var ingredientPool = LootPool.lootPool().setRolls(UniformGenerator.between(1, 3));
        for (var item : RDIngredientItems.INGREDIENTS) {
            if (RDIngredientItems.EXISTS.contains(item)) {
                continue;
            }
            ingredientPool.add(LootItem.lootTableItem(item).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))));
        }

        output.accept(BAMBOO_FOREST_BBQ_CHEST,
                LootTable.lootTable()
                         .withPool(foodPool)
                         .withPool(ingredientPool)
        );

        output.accept(SAKURAZUKA_CHEST,
                LootTable.lootTable()
                         .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(5, 8))
                                           .add(LootItem.lootTableItem(Items.CHERRY_SAPLING).setWeight(10))
                                           .add(LootItem.lootTableItem(Items.CHERRY_LEAVES).setWeight(10))
                                           .add(LootItem.lootTableItem(Items.WOODEN_SWORD).setWeight(11).apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(20.0F, 39.0F))))
                                           .add(LootItem.lootTableItem(Items.COPPER_SWORD).setWeight(8).apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(20.0F, 39.0F))))
                                           .add(LootItem.lootTableItem(Items.PINK_PETALS).setWeight(10))
                                           .add(LootItem.lootTableItem(Items.BAMBOO).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(4.0F, 9.0F))))

                                           .add(LootItem.lootTableItem(Items.IRON_INGOT).setWeight(15).apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 3.0F))))
                                           .add(LootItem.lootTableItem(Items.GOLD_INGOT).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F))))

                                           .add(LootItem.lootTableItem(RDItems.COPPER_COIN).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(4.0F, 9.0F))))
                                           .add(LootItem.lootTableItem(RDItems.SILVER_COIN).setWeight(5).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))

                                           .add(LootItem.lootTableItem(Items.DIAMOND).setWeight(3))
                         )
        );

    }
    private ExplorationChestLoot() {}
}

package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldLoot;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.bonus;

/** Small household stores. The three quest rewards stay exclusive to their activities here. */
final class NetherworldChestLoot {
    private NetherworldChestLoot() {}

    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        // The pantry always has an edible offering for the night banquet.
        output.accept(NetherworldLoot.GRAIN.key(), LootTable.lootTable()
                .withPool(supplies(RDIngredientItems.RICE, 1, 2))
                .withPool(bonus(RDIngredientItems.SOYBEAN, 0.4F)));
        output.accept(NetherworldLoot.PICNIC.key(), LootTable.lootTable()
                .withPool(supplies(RDCuisineItems.RICE_BALL, 1, 2))
                .withPool(bonus(RDCuisineItems.GLUTINOUS_RICE_BALLS, 0.35F)));
        output.accept(NetherworldLoot.TEA.key(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(RDBeverageItems.GREEN_TEA).setWeight(4))
                        .add(LootItem.lootTableItem(RDBeverageItems.GYOKURO_TEA)))
                .withPool(bonus(RDIngredientItems.RED_BEANS, 0.5F)));

        // The centre barrel of the potting room lets visitors bring a cherry tree home.
        output.accept(NetherworldLoot.GARDEN.key(), LootTable.lootTable()
                .withPool(supplies(Items.BONE_MEAL, 1, 2))
                .withPool(bonus(RDIngredientItems.GINKGO, 0.5F))
                .withPool(bonus(Items.FLOWER_POT, 0.25F)));
        output.accept(NetherworldLoot.NURSERY.key(), LootTable.lootTable()
                .withPool(supplies(Items.CHERRY_SAPLING, 1, 1))
                .withPool(supplies(Items.PINK_PETALS, 2, 4))
                .withPool(bonus(RDIngredientItems.MOONFLOWER, 0.2F)));

        // The lower shelves hold packing materials and stationery. Only one upper barrel has a keepsake.
        output.accept(NetherworldLoot.TRAVEL.key(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(Items.STRING).setWeight(3))
                        .add(LootItem.lootTableItem(Items.CANDLE).setWeight(2))
                        .add(LootItem.lootTableItem(Items.LEATHER)))
                .withPool(bonus(Items.TORCH, 0.4F)));
        output.accept(NetherworldLoot.LETTERS.key(), LootTable.lootTable()
                .withPool(supplies(Items.PAPER, 1, 3))
                .withPool(bonus(Items.INK_SAC, 0.35F))
                .withPool(bonus(Items.FEATHER, 0.25F)));
        output.accept(NetherworldLoot.KEEPSAKE.key(), LootTable.lootTable()
                .withPool(supplies(Items.WRITABLE_BOOK, 1, 1))
                .withPool(supplies(Items.PINK_PETALS, 1, 2))
                .withPool(bonus(RDItems.GHOST_VEIL, 0.15F)));
    }
}

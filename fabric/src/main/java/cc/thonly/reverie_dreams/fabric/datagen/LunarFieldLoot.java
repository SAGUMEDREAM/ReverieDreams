package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.getKey;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;

final class LunarFieldLoot {
    private LunarFieldLoot() {}

    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> out) {
        // Stacked storeroom barrels each hold a single everyday item. They do not roll signal parts.
        out.accept(getKey("lunar_field/stores"), LootTable.lootTable().withPool(
                LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(Items.PAPER).setWeight(4))
                        .add(LootItem.lootTableItem(Items.GLASS_BOTTLE).setWeight(3))
                        .add(LootItem.lootTableItem(Items.TORCH).setWeight(3))
                        .add(LootItem.lootTableItem(Items.IRON_NUGGET).setWeight(2))
                        .add(LootItem.lootTableItem(Items.REDSTONE))));
        out.accept(getKey("lunar_field/salvage"), cache(Items.COPPER_INGOT, 3, Items.REDSTONE, Items.PAPER,
                RDIngredientItems.MOONFLOWER, RDWoodBlocks.UDUMBARA_FLOWER.asBlock()));
        out.accept(getKey("lunar_field/supply"), cache(Items.BREAD, 4, Items.GUNPOWDER, Items.TORCH,
                Items.IRON_INGOT, RDItems.LUNAR_SIGNAL_CRYSTAL));
        out.accept(getKey("lunar_field/research"), cache(Items.PAPER, 5, Items.AMETHYST_SHARD, Items.EXPERIENCE_BOTTLE,
                Items.GHAST_TEAR, RDItems.LUNAR_POWER_CELL));
        out.accept(getKey("lunar_field/containment"), cache(Items.PRISMARINE_CRYSTALS, 5,
                Items.GOLDEN_CARROT, Items.SEA_LANTERN, Items.SPONGE, Items.HEART_OF_THE_SEA));
        out.accept(getKey("lunar_field/armory"), cache(RDItems.LUNAR_BULLET_STANDARD, 16,
                RDItems.LUNAR_TYPE_1_MAGAZINE, RDItems.LUNAR_TYPE_2_MAGAZINE, RDItems.LUNAR_BULLET_PELLET, RDItems.LUNAR_TYPE_2_PISTOL));
        out.accept(getKey("lunar_field/excavation"), cache(Items.RAW_IRON, 7,
                Items.QUARTZ, Items.RAW_GOLD, Items.AMETHYST_SHARD, Items.DIAMOND));
        out.accept(getKey("lunar_field/vault"), cache(Items.PACKED_ICE, 8, Items.BLUE_ICE,
                Items.GOLD_INGOT, RDItems.LUNAR_POWER_CELL, RDItems.LUNAR_TYPE_5_MAGAZINE));
        out.accept(getKey("lunar_field/abyss"), cache(Items.PRISMARINE_SHARD, 6, Items.NAUTILUS_SHELL,
                Items.GOLD_INGOT, Items.DIAMOND, Items.HEART_OF_THE_SEA));
        out.accept(getKey("lunar_field/purification"), cache(RDIngredientItems.MOONFLOWER, 3, Items.GOLDEN_APPLE,
                Items.EXPERIENCE_BOTTLE, RDWoodBlocks.UDUMBARA_FLOWER.asBlock(), Items.TOTEM_OF_UNDYING));
    }

    private static LootTable.Builder cache(ItemLike base, int count, ItemLike common, ItemLike extra,
                                           ItemLike uncommon, ItemLike rare) {
        return LootTable.lootTable().withPool(supplies(base, 1, count)).withPool(MoonSignalLoot.salvage())
                .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 3))
                        .add(LootItem.lootTableItem(common).setWeight(8))
                        .add(LootItem.lootTableItem(extra).setWeight(6))
                        .add(LootItem.lootTableItem(uncommon).setWeight(3))
                        .add(LootItem.lootTableItem(rare)));
    }
}

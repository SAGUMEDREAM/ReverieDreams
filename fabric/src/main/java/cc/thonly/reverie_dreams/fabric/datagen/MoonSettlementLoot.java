package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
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
import net.minecraft.world.level.storage.loot.functions.SetItemDamageFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MOON_BUILDING_CHEST_A;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MOON_BUILDING_CHEST_B;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MOON_BUILDING_CHEST_C;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MOON_BUILDING_CHEST_LEFT_A;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MOON_BUILDING_CHEST_LEFT_B;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MOON_EMPTY_BUILDING_A;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MOON_EMPTY_BUILDING_B;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MOON_EMPTY_BUILDING_C;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.getKey;

final class MoonSettlementLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, HolderLookup.Provider registries) {
        output.accept(getKey("moon_signal_maintenance"), MoonSignalLoot.maintenance());
        output.accept(MOON_BUILDING_CHEST_A,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(5, 8))
                                           .add(LootItem.lootTableItem(Items.BREAD).setWeight(15))
                                           .add(LootItem.lootTableItem(Items.PAPER).setWeight(10))

                                           .add(LootItem.lootTableItem(RDItems.SILVER_INGOT).setWeight(10))
                                           .add(LootItem.lootTableItem(RDItems.SILVER_COIN).setWeight(10))
                                           .add(LootItem.lootTableItem(RDItems.COPPER_COIN).setWeight(10))

                                           .add(LootItem.lootTableItem(Items.GOLD_INGOT).setWeight(8))
                                           .add(LootItem.lootTableItem(Items.GOLDEN_APPLE).setWeight(5))
                                           .add(LootItem.lootTableItem(RDItems.SILVER_BOOTS)
                                                        .setWeight(3)
                                                        .apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(20.0F, 39.0F)))
                                           )
                                           .add(LootItem.lootTableItem(RDItems.SILVER_CHESTPLATE)
                                                        .setWeight(3)
                                                        .apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(20.0F, 39.0F)))
                                           )
                                           .add(LootItem.lootTableItem(RDItems.SILVER_LEGGINGS)
                                                        .setWeight(3)
                                                        .apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(20.0F, 39.0F)))
                                           )
                                           .add(LootItem.lootTableItem(RDItems.SILVER_HELMET)
                                                        .setWeight(3)
                                                        .apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(20.0F, 39.0F)))
                                           )
                                           .add(LootItem.lootTableItem(Items.DIAMOND).setWeight(1))
                                           .add(LootItem.lootTableItem(Items.BOOK)
                                                        .apply(EnchantRandomlyFunction.randomApplicableEnchantment(registries))
                                                        .setWeight(10))
                         )
        );

        output.accept(MOON_BUILDING_CHEST_B,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(5, 8))
                                           .add(LootItem.lootTableItem(Items.COMPASS).setWeight(10))
                                           .add(LootItem.lootTableItem(Items.MAP).setWeight(10))

                                           .add(LootItem.lootTableItem(RDItems.POINT).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 7))))
                                           .add(LootItem.lootTableItem(RDItems.POWER).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 7))))

                                           .add(LootItem.lootTableItem(RDItems.SILVER_SPEAR).setWeight(6))

                                           .add(LootItem.lootTableItem(RDItems.RED_ORB).setWeight(6))
                                           .add(LootItem.lootTableItem(RDItems.BLUE_ORB).setWeight(6))
                                           .add(LootItem.lootTableItem(RDItems.GREEN_ORB).setWeight(6))
                                           .add(LootItem.lootTableItem(RDItems.YELLOW_ORB).setWeight(6))

                                           .add(LootItem.lootTableItem(Items.COPPER_INGOT).setWeight(5).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 4))))
                                           .add(LootItem.lootTableItem(Items.GOLD_INGOT).setWeight(5).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))))
                                           .add(LootItem.lootTableItem(Items.DIAMOND).setWeight(3).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                         )
        );

        output.accept(MOON_BUILDING_CHEST_C,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(3, 6))
                                           .add(LootItem.lootTableItem(Items.PAPER).setWeight(12).apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 12))))
                                           .add(LootItem.lootTableItem(Items.BOOK).setWeight(10))
                                           .add(LootItem.lootTableItem(RDItems.POWER).setWeight(12).apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 10))))
                                           .add(LootItem.lootTableItem(RDItems.POINT).setWeight(12).apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 10))))
                                           .add(LootItem.lootTableItem(RDItems.SILVER_INGOT).setWeight(8))
                                           .add(LootItem.lootTableItem(RDItems.SILVER_COIN).setWeight(8).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 6))))
                                           .add(LootItem.lootTableItem(Items.COMPASS).setWeight(5))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(RDItems.SILVER_PICKAXE).setWeight(6)
                                                        .apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(10, 25))))
                                           .add(LootItem.lootTableItem(RDItems.SILVER_SWORD).setWeight(6)
                                                        .apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(10, 25))))
                                           .add(LootItem.lootTableItem(Items.ENCHANTED_BOOK).setWeight(4)
                                                        .apply(EnchantRandomlyFunction.randomApplicableEnchantment(registries)))
                         )
        );
        output.accept(
                MOON_BUILDING_CHEST_LEFT_A,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(2, 3))
                                           .add(LootItem.lootTableItem(Items.IRON_INGOT)
                                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 6))))
                                           .add(LootItem.lootTableItem(Items.GOLD_INGOT)
                                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 5))))
                                           .add(LootItem.lootTableItem(Items.COOKED_BEEF)
                                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 10))))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(RDItems.LOW_GRAVITY_BOOT) // 跳跃辅助🔥
                                                        .setWeight(10))
                                           .add(LootItem.lootTableItem(Items.LANTERN) // 照明/标记
                                                        .setWeight(8)
                                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 6))))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(ConstantValue.exactly(1))
                                           .add(LootItem.lootTableItem(RDItems.DANMAKU_SHAPE_CREATOR)
                                                        .setWeight(6)
                                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                           .add(LootItem.lootTableItem(Items.BOOK)
                                                        .apply(EnchantRandomlyFunction.randomApplicableEnchantment(registries))
                                                        .setWeight(8))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(Items.ENDER_PEARL))
                                           .add(LootItem.lootTableItem(Items.FIREWORK_ROCKET))
                         )
        );
        output.accept(MOON_BUILDING_CHEST_LEFT_B,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(2, 4))
                                           .add(LootItem.lootTableItem(Items.BREAD).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 5))))
                                           .add(LootItem.lootTableItem(Items.GOLDEN_CARROT).setWeight(8).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 5))))
                                           .add(LootItem.lootTableItem(Items.IRON_INGOT).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 6))))
                                           .add(LootItem.lootTableItem(RDItems.COPPER_COIN).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 8))))
                                           .add(LootItem.lootTableItem(RDItems.SILVER_COIN).setWeight(5).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(Items.LANTERN).setWeight(8).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 4))))
                                           .add(LootItem.lootTableItem(Items.ENDER_PEARL).setWeight(5))
                                           .add(LootItem.lootTableItem(Items.FIREWORK_ROCKET).setWeight(5).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 5))))
                         )
        );

        output.accept(MOON_EMPTY_BUILDING_A,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(2, 4))
                                           .add(LootItem.lootTableItem(Items.BREAD))
                                           .add(LootItem.lootTableItem(Items.DRIED_KELP))
                                           .add(LootItem.lootTableItem(Items.APPLE))
                                           .add(LootItem.lootTableItem(Items.ROTTEN_FLESH))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 3))
                                           .add(LootItem.lootTableItem(Items.IRON_NUGGET))
                                           .add(LootItem.lootTableItem(Items.COPPER_INGOT))
                                           .add(LootItem.lootTableItem(Items.COAL))
                                           .add(LootItem.lootTableItem(RDItems.POWER))
                                           .add(LootItem.lootTableItem(RDItems.POINT))
                                           .add(LootItem.lootTableItem(RDBlocks.POINT_BLOCK))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(Items.PAPER))
                                           .add(LootItem.lootTableItem(Items.BOOK))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(0, 1))
                                           .add(LootItem.lootTableItem(Items.STONE_PICKAXE)
                                                        .apply(SetItemDamageFunction.setDamage(UniformGenerator.between(0.6F, 0.95F))))
                         )
        );
        output.accept(MOON_EMPTY_BUILDING_B,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(2, 4))
                                           .add(LootItem.lootTableItem(Items.BREAD))
                                           .add(LootItem.lootTableItem(Items.COOKED_BEEF))
                                           .add(LootItem.lootTableItem(Items.GOLDEN_CARROT))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(2, 4))
                                           .add(LootItem.lootTableItem(Items.IRON_INGOT))
                                           .add(LootItem.lootTableItem(Items.REDSTONE))
                                           .add(LootItem.lootTableItem(Items.LAPIS_LAZULI))
                                           .add(LootItem.lootTableItem(Items.GLOWSTONE_DUST))
                                           .add(LootItem.lootTableItem(RDItems.POWER))
                                           .add(LootItem.lootTableItem(RDItems.POINT))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(Items.COMPASS))
                                           .add(LootItem.lootTableItem(Items.CLOCK))
                                           .add(LootItem.lootTableItem(Items.NAME_TAG))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(Items.IRON_PICKAXE)
                                                        .apply(SetItemDamageFunction.setDamage(UniformGenerator.between(0.3F, 0.8F))))
                                           .add(LootItem.lootTableItem(Items.IRON_SWORD)
                                                        .apply(SetItemDamageFunction.setDamage(UniformGenerator.between(0.3F, 0.8F))))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(0, 1))
                                           .add(LootItem.lootTableItem(Items.DIAMOND))
                                           .add(LootItem.lootTableItem(Items.ENDER_PEARL))
                         )
        );

        output.accept(MOON_EMPTY_BUILDING_C,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(3, 5))
                                           .add(LootItem.lootTableItem(Items.IRON_INGOT))
                                           .add(LootItem.lootTableItem(Items.GOLD_INGOT))
                                           .add(LootItem.lootTableItem(Items.REDSTONE))
                                           .add(LootItem.lootTableItem(Items.LAPIS_LAZULI))
                                           .add(LootItem.lootTableItem(Items.ENDER_PEARL))
                                           .add(LootItem.lootTableItem(RDItems.POWER))
                                           .add(LootItem.lootTableItem(RDItems.POINT))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(Items.DIAMOND))
                                           .add(LootItem.lootTableItem(Items.EMERALD))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(Items.ENCHANTED_BOOK)
                                                        .apply(EnchantRandomlyFunction.randomApplicableEnchantment(registries)))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(0, 1))
                                           .add(LootItem.lootTableItem(Items.DIAMOND_SWORD)
                                                        .apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(10, 30))))
                                           .add(LootItem.lootTableItem(Items.DIAMOND_CHESTPLATE)
                                                        .apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(10, 30))))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(Items.TNT))
                                           .add(LootItem.lootTableItem(Items.GUNPOWDER))
                                           .add(LootItem.lootTableItem(Items.BLAZE_POWDER))
                         )
        );
    }
    private MoonSettlementLoot() {}
}

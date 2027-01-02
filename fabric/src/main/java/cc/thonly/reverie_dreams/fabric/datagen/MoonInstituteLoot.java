package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.ABANDONED_SPACESHIP_CHEST;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MOON_INSTITUTE_INCARCERATION;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MOON_INSTITUTE_OFFICE;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.MOON_INSTITUTE_OUTER;

final class MoonInstituteLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, HolderLookup.Provider registries) {
        output.accept(MOON_INSTITUTE_OFFICE,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(2, 4))
                                           .add(LootItem.lootTableItem(Items.PAPER))
                                           .add(LootItem.lootTableItem(Items.BOOK))
                                           .add(LootItem.lootTableItem(Items.WRITABLE_BOOK))
                                           .add(LootItem.lootTableItem(Items.MAP))
                                           .add(LootItem.lootTableItem(Items.NAME_TAG))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(Items.REDSTONE))
                                           .add(LootItem.lootTableItem(Items.COMPASS))
                                           .add(LootItem.lootTableItem(Items.CLOCK))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(RDItems.POWER).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 4))))
                                           .add(LootItem.lootTableItem(RDItems.POINT).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 4))))
                                           .add(LootItem.lootTableItem(RDBlocks.MAGIC_ICE_BLOCK).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 6))))
                         )
        );
        output.accept(MOON_INSTITUTE_INCARCERATION,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 3))
                                           .add(LootItem.lootTableItem(Items.IRON_SWORD))
                                           .add(LootItem.lootTableItem(Items.CROSSBOW))
                                           .add(LootItem.lootTableItem(Items.ARROW).apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 12))))
                                           .add(LootItem.lootTableItem(Items.SHIELD))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(Items.CHAINMAIL_HELMET))
                                           .add(LootItem.lootTableItem(Items.CHAINMAIL_CHESTPLATE))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(0, 1))
                                           .add(LootItem.lootTableItem(Items.SPLASH_POTION))
                                           .add(LootItem.lootTableItem(Items.GLOWSTONE_DUST))
                                           .add(LootItem.lootTableItem(Items.FERMENTED_SPIDER_EYE))
                         )
        );
        output.accept(MOON_INSTITUTE_OUTER,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(2, 4))
                                           .add(LootItem.lootTableItem(Items.IRON_INGOT))
                                           .add(LootItem.lootTableItem(Items.COPPER_INGOT))
                                           .add(LootItem.lootTableItem(Items.REDSTONE))
                                           .add(LootItem.lootTableItem(Items.STICK))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(1, 2))
                                           .add(LootItem.lootTableItem(Items.DIAMOND_AXE))
                                           .add(LootItem.lootTableItem(Items.DIAMOND_PICKAXE))
                         )
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(0, 1))
                                           .add(LootItem.lootTableItem(Items.TORCH))
                                           .add(LootItem.lootTableItem(Items.LANTERN))
                         )
        );
        var spaceshipGunPool = LootPool.lootPool()
                                       .setRolls(ConstantValue.exactly(1))
                                       .add(EmptyLootItem.emptyItem().setWeight(54));
        for (var weapon : RDItems.LUNAR_WEAPONS) {
            spaceshipGunPool.add(LootItem.lootTableItem(weapon.asItem()).setWeight(1));
        }
        output.accept(ABANDONED_SPACESHIP_CHEST,
                LootTable.lootTable().withPool(MoonSignalLoot.salvage())
                         .withPool(LootPool.lootPool()
                                           .setRolls(UniformGenerator.between(3, 5))
                                           .add(LootItem.lootTableItem(Items.BREAD).setWeight(12).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4))))
                                           .add(LootItem.lootTableItem(Items.PAPER).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 8))))
                                           .add(LootItem.lootTableItem(Items.IRON_INGOT).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4))))
                                           .add(LootItem.lootTableItem(Items.COPPER_INGOT).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 6))))
                                           .add(LootItem.lootTableItem(Items.GOLD_INGOT).setWeight(6).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))))
                                           .add(LootItem.lootTableItem(Items.QUARTZ).setWeight(8).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 5))))
                                           .add(LootItem.lootTableItem(RDItems.COPPER_COIN).setWeight(8).apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 8))))
                                           .add(LootItem.lootTableItem(RDItems.SILVER_COIN).setWeight(5).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 4))))
                                           .add(LootItem.lootTableItem(Items.DIAMOND).setWeight(2)))
                         .withPool(spaceshipGunPool)
        );
        }
    private MoonInstituteLoot() {}
}

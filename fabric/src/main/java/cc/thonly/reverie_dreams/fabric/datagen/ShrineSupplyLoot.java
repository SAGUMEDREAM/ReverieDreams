package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;

final class ShrineSupplyLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, HolderLookup.Provider registries) {
        output.accept(HakureiShrineLoot.PILGRIM_SUPPLIES, LootTable.lootTable()
                .withPool(supplies(RDCuisineItems.WARM_RICE_BALL, 1, 2))
                .withPool(supplies(RDBeverageItems.GREEN_TEA, 1, 1)
                        .when(LootItemRandomChanceCondition.randomChance(.65F)))
                .withPool(supplies(Items.TORCH, 2, 4)
                        .when(LootItemRandomChanceCondition.randomChance(.7F))));
        output.accept(HakureiShrineLoot.WARDING_SUPPLIES, LootTable.lootTable()
                .withPool(supplies(RDItems.EXORCISM_PAPER, 1, 2))
                .withPool(supplies(Items.PAPER, 1, 3))
                .withPool(supplies(RDItems.FAIRY_DUST, 1, 1)
                        .when(LootItemRandomChanceCondition.randomChance(.4F))));
    }
    private ShrineSupplyLoot() {}
}

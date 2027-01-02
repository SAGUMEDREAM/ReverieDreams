package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.getKey;
import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;

final class OldHellSupplyLoot {
    static final ResourceKey<LootTable> PALACE_STORES = getKey("gensokyo/chireiden/palace_stores");

    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, HolderLookup.Provider registries) {
        output.accept(PALACE_STORES, GensokyoWonderLoot.cache(registries, GensokyoWonderLoot.Tier.CACHE, Items.MAGMA_CREAM)
                .withPool(supplies(Items.GLOWSTONE_DUST, 2, 4))
                .withPool(supplies(RDCuisineItems.WARM_RICE_BALL, 1, 2)));
        output.accept(getKey("gensokyo/old_hell_supplies"), LootTable.lootTable()
                .withPool(supplies(Items.BREAD, 2, 4))
                .withPool(supplies(Items.TORCH, 4, 8))
                .withPool(supplies(Items.COAL, 1, 3)));
        output.accept(getKey("gensokyo/old_capital_rest"),LootTable.lootTable()
                .withPool(supplies(Items.BREAD,1,2)).withPool(supplies(Items.TORCH,2,4)));
        output.accept(getKey("gensokyo/old_capital_teahouse"),LootTable.lootTable()
                .withPool(supplies(RDCuisineItems.WARM_RICE_BALL,1,3))
                .withPool(supplies(RDBeverageItems.GREEN_TEA,1,2)));
        output.accept(getKey("gensokyo/old_capital_workshop"),LootTable.lootTable()
                .withPool(supplies(Items.WHEAT,3,6))
                .withPool(supplies(RDWorkshopItems.DRIED_HERBS,2,4))
                .withPool(supplies(Items.PAPER,2,4)));
        output.accept(getKey("gensokyo/old_capital_storehouse"),LootTable.lootTable()
                .withPool(supplies(Items.COAL,3,6)).withPool(supplies(Items.COPPER_INGOT,2,4))
                .withPool(supplies(Items.TORCH,4,8)));
        output.accept(getKey("gensokyo/furnace_walkway"),LootTable.lootTable()
                .withPool(supplies(Items.COPPER_INGOT,4,8)).withPool(supplies(Items.IRON_INGOT,1,3))
                .withPool(supplies(Items.GLOWSTONE_DUST,2,4)));
    }
    private OldHellSupplyLoot() {}
}

package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import cc.thonly.reverie_dreams.world.gensokyo.gen.VillageSupplies;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.function.BiConsumer;

final class VillageDailyLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        output.accept(VillageSupplies.PANTRY, handful(Items.CARROT, Items.POTATO, Items.APPLE, RDCuisineItems.RICE_BALL.asItem()));
        output.accept(VillageSupplies.GRAIN, handful(RDIngredientItems.RICE.asItem(), RDIngredientItems.SOYBEAN.asItem(),
                Items.WHEAT, RDIngredientItems.FLOUR.asItem()));
        output.accept(VillageSupplies.LAUNDRY, handful(Items.STRING, Items.WHITE_CARPET, Items.BLUE_DYE, Items.LIGHT_BLUE_CARPET));
        output.accept(VillageSupplies.BOOKS, handful(Items.PAPER, Items.FEATHER, Items.INK_SAC, Items.BOOK));
        output.accept(VillageSupplies.GARDEN, handful(Items.WHEAT_SEEDS, Items.PUMPKIN_SEEDS, Items.DANDELION, Items.FLOWER_POT));
        output.accept(VillageSupplies.FISHING, handful(Items.STRING, Items.STICK, Items.COD, Items.DRIED_KELP));
        output.accept(VillageSupplies.REPAIRS, handful(Items.STICK, Items.SPRUCE_PLANKS, Items.STRING, Items.CHARCOAL));
        output.accept(VillageSupplies.HERBS, handful(RDWorkshopItems.DRIED_HERBS.asItem(), Items.GLASS_BOTTLE, Items.DANDELION));
    }

    private static LootTable.Builder handful(ItemLike... choices) {
        var pool = LootPool.lootPool().setRolls(UniformGenerator.between(1, 2));
        for (var item : choices) pool.add(LootItem.lootTableItem(item));
        return LootTable.lootTable().withPool(pool);
    }
}

package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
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

import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.bonus;

final class VillageDailyLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        output.accept(VillageSupplies.PANTRY, handful(Items.CARROT, Items.POTATO, Items.APPLE,
                RDCuisineItems.RICE_BALL, RDIngredientItems.WHITE_RADISH, RDIngredientItems.TOFU)
                .withPool(bonus(RDIngredientItems.CUCUMBER, 0.35F)));
        output.accept(VillageSupplies.GRAIN, handful(RDIngredientItems.RICE, RDIngredientItems.SOYBEAN,
                Items.WHEAT, RDIngredientItems.FLOUR).withPool(bonus(RDIngredientItems.STICKY_RICE, 0.4F)));
        output.accept(VillageSupplies.LAUNDRY, handful(Items.STRING, Items.WHITE_CARPET, Items.BLUE_DYE,
                Items.LIGHT_BLUE_CARPET, Items.WHITE_WOOL).withPool(bonus(Items.LIGHT_BLUE_DYE, 0.25F)));
        output.accept(VillageSupplies.BOOKS, handful(Items.PAPER, Items.FEATHER, Items.INK_SAC, Items.BOOK)
                .withPool(bonus(Items.WRITABLE_BOOK, 0.12F)));
        output.accept(VillageSupplies.GARDEN, handful(Items.WHEAT_SEEDS, Items.PUMPKIN_SEEDS, Items.DANDELION,
                Items.FLOWER_POT, Items.MELON_SEEDS, Items.CORNFLOWER).withPool(bonus(Items.BONE_MEAL, 0.35F)));
        output.accept(VillageSupplies.FISHING, handful(Items.STRING, Items.STICK, Items.COD,
                Items.DRIED_KELP, RDIngredientItems.TROUT).withPool(bonus(RDIngredientItems.SHRIMP, 0.3F)));
        output.accept(VillageSupplies.REPAIRS, handful(Items.STICK, Items.SPRUCE_PLANKS, Items.STRING,
                Items.CHARCOAL, Items.IRON_NUGGET).withPool(bonus(Items.LEATHER, 0.2F)));
        output.accept(VillageSupplies.HERBS, handful(RDWorkshopItems.DRIED_HERBS, Items.GLASS_BOTTLE,
                Items.DANDELION).withPool(bonus(RDWorkshopItems.HERBAL_POWDER, 0.25F)));

        output.accept(VillageSupplies.SUNDRIES, handful(Items.STRING, Items.PAPER, Items.CANDLE,
                Items.GLASS_BOTTLE, Items.LEATHER, Items.BOWL));
        output.accept(VillageSupplies.TEA, handful(RDBeverageItems.GREEN_TEA, RDCuisineItems.MOCHI,
                RDCuisineItems.GLUTINOUS_RICE_BALLS, RDIngredientItems.RED_BEANS)
                .withPool(bonus(RDBeverageItems.GYOKURO_TEA, 0.15F)));
        output.accept(VillageSupplies.SUPPER, handful(RDCuisineItems.WARM_RICE_BALL, Items.COOKED_COD,
                RDCuisineItems.TOFU_MISO, RDCuisineItems.GRILLED_HAGFISH)
                .withPool(bonus(RDBeverageItems.GREEN_TEA, 0.3F)));
        output.accept(VillageSupplies.BREWING, handful(RDIngredientItems.RICE, RDIngredientItems.STICKY_RICE,
                RDIngredientItems.PLUM, Items.GLASS_BOTTLE).withPool(bonus(RDBeverageItems.PLUM_WINE, 0.2F)));
    }

    static LootTable.Builder handful(ItemLike... choices) {
        var pool = LootPool.lootPool().setRolls(UniformGenerator.between(1, 2));
        for (var item : choices) pool.add(LootItem.lootTableItem(item));
        return LootTable.lootTable().withPool(pool);
    }
}

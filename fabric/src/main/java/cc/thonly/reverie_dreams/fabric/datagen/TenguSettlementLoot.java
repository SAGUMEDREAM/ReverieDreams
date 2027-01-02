package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.Tier;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.bonus;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.book;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.cache;
import static cc.thonly.reverie_dreams.fabric.datagen.VillageDailyLoot.handful;

final class TenguSettlementLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, HolderLookup.Provider registries) {
        output.accept(key("pantry"), handful(RDIngredientItems.RICE, RDCuisineItems.RICE_BALL,
                Items.DRIED_KELP, Items.COOKED_COD, RDBeverageItems.GREEN_TEA));
        output.accept(key("tavern"), handful(RDCuisineItems.WARM_RICE_BALL, Items.COOKED_SALMON,
                RDBeverageItems.GREEN_TEA, RDBeverageItems.TENGU_DANCE));
        output.accept(key("stationery"), handful(Items.PAPER, Items.FEATHER, Items.INK_SAC, Items.BAMBOO)
                .withPool(supplies(Items.PAPER, 1, 3)));
        output.accept(key("patrol"), handful(Items.TORCH, Items.STRING, Items.FLINT, RDCuisineItems.RICE_BALL)
                .withPool(supplies(Items.ARROW, 2, 5)));
        output.accept(key("workshop"), handful(Items.IRON_NUGGET, Items.CHARCOAL, Items.LEATHER, Items.COPPER_INGOT));

        // One cache per landmark, separate from the everyday supplies downstairs.
        output.accept(key("lookout"), cache(registries, Tier.CACHE, RDItems.SPEED_FEATHER)
                .withPool(supplies(RDItems.WATERPROOF_LEATHER, 1, 2))
                .withPool(bonus(RDItems.TENGU_CHARM, 0.06F)));
        output.accept(key("press"), cache(registries, Tier.CACHE, Items.BOOK)
                .withPool(supplies(Items.PAPER, 3, 6))
                .withPool(book(registries, 12, 20))
                .withPool(bonus(RDItems.TENGU_CAMERA, 0.05F)));
        output.accept(key("guardhouse"), cache(registries, Tier.SUPPLY, RDItems.WATERPROOF_LEATHER)
                .withPool(supplies(Items.ARROW, 6, 12))
                .withPool(bonus(RDItems.TENGU_SHIELD, 0.05F)));
    }

    private static ResourceKey<LootTable> key(String name) {
        return ChestLootTableProvider.getKey("gensokyo/tengu_settlement/" + name);
    }

    private TenguSettlementLoot() {}
}

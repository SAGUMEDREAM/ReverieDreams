package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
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

/** One discovery per named landmark. Repeated shops and street stalls use VillageDailyLoot. */
final class HumanVillageLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, HolderLookup.Provider registries) {
        output.accept(key("hieda_archive"), handful(Items.BOOK, Items.INK_SAC, Items.FEATHER, RDWorkshopItems.OFUDA)
                .withPool(supplies(Items.WRITABLE_BOOK, 1, 1))
                .withPool(book(registries, 12, 22))
                .withPool(bonus(RDWorkshopItems.OMAMORI, 0.15F)));
        output.accept(key("suzunaan"), cache(registries, Tier.SUPPLY, RDItems.EXORCISM_PAPER)
                .withPool(supplies(Items.BOOK, 1, 2))
                .withPool(book(registries, 14, 24)));
        output.accept(key("curio_shop"), cache(registries, Tier.CACHE, RDItems.SILVER_COIN)
                .withPool(supplies(Items.AMETHYST_SHARD, 1, 3))
                .withPool(bonus(RDItems.GRAZE_BELL, 0.04F)));
        output.accept(key("kogasa_smithy"), handful(Items.IRON_INGOT, Items.COPPER_INGOT, Items.CHARCOAL, Items.FLINT)
                .withPool(supplies(RDItems.SILVER_NUGGET, 2, 5))
                .withPool(bonus(RDItems.SILVER_INGOT, 0.12F)));
        output.accept(key("geidontei"), handful(RDBeverageItems.PLUM_WINE, RDBeverageItems.BEER,
                RDCuisineItems.GRILLED_HAGFISH, RDCuisineItems.WARM_RICE_BALL)
                .withPool(supplies(RDItems.COPPER_COIN, 2, 5))
                .withPool(bonus(RDBeverageItems.DAIGINJO, 0.2F)));
        output.accept(key("river_cargo"), cache(registries, Tier.SUPPLY, Items.COMPASS)
                .withPool(supplies(RDItems.WATERPROOF_LEATHER, 1, 2))
                .withPool(bonus(Items.FISHING_ROD, 0.25F)));
    }

    private static ResourceKey<LootTable> key(String name) {
        return ChestLootTableProvider.getKey("gensokyo/human_village/" + name);
    }

    private HumanVillageLoot() {}
}

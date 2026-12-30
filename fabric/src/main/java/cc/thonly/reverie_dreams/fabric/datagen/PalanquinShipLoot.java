package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.Tier.TREASURY;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.bonus;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.book;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.cache;

/** Only the captain's single chest receives a treasury roll. */
final class PalanquinShipLoot {
    private PalanquinShipLoot() {}

    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output,
                         HolderLookup.Provider registries) {
        output.accept(key("supplies"), LootTable.lootTable()
                .withPool(supplies(RDCuisineItems.RICE_BALL, 2, 4))
                .withPool(supplies(RDCuisineItems.SECRET_DRIED_FISH, 1, 2))
                .withPool(bonus(Items.STRING, .5F)));
        output.accept(key("captain"), cache(registries, TREASURY, RDItems.GHOST_VEIL)
                .withPool(supplies(RDCuisineItems.GENSOKYO_STAR_LOTUS_SHIP, 1, 1))
                .withPool(bonus(Items.SPYGLASS, .15F)));
        output.accept(key("sutras"), LootTable.lootTable()
                .withPool(supplies(Items.BOOK, 1, 2))
                .withPool(supplies(RDItems.EXORCISM_PAPER, 2, 4))
                .withPool(bonus(RDCuisineItems.HOLY_WHITE_LOTUS_SEED_CAKE, .3F))
                .withPool(book(registries, 12, 22)));
    }

    private static ResourceKey<LootTable> key(String name) {
        return ChestLootTableProvider.getKey("gensokyo/palanquin_ship/" + name);
    }
}

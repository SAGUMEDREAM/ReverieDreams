package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.bonus;

/** Only the single chest above the east-wing jukebox rolls an instrument. */
final class GhostMansionLoot {
    private GhostMansionLoot() {}

    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output,
                         HolderLookup.Provider registries) {
        output.accept(key("pantry"), LootTable.lootTable()
                .withPool(supplies(Items.BREAD, 1, 2))
                .withPool(bonus(Items.HONEY_BOTTLE, .35F))
                .withPool(bonus(RDCuisineItems.ORDINARY_SMALL_CAKE, .25F)));
        output.accept(key("manuscripts"), LootTable.lootTable()
                .withPool(supplies(Items.PAPER, 3, 6))
                .withPool(bonus(Items.FEATHER, .6F))
                .withPool(bonus(Items.WRITABLE_BOOK, .25F)));

        // Both halves of each double chest roll independently.
        output.accept(key("intermission"), LootTable.lootTable()
                .withPool(supplies(Items.COOKIE, 1, 2))
                .withPool(bonus(RDBeverageItems.COFFEE, .35F))
                .withPool(bonus(RDItems.COPPER_COIN, .5F)));
        output.accept(key("workshop"), LootTable.lootTable()
                .withPool(supplies(Items.STRING, 2, 4))
                .withPool(bonus(Items.COPPER_INGOT, .5F))
                .withPool(bonus(Items.NOTE_BLOCK, .25F)));
        output.accept(key("remedies"), LootTable.lootTable()
                .withPool(supplies(Items.GLASS_BOTTLE, 1, 3))
                .withPool(bonus(Items.GLISTERING_MELON_SLICE, .5F))
                .withPool(bonus(RDItems.FAIRY_DUST, .3F)));

        // Keep the violin at the rare signature rate used by GensokyoWonderLoot.
        output.accept(key("instrument_case"), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(RDItems.TRUMPET).setWeight(97))
                        .add(LootItem.lootTableItem(RDItems.KEYBOARD).setWeight(97))
                        .add(LootItem.lootTableItem(RDItems.VIOLIN).setWeight(6)))
                .withPool(supplies(RDItems.POWER, 1, 2)));
        output.accept(key("archive"), LootTable.lootTable()
                .withPool(supplies(Items.BOOK, 1, 2))
                .withPool(supplies(RDItems.FAIRY_DUST, 1, 3))
                .withPool(GensokyoWonderLoot.book(registries, 12, 22)));
        output.accept(key("keepsakes"), LootTable.lootTable()
                .withPool(supplies(RDItems.COPPER_COIN, 2, 4))
                .withPool(bonus(RDItems.SILVER_COIN, .15F))
                .withPool(bonus(RDItems.BOMB_FRAGMENT, .2F)));
    }

    private static ResourceKey<LootTable> key(String name) {
        return ChestLootTableProvider.getKey("gensokyo/ghost_mansion/" + name);
    }
}

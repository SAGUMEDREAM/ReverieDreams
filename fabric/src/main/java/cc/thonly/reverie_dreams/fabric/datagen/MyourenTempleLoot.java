package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import java.util.function.BiConsumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.bonus;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.book;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.cache;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.Tier.CACHE;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.Tier.SUPPLY;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.Tier.TREASURY;

/** Temple rooms share the existing exploration budget; character relics remain rare finds. */
final class MyourenTempleLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output,
                         HolderLookup.Provider registries) {
        output.accept(key("pilgrim_supplies"), cache(registries, SUPPLY, RDItems.SILVER_COIN)
                .withPool(supplies(Items.BREAD, 1, 2)).withPool(supplies(Items.PAPER, 1, 2)));
        output.accept(key("temple_kitchen"), cache(registries, SUPPLY, RDItems.FAIRY_DUST)
                .withPool(supplies(Items.CARROT, 2, 4)).withPool(supplies(Items.DRIED_KELP, 2, 4)));
        output.accept(key("maintenance_stores"), cache(registries, SUPPLY, RDItems.EXORCISM_PAPER)
                .withPool(supplies(Items.IRON_INGOT, 1, 2)).withPool(supplies(Items.STRING, 1, 3)));
        output.accept(key("buddhist_scriptures"), cache(registries, CACHE, RDItems.BOUNDARY_OFUDA)
                .withPool(supplies(Items.PAPER, 1, 3)).withPool(book(registries, 12, 22)));
        output.accept(key("monk_training"), cache(registries, CACHE, RDItems.DANMAKU_CORE)
                .withPool(supplies(Items.EXPERIENCE_BOTTLE, 2, 4)).withPool(bonus(RDItems.BOMB, .08F)));
        output.accept(key("ship_memories"), cache(registries, CACHE, RDItems.DREAM_CRYSTAL_FRAGMENT)
                .withPool(supplies(RDItems.GHOST_VEIL, 1, 1))
                .withPool(supplies(Items.PRISMARINE_CRYSTALS, 1, 3)).withPool(bonus(Items.COMPASS, .15F)));
        output.accept(key("nazrin_findings"), cache(registries, CACHE, RDItems.SILVER_COIN)
                .withPool(supplies(Items.REDSTONE, 1, 3)).withPool(bonus(RDItems.TREASURE_HUNTING_ROD, .025F)));
        output.accept(key("vaisravana_treasury"), cache(registries, TREASURY, RDItems.DREAM_CRYSTAL_FRAGMENT)
                .withPool(supplies(Items.GOLD_INGOT, 1, 2)).withPool(bonus(RDItems.VAISRAVANAS_PAGODA, .02F)));
    }

    private static ResourceKey<LootTable> key(String theme) {
        return ChestLootTableProvider.getKey("gensokyo/myouren_temple/" + theme);
    }

    private MyourenTempleLoot() {
    }
}

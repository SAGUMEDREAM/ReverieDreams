package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import java.util.function.BiConsumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;

/** Small household finds; only selected source containers receive rewards. */
final class ThreeFairiesLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        output.accept(key("pantry"), LootTable.lootTable()
                .withPool(supplies(Items.COOKIE, 3, 6))
                .withPool(supplies(Items.SWEET_BERRIES, 3, 7))
                .withPool(chance(Items.HONEY_BOTTLE, 1, 1, .5F)));
        output.accept(key("workshop"), LootTable.lootTable()
                .withPool(supplies(Items.STRING, 2, 5))
                .withPool(supplies(Items.OAK_PLANKS, 4, 8))
                .withPool(supplies(Items.TORCH, 3, 6)));
        output.accept(key("sunny_pranks"), LootTable.lootTable()
                .withPool(supplies(Items.GLOWSTONE_DUST, 1, 3))
                .withPool(supplies(Items.PAPER, 2, 4))
                .withPool(chance(Items.FIREWORK_STAR, 1, 1, .25F))
                .withPool(chance(RDItems.FAIRY_DUST, 1, 1, .2F)));
        output.accept(key("luna_keepsakes"), LootTable.lootTable()
                .withPool(supplies(Items.AMETHYST_SHARD, 2, 4))
                .withPool(supplies(Items.BOOK, 1, 2))
                .withPool(chance(Items.EXPERIENCE_BOTTLE, 1, 2, .35F))
                .withPool(chance(RDItems.FAIRY_DUST, 1, 1, .35F)));
        output.accept(key("star_observation"), LootTable.lootTable()
                .withPool(supplies(Items.PAPER, 2, 4))
                .withPool(chance(Items.COMPASS, 1, 1, .25F))
                .withPool(chance(Items.SPYGLASS, 1, 1, .08F))
                .withPool(chance(RDItems.POINT, 2, 5, .6F))
                .withPool(chance(RDItems.FAIRY_DUST, 1, 1, .2F)));
    }

    private static ResourceKey<LootTable> key(String theme) {
        return ChestLootTableProvider.getKey("gensokyo/three_fairies_new_house/" + theme);
    }

    private static LootPool.Builder chance(ItemLike item, int min, int max, float probability) {
        return supplies(item, min, max).when(LootItemRandomChanceCondition.randomChance(probability));
    }

    private ThreeFairiesLoot() {
    }
}

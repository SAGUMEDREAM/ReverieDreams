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

/** Room-specific exploration rewards. These are gameplay choices, not canonical inventories. */
final class ShinreibyouLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output,
                         HolderLookup.Provider registries) {
        output.accept(key("daily_rations"), cache(registries, SUPPLY, RDItems.SILVER_COIN)
                .withPool(supplies(Items.GOLDEN_CARROT, 2, 4)).withPool(supplies(Items.EXPERIENCE_BOTTLE, 2, 5)));
        output.accept(key("incense_offerings"), cache(registries, SUPPLY, RDItems.EXORCISM_PAPER)
                .withPool(supplies(Items.GOLD_INGOT, 1, 3)).withPool(supplies(RDItems.FAIRY_DUST, 1, 3)));
        output.accept(key("taoist_scriptures"), cache(registries, CACHE, RDItems.BOUNDARY_OFUDA)
                .withPool(book(registries, 17, 30)).withPool(supplies(Items.LAPIS_LAZULI, 3, 6)));
        output.accept(key("alchemy_materials"), cache(registries, CACHE, RDItems.DREAM_CRYSTAL_FRAGMENT)
                .withPool(supplies(Items.BLAZE_POWDER, 2, 4)).withPool(supplies(Items.GHAST_TEAR, 1, 1))
                .withPool(bonus(Items.NETHERITE_SCRAP, 0.05F)));
        output.accept(key("futo_rituals"), cache(registries, CACHE, RDItems.EXORCISM_PAPER)
                .withPool(supplies(Items.FIRE_CHARGE, 2, 4)).withPool(bonus(Items.DIAMOND, .15F))
                .withPool(book(registries, 14, 24)));
        output.accept(key("tojiko_relics"), cache(registries, CACHE, RDItems.DANMAKU_CORE)
                .withPool(supplies(Items.AMETHYST_SHARD, 3, 6)).withPool(supplies(RDItems.SILVER_INGOT, 1, 3))
                .withPool(bonus(Items.TRIDENT, 0.0375F)));
        output.accept(key("seiga_secrets"), cache(registries, CACHE, RDItems.CURSED_DECOY_DOLL)
                .withPool(supplies(Items.ENDER_PEARL, 1, 3)).withPool(book(registries, 20, 30))
                .withPool(bonus(Items.TOTEM_OF_UNDYING, 0.03F)));
        output.accept(key("danmaku_study"), cache(registries, CACHE, RDItems.DANMAKU_CORE)
                .withPool(bonus(RDItems.BOMB, .15F)).withPool(supplies(RDItems.UPGRADED_HEALTH_FRAGMENT, 1, 2))
                .withPool(book(registries, 18, 30)));
        output.accept(key("prince_treasury"), cache(registries, TREASURY, RDItems.EARPHONE)
                .withPool(bonus(RDItems.UPGRADED_HEALTH, .03F)).withPool(bonus(Items.DIAMOND, .15F))
                .withPool(book(registries, 24, 30)).withPool(bonus(Items.NETHERITE_INGOT, 0.045F)));
    }

    private static ResourceKey<LootTable> key(String theme) {
        return ChestLootTableProvider.getKey("gensokyo/shinreibyou/" + theme);
    }

    private ShinreibyouLoot() {
    }
}

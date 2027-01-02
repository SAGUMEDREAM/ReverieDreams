package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.bonus;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.book;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.cache;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.Tier.CACHE;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.Tier.SUPPLY;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.Tier.TREASURY;
import static cc.thonly.reverie_dreams.fabric.datagen.VillageDailyLoot.handful;

/** The city templates bind supplies and caches to barrels, and hidden rewards to chests. */
final class LunarCapitalLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, HolderLookup.Provider registries) {
        output.accept(key("household"), handful(Items.CARROT, RDIngredientItems.RICE, RDCuisineItems.MOCHI,
                Items.PAPER, RDBeverageItems.GREEN_TEA));
        output.accept(key("teahouse"), handful(RDBeverageItems.GREEN_TEA, RDCuisineItems.MOCHI,
                RDCuisineItems.GLUTINOUS_RICE_BALLS, RDCuisineItems.MOON_CAKE));
        output.accept(key("orchard"), handful(RDIngredientItems.PEACH, Items.SUGAR, Items.APPLE)
                .withPool(supplies(RDIngredientItems.PEACH, 1, 2)));
        output.accept(key("pharmacy"), handful(Items.GLASS_BOTTLE, RDWorkshopItems.DRIED_HERBS,
                RDWorkshopItems.HERBAL_POWDER, Items.HONEY_BOTTLE));
        output.accept(key("rations"), handful(RDCuisineItems.MOCHI, Items.CARROT, Items.PAPER, Items.TORCH)
                .withPool(supplies(Items.GUNPOWDER, 2, 5)));

        output.accept(key("hangar"), cache(registries, CACHE, RDItems.LUNAR_POWER_CELL)
                .withPool(supplies(RDItems.LUNAR_SIGNAL_COIL, 1, 2))
                .withPool(bonus(RDItems.LUNAR_SIGNAL_CRYSTAL, 0.12F)));
        output.accept(key("gatehouse"), cache(registries, SUPPLY, RDItems.LUNAR_TYPE_2_MAGAZINE)
                .withPool(supplies(Items.GUNPOWDER, 3, 6)));
        output.accept(key("dispensary"), cache(registries, SUPPLY, RDWorkshopItems.HERBAL_POWDER)
                .withPool(HouseOfEternityLoot.medicine())
                .withPool(bonus(RDItems.UPGRADED_HEALTH_FRAGMENT, 0.08F)));

        output.accept(key("water_mirror"), cache(registries, TREASURY, RDItems.SILVER_COIN)
                .withPool(supplies(RDItems.LUNAR_SIGNAL_CRYSTAL, 1, 2))
                .withPool(book(registries, 22, 30))
                .withPool(bonus(RDItems.DREAM_MIRROR, 0.05F)));
        output.accept(key("princess_room"), cache(registries, TREASURY, RDItems.UPGRADED_HEALTH)
                .withPool(supplies(RDCuisineItems.MOON_CAKE, 2, 4))
                .withPool(supplies(RDItems.SILVER_COIN, 1, 3))
                .withPool(bonus(RDItems.HORAI_DAMA_NO_EDA, 0.03F)));
        output.accept(key("relocation_room"), cache(registries, CACHE, RDItems.LUNAR_POWER_CELL)
                .withPool(supplies(RDItems.LUNAR_SIGNAL_COIL, 1, 2))
                .withPool(supplies(Items.PAPER, 4, 8))
                .withPool(book(registries, 14, 24)));
        output.accept(key("rabbit_burrow"), cache(registries, SUPPLY, RDCuisineItems.MOCHI)
                .withPool(supplies(Items.GOLDEN_CARROT, 2, 4))
                .withPool(supplies(RDItems.LUNAR_TYPE_1_MAGAZINE, 1, 1))
                .withPool(bonus(RDItems.LOW_GRAVITY_BOOT, 0.03F)));
        output.accept(key("penance_mill"), cache(registries, SUPPLY, RDWorkshopItems.HERBAL_POWDER)
                .withPool(supplies(RDCuisineItems.MOCHI, 3, 6))
                .withPool(supplies(RDWorkshopItems.DRIED_HERBS, 3, 6)));
        output.accept(key("elixir_vault"), cache(registries, CACHE, RDItems.UPGRADED_HEALTH_FRAGMENT)
                .withPool(HouseOfEternityLoot.medicine())
                .withPool(supplies(Items.GLISTERING_MELON_SLICE, 1, 3)));
    }

    private static ResourceKey<LootTable> key(String place) {
        return ChestLootTableProvider.getKey("lunar_capital/" + place);
    }

    private LunarCapitalLoot() {
    }
}

package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.fabric.datagen.ChestLootTableProvider.supplies;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.*;
import static cc.thonly.reverie_dreams.fabric.datagen.GensokyoWonderLoot.Tier.*;

/** One chest in each hidden place of the Lunar Capital; the templates name these tables. */
final class LunarCapitalLoot {
    static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, HolderLookup.Provider registries) {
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
                .withPool(supplies(RDItems.LUNAR_BULLET_STANDARD, 6, 12))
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

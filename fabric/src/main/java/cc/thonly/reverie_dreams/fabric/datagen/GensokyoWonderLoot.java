package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import java.util.Set;

/** Per-container reward budget; large landmarks reuse these tables many times. */
final class GensokyoWonderLoot {
    enum Tier {
        SUPPLY(6, 12, .06F, .005F, 1, .75F),
        CACHE(12, 22, .16F, .02F, 1, .45F),
        TREASURY(20, 30, .35F, .06F, 2, .2F);

        final int minLevel;
        final int maxLevel;
        final float enchantChance;
        final float rareChance;
        final int materialRolls;
        final float signatureChance;

        Tier(int minLevel, int maxLevel, float enchantChance, float rareChance, int materialRolls, float signatureChance) {
            this.minLevel = minLevel;
            this.maxLevel = maxLevel;
            this.enchantChance = enchantChance;
            this.rareChance = rareChance;
            this.materialRolls = materialRolls;
            this.signatureChance = signatureChance;
        }
    }

    private static final Set<ItemLike> RARE_SIGNATURES = Set.of(
            RDItems.UPGRADED_HEALTH, RDItems.WIND_BLESSING_CANE, RDItems.CROSSING_CHISEL,
            RDItems.DREAM_MIRROR, RDItems.VIOLIN, RDItems.SILVER_SWORD,
            RDItems.CURSED_DECOY_DOLL, RDItems.EARPHONE);
    private static final Set<ItemLike> RESEARCH_SIGNATURES = Set.of(
            RDItems.DANMAKU_CORE, RDItems.LUNAR_SIGNAL_CRYSTAL, RDItems.LUNAR_POWER_CELL,
            RDItems.LUNAR_SIGNAL_COIL, RDItems.LUNAR_TYPE_2_MAGAZINE,
            RDItems.SILVER_COIN, RDItems.BOMB);

    static LootTable.Builder cache(HolderLookup.Provider registries, Tier tier, ItemLike signature) {
        var equipment = once()
                .add(enchanted(registries, tier, Items.BOOK).setWeight(5))
                .add(enchanted(registries, tier, Items.IRON_PICKAXE).setWeight(2))
                .add(enchanted(registries, tier, Items.IRON_CHESTPLATE).setWeight(2))
                .add(enchanted(registries, tier, Items.BOW).setWeight(2));
        if (tier == Tier.TREASURY) {
            equipment.add(enchanted(registries, tier, Items.DIAMOND_SWORD).setWeight(2))
                    .add(enchanted(registries, tier, Items.DIAMOND_BOOTS).setWeight(2));
        }
        var materials = LootPool.lootPool().setRolls(ConstantValue.exactly(tier.materialRolls))
                .add(stack(RDItems.POWER, 1, 2).setWeight(5))
                .add(stack(RDItems.FAIRY_DUST, 1, 3).setWeight(5))
                .add(stack(RDItems.BOMB_FRAGMENT, 1, 1).setWeight(2))
                .add(stack(RDItems.SILVER_INGOT, 1, 1).setWeight(2))
                .add(stack(Items.GOLD_NUGGET, 2, 5).setWeight(4));
        var rare = once().when(LootItemRandomChanceCondition.randomChance(tier.rareChance))
                .add(stack(Items.GOLDEN_APPLE, 1, 1).setWeight(6));
        if (tier != Tier.SUPPLY) {
            materials.add(stack(RDItems.UPGRADED_HEALTH_FRAGMENT, 1, 1).setWeight(1))
                    .add(stack(Items.GOLD_INGOT, 1, 1).setWeight(2));
            rare.add(stack(Items.DIAMOND, 1, 1).setWeight(3))
                    .add(stack(RDItems.BOMB, 1, 1).setWeight(1));
        }
        if (tier == Tier.TREASURY) {
            materials.add(stack(Items.DIAMOND, 1, 1).setWeight(1));
            rare.add(stack(RDItems.UPGRADED_HEALTH, 1, 1).setWeight(1))
                    .add(stack(Items.ENCHANTED_GOLDEN_APPLE, 1, 1).setWeight(1));
        }
        float signatureChance = RARE_SIGNATURES.contains(signature) ? .03F
                : RESEARCH_SIGNATURES.contains(signature) ? .18F : tier.signatureChance;
        return LootTable.lootTable()
                .withPool(bonus(signature, signatureChance))
                .withPool(ChestLootTableProvider.supplies(RDItems.COPPER_COIN,
                        tier == Tier.TREASURY ? 5 : 2, tier == Tier.TREASURY ? 10 : 6))
                .withPool(materials)
                .withPool(equipment.when(LootItemRandomChanceCondition.randomChance(tier.enchantChance)))
                .withPool(rare);
    }

    static LootPool.Builder book(HolderLookup.Provider registries, int min, int max) {
        return once().when(LootItemRandomChanceCondition.randomChance(.35F)).add(LootItem.lootTableItem(Items.BOOK)
                .apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(min, max))));
    }

    static LootPool.Builder bonus(ItemLike item, float chance) {
        return ChestLootTableProvider.supplies(item, 1, 1)
                .when(LootItemRandomChanceCondition.randomChance(chance));
    }

    private static LootPoolSingletonContainer.Builder<?> enchanted(HolderLookup.Provider registries, Tier tier, ItemLike item) {
        return LootItem.lootTableItem(item)
                .apply(EnchantWithLevelsFunction.enchantWithLevels(registries, UniformGenerator.between(tier.minLevel, tier.maxLevel)));
    }

    private static LootPoolSingletonContainer.Builder<?> stack(ItemLike item, int min, int max) {
        return LootItem.lootTableItem(item).apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)));
    }

    private static LootPool.Builder once() {
        return LootPool.lootPool().setRolls(ConstantValue.exactly(1));
    }

    private GensokyoWonderLoot() {
    }
}

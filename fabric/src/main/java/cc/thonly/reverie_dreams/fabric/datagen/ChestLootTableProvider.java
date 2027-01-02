package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.gen.feature.DreamTrialRoom;
import cc.thonly.reverie_dreams.world.dream.DreamChestLoot;
import cc.thonly.reverie_dreams.world.gensokyo.adventure.ScarletChestLoot;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.SimpleFabricLootTableSubProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public class ChestLootTableProvider extends SimpleFabricLootTableSubProvider {
    private final CompletableFuture<HolderLookup.Provider> registryLookup;

    public ChestLootTableProvider(FabricPackOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
        super(dataOutput, registryLookup, LootContextParamSets.CHEST);
        this.registryLookup = registryLookup;
    }

    public static final ResourceKey<LootTable> DREAM_CHEST = DreamTrialRoom.DREAM_CHEST;
    public static final ResourceKey<LootTable> OUTER_SHRINE_CHEST = getKey("outer_shrine_chest");
    public static final ResourceKey<LootTable> ABANDONED_ALTAR_CHEST = getKey("abandoned_altar_chest");
    public static final ResourceKey<LootTable> MINI_BAR_CHEST = getKey("mini_bar_chest");
    public static final ResourceKey<LootTable> BAMBOO_FOREST_BBQ_CHEST = getKey("bamboo_forest_bbq_chest");
    public static final ResourceKey<LootTable> SAKURAZUKA_CHEST = getKey("sakurazuka_chest");
    public static final ResourceKey<LootTable> MOON_EMPTY_BUILDING_A = getKey("moon_empty_building_a");
    public static final ResourceKey<LootTable> MOON_EMPTY_BUILDING_B = getKey("moon_empty_building_b");
    public static final ResourceKey<LootTable> MOON_EMPTY_BUILDING_C = getKey("moon_empty_building_c");
    public static final ResourceKey<LootTable> MOON_BUILDING_CHEST_A = getKey("moon_building_chest_a");
    public static final ResourceKey<LootTable> MOON_BUILDING_CHEST_B = getKey("moon_building_chest_b");
    public static final ResourceKey<LootTable> MOON_BUILDING_CHEST_C = getKey("moon_building_chest_c");
    public static final ResourceKey<LootTable> MOON_BUILDING_CHEST_LEFT_A = getKey("moon_building_chest_left_a");
    public static final ResourceKey<LootTable> MOON_BUILDING_CHEST_LEFT_B = getKey("moon_building_chest_left_b");
    public static final ResourceKey<LootTable> MOON_INSTITUTE_OFFICE = getKey("moon_institute_office");
    public static final ResourceKey<LootTable> MOON_INSTITUTE_INCARCERATION = getKey("moon_institute_incarceration");
    public static final ResourceKey<LootTable> MOON_INSTITUTE_OUTER = getKey("moon_institute_outer");
    public static final ResourceKey<LootTable> ABANDONED_SPACESHIP_CHEST = getKey("abandoned_spaceship_chest");

    @Override
    public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        // Fabric's loot task calls generate after its registry lookup has completed.
        this.generateLoot(output, this.registryLookup.join());
    }

    private void generateLoot(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output, HolderLookup.Provider registries) {
        OldHellSupplyLoot.generate(output, registries);
        DreamChestLoot.generate(output, registries);
        NetherworldChestLoot.generate(output);
        MagicForestHomeLoot.generateLoot(output, registries);
        HouseOfEternityLoot.generate(output, registries);
        ThreeFairiesLoot.generate(output);
        LostHouseLoot.generate(output);
        GhostMansionLoot.generate(output, registries);
        CastleSanctuaryLoot.generate(output, registries);
        IceAndCuriosLoot.generate(output, registries);
        ShinreibyouLoot.generate(output, registries);
        MyourenTempleLoot.generate(output, registries);
        PalanquinShipLoot.generate(output, registries);
        MoriyaShrineLoot.generateLoot(output, registries);
        ScarletChestLoot.generate(output,registries);
        ShrineSupplyLoot.generate(output, registries);
        ExplorationChestLoot.generate(output, registries);
        TenguSettlementLoot.generate(output, registries);
        MoonSettlementLoot.generate(output, registries);
        LunarCapitalLoot.generate(output, registries);
        MoonInstituteLoot.generate(output, registries);
        LunarFieldLoot.generate(output);
        VillageDailyLoot.generate(output);
        HumanVillageLoot.generate(output, registries);
    }

    static LootPool.Builder supplies(ItemLike item, int min, int max) {
        return LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(item).apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max))));
    }

    public static ResourceKey<LootTable> getKey(String name) {
        return getKey(ReverieDreams.id("chest/" + name));
    }

    public static ResourceKey<LootTable> getKey(Identifier identifier) {
        return ResourceKey.create(Registries.LOOT_TABLE, identifier);
    }
}

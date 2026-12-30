package cc.thonly.reverie_dreams.fabric;

import cc.thonly.reverie_dreams.fabric.datagen.*;
import cc.thonly.reverie_dreams.fabric.datagen.SimpChineseLangProvider;
import cc.thonly.reverie_dreams.fabric.datagen.tag.*;
import cc.thonly.reverie_dreams.registry.content.*;
import cc.thonly.reverie_dreams.registry.content.painting.RDPaintingVariants;
import cc.thonly.reverie_dreams.registry.content.variant.RDCowVariants;
import cc.thonly.reverie_dreams.registry.content.variant.RDPigVariants;
import cc.thonly.reverie_dreams.registry.content.villager.RDTradeSets;
import cc.thonly.reverie_dreams.registry.content.villager.RDVillagerTrades;
import cc.thonly.reverie_dreams.world.dimension.*;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest;
import cc.thonly.reverie_dreams.world.gen.*;
import lombok.extern.slf4j.Slf4j;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import org.jspecify.annotations.NonNull;

@SuppressWarnings("UnstableApiUsage")
@Slf4j
public class ReverieDreamsDataGenerator implements DataGeneratorEntrypoint {
    static boolean DISABLED = false;

    @SuppressWarnings({"DuplicatedCode", "PointlessBooleanExpression"})
    @Override
    public void onInitializeDataGenerator(@NonNull FabricDataGenerator fabricDataGenerator) {
        if (DISABLED) {
            log.info("Data-driven generation items have been disabled.");
            return;
        }
//        if (!DynamicRegistriesImpl.VANILLA_DYNAMIC_REGISTRY_KEYS.contains(Registries.LEVEL_STEM)) {
//            DynamicRegistries.register(Registries.LEVEL_STEM, LevelStem.CODEC);
//        }

        FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
        var outputs = new cc.thonly.reverie_dreams.fabric.datagen.generator.ProviderOutputs();
        // Existing translations are imported by LocalizedLangProvider; help text has one typed source.
        outputs.add(pack, SimpChineseLangProvider::new);
        for (String locale : java.util.List.of("en_us", "zh_tw", "ja_jp")) {
            outputs.add(pack, (output, lookup) -> new cc.thonly.reverie_dreams.fabric.datagen.LocalizedLangProvider(output, lookup, locale));
        }
        outputs.add(pack, DialogFontProvider::new);
        outputs.add(pack, RibbonSlotProvider::new);
        outputs.add(pack, ItemTagProvider::new);
        outputs.add(pack, BlockTagProvider::new);
        outputs.add(pack, BiomeTagProvider::new);
        outputs.add(pack, cc.thonly.reverie_dreams.fabric.datagen.tag.WorldPresetTagProvider::new);
//        outputs.add(pack, TestFoodPropertyTagProvider::new);
        outputs.add(pack, VillagerTradeTagProvider::new);
        outputs.add(pack, PointOfInterestTypeProvider::new);
        outputs.add(pack, EntityTagProvider::new);
        outputs.add(pack, DamageTypeTagProvider::new);
        outputs.add(pack, EnchantmentTagProvider::new);
        outputs.add(pack, SpellCardCharacterTagProvider::new);
        outputs.add(pack, ModelProvider::new);
        outputs.add(pack, RecipeProvider::new);
        outputs.add(pack, BlockLootTableProvider::new);
        outputs.add(pack, ChestLootTableProvider::new);
        outputs.add(pack, ArchaeologyLootTableProvider::new);
        outputs.add(pack, EntityLootTableProvider::new);
        outputs.add(pack, EquipmentAssetProvider::new);
        outputs.add(pack, JukeboxProvider::new);
        outputs.add(pack, SoundProvider::new);
        outputs.add(pack, SulfurDataProvider::new);
        outputs.add(pack, FoodIngredientProvider::new);
        outputs.add(pack, BeverageProvider::new);
        outputs.add(pack, CraftingConflictProvider::new);
        outputs.add(pack, DanmakuRecipeProvider::new);
        outputs.add(pack, ShapeDrawRecipeProvider::new);
        outputs.add(pack, GensokyoAltarRecipeProvider::new);
        outputs.add(pack, BrewingBarrelRecipeTypeProvider::new);
        outputs.add(pack, KitchenRecipeProvider::new);
        outputs.add(pack, WorkshopRecipeProvider::new);

        outputs.add(pack, DynamicRegistryProvider::new);
        outputs.add(pack, SkinConfigProvider::new);
        outputs.add(pack, AdvancementProvider::new);
        outputs.add(pack, BlockPaletteProvider::new);
        outputs.add(pack, BiomePaletteProvider::new);
        outputs.add(pack, CustomerProvider::new);
        outputs.add(pack, GensokyoLandmarkProvider::new);
        outputs.add(pack, output -> new ResidentPrototypeProvider(output));
        outputs.add(pack, ResidentCharactersProvider::new);
        for (var request : SettlementRequest.values())
            outputs.add(pack, output -> new SettlementRequestProvider(output, request));
        outputs.add(pack, output -> new ResidentPrototypeProvider(output, ResidentPrototypeProvider.GUIDE));
        outputs.add(pack, output -> new ResidentPrototypeProvider(output, ResidentPrototypeProvider.RECORDER));
        outputs.add(pack, output -> new ResidentPrototypeProvider(output, ResidentPrototypeProvider.STORY_HOST));
        outputs.add(pack, GensokyoStructureTemplateProvider::new);
        outputs.add(pack, LunarTemplateProvider::new);
        outputs.add(pack, GensokyoFarmlandProvider::new);
        outputs.add(pack, GensokyoRegionProvider::new);
    }

    @Override
    public void buildRegistry(@NonNull RegistrySetBuilder builder) {
        DataGeneratorEntrypoint.super.buildRegistry(builder);
        builder.add(Registries.VILLAGER_TRADE, RDVillagerTrades::bootstrap);
        builder.add(Registries.TRADE_SET, RDTradeSets::bootstrap);
        builder.add(Registries.DAMAGE_TYPE, RDDamageTypes::bootstrap);
        builder.add(Registries.PAINTING_VARIANT, RDPaintingVariants::bootstrap);
        builder.add(Registries.PIG_VARIANT, RDPigVariants::bootstrap);
        builder.add(Registries.COW_VARIANT, RDCowVariants::bootstrap);

        builder.add(Registries.ENCHANTMENT, RDEnchantments::bootstrap);
        builder.add(Registries.CONFIGURED_FEATURE, RDBuiltinConfigurationFeatures::bootstrap);
        builder.add(Registries.CONFIGURED_CARVER, RDBuiltinConfigurationCarvers::bootstrap);
        builder.add(Registries.PLACED_FEATURE, RDBuiltinPlacedFeatures::bootstrap);
        builder.add(Registries.NOISE_SETTINGS, RDBuiltinChunkGeneratorSettings::bootstrap);
        builder.add(Registries.BIOME, RDBuiltinBiomes::bootstrap);
        builder.add(Registries.STRUCTURE, RDBuiltinStructures::bootstrap);
        builder.add(Registries.STRUCTURE_SET, RDBuiltinStructureSets::bootstrap);
        builder.add(Registries.TEMPLATE_POOL, RDBuiltinTemplatePools::bootstrap);
        builder.add(Registries.DIMENSION_TYPE, RDBuiltInDimensionTypes::bootstrap);
        builder.add(Registries.LEVEL_STEM, RDBuiltInDimensions::bootstrap);
        builder.add(Registries.WORLD_PRESET, cc.thonly.reverie_dreams.world.dimension.RDBuiltinWorldPresets::bootstrap);
    }

    public static void disablePackOutput() {
        DISABLED = true;
    }

}

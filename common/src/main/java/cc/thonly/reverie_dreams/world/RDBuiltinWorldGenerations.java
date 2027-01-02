package cc.thonly.reverie_dreams.world;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltInDimensions;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltInDimensionTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinBiomes;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinChunkGenerations;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinChunkGeneratorSettings;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinConfigurationFeatures;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinPlacedFeatures;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinStructureSets;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinStructureTypes;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinStructures;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinTemplatePools;

public class RDBuiltinWorldGenerations {
    public static void registerWorldGeneration() {
        RDBuiltinConfigurationFeatures.init();
        RDBuiltinPlacedFeatures.init();
        RDBuiltinChunkGenerations.init();
        RDBuiltinChunkGeneratorSettings.init();
        RDBuiltinLevels.init();
        RDBuiltinBiomes.init();
        RDBuiltinStructures.init();
        RDBuiltinStructureSets.init();
        RDBuiltinTemplatePools.init();
        RDBuiltinStructureTypes.init();
        RDBuiltInDimensionTypes.init();
        RDBuiltInDimensions.init();
    }
}

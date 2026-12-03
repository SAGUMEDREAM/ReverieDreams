package cc.thonly.reverie_dreams.world.gen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.moon.MoonBiomes;
import cc.thonly.reverie_dreams.api.registry.tag.ConventionalBiomeTags;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

public class RDBuiltinStructures {
    public static final ResourceKey<Structure> LUNAR_CITY = getOrCreateRegistryKey("lunar_city");

    public static final ResourceKey<Structure> ABANDONED_ALTAR = getOrCreateRegistryKey("abandoned_altar");
    public static final ResourceKey<Structure> ABANDONED_TORII = getOrCreateRegistryKey("abandoned_torii");
    public static final ResourceKey<Structure> MINI_BAR = getOrCreateRegistryKey("mini_bar");
    public static final ResourceKey<Structure> BAMBOO_FOREST_BBQ_STALL = getOrCreateRegistryKey("bamboo_forest_bbq_stall");
    public static final ResourceKey<Structure> BAMBOO_FOREST_HUT = getOrCreateRegistryKey("bamboo_forest_hut");
    public static final ResourceKey<Structure> SAKURAZUKA = getOrCreateRegistryKey("sakurazuka");
    public static final ResourceKey<Structure> OUTER_SHRINE = getOrCreateRegistryKey("outer_shrine");
    public static final ResourceKey<Structure> NETHER_HOT_SPRING = getOrCreateRegistryKey("nether_hot_spring");
    public static final ResourceKey<Structure> SMALL_SHRINE = getOrCreateRegistryKey("small_shrine");

    public static final ResourceKey<Structure> COPPER_TREE = getOrCreateRegistryKey("copper_tree");
    public static final ResourceKey<Structure> MOON_EMPTY_BUILDING = getOrCreateRegistryKey("moon_empty_building");
    public static final ResourceKey<Structure> MOON_INSTITUTE = getOrCreateRegistryKey("moon_institute");
    public static final ResourceKey<Structure> PATIO = getOrCreateRegistryKey("patio");
    public static final ResourceKey<Structure> QUARANTINE_POOL = getOrCreateRegistryKey("quarantine_pool");
    public static final ResourceKey<Structure> SIGNAL_TOWER = getOrCreateRegistryKey("signal_tower");

    public static final ResourceKey<Structure> ABANDONED_SMALL_SPACESHIP = getOrCreateRegistryKey("abandoned_small_spaceship");


    public static void init() {

    }

    public static void bootstrap(BootstrapContext<Structure> context) {
        HolderGetter<Biome> biomeLookup = context.lookup(Registries.BIOME);
        HolderGetter<StructureTemplatePool> structurePoolLookup = context.lookup(Registries.TEMPLATE_POOL);
        Structure.StructureSettings.Builder forest = new Structure.StructureSettings.Builder(biomeLookup.getOrThrow(ConventionalBiomeTags.IS_FOREST));
        forest.generationStep(GenerationStep.Decoration.SURFACE_STRUCTURES)
                .terrainAdapation(TerrainAdjustment.BEARD_THIN);
        Structure.StructureSettings.Builder plains = new Structure.StructureSettings.Builder(biomeLookup.getOrThrow(ConventionalBiomeTags.IS_PLAINS));
        plains.generationStep(GenerationStep.Decoration.SURFACE_STRUCTURES)
                .terrainAdapation(TerrainAdjustment.BEARD_THIN);
        Structure.StructureSettings.Builder hill = new Structure.StructureSettings.Builder(biomeLookup.getOrThrow(ConventionalBiomeTags.IS_HILL));
        hill.generationStep(GenerationStep.Decoration.SURFACE_STRUCTURES)
                .terrainAdapation(TerrainAdjustment.BEARD_THIN);
        Structure.StructureSettings.Builder taiga = new Structure.StructureSettings.Builder(biomeLookup.getOrThrow(ConventionalBiomeTags.IS_TAIGA));
        taiga.generationStep(GenerationStep.Decoration.SURFACE_STRUCTURES)
                .terrainAdapation(TerrainAdjustment.BEARD_THIN);
        Structure.StructureSettings.Builder bambooForest = new Structure.StructureSettings.Builder(HolderSet.direct(biomeLookup.getOrThrow(Biomes.BAMBOO_JUNGLE)));
        Structure.StructureSettings.Builder cherryForest = new Structure.StructureSettings.Builder(HolderSet.direct(biomeLookup.getOrThrow(Biomes.CHERRY_GROVE)));
        Structure.StructureSettings.Builder basaltDeltas = new Structure.StructureSettings.Builder(HolderSet.direct(biomeLookup.getOrThrow(Biomes.BASALT_DELTAS)));
        Structure.StructureSettings.Builder netherWastes = new Structure.StructureSettings.Builder(HolderSet.direct(biomeLookup.getOrThrow(Biomes.NETHER_WASTES)));
        Structure.StructureSettings.Builder theMoon = new Structure.StructureSettings.Builder(HolderSet.direct(
                biomeLookup.getOrThrow(RDBuiltinBiomes.THE_MOON), biomeLookup.getOrThrow(MoonBiomes.BASALT_MARE)));
        Structure.StructureSettings.Builder overworld = new Structure.StructureSettings.Builder(biomeLookup.getOrThrow(ConventionalBiomeTags.IS_OVERWORLD));
        // A registry identity for maps and /locate. MoonChunkGenerator already places the
        // city chunk by chunk. No structure set or second set of pieces should place it.
        context.register(LUNAR_CITY, new JigsawStructure(theMoon.build(),
                structurePoolLookup.getOrThrow(net.minecraft.data.worldgen.Pools.EMPTY), 0,
                ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG));
        overworld.generationStep(GenerationStep.Decoration.SURFACE_STRUCTURES)
                .terrainAdapation(TerrainAdjustment.BEARD_THIN);

        context.register(
                ABANDONED_ALTAR,
                new JigsawStructure(forest.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.ABANDONED_ALTAR), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                ABANDONED_TORII,
                new JigsawStructure(taiga.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.ABANDONED_TORII), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                MINI_BAR,
                new JigsawStructure(plains.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.MINI_BAR), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                OUTER_SHRINE,
                new JigsawStructure(forest.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.OUTER_SHRINE), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                BAMBOO_FOREST_BBQ_STALL,
                new JigsawStructure(bambooForest.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.BAMBOO_FOREST_BBQ_STALL), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                BAMBOO_FOREST_HUT,
                new JigsawStructure(bambooForest.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.BAMBOO_FOREST_HUT), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                SAKURAZUKA,
                new JigsawStructure(cherryForest.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.SAKURAZUKA), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                NETHER_HOT_SPRING,
                new JigsawStructure(forest.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.NETHER_HOT_SPRING), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                SMALL_SHRINE,
                new JigsawStructure(forest.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.SMALL_SHRINE), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                COPPER_TREE,
                new JigsawStructure(theMoon.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.COPPER_TREE), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                MOON_EMPTY_BUILDING,
                new JigsawStructure(theMoon.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.MOON_EMPTY_BUILDING), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                MOON_INSTITUTE,
                new JigsawStructure(theMoon.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.MOON_INSTITUTE), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                PATIO,
                new JigsawStructure(theMoon.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.PATIO), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                QUARANTINE_POOL,
                new JigsawStructure(theMoon.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.QUARANTINE_POOL), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                SIGNAL_TOWER,
                new JigsawStructure(theMoon.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.SIGNAL_TOWER), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
        context.register(
                ABANDONED_SMALL_SPACESHIP,
                new JigsawStructure(overworld.build(), structurePoolLookup.getOrThrow(RDBuiltinTemplatePools.ABANDONED_SMALL_SPACESHIP), 1, ConstantHeight.of(VerticalAnchor.absolute(0)), false, Heightmap.Types.WORLD_SURFACE_WG)
        );
    }

    public static Holder.Reference<Structure> register(BootstrapContext<Structure> registry, ResourceKey<Structure> registryKey, Structure structure) {
        return registry.register(registryKey, structure);
    }

    public static ResourceKey<Structure> getOrCreateRegistryKey(String name) {
        return ResourceKey.create(Registries.STRUCTURE, ReverieDreams.id(name));
    }
}

package cc.thonly.reverie_dreams.world.gen;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.Pools;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.util.List;

public class RDBuiltinTemplatePools {

    public static final ResourceKey<StructureTemplatePool> ABANDONED_ALTAR = getOrCreateRegistryKey("abandon_altar");
    public static final ResourceKey<StructureTemplatePool> ABANDONED_TORII = getOrCreateRegistryKey("abandoned_torii");
    public static final ResourceKey<StructureTemplatePool> MINI_BAR = getOrCreateRegistryKey("mini_bar");
    public static final ResourceKey<StructureTemplatePool> BAMBOO_FOREST_BBQ_STALL = getOrCreateRegistryKey("bamboo_forest_bbq_stall");
    public static final ResourceKey<StructureTemplatePool> BAMBOO_FOREST_HUT = getOrCreateRegistryKey("bamboo_forest_hut");
    public static final ResourceKey<StructureTemplatePool> SAKURAZUKA = getOrCreateRegistryKey("sakurazuka");
    public static final ResourceKey<StructureTemplatePool> OUTER_SHRINE = getOrCreateRegistryKey("outer_shrine");
    public static final ResourceKey<StructureTemplatePool> NETHER_HOT_SPRING = getOrCreateRegistryKey("nether_hot_spring");
    public static final ResourceKey<StructureTemplatePool> SMALL_SHRINE = getOrCreateRegistryKey("small_shrine");

    public static final ResourceKey<StructureTemplatePool> COPPER_TREE = getOrCreateRegistryKey("copper_tree");
    public static final ResourceKey<StructureTemplatePool> MOON_EMPTY_BUILDING = getOrCreateRegistryKey("moon_empty_building");
    public static final ResourceKey<StructureTemplatePool> MOON_INSTITUTE = getOrCreateRegistryKey("moon_institute");
    public static final ResourceKey<StructureTemplatePool> PATIO = getOrCreateRegistryKey("patio");
    public static final ResourceKey<StructureTemplatePool> QUARANTINE_POOL = getOrCreateRegistryKey("quarantine_pool");
    public static final ResourceKey<StructureTemplatePool> SIGNAL_TOWER = getOrCreateRegistryKey("signal_tower");

    public static final ResourceKey<StructureTemplatePool> ABANDONED_SMALL_SPACESHIP = getOrCreateRegistryKey("abandoned_small_spaceship");

    public static void init() {

    }

    public static void bootstrap(BootstrapContext<StructureTemplatePool> context) {
        HumanVillagePools.bootstrap(context);
        HolderGetter<StructureTemplatePool> structurePool = context.lookup(Registries.TEMPLATE_POOL);
        Holder.Reference<StructureTemplatePool> emptyPool = structurePool.getOrThrow(Pools.EMPTY);
        context.register(ABANDONED_ALTAR, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.ABANDONED_ALTAR.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID)
        );
        context.register(ABANDONED_TORII, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.ABANDONED_TORII.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID)
        );
        context.register(MINI_BAR, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.MINI_BAR.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID)
        );
        context.register(OUTER_SHRINE, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.OUTER_SHRINE.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID)
        );
        context.register(BAMBOO_FOREST_BBQ_STALL, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.BAMBOO_FOREST_BBQ_STALL.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID)
        );
        context.register(BAMBOO_FOREST_HUT, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.BAMBOO_FOREST_HUT.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID)
        );
        context.register(SAKURAZUKA, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.SAKURAZUKA.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID)
        );
        context.register(NETHER_HOT_SPRING, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.NETHER_HOT_SPRING.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID)
        );
        context.register(SMALL_SHRINE, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.SMALL_SHRINE.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID
        ));
        context.register(COPPER_TREE, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.COPPER_TREE.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID
        ));
        context.register(MOON_EMPTY_BUILDING, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.MOON_EMPTY_BUILDING.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID
        ));
        context.register(MOON_INSTITUTE, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.MOON_INSTITUTE.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID
        ));
        context.register(PATIO, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.PATIO.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID
        ));
        context.register(QUARANTINE_POOL, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.QUARANTINE_POOL.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID
        ));
        context.register(SIGNAL_TOWER, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.SIGNAL_TOWER.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID
        ));
        context.register(ABANDONED_SMALL_SPACESHIP, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(RDBuiltinStructures.ABANDONED_SMALL_SPACESHIP.identifier().toString()), 1)), StructureTemplatePool.Projection.RIGID
        ));
    }

    public static Holder.Reference<StructureTemplatePool> register(BootstrapContext<StructureTemplatePool> registry, ResourceKey<StructureTemplatePool> registryKey, StructureTemplatePool structurePool) {
        return registry.register(registryKey, structurePool);
    }

    public static ResourceKey<StructureTemplatePool> getOrCreateRegistryKey(String name) {
        return ResourceKey.create(Registries.TEMPLATE_POOL, ReverieDreams.id(name));
    }
}

package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltInDimensions;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinBiomes;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Runtime-only compatibility for the mod's exact former flat generator; existing chunks are untouched. */
public final class DreamGeneratorUpgrade {
    private DreamGeneratorUpgrade() {}
    public static Set<Map.Entry<ResourceKey<LevelStem>,LevelStem>> entries(Set<Map.Entry<ResourceKey<LevelStem>,LevelStem>> entries,HolderLookup.RegistryLookup<Biome> biomes) {
        var result=new LinkedHashSet<Map.Entry<ResourceKey<LevelStem>,LevelStem>>();
        for(var entry:entries)result.add(entry.getKey().equals(RDBuiltInDimensions.DREAM_WORLD)?Map.entry(entry.getKey(),upgrade(entry.getValue(),biomes)):entry);
        return result;
    }
    public static LevelStem upgrade(LevelStem stem,HolderLookup.RegistryLookup<Biome> biomes) {
        if(!(stem.generator() instanceof FlatLevelSource flat))return stem;
        var settings=flat.settings();var layers=settings.getLayersInfo();
        if(!settings.getBiome().is(RDBuiltinBiomes.DREAM) || settings.structureOverrides().isPresent()
                || !settings.adjustGenerationSettings(settings.getBiome()).features().stream().map(s->s.stream().toList()).toList()
                .equals(settings.getBiome().value().getGenerationSettings().features().stream().map(s->s.stream().toList()).toList())
                || layers.size()!=1 || layers.getFirst().getHeight()!=4
                || !layers.getFirst().getBlockState().is(Blocks.BARRIER) || biomes.get(RDBuiltinBiomes.NIGHTMARE).isEmpty())return stem;
        return new LevelStem(stem.type(),new DreamChunkGenerator(new DreamBiomeSource(biomes.getOrThrow(RDBuiltinBiomes.DREAM),biomes.getOrThrow(RDBuiltinBiomes.NIGHTMARE)),settings));
    }
}

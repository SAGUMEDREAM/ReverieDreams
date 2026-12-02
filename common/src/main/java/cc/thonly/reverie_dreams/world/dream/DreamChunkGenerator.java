package cc.thonly.reverie_dreams.world.dream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Keeps the established barrier floor and feature chain, with genuinely seeded biome columns. */
public final class DreamChunkGenerator extends ChunkGenerator {
    public static final MapCodec<DreamChunkGenerator> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            DreamBiomeSource.CODEC.fieldOf("biome_source").forGetter(g->g.source),
            FlatLevelGeneratorSettings.CODEC.fieldOf("settings").forGetter(g->g.settings)
    ).apply(i,DreamChunkGenerator::new));
    private final DreamBiomeSource source;
    private final FlatLevelGeneratorSettings settings;
    private final FlatLevelSource baseline;
    public DreamChunkGenerator(DreamBiomeSource source,FlatLevelGeneratorSettings settings){super(source);this.source=source;this.settings=settings;this.baseline=new FlatLevelSource(settings);}
    @Override protected MapCodec<? extends ChunkGenerator> codec(){return CODEC;}
    @Override public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets,RandomState random,long seed){
        source.bindSeed(seed);
        var structures=settings.structureOverrides().map(HolderSet::stream)
                .orElseGet(()->sets.listElements().map(e->(Holder<StructureSet>)e));
        return ChunkGeneratorStructureState.createForFlat(random,seed,source,structures);
    }
    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender,RandomState random,StructureManager structures,ChunkAccess chunk){return baseline.fillFromNoise(blender,random,structures,chunk);}
    @Override public void buildSurface(WorldGenRegion level,StructureManager structures,RandomState random,ChunkAccess chunk){baseline.buildSurface(level,structures,random,chunk);}
    @Override public void applyCarvers(WorldGenRegion level,long seed,RandomState random,BiomeManager biomes,StructureManager structures,ChunkAccess chunk){}
    @Override public void spawnOriginalMobs(WorldGenRegion level){}
    @Override public int getBaseHeight(int x,int z,Heightmap.Types type,LevelHeightAccessor level,RandomState random){return baseline.getBaseHeight(x,z,type,level,random);}
    @Override public NoiseColumn getBaseColumn(int x,int z,LevelHeightAccessor level,RandomState random){return baseline.getBaseColumn(x,z,level,random);}
    @Override public int getSpawnHeight(LevelHeightAccessor level){return baseline.getSpawnHeight(level);}
    @Override public int getMinY(){return baseline.getMinY();}
    @Override public int getGenDepth(){return baseline.getGenDepth();}
    @Override public int getSeaLevel(){return baseline.getSeaLevel();}
    @Override public void addDebugScreenInfo(List<String> info,RandomState random,BlockPos pos){info.add("Dream archipelago / rare nightmare sectors");}
}

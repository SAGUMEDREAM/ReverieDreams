package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamArchipelagoLayout;
import cc.thonly.reverie_dreams.world.dream.DreamChunkGenerator;
import cc.thonly.reverie_dreams.world.dream.DreamGeneratorUpgrade;
import cc.thonly.reverie_dreams.world.dream.DreamNightmareRegions;
import cc.thonly.reverie_dreams.world.dream.DreamTerrainLayout;
import cc.thonly.reverie_dreams.world.dream.scene.DreamNightmareScene;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinBiomes;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class DreamNightmareWorldGameTest {
    @GameTest(maxTicks=1200)
    public void seededBiomesCompatibilityAndIslandArea(GameTestHelper h) {
        var dream=h.getLevel().getServer().getLevel(RDBuiltinLevels.DREAM_WORLD);
        h.assertTrue(dream!=null,"real dream exists");
        var generator=dream.getChunkSource().getGenerator();
        h.assertTrue(generator instanceof DreamChunkGenerator,"datapack uses actual multi-biome generator");
        generator.validate();
        var biomes=dream.registryAccess().lookupOrThrow(Registries.BIOME);
        var ops=dream.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var encoded=ChunkGenerator.CODEC.encodeStart(ops,generator).getOrThrow();
        var decoded=ChunkGenerator.CODEC.parse(ops,encoded).getOrThrow();
        h.assertTrue(decoded instanceof DreamChunkGenerator && decoded.getBiomeSource().possibleBiomes().size()==2,"codec round trip keeps both biomes");
        var settings=new FlatLevelGeneratorSettings(Optional.empty(),biomes.getOrThrow(RDBuiltinBiomes.DREAM),List.of());
        settings.setDecoration();settings.getLayersInfo().add(new FlatLayerInfo(4,Blocks.BARRIER));settings.updateLayers();
        var old=new LevelStem(dream.dimensionTypeRegistration(),new FlatLevelSource(settings));
        var upgraded=DreamGeneratorUpgrade.upgrade(old,biomes);
        h.assertTrue(upgraded.generator() instanceof DreamChunkGenerator && upgraded.type()==old.type(),"exact former flat runtime upgrades without replacing dimension type");
        var oldJson=LevelStem.CODEC.encodeStart(ops,old).getOrThrow();
        var oldRestored=LevelStem.CODEC.parse(ops,oldJson).getOrThrow();
        h.assertTrue(DreamGeneratorUpgrade.upgrade(oldRestored,biomes).generator() instanceof DreamChunkGenerator,"serialized old generator is compatible on reload");
        var disabled=new FlatLevelGeneratorSettings(Optional.empty(),biomes.getOrThrow(RDBuiltinBiomes.DREAM),List.of());
        disabled.getLayersInfo().add(new FlatLayerInfo(4,Blocks.BARRIER));disabled.updateLayers();
        var noFeatures=new LevelStem(old.type(),new FlatLevelSource(disabled));
        h.assertTrue(DreamGeneratorUpgrade.upgrade(noFeatures,biomes)==noFeatures,"custom feature-disabled flat configuration remains intact");
        settings.getLayersInfo().clear();settings.getLayersInfo().add(new FlatLayerInfo(4,Blocks.STONE));settings.updateLayers();
        var custom=new LevelStem(old.type(),new FlatLevelSource(settings));
        h.assertTrue(DreamGeneratorUpgrade.upgrade(custom,biomes)==custom,"custom flat configuration remains intact");
        var unrelated=Map.entry(LevelStem.OVERWORLD,old);
        h.assertTrue(DreamGeneratorUpgrade.entries(Set.of(unrelated),biomes).iterator().next()==unrelated,"unrelated dimension is never upgraded");
        for(long seed:new long[]{0,42,-917}) {
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)h.assertTrue(!DreamNightmareRegions.cell(seed,x,z),"starter 3x3 stays ordinary");
            var nearest=DreamNightmareRegions.nearest(seed,BlockPos.ZERO);
            h.assertTrue(DreamNightmareRegions.at(seed,nearest.getX(),nearest.getZ()),"hint selects a real rare cell");
            long total=0,nightmare=0;
            for(int cx=10;cx<20;cx++)for(int cz=8;cz<16;cz++) {
                Set<Long> columns=new HashSet<>();
                for(var module:DreamArchipelagoLayout.modules(seed,cx,cz))module.scene().blocks().forEach((p,state)->{
                    if(!state.isAir())columns.add(column(module.origin().getX()+p.getX(),module.origin().getZ()+p.getZ()));
                });
                for(var island:DreamTerrainLayout.islands(seed,cx,cz))for(int x=island.minX();x<=island.maxX();x++)for(int z=island.minZ();z<=island.maxZ();z++)
                    if(island.containsColumn(x,z))columns.add(column(x,z));
                total+=columns.size();
                if(DreamNightmareRegions.cell(seed,cx,cz))nightmare+=columns.size();
            }
            double ratio=(double)nightmare/total;
            System.out.println("DREAM_NIGHTMARE_AREA seed="+seed+" rare="+nightmare+" total="+total+" ratio="+ratio+" cells=80 gridAndAirExcluded=true");
            h.assertTrue(ratio>=.035 && ratio<=.065,"projected authored and natural island area stays near five percent: "+ratio);
        }
        var near=DreamNightmareRegions.nearest(dream.getSeed(),BlockPos.ZERO);
        int cx=Math.floorDiv(near.getX()+256,512),cz=Math.floorDiv(near.getZ()+256,512);
        var core=DreamArchipelagoLayout.modules(dream.getSeed(),cx,cz).getFirst();
        h.assertTrue(core.scene().id().equals("nightmare_sealed_court"),"rare cell has one core ruin");
        var p=core.landing();dream.getChunk(p.getX()>>4,p.getZ()>>4);
        h.assertTrue(dream.getBiome(p).is(RDBuiltinBiomes.NIGHTMARE),"real generated core biome agrees with material region");
        h.assertTrue(dream.getBiome(new BlockPos(0,128,0)).is(RDBuiltinBiomes.DREAM),"real starter biome stays dream");
        for(int y=0;y<4;y++)h.assertTrue(dream.getBlockState(new BlockPos(p.getX(),y,p.getZ())).is(Blocks.BARRIER),"four barrier layers remain, no void");
        var scene=DreamNightmareScene.create(0);
        for(int x=-24;x<=0;x++)clear(h,scene.blocks(),new BlockPos(x,0,0));
        for(int x=3;x<=7;x++)clear(h,scene.blocks(),new BlockPos(x,2,0));
        for(int z=1;z<=8;z++)clear(h,scene.blocks(),new BlockPos(-8,0,z));
        h.succeed();
    }
    private static long column(int x,int z){return (long)x<<32 ^ (z&0xffffffffL);}
    private static void clear(GameTestHelper h,Map<BlockPos,BlockState> blocks,BlockPos floor){
        h.assertTrue(blocks.containsKey(floor)&&!blocks.get(floor).isAir(),"supported route "+floor);
        for(int dy=1;dy<=2;dy++){var state=blocks.get(floor.above(dy));h.assertTrue(state==null||state.isAir(),"body clearance "+floor.above(dy));}
    }
}

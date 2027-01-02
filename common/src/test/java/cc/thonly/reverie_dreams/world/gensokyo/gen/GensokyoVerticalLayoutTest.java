package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapValidator;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.ticks.ProtoChunkTicks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import java.util.concurrent.CompletionException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoVerticalLayoutTest {
    @BeforeAll static void bootstrap() throws Exception { GensokyoOreGenerationTest.bootstrap(); }
    @Test void actualHeaderValidatorAcceptsBothLayoutsAndRejectsBrokenSectionBounds() {
        var header=JsonParser.parseString("{\"format_version\":1,\"map_version\":48,\"width\":16,\"depth\":16,\"min_y\":0,\"world_height\":1536,\"sea_level\":1024}").getAsJsonObject();
        assertEquals(256,GensokyoMapValidator.validateHeader(header));
        header.addProperty("world_height",1280);header.addProperty("sea_level",640);
        assertEquals(256,GensokyoMapValidator.validateHeader(header));
        for(int height:new int[]{0,1279,1552}) {
            header.addProperty("world_height",height);
            assertThrows(IllegalStateException.class,()->GensokyoMapValidator.validateHeader(header));
        }
        header.addProperty("world_height",1280);header.addProperty("min_y",1);
        assertThrows(IllegalStateException.class,()->GensokyoMapValidator.validateHeader(header));
    }
    static GensokyoChunkGenerator withMap(GensokyoMapData map,Optional<GensokyoVerticalLayout> layout) throws Exception {
        var generator=new GensokyoChunkGenerator(new FixedBiomeSource(GensokyoOreGenerationTest.plains),map.id(),layout);
        var field=GensokyoChunkGenerator.class.getDeclaredField("mapData");field.setAccessible(true);field.set(generator,map);
        return generator;
    }
    @Test void missingLegacyLayoutAllowsItsHistoricalMapAndRejectsLoweringBeforeQueriesOrGeneration() throws Exception {
        var current=withMap(GensokyoOldHellTerrainTest.map(1024),Optional.empty());assertEquals(1536,current.getGenDepth());
        var changed=withMap(GensokyoOldHellTerrainTest.map(640),Optional.empty());
        var error=assertThrows(IllegalStateException.class,changed::getGenDepth);
        assertTrue(error.getMessage().contains("Refusing mixed-height generation"));
        assertThrows(IllegalStateException.class,changed::getSeaLevel);
        var async=assertThrows(CompletionException.class,()->changed.prepareAuthoredStructures(null).join());
        assertInstanceOf(IllegalStateException.class,async.getCause());
    }
    @Test void explicitSavedLayoutRoundTripsAndEachCoordinateFieldMustMatch() throws Exception {
        var map=GensokyoOldHellTerrainTest.map(640);var layout=GensokyoVerticalLayout.of(map);
        var encoded=GensokyoVerticalLayout.CODEC.encodeStart(JsonOps.INSTANCE,layout).getOrThrow();
        assertEquals(layout,GensokyoVerticalLayout.CODEC.parse(JsonOps.INSTANCE,encoded).getOrThrow());
        assertEquals(1152,withMap(map,Optional.of(layout)).getGenDepth());
        for(var bad:new GensokyoVerticalLayout[]{new GensokyoVerticalLayout(-64,1152,640),new GensokyoVerticalLayout(0,1280,640),new GensokyoVerticalLayout(0,1152,641)})
            assertThrows(IllegalStateException.class,()->withMap(map,Optional.of(bad)).getGenDepth());
    }
    @Test void realGeneratorCodecPersistsActualLayoutAndLegacyDecodeKeepsHistoricalIdentity() throws Exception {
        var map=GensokyoOldHellTerrainTest.map(640);
        var generator=GensokyoBorderGenerationTest.generator(map);
        var ops=RegistryOps.create(JsonOps.INSTANCE,GensokyoOreGenerationTest.registries);
        var encoded=GensokyoChunkGenerator.CODEC.codec().encodeStart(ops,generator).getOrThrow().getAsJsonObject();
        assertEquals(640,encoded.getAsJsonObject("vertical_layout").get("sea_level").getAsInt());
        var decoded=GensokyoChunkGenerator.CODEC.codec().parse(ops,encoded).getOrThrow();
        var field=GensokyoChunkGenerator.class.getDeclaredField("mapData");field.setAccessible(true);field.set(decoded,map);
        assertEquals(1152,decoded.getGenDepth());
        encoded.remove("vertical_layout");
        var legacy=GensokyoChunkGenerator.CODEC.codec().parse(ops,encoded).getOrThrow();field.set(legacy,map);
        assertThrows(IllegalStateException.class,legacy::getGenDepth);
    }
    @Test void incompatibleLayoutRefusesActualNoiseFillWithoutWritingExistingBlocks() throws Exception {
        var changed=withMap(GensokyoOldHellTerrainTest.map(640),Optional.empty());
        var factory=PalettedContainerFactory.create(GensokyoOreGenerationTest.registries);
        var sections=new LevelChunkSection[96];
        for(int i=0;i<96;i++)sections[i]=new LevelChunkSection(new PalettedContainer<>(Blocks.AIR.defaultBlockState(),factory.blockStatesStrategy()),factory.createForBiomes());
        var chunk=new ProtoChunk(new ChunkPos(214,536),UpgradeData.EMPTY,sections,new ProtoChunkTicks<>(),new ProtoChunkTicks<>(),LevelHeightAccessor.create(0,1536),factory,null);
        var marker=new BlockPos(3424,700,8576);chunk.setBlockState(marker,Blocks.GOLD_BLOCK.defaultBlockState(),Block.UPDATE_NONE);
        assertThrows(IllegalStateException.class,()->changed.fillFromNoise(null,null,null,chunk));
        assertTrue(chunk.getBlockState(marker).is(Blocks.GOLD_BLOCK));
        assertTrue(chunk.getBlockState(marker.above()).isAir());
    }
}

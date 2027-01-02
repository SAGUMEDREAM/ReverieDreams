package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoWorldLayoutGuardTest {
    @TempDir Path directory;
    @BeforeAll static void bootstrap() throws Exception { GensokyoOreGenerationTest.bootstrap(); }
    SavedDataStorage storage() { return new SavedDataStorage(directory.resolve("data"),DataFixers.getDataFixer(),GensokyoOreGenerationTest.registries); }
    Path oldRegion() throws Exception {
        var file=directory.resolve("dimensions/reverie_dreams/gensokyo/region/r.0.0.mca");
        Files.createDirectories(file.getParent());Files.write(file,new byte[]{41,42,43});return file;
    }
    @Test void changingOnlyDimensionTypeCannotTruncateAnUnchangedMap() {
        var map=GensokyoOldHellTerrainTest.map(1024);
        assertDoesNotThrow(()->GensokyoWorldLayoutGuard.requireDimensionBounds(map,0,1536));
        assertThrows(IllegalStateException.class,()->GensokyoWorldLayoutGuard.requireDimensionBounds(map,0,1152));
        assertThrows(IllegalStateException.class,()->GensokyoWorldLayoutGuard.requireDimensionBounds(map,-64,1536));
    }
    @Test void freshLoweredDimensionPersistsBeforeFirstRegionAndReopens() throws Exception {
        try(var storage=storage()){GensokyoWorldLayoutGuard.validate(storage,directory,GensokyoOldHellTerrainTest.map(640),null);}
        assertTrue(Files.isRegularFile(GensokyoWorldLayoutGuard.stateFile(directory)));
        oldRegion();
        try(var storage=storage()) {
            GensokyoWorldLayoutGuard.validate(storage,directory,GensokyoOldHellTerrainTest.map(640),null);
            assertEquals(640,storage.get(GensokyoWorldLayoutState.TYPE).layout.seaLevel());
        }
    }
    @Test void auxiliaryDataWithoutChunksDoesNotImplyHistoricalTerrain() throws Exception {
        var dimension=directory.resolve("dimensions/reverie_dreams/gensokyo");
        for(var name:new String[]{"region","entities","poi"})Files.createDirectories(dimension.resolve(name));
        var files=new String[]{"data/DistantHorizons.sqlite","data/minecraft/chunk_tickets.dat",
                "data/minecraft/raids.dat","data/minecraft/world_border.dat"};
        var content=new byte[]{41,42,43};
        for(var name:files) {
            var file=dimension.resolve(name);
            Files.createDirectories(file.getParent());Files.write(file,content);
        }
        try(var storage=storage()) {
            assertDoesNotThrow(()->GensokyoWorldLayoutGuard.validate(storage,directory,GensokyoOldHellTerrainTest.map(640),null));
            assertEquals(640,storage.get(GensokyoWorldLayoutState.TYPE).layout.seaLevel());
        }
        for(var name:files)assertArrayEquals(content,Files.readAllBytes(dimension.resolve(name)));
        assertTrue(Files.isRegularFile(GensokyoWorldLayoutGuard.stateFile(directory)));
    }
    @Test void overworldIgnoresAuxiliaryDataAndOtherDimensionsChunks() throws Exception {
        oldRegion(); // A separate dimension must not be mistaken for overworld terrain.
        var file=directory.resolve("data/DistantHorizons.sqlite");
        Files.createDirectories(file.getParent());Files.writeString(file,"LOD cache only");
        try(var storage=storage()) {
            assertDoesNotThrow(()->GensokyoWorldLayoutGuard.validate(storage,directory,
                    GensokyoOldHellTerrainTest.map(640),null,Level.OVERWORLD));
        }
        assertEquals("LOD cache only",Files.readString(file));
    }
    @ParameterizedTest
    @ValueSource(strings={"region/r.0.0.mca","entities/r.0.0.mca","poi/r.0.0.mca",
            "region/c.0.0.mcc","region/r.0.0.mcr"})
    void unmarkedChunkStoresStillProtectHistoricalLayout(String relative) throws Exception {
        var content=new byte[]{41,42,43};
        for(var dimension:List.of(RDBuiltinLevels.GENSOKYO,Level.OVERWORLD)) {
            var file=DimensionType.getStorageFolder(dimension,directory).resolve(relative);
            Files.createDirectories(file.getParent());Files.write(file,content);
            try(var storage=storage()) {
                assertThrows(IllegalStateException.class,()->GensokyoWorldLayoutGuard.validate(storage,directory,
                        GensokyoOldHellTerrainTest.map(640),null,dimension));
            }
            assertArrayEquals(content,Files.readAllBytes(file));
            assertFalse(Files.exists(GensokyoWorldLayoutGuard.stateFile(directory)));
        }
    }
    @Test void unmarkedOldDimensionIsNotTreatedAsNewWhenDataPackLowersHeight() throws Exception {
        var region=oldRegion();var before=Files.readAllBytes(region);
        try(var storage=storage()) {assertThrows(IllegalStateException.class,()->GensokyoWorldLayoutGuard.validate(storage,directory,GensokyoOldHellTerrainTest.map(640),null));}
        assertArrayEquals(before,Files.readAllBytes(region));assertFalse(Files.exists(GensokyoWorldLayoutGuard.stateFile(directory)));
    }
    @Test void historicalBaselineCanAdoptIdentityAndLaterRejectDataPackReplacement() throws Exception {
        oldRegion();
        try(var storage=storage()){GensokyoWorldLayoutGuard.validate(storage,directory,GensokyoOldHellTerrainTest.map(1024),null);}
        var before=Files.readAllBytes(GensokyoWorldLayoutGuard.stateFile(directory));
        try(var storage=storage()) {assertThrows(IllegalStateException.class,()->GensokyoWorldLayoutGuard.validate(storage,directory,GensokyoOldHellTerrainTest.map(640),null));}
        assertArrayEquals(before,Files.readAllBytes(GensokyoWorldLayoutGuard.stateFile(directory)));
    }
    @Test void savedGeneratorStillProtectsOfflinePositionsEvenWithoutRegionFiles() throws Exception {
        try(var storage=storage()) {assertThrows(IllegalStateException.class,()->GensokyoWorldLayoutGuard.validate(storage,directory,GensokyoOldHellTerrainTest.map(640),GensokyoVerticalLayout.LEGACY));}
        assertFalse(Files.exists(GensokyoWorldLayoutGuard.stateFile(directory)));
    }
    @Test void conflictingSavedGeneratorIsNotHiddenByMatchingWorldMarker() throws Exception {
        try(var storage=storage()){GensokyoWorldLayoutGuard.validate(storage,directory,GensokyoOldHellTerrainTest.map(640),null);}
        var before=Files.readAllBytes(GensokyoWorldLayoutGuard.stateFile(directory));
        try(var storage=storage()) {assertThrows(IllegalStateException.class,()->GensokyoWorldLayoutGuard.validate(storage,directory,GensokyoOldHellTerrainTest.map(640),GensokyoVerticalLayout.LEGACY));}
        assertArrayEquals(before,Files.readAllBytes(GensokyoWorldLayoutGuard.stateFile(directory)));
    }
    @Test void malformedMarkerIsNotSilentlyReplacedByLegacyOrFreshInference() throws Exception {
        var file=GensokyoWorldLayoutGuard.stateFile(directory);Files.createDirectories(file.getParent());Files.writeString(file,"invalid nbt");
        try(var storage=storage()){assertThrows(IllegalStateException.class,()->GensokyoWorldLayoutGuard.validate(storage,directory,GensokyoOldHellTerrainTest.map(1024),null));}
        assertEquals("invalid nbt",Files.readString(file));
    }
    @Test void failedDiskWriteCannotAllowDimensionCreation() throws Exception {
        Files.writeString(directory.resolve("data"),"file blocks directory creation");
        try(var storage=storage()){assertThrows(IllegalStateException.class,()->GensokyoWorldLayoutGuard.validate(storage,directory,GensokyoOldHellTerrainTest.map(640),null));}
        assertEquals("file blocks directory creation",Files.readString(directory.resolve("data")));
    }
}

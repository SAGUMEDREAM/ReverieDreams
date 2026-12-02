package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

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

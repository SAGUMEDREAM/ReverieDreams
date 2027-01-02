package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoFarmlandTerrain;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GensokyoFarmlandSurveyTest {
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }

    static GensokyoMapData map(int version, int sea) {
        return new GensokyoMapData(1, version, Identifier.parse("test:farms"), 2, 2, 0, 0,
                0, sea + 512, sea, 3, 0, new GensokyoMapData.Spawn(new BlockPos(0, sea + 25, 0), 0, 0),
                List.of(), List.of(Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.STONE.defaultBlockState()),
                new short[]{(short)(sea+24),(short)(sea+24),(short)(sea+25),(short)(sea+24)},
                new byte[4], new short[4], List.of(), Map.of());
    }

    static String survey(GensokyoMapData map) throws IOException {
        return GensokyoFarmlandTerrain.fingerprint(map, 0, 0, 2, 2);
    }

    static byte[] packet(int version, String survey) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(new GZIPOutputStream(bytes))) {
            out.writeInt(0x52444632); out.writeInt(version); out.writeInt(1024); out.writeUTF(survey);
            out.writeInt(0); out.writeInt(0); out.writeInt(2); out.writeInt(2);
            out.writeInt(1); out.writeInt(0); out.writeInt(4); out.writeByte(1); out.writeShort(1); out.writeShort(1048);
            out.writeInt(1); out.writeUTF("farmstead_test"); out.writeUTF("F1");
            for (int v : new int[]{0,1048,0,0,1,1}) out.writeInt(v);
        }
        return bytes.toByteArray();
    }

    @Test void uniformHeightMigrationPreservesSurveyAndMovesBothFieldsAndExternalAnchors() throws Exception {
        var original = map(45, 1024); var lowered = map(46, 640);
        assertEquals(survey(original), survey(lowered));
        var layout = GensokyoFarmlands.decode(packet(46, survey(original)), lowered);
        assertArrayEquals(new short[]{664,664,664,664}, layout.grades());
        assertEquals(664, layout.buildings().getFirst().y());
        assertEquals(4, layout.kinds().length);
        assertEquals(0, layout.buildings().getFirst().x());
    }

    @Test void staleVersionAndChangedLocalTerrainAreRejected() throws Exception {
        var original = map(45, 1024); var next = map(46, 1024);
        assertThrows(IOException.class, () -> GensokyoFarmlands.decode(packet(45, survey(original)), next));
        next.heights()[2]++;
        assertThrows(IOException.class, () -> GensokyoFarmlands.decode(packet(46, survey(original)), next));
    }

    @Test void changedSurfaceAndInvalidExtentCannotReuseSurvey() throws Exception {
        var original = map(45, 1024); String before = survey(original);
        original.surfaces()[0] = 1;
        assertNotEquals(before, survey(original));
        assertThrows(IOException.class, () -> GensokyoFarmlandTerrain.fingerprint(original, 1, 1, 2, 2));
    }

    @Test void malformedAndOldPacketsFailBeforePublication() throws Exception {
        var map = map(45, 1024);
        assertThrows(IOException.class, () -> GensokyoFarmlands.decode(new byte[]{1,2,3}, map));
        var bytes = packet(45, survey(map));
        assertDoesNotThrow(() -> GensokyoFarmlands.decode(bytes, map));
        assertThrows(IOException.class, () -> GensokyoFarmlands.decode(bytes, map(45, -1024)));
    }
}

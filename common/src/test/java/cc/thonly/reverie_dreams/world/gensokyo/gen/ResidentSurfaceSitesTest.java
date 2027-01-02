package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResidentSurfaceSitesTest {
    @BeforeAll static void bootstrap() throws Exception { GensokyoOreGenerationTest.bootstrap(); }

    @Test void geographicStationsUseMapHeightAndRemainInsideTheirDeclaredRegion() {
        var used = new HashSet<BlockPos>();
        GensokyoResidentSites.surfaceSites().forEach((id, site) -> {
            assertTrue(used.add(new BlockPos(site.x(), 0, site.z())), "separate encounters " + id);
            assertTrue(site.radius() <= 12);
            var map = new GensokyoMapData(1, 75, GensokyoChunkGenerator.DEFAULT_MAP, 1, 1,
                    site.x(), site.z(), 0, 1280, 640, 3, 0,
                    new GensokyoMapData.Spawn(new BlockPos(site.x(), 701, site.z()), 0, 0),
                    List.of(), List.of(Blocks.GRASS_BLOCK.defaultBlockState()), new short[]{700},
                    new byte[1], new short[1], List.of(), Map.of());
            assertEquals(new BlockPos(site.x(), 701, site.z()), GensokyoResidentSites.origin(map, id).orElseThrow());
            assertTrue(GensokyoResidentSites.surface(Identifier.fromNamespaceAndPath("addon", id.getPath())).isEmpty());
        });
    }
}

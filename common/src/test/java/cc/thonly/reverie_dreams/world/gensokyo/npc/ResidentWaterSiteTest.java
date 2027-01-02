package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoResidentSites;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResidentWaterSiteTest {
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }

    @Test void waterOriginUsesTheSurfaceCellAndHasItsOwnNamespaceAndKind() {
        var id = GensokyoResidentSites.MISTY_LAKE_BAY;
        var site = GensokyoResidentSites.waterline(id).orElseThrow();
        var home = new BlockPos(site.x(), 662, site.z());
        var map = new GensokyoMapData(1, 75, GensokyoChunkGenerator.DEFAULT_MAP, 1, 1, site.x(), site.z(),
                0, 1280, 640, 3, 0, new GensokyoMapData.Spawn(home, 0, 0), List.of(),
                List.of(Blocks.WATER.defaultBlockState()), new short[]{662}, new byte[1], new short[1], List.of(), Map.of());
        assertEquals(home, GensokyoResidentSites.origin(map, id).orElseThrow());
        assertTrue(GensokyoResidentSites.surface(id).isEmpty());
        assertTrue(GensokyoResidentSites.waterline(Identifier.fromNamespaceAndPath("addon", id.getPath())).isEmpty());
    }

    @Test void waterStationsRejectWalkingAndOtherDimensions() {
        var key = ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE, Identifier.parse("test:mermaid"));
        assertThrows(IllegalArgumentException.class, () -> new ResidentCharacter(key, GensokyoResidentSites.MISTY_LAKE_BAY,
                BlockPos.ZERO, 1, 0, Optional.empty(), "", RDBuiltinLevels.GENSOKYO));
        assertThrows(IllegalArgumentException.class, () -> new ResidentCharacter(key, GensokyoResidentSites.MISTY_LAKE_BAY,
                BlockPos.ZERO, 0, 0, Optional.empty(), "", RDBuiltinLevels.THE_MOON));
    }
}

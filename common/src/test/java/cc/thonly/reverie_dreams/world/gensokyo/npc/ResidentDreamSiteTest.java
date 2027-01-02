package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamResidentSites;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResidentDreamSiteTest {
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }

    @Test void stationUsesExistingDreamFloorAndExactNamespace() {
        assertEquals(new BlockPos(0, 128, 0), DreamResidentSites.origin(DreamResidentSites.STATION).orElseThrow());
        assertTrue(DreamResidentSites.origin(Identifier.fromNamespaceAndPath("addon", DreamResidentSites.STATION.getPath())).isEmpty());
    }

    @Test void dreamDimensionAndMeetingOffsetRoundTripThroughExistingCodec() {
        var key = ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE, Identifier.parse("test:dream_host"));
        var character = new ResidentCharacter(key, DreamResidentSites.STATION, new BlockPos(1, 1, -8),
                0, 0, Optional.empty(), "", RDBuiltinLevels.DREAM_WORLD);
        var json = ResidentCharacter.CODEC.encodeStart(JsonOps.INSTANCE, character).getOrThrow();
        assertEquals(character, ResidentCharacter.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertEquals(ResidentAvailability.ALWAYS, character.availability());
    }
}

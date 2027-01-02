package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResidentYsmModelTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void resolvesFilenameOnlyInsideTheFixedAssetDirectory() {
        var resource = ResidentYsmModel.resource("reimu_v2");
        assertEquals("reverie_dreams", resource.getNamespace());
        assertEquals("ysm_model/reimu_v2.ysm", resource.getPath());
        assertEquals("ysm_model/reimu.v2.ysm", ResidentYsmModel.resource("reimu.v2").getPath());
        assertTrue(ResidentYsmModel.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("")).isSuccess());
    }

    @Test void rejectsPathsExtensionsAndInvalidResourceNames() {
        for (String invalid : new String[]{"../reimu", "..", ".", "reimu/test", "reimu\\test",
                "reimu.ysm", "other:reimu", "Reimu", "a b", "x".repeat(129)}) {
            assertTrue(ResidentYsmModel.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(invalid)).isError(), invalid);
            assertThrows(IllegalArgumentException.class, () -> ResidentYsmModel.resource(invalid), invalid);
        }
        assertThrows(IllegalArgumentException.class, () -> ResidentYsmModel.resource(""));
    }

    @Test void characterStationsKeepLegacyDefaultsAndRoundTripModelId() {
        var old = new ResidentCharacter(ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE,
                Identifier.parse("reverie_dreams:reimu")), Identifier.parse("reverie_dreams:shrine"),
                BlockPos.ZERO, 0, 0);
        JsonObject encoded = ResidentCharacter.CODEC.encodeStart(JsonOps.INSTANCE, old).getOrThrow().getAsJsonObject();
        assertFalse(encoded.has("ysm_model"));
        assertFalse(encoded.has("dimension"));
        assertEquals(RDBuiltinLevels.GENSOKYO, ResidentCharacter.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow().dimension());
        assertEquals("", ResidentCharacter.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow().ysmModel());
        encoded.addProperty("ysm_model", "reimu");
        var decoded = ResidentCharacter.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        assertEquals("reimu", decoded.ysmModel());
        assertEquals(old.character(), decoded.character());
        assertEquals(old.anchor(), decoded.anchor());
        assertEquals(decoded, ResidentCharacter.CODEC.parse(JsonOps.INSTANCE,
                ResidentCharacter.CODEC.encodeStart(JsonOps.INSTANCE, decoded).getOrThrow()).getOrThrow());
        encoded.addProperty("ysm_model", "../escape");
        assertTrue(ResidentCharacter.CODEC.parse(JsonOps.INSTANCE, encoded).isError());
    }

    @Test void lunarStationKeepsItsBuildingAndRotatesItsWalkArea() {
        var station = new ResidentCharacter(ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE,
                Identifier.parse("reverie_dreams:kisin_sagume")), Identifier.parse("reverie_dreams:lunar_capital/houses/one_wing"),
                new BlockPos(47, 3, 10), 2, 0, Optional.of(new BlockPos(2, 0, 1)), "sagume", RDBuiltinLevels.THE_MOON);
        var json = ResidentCharacter.CODEC.encodeStart(JsonOps.INSTANCE, station).getOrThrow().getAsJsonObject();
        assertEquals("reverie_dreams:the_moon", json.get("dimension").getAsString());
        assertEquals(station, ResidentCharacter.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertEquals(new BlockPos(2, 0, 1), ResidentCharacters.rotatedExtent(station, Rotation.NONE));
        assertEquals(new BlockPos(1, 0, 2), ResidentCharacters.rotatedExtent(station, Rotation.CLOCKWISE_90));
        assertEquals(new BlockPos(2, 0, 1), ResidentCharacters.rotatedExtent(station, Rotation.CLOCKWISE_180));
        assertEquals(new BlockPos(1, 0, 2), ResidentCharacters.rotatedExtent(station, Rotation.COUNTERCLOCKWISE_90));
    }

    @Test void rejectsDimensionsWithoutAStationResolver() {
        assertThrows(IllegalArgumentException.class, () -> new ResidentCharacter(
                ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE, Identifier.parse("reverie_dreams:aya")),
                Identifier.parse("reverie_dreams:tengu_press_1"), BlockPos.ZERO, 1, 0, Optional.empty(), "", Level.NETHER));
    }

    @Test void interactiveNpcDefinitionsKeepDialogueAndOldSerialization() {
        var dialogue = new EnumMap<ResidentDefinition.Progress, ResidentDefinition.Dialogue>(ResidentDefinition.Progress.class);
        for (var progress : ResidentDefinition.Progress.values()) {
            boolean action = progress == ResidentDefinition.Progress.AVAILABLE || progress == ResidentDefinition.Progress.READY;
            dialogue.put(progress, new ResidentDefinition.Dialogue(progress.name(), action ? Optional.of("Continue") : Optional.empty()));
        }
        var old = new ResidentDefinition("NPC", 0, new BlockPos(3,0,0), "Reward", dialogue,
                Optional.empty(), Map.of(), Optional.empty(), Optional.empty(), Map.of(), Map.of());
        JsonObject encoded = ResidentDefinition.CODEC.encodeStart(JsonOps.INSTANCE, old).getOrThrow().getAsJsonObject();
        assertFalse(encoded.has("ysm_model"));
        assertEquals(old, ResidentDefinition.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
        encoded.addProperty("ysm_model", "reimu");
        var decoded = ResidentDefinition.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        assertEquals("reimu", decoded.ysmModel());
        assertEquals(dialogue, decoded.dialogue());
        assertEquals(old.visitOffset(), decoded.visitOffset());
        assertEquals(old.quests(), decoded.quests());
        encoded.addProperty("ysm_model", "reimu.ysm");
        assertTrue(ResidentDefinition.CODEC.parse(JsonOps.INSTANCE, encoded).isError());
    }
}

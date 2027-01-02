package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResidentAvailabilityTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void oldStationsKeepTheirDefaultDimensionAndPermanentAvailability() {
        var input = JsonParser.parseString("""
                {"character":"reverie_dreams:cirno","anchor":"reverie_dreams:cirno_house",
                 "offset":[15,1,3],"walk_radius":0,"yaw":0}
                """);
        var value = ResidentCharacter.CODEC.parse(JsonOps.INSTANCE, input).getOrThrow();
        assertEquals(RDBuiltinLevels.GENSOKYO, value.dimension());
        assertEquals(ResidentAvailability.ALWAYS, value.availability());
        var encoded = ResidentCharacter.CODEC.encodeStart(JsonOps.INSTANCE, value).getOrThrow().getAsJsonObject();
        assertFalse(encoded.has("availability"));
        assertFalse(encoded.has("dimension"));
    }

    @Test void heavenAppointmentsRoundTripWithoutChangingIdentity() {
        var input = JsonParser.parseString("""
                {"character":"reverie_dreams:tenshi","anchor":"reverie_dreams:heaven/peach_pavilion",
                 "offset":[-2,0,0],"walk_radius":0,"yaw":0,
                 "dimension":"reverie_dreams:heaven","availability":"day"}
                """);
        var value = ResidentCharacter.CODEC.parse(JsonOps.INSTANCE, input).getOrThrow();
        assertEquals(RDBuiltinLevels.HEAVEN, value.dimension());
        var restored = ResidentCharacter.CODEC.parse(JsonOps.INSTANCE,
                ResidentCharacter.CODEC.encodeStart(JsonOps.INSTANCE, value).getOrThrow()).getOrThrow();
        assertEquals(value, restored);
        assertTrue(restored.availability().active(11999));
        assertFalse(restored.availability().active(12000));
        input.getAsJsonObject().addProperty("availability", "every_spring");
        assertTrue(ResidentCharacter.CODEC.parse(JsonOps.INSTANCE, input).isError());
    }

    @Test void hoursHaveExplicitDailyBoundariesIncludingClockWrap() {
        assertTrue(ResidentAvailability.DAY.active(0));
        assertFalse(ResidentAvailability.DAY.active(-1));
        assertTrue(ResidentAvailability.DAY.active(24000));
        assertFalse(ResidentAvailability.EVENING.active(11999));
        assertTrue(ResidentAvailability.EVENING.active(12000));
        assertTrue(ResidentAvailability.EVENING.active(17999));
        assertFalse(ResidentAvailability.EVENING.active(18000));
        assertFalse(ResidentAvailability.NIGHT.active(12999));
        assertTrue(ResidentAvailability.NIGHT.active(13000));
        assertTrue(ResidentAvailability.NIGHT.active(22999));
        assertFalse(ResidentAvailability.NIGHT.active(23000));
        assertTrue(ResidentAvailability.ALWAYS.active(Long.MIN_VALUE));
    }
}

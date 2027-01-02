package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResidentMeetingEventsTest {
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }
    @Test void explicitlyOpenedWindowsExpireAndCannotBeExtendedByRepeatedRequests() {
        var state = new ResidentMeetingEvents();
        var kind = ResidentMeetingEvents.Kind.COLD;
        assertFalse(state.window(kind).active(-1));
        assertEquals(ResidentMeetingEvents.Result.OPENED, state.open(kind, 100));
        assertTrue(state.window(kind).active(24099));
        assertEquals(ResidentMeetingEvents.Result.ACTIVE, state.open(kind, 24099));
        assertEquals(24100, state.window(kind).ends());
        assertFalse(state.window(kind).active(24100));
        assertEquals(ResidentMeetingEvents.Result.COOLDOWN, state.open(kind, 48099));
        assertEquals(ResidentMeetingEvents.Result.OPENED, state.open(kind, 48100));
    }

    @Test void saveRoundTripKeepsIndependentActivityWindowsWithoutOpeningOtherVisitors() {
        var state = new ResidentMeetingEvents();
        state.open(ResidentMeetingEvents.Kind.SPRING, 100);
        state.open(ResidentMeetingEvents.Kind.ROOF_STORY, 200);
        var encoded = ResidentMeetingEvents.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
        var restored = ResidentMeetingEvents.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        for (var kind : ResidentMeetingEvents.Kind.values()) assertEquals(state.window(kind), restored.window(kind));
        assertFalse(restored.window(ResidentMeetingEvents.Kind.COLD).active(100));
        assertFalse(restored.window(ResidentMeetingEvents.Kind.CASTLE).active(100));
    }

    @Test void clockHoursAloneCannotInventSeasonsOrInvitations() {
        for (var mode : ResidentAvailability.values()) {
            if (mode.meetingKind() == null) continue;
            for (long clock : new long[]{-1, 0, 6000, 12000, 18000, 23999, 24000, Long.MAX_VALUE})
                assertFalse(mode.active(clock));
            var encoded = ResidentAvailability.CODEC.encodeStart(JsonOps.INSTANCE, mode).getOrThrow();
            assertEquals(mode, ResidentAvailability.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
        }
    }
}

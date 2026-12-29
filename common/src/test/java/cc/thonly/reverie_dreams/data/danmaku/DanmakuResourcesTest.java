package cc.thonly.reverie_dreams.data.danmaku;

import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DanmakuResourcesTest {
    @Test
    void denseGrazesCountIndividuallyAndSpiritIsCapped() {
        var meter = new DanmakuResources();
        assertTrue(meter.spendDash());
        assertEquals(80, meter.spirit());
        for (int i = 0; i < 5; i++) meter.graze();
        assertEquals(90, meter.spirit());
        for (int i = 0; i < 20; i++) meter.tick(false, false, false);
        assertEquals(93, meter.spirit());
        for (int i = 0; i < 7; i++) meter.graze();
        assertEquals(100, meter.spirit());
        assertEquals(12, meter.grazes());
    }

    @Test
    void lockingAgainDoesNotRefillDashOrFlight() {
        var meter = new DanmakuResources();
        assertTrue(meter.spendDash());
        meter.graze();
        for (int i = 0; i < 20; i++) assertTrue(meter.tick(false, true, true));
        meter.endLock();
        assertEquals(0, meter.grazes());
        assertEquals(67, meter.spirit());
        assertEquals(40, meter.remainingFlight());
        assertFalse(meter.restored());
        assertFalse(meter.tick(false, false, true));
        assertFalse(meter.tick(false, true, false));
        assertEquals(40, meter.remainingFlight());
        for (int i = 0; i < 40; i++) assertTrue(meter.tick(false, true, true));
        assertFalse(meter.tick(false, true, true));
        assertEquals(0, meter.remainingFlight());
        assertFalse(meter.tick(true, true, true));
        assertEquals(60, meter.remainingFlight());
    }

    @Test
    void emptySpiritNeedsFreshJumpAfterRecovery() {
        var meter = new DanmakuResources();
        for (int i = 0; i < 5; i++) assertTrue(meter.spendDash());
        assertFalse(meter.spendDash());
        for (int i = 0; i < 20; i++) assertFalse(meter.tick(false, true, true));
        assertEquals(3, meter.spirit());
        assertEquals(60, meter.remainingFlight());
        assertFalse(meter.tick(false, true, false));
        assertTrue(meter.tick(false, true, true));
        assertEquals(59, meter.remainingFlight());
        for (int i = 0; i < 700; i++) meter.tick(false, false, false);
        assertFalse(meter.restored());
        meter.tick(true, false, false);
        assertTrue(meter.restored());
    }

    @Test
    void combatPacketsPreserveInputsAndHudIncludingUnequippedSentinel() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            for (var action : DanmakuCombatPacket.Action.values()) {
                var packet = new DanmakuCombatPacket(action, -1, 1);
                DanmakuCombatPacket.CODEC.encode(buf, packet);
                assertEquals(packet, DanmakuCombatPacket.CODEC.decode(buf));
            }
            for (var effect : DanmakuCombatPacket.Effect.values()) {
                var cue = new DanmakuCombatPacket.Cue(1234, effect);
                DanmakuCombatPacket.Cue.CODEC.encode(buf, cue);
                assertEquals(cue, DanmakuCombatPacket.Cue.CODEC.decode(buf));
            }
            for (int ticks : new int[]{-1, 0, 60}) {
                var status = new DanmakuCombatPacket.Status(1234, 50, 80, 300, ticks);
                DanmakuCombatPacket.Status.CODEC.encode(buf, status);
                assertEquals(status, DanmakuCombatPacket.Status.CODEC.decode(buf));
            }
            for (var gate : CombatVisuals.Gate.values()) {
                var mobility = new CombatVisuals.Mobility(456, gate);
                CombatVisuals.Mobility.CODEC.encode(buf, mobility);
                assertEquals(mobility, CombatVisuals.Mobility.CODEC.decode(buf));
            }
            var at = new Vec3(-4.25, 7.75, 1);
            for (var kind : CombatVisuals.Kind.values()) {
                var impact = new CombatVisuals.Impact(kind, at);
                CombatVisuals.Impact.CODEC.encode(buf, impact);
                assertEquals(impact, CombatVisuals.Impact.CODEC.decode(buf));
            }
            var wave = new CombatVisuals.Wave(at, List.of(Vec3.ZERO, at));
            CombatVisuals.Wave.CODEC.encode(buf, wave);
            assertEquals(wave, CombatVisuals.Wave.CODEC.decode(buf));
            var result = new CombatVisuals.Result(true, 10400, 31, 2, 0, 0);
            CombatVisuals.Result.CODEC.encode(buf, result);
            assertEquals(result, CombatVisuals.Result.CODEC.decode(buf));
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
    }
}

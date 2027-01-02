package cc.thonly.reverie_dreams.data.danmaku;

import cc.thonly.reverie_dreams.server.player.SpiritComponent;

import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import io.netty.buffer.Unpooled;
import cc.thonly.reverie_dreams.networking.payload.SpiritSnapshot;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DanmakuResourcesTest {
    private static boolean tick(DanmakuResources meter, SpiritComponent spirit, boolean ground, boolean fly, boolean jump) {
        boolean flying = meter.tick(spirit, ground, fly, jump);
        spirit.finishTick();
        return flying;
    }


    @Test
    void denseGrazesCountIndividuallyAndSpiritIsCapped() {
        var spirit = new SpiritComponent();
        var meter = new DanmakuResources();
        assertTrue(meter.spendDash(spirit));
        assertEquals(80, spirit.current());
        for (int i = 0; i < 5; i++) meter.graze(spirit, false);
        assertEquals(90, spirit.current());
        for (int i = 0; i < 20; i++) tick(meter, spirit, false, false, false);
        assertEquals(93, spirit.current());
        for (int i = 0; i < 7; i++) meter.graze(spirit, false);
        assertEquals(100, spirit.current());
        assertEquals(12, meter.grazes());
    }

    @Test
    void lockingAgainDoesNotRefillDashOrFlight() {
        var spirit = new SpiritComponent();
        var meter = new DanmakuResources();
        assertTrue(meter.spendDash(spirit));
        meter.graze(spirit, false);
        for (int i = 0; i < 20; i++) assertTrue(tick(meter, spirit, false, true, true));
        meter.endLock();
        assertEquals(0, meter.grazes());
        assertEquals(67, spirit.current());
        assertEquals(40, meter.remainingFlight());
        assertFalse(meter.restored());
        assertFalse(tick(meter, spirit, false, false, true));
        assertFalse(tick(meter, spirit, false, true, false));
        assertEquals(40, meter.remainingFlight());
        for (int i = 0; i < 40; i++) assertTrue(tick(meter, spirit, false, true, true));
        assertFalse(tick(meter, spirit, false, true, true));
        assertEquals(0, meter.remainingFlight());
        assertFalse(tick(meter, spirit, true, true, true));
        assertEquals(60, meter.remainingFlight());
    }

    @Test
    void emptySpiritNeedsFreshJumpAfterRecovery() {
        var spirit = new SpiritComponent();
        var meter = new DanmakuResources();
        for (int i = 0; i < 5; i++) assertTrue(meter.spendDash(spirit));
        assertFalse(meter.spendDash(spirit));
        for (int i = 0; i < 20; i++) assertFalse(tick(meter, spirit, false, true, true));
        assertEquals(3, spirit.current());
        assertEquals(60, meter.remainingFlight());
        assertFalse(tick(meter, spirit, false, true, false));
        assertTrue(tick(meter, spirit, false, true, true));
        assertEquals(59, meter.remainingFlight());
        for (int i = 0; i < 700; i++) tick(meter, spirit, false, false, false);
        assertFalse(meter.restored());
        tick(meter, spirit, true, false, false);
        assertTrue(meter.restored());
    }

    @Test
    void combatPacketsPreserveInputsAndHudIncludingUnequippedSentinel() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            var snapshot = new SpiritSnapshot(19, 110, true);
            SpiritSnapshot.CODEC.encode(buf, snapshot);
            assertEquals(snapshot, SpiritSnapshot.CODEC.decode(buf));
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

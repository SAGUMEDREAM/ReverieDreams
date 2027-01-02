package cc.thonly.reverie_dreams.world.settlement;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenguRelationsDataTest {
    private static final UUID PLAYER = new UUID(0, 1);
    @Test void violenceHasCooldownMurderPenaltyAndBoundedStanding() {
        var data = new TenguRelationsData();
        assertTrue(data.hurt(PLAYER, 100, false));
        assertEquals(-5, data.standing(PLAYER).value());
        assertFalse(data.hurt(PLAYER, 101, false));
        assertTrue(data.hurt(PLAYER, 102, true));
        assertEquals(-30, data.standing(PLAYER).value());
        assertTrue(data.refuses(PLAYER));
        for (int i = 0; i < 50; i++) data.hurt(PLAYER, 200 + i * 20, false);
        assertEquals(-100, data.standing(PLAYER).value());
    }
    @Test void tradeAndDefenceShareDailyRewardCapAcrossReloadAndClockRollback() {
        var data = new TenguRelationsData();
        for (int i = 0; i < 5; i++) assertTrue(data.helped(PLAYER, 8));
        assertFalse(data.helped(PLAYER, 8)); assertFalse(data.helped(PLAYER, 7));
        var loaded = TenguRelationsData.CODEC.parse(JsonOps.INSTANCE,
                TenguRelationsData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()).getOrThrow();
        assertEquals(5, loaded.standing(PLAYER).value());
        assertFalse(loaded.helped(PLAYER, 8)); assertTrue(loaded.helped(PLAYER, 9));
        for (int day = 10; day < 200; day++) loaded.helped(PLAYER, day);
        assertEquals(100, loaded.standing(PLAYER).value());
    }
    @Test void alertExpiryAndResolutionAreIndependentOfPersistentDistrust() {
        var data = new TenguRelationsData();
        data.hurt(PLAYER, 100, true);
        data.report(PLAYER, BlockPos.ZERO, 100);
        assertTrue(data.active(PLAYER, 699)); assertFalse(data.active(PLAYER, 700));
        var loaded = TenguRelationsData.CODEC.parse(JsonOps.INSTANCE,
                TenguRelationsData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()).getOrThrow();
        assertTrue(loaded.active(PLAYER, 699));
        loaded.expire(700); assertTrue(loaded.alerts().isEmpty()); assertTrue(loaded.refuses(PLAYER));
        loaded.report(PLAYER, BlockPos.ZERO, 800); loaded.clear(PLAYER);
        assertFalse(loaded.active(PLAYER, 800)); assertTrue(loaded.refuses(PLAYER));
    }
    @Test void postedDefenceCannotChaseAcrossTheSettlement() {
        assertTrue(TenguSecurity.DEFENSE_RADIUS < 10, "leave room to brake before the ten-block return limit");
        assertTrue(TenguSecurity.withinDefense(BlockPos.ZERO, new BlockPos(8, 0, 0), new BlockPos(0, 0, 8), BlockPos.ZERO));
        assertFalse(TenguSecurity.withinDefense(BlockPos.ZERO, new BlockPos(9, 0, 0), BlockPos.ZERO, BlockPos.ZERO));
        assertFalse(TenguSecurity.withinDefense(BlockPos.ZERO, BlockPos.ZERO, new BlockPos(9, 0, 0), BlockPos.ZERO));
        assertFalse(TenguSecurity.withinDefense(BlockPos.ZERO, BlockPos.ZERO, BlockPos.ZERO, new BlockPos(25, 0, 0)));
    }
    @Test void oldEmptySaveLoadsWithNeutralStandingAndNoAlerts() {
        var data = TenguRelationsData.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow();
        assertEquals(0, data.standing(PLAYER).value()); assertFalse(data.refuses(PLAYER)); assertTrue(data.alerts().isEmpty());
    }
}

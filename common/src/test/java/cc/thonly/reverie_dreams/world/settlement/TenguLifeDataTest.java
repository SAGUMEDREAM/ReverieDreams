package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TenguLifeDataTest {
    private static final UUID FIRST = new UUID(0, 1), SECOND = new UUID(0, 2);
    @Test void bedsStayExclusiveAcrossUnloadAndSaveReload() {
        var data = new TenguLifeData();
        assertTrue(data.claim(FIRST, BlockPos.ZERO)); assertTrue(data.claim(FIRST, BlockPos.ZERO));
        assertFalse(data.claim(SECOND, BlockPos.ZERO));
        var loaded = TenguLifeData.CODEC.parse(JsonOps.INSTANCE,
                TenguLifeData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()).getOrThrow();
        assertEquals(BlockPos.ZERO, loaded.bed(FIRST)); assertFalse(loaded.claim(SECOND, BlockPos.ZERO));
        loaded.release(FIRST); assertTrue(loaded.claim(SECOND, BlockPos.ZERO));
    }
    @Test void movingBedReleasesOnlyTheOldClaimAndSurveyIsRateLimited() {
        var data = new TenguLifeData();
        data.claim(FIRST, BlockPos.ZERO); data.claim(SECOND, new BlockPos(1, 0, 0));
        assertFalse(data.claim(FIRST, new BlockPos(1, 0, 0))); assertEquals(BlockPos.ZERO, data.bed(FIRST));
        assertTrue(data.claim(FIRST, new BlockPos(2, 0, 0))); assertNull(data.bed(new UUID(0, 3)));
        assertTrue(data.survey(FIRST, 100)); assertFalse(data.survey(SECOND, 100));
        assertFalse(data.survey(FIRST, 1299)); assertTrue(data.survey(SECOND, 101));
        assertTrue(data.survey(FIRST, 1300));
    }
    @Test void leisureIsBeforeHomeTimeAndWrapsTheWorldClock() {
        assertFalse(TenguLife.socialTime(9999)); assertTrue(TenguLife.socialTime(10000));
        assertTrue(TenguLife.socialTime(11999)); assertFalse(TenguLife.socialTime(12000));
        assertTrue(TenguLife.socialTime(34000)); assertFalse(TenguLife.socialTime(-1));
    }
    @Test void adjacentShopCannotStealAHouseholdsBeds() {
        var house = resident("house", BlockPos.ZERO, FIRST);
        var shop = resident("shop", new BlockPos(6, 0, 0), SECOND);
        var population = java.util.List.of(house, shop);
        assertTrue(TenguLife.belongsToBuilding(population, house, new BlockPos(1, 0, 0)));
        assertFalse(TenguLife.belongsToBuilding(population, shop, new BlockPos(1, 0, 0)));
        assertTrue(TenguLife.belongsToBuilding(population, shop, new BlockPos(5, 0, 0)));
    }
    private static TenguResidentData.Resident resident(String building, BlockPos home, UUID entity) {
        var id = net.minecraft.resources.Identifier.parse("reverie_dreams:" + building);
        return new TenguResidentData.Resident(new TenguResidentData.Slot(id, id, TenguResidentData.Role.RESIDENT,
                true, home, home, home), entity, -1, Long.MIN_VALUE);
    }
}

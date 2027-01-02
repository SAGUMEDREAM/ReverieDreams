package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HumanProfessionWorkTest {
    private static final UUID FISHER = new UUID(0, 15);
    private static HumanEconomyData data() {
        var data = new HumanEconomyData();
        assertEquals(HumanEconomyData.Profession.FISHER, data.enroll(FISHER, BlockPos.ZERO, 0).profession());
        return data;
    }

    @Test void fisherNeverProducesFishFromTheOldClockEvenWhenFuelIsAvailable() {
        var data = data();
        data.deposit(FISHER, HumanCommodity.CHARCOAL, 4);
        assertFalse(data.work(FISHER, 2400, true));
        assertEquals(0, data.account(FISHER).stock(HumanCommodity.FISH));
        assertEquals(4, data.account(FISHER).stock(HumanCommodity.CHARCOAL));
        assertTrue(data.work(FISHER, 2400, false));
        assertEquals(0, data.account(FISHER).stock(HumanCommodity.FISH));
        assertEquals(HumanEconomyData.INITIAL_MONEY, data.totalMoney());
    }

    @Test void realFishCookingNeedsFuelAndConsumesOneFuelPerBoundedBatch() {
        var data = data();
        assertEquals(0, data.cookFish(FISHER, 4));
        data.deposit(FISHER, HumanCommodity.CHARCOAL, 2);
        assertEquals(0, data.cookFish(FISHER, 0));
        assertEquals(8, data.cookFish(FISHER, 100));
        assertEquals(1, data.account(FISHER).stock(HumanCommodity.CHARCOAL));
        assertEquals(3, data.cookFish(FISHER, 3));
        assertEquals(11, data.account(FISHER).stock(HumanCommodity.FISH));
        assertEquals(0, data.cookFish(FISHER, 3));
    }

    @Test void storageLimitsRetirementAndReloadCannotBypassFuel() {
        var data = data();
        data.deposit(FISHER, HumanCommodity.FISH, 63);
        data.deposit(FISHER, HumanCommodity.CHARCOAL, 2);
        assertEquals(1, data.cookFish(FISHER, 8));
        assertEquals(0, data.cookFish(FISHER, 8));
        assertEquals(1, data.account(FISHER).stock(HumanCommodity.CHARCOAL));
        var loaded = HumanEconomyData.CODEC.parse(JsonOps.INSTANCE,
                HumanEconomyData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()).getOrThrow();
        assertEquals(0, loaded.cookFish(FISHER, 8));
        assertEquals(1, loaded.account(FISHER).stock(HumanCommodity.CHARCOAL));
        loaded.retire(FISHER);
        assertEquals(0, loaded.cookFish(FISHER, 1));
        assertEquals(0, loaded.cookFish(new UUID(0, 42), 1));
    }

    @Test void processingClassificationCoversExactlyTheExistingSevenRecipes() {
        int count = 0;
        for (var job : HumanEconomyData.Profession.values())
            if (HumanProfessionWork.processor(job)) {
                count++;
                assertFalse(job.inputs().isEmpty(), job.name());
                assertFalse(HumanFarmGoal.agricultural(job));
            }
        assertEquals(7, count);
        assertFalse(HumanProfessionWork.processor(HumanEconomyData.Profession.FISHER));
    }

    @Test void surfaceBobbingDoesNotKeepResettingTheNaturalFishingTimer() {
        assertFalse(HumanFishingGoal.missedCast(100, 100, 140), "flight grace");
        assertFalse(HumanFishingGoal.missedCast(100, 139, 141), "one dry frame at the surface");
        assertFalse(HumanFishingGoal.missedCast(100, 600, 640), "natural wait can last 600 ticks");
        assertFalse(HumanFishingGoal.missedCast(100, 100, 160), "full dry grace");
        assertTrue(HumanFishingGoal.missedCast(100, 100, 161), "a genuinely grounded cast expires");
        assertTrue(HumanFishingGoal.missedCast(100, 1300, 1301), "absolute bound still applies");
    }
}

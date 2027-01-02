package cc.thonly.reverie_dreams.world.gensokyo.npc;

import org.junit.jupiter.api.Test;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentVisits.Hours.CONCERT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentVisits.Hours.FEAST;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentVisits.Hours.FLOWERS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentVisits.Hours.FLOWER_SHOP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentVisits.Hours.MOON_MARKET;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentVisits.Hours.SHIP;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResidentVisitsTest {
    @Test void encounterHoursHaveExclusiveEndTimesAndRepeatAcrossDays() {
        assertFalse(CONCERT.active(13999, false, false));
        assertTrue(CONCERT.active(14000, false, false));
        assertTrue(CONCERT.active(20999 + 24000, false, false));
        assertFalse(CONCERT.active(21000, false, false));
        assertTrue(CONCERT.active(-3001, false, false));
        assertFalse(FEAST.active(6000, true, false));
        assertTrue(FEAST.active(18000, false, false));
        assertFalse(SHIP.active(11000, false, false));
        assertTrue(SHIP.active(6000, false, false));
    }

    @Test void MarketNeedsFullMoonAndFlowerOutingNeedsFairWeather() {
        assertFalse(MOON_MARKET.active(18000, false, false));
        assertTrue(MOON_MARKET.active(18000, true, false));
        assertFalse(MOON_MARKET.active(6000, true, false));
        assertFalse(MOON_MARKET.active(23000, true, false));
        assertTrue(FLOWERS.active(6000, false, false));
        assertFalse(FLOWERS.active(6000, false, true));
        assertFalse(FLOWERS.active(18000, false, false));
        assertFalse(FLOWER_SHOP.active(6000, false, false));
        assertTrue(FLOWER_SHOP.active(24000 + 6000, false, false));
        assertFalse(FLOWER_SHOP.active(24000 + 9000, false, false));
        assertTrue(FLOWER_SHOP.active(5 * 24000 + 6000, false, false));
    }
}

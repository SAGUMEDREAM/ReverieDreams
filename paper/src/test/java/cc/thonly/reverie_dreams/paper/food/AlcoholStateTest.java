package cc.thonly.reverie_dreams.paper.food;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AlcoholStateTest {
    @Test void stagesAndDurationCap() {
        var light = AlcoholState.EMPTY.settle(false, 0, 1, 900, 0);
        assertEquals(new AlcoholState(0, 1, 900), light);
        var third = light.settle(false, 0, 2, 1500, 0);
        assertEquals(new AlcoholState(0, 3, 1700), third);
        var fourth = third.settle(false, 0, 2, 900, 0);
        assertEquals(new AlcoholState(0, 4, 1900), fourth);
        for (int i = 0; i < 50; i++) fourth = fourth.settle(false, 0, 1, 900, 0);
        assertEquals(new AlcoholState(0, 4, 6000), fourth);
    }

    @Test void reductionsPrecedeAccumulationAndRetainTimeIfNotSober() {
        var drink = new AlcoholState(0, 3, 2100);
        assertEquals(new AlcoholState(0, 1, 2100), drink.settle(false, 2, 0, 0, 0));
        assertEquals(new AlcoholState(0, 3, 2300), drink.settle(false, 2, 2, 900, 0));
        assertEquals(new AlcoholState(0, 1, 400), drink.settle(false, 4, 1, 0, 0));
        assertEquals(new AlcoholState(0, 2, 1500), drink.settle(true, 0, 2, 1500, 0));
        assertEquals(AlcoholState.EMPTY, drink.settle(true, 0, 0, 0, 0));
    }

    @Test void protectionStartsAfterThisCupsAlcoholAndCanCoexistWithTipsy() {
        var first = AlcoholState.EMPTY.settle(false, 0, 1, 1200, 400);
        assertEquals(new AlcoholState(400, 1, 1200), first);
        assertEquals(new AlcoholState(800, 1, 1200), first.settle(false, 0, 2, 1500, 400));
        assertEquals(new AlcoholState(400, 0, 0), first.settle(false, 1, 2, 1500, 0));
        assertEquals(new AlcoholState(6000, 1, 1200), first.settle(false, 0, 0, 0, 5900));
    }

    @Test void clocksExpireIndependentlyAndCorruptValuesAreBounded() {
        assertEquals(new AlcoholState(0, 2, 1), new AlcoholState(1, 2, 2).tick());
        assertEquals(new AlcoholState(1, 0, 0), new AlcoholState(2, 2, 1).tick());
        assertEquals(AlcoholState.EMPTY, new AlcoholState(-1, 7, -1));
        assertEquals(AlcoholState.EMPTY, new AlcoholState(0, 0, 555));
        assertEquals(new AlcoholState(6000, 4, 6000), new AlcoholState(7000, 8, 6001));
    }
}

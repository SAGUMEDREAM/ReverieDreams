package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HumanEconomyDataTest {
    private static UUID id(int n) { return new UUID(0, n); }

    @Test void cancelledOrReplacedTripCannotUseAnEarlierAppointment() {
        var quote = new HumanEconomyData.Quote(id(1), id(2), HumanCommodity.BREAD, 1, 0, 0, 600);
        var visit = new HumanEconomy.Visit(quote, id(2), id(1));
        var replacement = new HumanEconomy.Visit(quote, id(2), id(1));
        assertTrue(visit.current(visit, visit, 600));
        assertFalse(visit.current(visit, visit, 601));
        assertFalse(visit.current(visit, null, 500));
        assertFalse(visit.current(replacement, visit, 500));
        assertFalse(visit.current(visit, replacement, 500));
        assertFalse(visit.current(replacement, replacement, 500));
    }

    @Test void procurementUsesTheResidenceNavigationRangeIncludingHeight() {
        var buyer = new BlockPos(13, 70, -62);
        assertTrue(HumanEconomy.withinSearchRange(buyer, buyer.east(48)));
        assertFalse(HumanEconomy.withinSearchRange(buyer, buyer.east(48).above()));
        assertFalse(HumanEconomy.withinSearchRange(buyer, buyer.west(60)));
    }
    private static HumanEconomyData world() {
        var data = new HumanEconomyData();
        for (int i = 0; i < 6; i++) data.enroll(id(i), new BlockPos(i * 3, 64, 0), 0);
        return data;
    }
    private static void buy(HumanEconomyData data, int seller, int buyer, HumanCommodity good, long now) {
        assertTrue(data.trade(data.quote(id(seller), id(buyer), good, 12, now), now));
    }
    @Test void registrationIsOnceAndCannotMintWhenTheTreasuryIsEmpty() {
        var data = new HumanEconomyData();
        for (int i = 0; i < 4300; i++) data.enroll(id(i), BlockPos.ZERO, 0);
        assertEquals(0, data.treasury()); assertEquals(HumanEconomyData.INITIAL_MONEY, data.totalMoney());
        assertEquals(0, data.account(id(4299)).coins());
        var account = data.account(id(1)); int coins = account.coins();
        assertSame(account, data.enroll(id(1), new BlockPos(100, 64, 100), 9999));
        assertEquals(coins, account.coins()); assertEquals(2, account.stock(HumanCommodity.BREAD));
    }
    @Test void processingNeedsRealInputsAndDoesNotRunTwiceInTheSameWorkWindow() {
        var data = world(); long t = HumanEconomyData.WORK_INTERVAL;
        assertFalse(data.work(id(2), t)); assertFalse(data.work(id(4), t)); assertFalse(data.work(id(5), t));
        assertTrue(data.work(id(1), t)); assertFalse(data.work(id(1), t));
        for (int i = 0; i < 3; i++) buy(data, 1, 2, HumanCommodity.WHEAT, t);
        assertTrue(data.work(id(2), t));
        assertEquals(0, data.account(id(2)).stock(HumanCommodity.WHEAT));
        assertEquals(3, data.account(id(2)).stock(HumanCommodity.BREAD));
        assertTrue(data.work(id(3), t)); buy(data, 3, 4, HumanCommodity.TIMBER, t);
        assertTrue(data.work(id(4), t));
        for (int i = 0; i < 3; i++) buy(data, 4, 5, HumanCommodity.PAPER, t);
        assertFalse(data.work(id(5), t), "paper binding also needs thread");
        data.enroll(id(13), BlockPos.ZERO, 0); data.enroll(id(14), BlockPos.ZERO, 0);
        assertTrue(data.work(id(13), t)); buy(data, 13, 14, HumanCommodity.WOOL, t);
        assertTrue(data.work(id(14), t)); buy(data, 14, 5, HumanCommodity.THREAD, t);
        assertTrue(data.work(id(5), t)); assertEquals(1, data.account(id(5)).stock(HumanCommodity.BOOK));
        assertEquals(HumanEconomyData.INITIAL_MONEY, data.totalMoney());
    }
    @Test void japaneseStaplesAndHouseholdInputsHaveRealProductionConsumptionAndCompatibleSaves() {
        var data = new HumanEconomyData();
        for (int i = 0; i < 16; i++) data.enroll(id(i), BlockPos.ZERO, 0);
        assertTrue(data.work(id(7), 2400)); // bean grower: 3 soybeans, keeps 2
        buy(data, 7, 8, HumanCommodity.SOYBEAN, 2400);
        assertFalse(data.work(id(8), 2400));
        assertTrue(data.work(id(7), 4800)); buy(data, 7, 8, HumanCommodity.SOYBEAN, 4800);
        assertTrue(data.work(id(8), 4800)); assertEquals(2, data.account(id(8)).stock(HumanCommodity.TOFU));
        assertEquals(0, data.account(id(8)).stock(HumanCommodity.SOYBEAN));
        assertTrue(data.consume(id(8), HumanCommodity.TOFU, 4801));
        assertTrue(data.work(id(3), 2400)); buy(data, 3, 10, HumanCommodity.TIMBER, 2400);
        assertTrue(data.work(id(10), 2400)); buy(data, 10, 0, HumanCommodity.CHARCOAL, 2400);
        assertTrue(data.consume(id(0), HumanCommodity.CHARCOAL, 12000));
        assertFalse(data.consume(id(0), HumanCommodity.CHARCOAL, 12001));
        var json = HumanEconomyData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow().getAsJsonObject();
        json.getAsJsonObject("residents").entrySet().forEach(e -> e.getValue().getAsJsonObject().remove("household_use"));
        var loaded = HumanEconomyData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(data.account(id(5)).profession(), loaded.account(id(5)).profession());
        assertEquals(HumanEconomyData.INITIAL_MONEY, loaded.totalMoney());
    }
    @Test void realTransfersAndTaxesBalanceAndAReplayedQuoteCannotPayTwice() {
        var data = world(); data.work(id(0), 2400);
        var quote = data.quote(id(0), id(1), HumanCommodity.CARROT, 6, 2400);
        long treasury = data.treasury(); int buyer = data.account(id(1)).coins(), seller = data.account(id(0)).coins();
        assertTrue(data.trade(quote, 2400));
        assertEquals(buyer - quote.price(), data.account(id(1)).coins());
        assertEquals(seller + quote.price() - 1, data.account(id(0)).coins());
        assertEquals(treasury + 1, data.treasury()); assertFalse(data.trade(quote, 2400));
        assertEquals(1, data.sequence()); assertEquals(1, data.account(id(1)).stock(HumanCommodity.CARROT));
        assertEquals(HumanEconomyData.INITIAL_MONEY, data.totalMoney());
    }
    @Test void pricesRespondToSurplusHungerAndTrustAndRefuseEmptySellers() {
        var data = world(); data.work(id(0), 2400);
        int ordinary = data.quote(id(0), id(1), HumanCommodity.CARROT, 20, 2400).price();
        int hungry = data.quote(id(0), id(1), HumanCommodity.CARROT, 2, 2400).price();
        assertTrue(hungry > ordinary);
        for (int i = 1; i <= 50; i++) data.meet(id(0), id(1), i * 1200L);
        assertTrue(data.quote(id(0), id(1), HumanCommodity.CARROT, 2, 32000).price() < hungry);
        data.conflict(id(0), id(1), 33000);
        assertTrue(data.account(id(0)).trust(id(1)) < 50);
        for (int i = 2; i < 10; i++) data.work(id(0), i * 2400L);
        assertTrue(data.quote(id(0), id(2), HumanCommodity.CARROT, 20, 24000).price() < ordinary);
        assertNull(data.quote(id(5), id(1), HumanCommodity.BOOK, 20, 2400));
    }
    @Test void savingBothWalletsAndInventoryTogetherCannotReplayASaleOrAStarterGrant() {
        var data = world(); data.work(id(0), 2400);
        var quote = data.quote(id(0), id(1), HumanCommodity.CARROT, 6, 2400);
        assertTrue(data.trade(quote, 2400));
        var encoded = HumanEconomyData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        var loaded = HumanEconomyData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        assertFalse(loaded.trade(quote, 2500)); assertEquals(data.sequence(), loaded.sequence());
        assertEquals(data.account(id(1)).coins(), loaded.enroll(id(1), BlockPos.ZERO, 2500).coins());
        assertFalse(loaded.work(id(0), 2500));
        assertEquals(data.receipts(), loaded.receipts());
        assertEquals(HumanEconomyData.INITIAL_MONEY, loaded.totalMoney());
        assertEquals(data.account(id(0)).relations(), loaded.account(id(0)).relations());
    }
    @Test void subsistenceReserveStaysWithTheOwnerAndDeathRetainsAnEstate() {
        var data = world();
        assertNull(data.quote(id(0), id(1), HumanCommodity.BREAD, 3, 0));
        assertTrue(data.consume(id(0), HumanCommodity.BREAD, 100));
        assertTrue(data.consume(id(0), HumanCommodity.BREAD, 200));
        assertFalse(data.consume(id(0), HumanCommodity.BREAD, 300));
        data.retire(id(0)); int coins = data.account(id(0)).coins();
        assertTrue(data.enroll(id(0), BlockPos.ZERO, 5000).retired());
        assertEquals(coins, data.account(id(0)).coins()); assertFalse(data.work(id(0), 5000));
        assertEquals(HumanEconomyData.INITIAL_MONEY, data.totalMoney());
    }
    @Test void relationshipsAreSparseAndRealMutualHelpConsumesGoodsWithADailyLimit() {
        var data = world(); data.work(id(0), 2400);
        for (int i = 1; i <= 10; i++) data.meet(id(0), id(1), i * 1200L);
        assertTrue(data.help(id(0), id(1), HumanCommodity.CARROT, 14000));
        assertFalse(data.help(id(0), id(1), HumanCommodity.CARROT, 14001));
        assertEquals(2, data.account(id(0)).stock(HumanCommodity.CARROT));
        assertEquals(1, data.account(id(1)).stock(HumanCommodity.CARROT));
        for (int i = 100; i < 140; i++) { data.enroll(id(i), BlockPos.ZERO, 0); data.meet(id(0), id(i), 20000 + i); }
        assertEquals(HumanEconomyData.MAX_RELATIONS, data.account(id(0)).relations().size());
        assertEquals(HumanEconomyData.INITIAL_MONEY, data.totalMoney());
    }
    @Test void dailyRationsAreOncePerResidentDayAndSurviveSaves() {
        var data = world();
        long day = 5;
        assertTrue(data.ration(id(0), day));
        assertFalse(data.ration(id(0), day));
        assertTrue(data.ration(id(0), day + 1));
        var loaded = HumanEconomyData.CODEC.parse(JsonOps.INSTANCE,
                HumanEconomyData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()).getOrThrow();
        assertEquals(day + 1, loaded.account(id(0)).lastRationDay());
        assertFalse(loaded.ration(id(0), day + 1), "reload cannot issue the same day ration twice");
        assertTrue(loaded.ration(id(0), day + 2));
        assertFalse(loaded.ration(id(999), day), "unknown resident gets nothing");
        long foods = LongStream.range(0, 6)
                .mapToObj(d -> HumanEconomy.dailyFood(id(0), d)).distinct().count();
        assertTrue(foods > 1, "daily ration rotates through random foods");
        assertTrue(LongStream.range(0, 6)
                .map(d -> HumanEconomy.dailyMealTime(id(0), d)).distinct().count() > 1,
                "daily meal time varies by day");
    }

    @Test void wagesUseConfiguredAmountAndHarvestDepositsAreBounded() {
        var data = new HumanEconomyData();
        var a = data.enroll(id(0), BlockPos.ZERO, 0);
        int before = a.coins();
        assertTrue(data.work(id(0), HumanEconomyData.WORK_INTERVAL));
        assertEquals(before + HumanEconomyData.WAGE, a.coins());
        assertEquals(3, a.stock(HumanCommodity.CARROT));
        assertEquals(5, data.deposit(id(0), HumanCommodity.CARROT, 5));
        assertEquals(HumanEconomyData.MAX_STOCK - 8, data.deposit(id(0), HumanCommodity.CARROT, 100));
        assertEquals(0, data.deposit(id(0), HumanCommodity.CARROT, 1));
        assertEquals(0, data.deposit(id(999), HumanCommodity.CARROT, 1));
        assertEquals(HumanEconomyData.INITIAL_MONEY, data.totalMoney());
    }

    @Test void manyDaysNeverCreateMoneyNegativeBalancesOrUnboundedStocks() {
        var data = world();
        for (int step = 1; step <= 500; step++) {
            long now = step * 2400L;
            for (int i = 0; i < 6; i++) data.work(id(i), now);
            for (int buyer = 0; buyer < 6; buyer++) for (int seller = 0; seller < 6; seller++) {
                for (var good : HumanCommodity.values()) data.trade(data.quote(id(seller), id(buyer), good, 12, now), now);
            }
            for (int i = 0; i < 6; i++) {
                data.consume(id(i), HumanCommodity.CARROT, now); data.consume(id(i), HumanCommodity.BREAD, now);
                data.consume(id(i), HumanCommodity.BOOK, now); data.relief(id(i), now);
            }
            assertEquals(HumanEconomyData.INITIAL_MONEY, data.totalMoney());
            assertTrue(data.treasury() >= 0);
            data.accounts().values().forEach(a -> { assertTrue(a.coins() >= 0);
                a.stock().values().forEach(count -> assertTrue(count >= 0 && count <= HumanEconomyData.MAX_STOCK)); });
        }
        assertTrue(data.sequence() > 0); assertTrue(data.receipts().size() <= 64);
    }
}

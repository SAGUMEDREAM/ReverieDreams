package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.JsonOps;
import cc.thonly.reverie_dreams.loot.CoinLootTier;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.HashSet;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HumanMarketDataTest {
    private static final UUID RESIDENT = new UUID(0, 1);
    @Test void deliveryCannotReplayEvenAfterAnotherSaleOrReload() {
        var data = new HumanMarketData();
        data.open(RESIDENT, HumanEconomyData.Profession.TOFU_MAKER, 8, 42);
        for (int i = 0; i < 8; i++) assertTrue(data.complete(RESIDENT, data.current(RESIDENT), "tofu"));
        var old = data.current(RESIDENT);
        var receipt = UUID.randomUUID();
        assertFalse(data.canTake(RESIDENT, old, "tofu"));
        assertFalse(data.restock(RESIDENT, 7, "tofu", 3, receipt));
        assertTrue(data.restock(RESIDENT, 8, "tofu", 3, receipt));
        assertFalse(data.canTake(RESIDENT, old, "bread"));
        assertTrue(data.complete(RESIDENT, data.current(RESIDENT), "tofu"));
        var loaded = HumanMarketData.CODEC.parse(JsonOps.INSTANCE,
                HumanMarketData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()).getOrThrow();
        assertFalse(loaded.restock(RESIDENT, 8, "tofu", 3, receipt));
        assertEquals(6, loaded.current(RESIDENT).uses().get("tofu"));
        assertTrue(loaded.open(RESIDENT, old.profession(), 9, 42).deliveries().isEmpty());
    }

    private static final HumanEconomyData.Profession FARMER = HumanEconomyData.Profession.FARMER;

    @Test void quotasPersistAcrossReopenReloadAndStaleConcurrentSnapshots() {
        var data = new HumanMarketData(); var day = data.open(RESIDENT, FARMER, 8, 42);
        var wheat = day.offers().stream().filter(o -> o.id().equals("wheat")).findFirst().orElseThrow();
        assertTrue(data.complete(RESIDENT, day, wheat.id()));
        assertFalse(data.complete(RESIDENT, day, wheat.id()));
        day = data.open(RESIDENT, FARMER, 8, 999);
        assertEquals(1, day.used(wheat));
        var encoded = HumanMarketData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        var loaded = HumanMarketData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        day = loaded.open(RESIDENT, FARMER, 8, 99);
        assertEquals(1, day.used(wheat));
        for (int i = 1; i < wheat.dailyLimit(); i++) {
            assertTrue(loaded.complete(RESIDENT, day, wheat.id())); day = loaded.current(RESIDENT);
        }
        assertFalse(loaded.canTake(RESIDENT, day, wheat.id()));
        assertFalse(loaded.complete(RESIDENT, day, "invented-item"));
        var tomorrow = loaded.open(RESIDENT, FARMER, 9, 42);
        assertEquals(0, tomorrow.used(wheat));
        assertFalse(loaded.complete(RESIDENT, day, wheat.id()));
        assertSame(tomorrow, loaded.open(RESIDENT, FARMER, 7, 42));
    }

    @Test void rareGoodsAreVisibleOncePerDayNeverRerolledByMenusOrLoading() {
        var data = new HumanMarketData(); int rareDays = 0;
        for (long day = 0; day < 500; day++) {
            var stock = data.open(RESIDENT, FARMER, day, 123);
            assertSame(stock, data.open(RESIDENT, FARMER, day, 456));
            if (stock.rare().isEmpty()) continue;
            rareDays++;
            var rare = stock.offers().stream().filter(o -> o.id().equals(stock.rare())).findFirst().orElseThrow();
            assertEquals(1, rare.dailyLimit()); assertFalse(rare.buying()); assertTrue(rare.coins() > 0);
            assertTrue(data.complete(RESIDENT, stock, rare.id()));
            var loaded = HumanMarketData.CODEC.parse(JsonOps.INSTANCE,
                    HumanMarketData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()).getOrThrow();
            var restored = loaded.open(RESIDENT, FARMER, day, 789);
            assertEquals(stock.rare(), restored.rare()); assertFalse(loaded.canTake(RESIDENT, restored, rare.id()));
        }
        assertTrue(rareDays > 20 && rareDays < 90);
    }

    @Test void everyProfessionHasBoundedUniqueFixedQuotesAndNoProfitableSameItemBuyback() {
        for (var job : HumanEconomyData.Profession.values()) {
            var ids = new HashSet<String>(); var offers = HumanMarketCatalog.regular(job);
            assertTrue(offers.size() >= 3 && offers.size() <= 7);
            for (var offer : offers) {
                assertTrue(ids.add(offer.id())); assertTrue(offer.count() > 0 && offer.count() <= 64);
                assertTrue(offer.coins() > 0 && offer.coins() <= 64);
                assertTrue(offer.dailyLimit() > 0 && offer.dailyLimit() <= 8);
            }
        }
        var all = Arrays.stream(HumanEconomyData.Profession.values())
                .flatMap(job -> HumanMarketCatalog.regular(job).stream()).toList();
        for (var buy : all) if (buy.buying()) for (var sell : all)
            if (!sell.buying() && buy.id().equals("buy/" + sell.id()))
                assertTrue(buy.coins() * sell.count() < sell.coins() * buy.count(), buy.id());
    }

    @Test void stapleHarvestsPayMeaningfullyAgainstCombatWithoutUnlimitedDailyMoney() {
        double commonKill = CoinLootTier.COMMON.chance / 100.0
                * (CoinLootTier.COMMON.minimum + CoinLootTier.COMMON.maximum) / 2.0;
        for (var job : HumanEconomyData.Profession.values()) {
            for (var offer : HumanMarketCatalog.regular(job)) if (offer.buying()) {
                assertTrue(offer.coins() * offer.dailyLimit() <= 24, "bounded daily buyback: " + offer.id());
                if (offer.id().equals("buy/carrot") || offer.id().equals("buy/wheat"))
                    assertTrue(offer.coins() >= commonKill * 4, "a harvest batch must compete with several kills");
            }
        }
        for (var rare : HumanMarketCatalog.RARE)
            assertTrue(rare.coins() >= 2 * CoinLootTier.ELITE.maximum && rare.coins() <= 64,
                    "rare goods cost several elite fights and fit a payment slot");
    }

    @Test void processingInputsCannotBeUndercutByRetailFinishedGoodsOrWoolBuyback() {
        assertTrue(retail("book") >= retail("paper") * 3 + retail("leather"));
        assertTrue(retail("bread") >= retail("wheat") * 3);
        assertTrue(retail("charcoal") > retail("timber"));
        var woolBuy = HumanMarketCatalog.regular(HumanEconomyData.Profession.SHEPHERD).stream()
                .filter(o -> o.id().equals("buy/wool")).findFirst().orElseThrow();
        assertTrue(woolBuy.coins() / (double) woolBuy.count() < retail("thread") * 4,
                "buying string, crafting wool and selling it cannot create money");
        // The cheapest existing hawker bases are 8 copper / 4 crops and 5 / 4 raw fish.
        assertTrue(buyback("buy/carrot") < 8.0 / 4);
        assertTrue(buyback("buy/wheat") < 8.0 / 4);
        assertTrue(buyback("buy/fish") < 5.0 / 4);
    }

    private static double retail(String id) {
        return Arrays.stream(HumanEconomyData.Profession.values())
                .flatMap(job -> HumanMarketCatalog.regular(job).stream())
                .filter(o -> !o.buying() && o.id().equals(id))
                .mapToDouble(o -> o.coins() / (double) o.count()).min().orElseThrow();
    }
    private static double buyback(String id) {
        return Arrays.stream(HumanEconomyData.Profession.values())
                .flatMap(job -> HumanMarketCatalog.regular(job).stream())
                .filter(o -> o.buying() && o.id().equals(id))
                .mapToDouble(o -> o.coins() / (double) o.count()).max().orElseThrow();
    }
}

package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenguMarketDataTest {
    private static final UUID MERCHANT = new UUID(0, 1);
    @Test void restockingOnlyReopensTheCorrectRetailLine() {
        var data = new TenguMarketData();
        for (var role : List.of(TenguResidentData.Role.TAVERN, TenguResidentData.Role.SHOPKEEPER)) {
            var seller = UUID.randomUUID();
            var old = data.open(seller, role, 2, 2, 12);
            var product = old.offers().getFirst().id();
            var receipt = UUID.randomUUID();
            assertFalse(data.canTake(seller, old, product));
            assertFalse(data.restock(seller, 2, "buy/paper", 4, receipt));
            assertTrue(data.restock(seller, 2, product, 4, receipt));
            assertTrue(data.canTake(seller, data.current(seller), product));
            assertFalse(data.canTake(seller, old, product));
            var saved = TenguMarketData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
            assertFalse(TenguMarketData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow().restock(seller, 2, product, 4, receipt));
        }
    }
    @Test void dailyQuotaSurvivesReopenReloadAndRejectsStaleTokens() {
        var data = new TenguMarketData();
        var day = data.open(MERCHANT, TenguResidentData.Role.SHOPKEEPER, 8, Long.MIN_VALUE, 0);
        var paper = day.offers().getFirst();
        assertTrue(data.complete(MERCHANT, day, paper.id()));
        assertFalse(data.complete(MERCHANT, day, paper.id()));
        day = data.open(MERCHANT, TenguResidentData.Role.SHOPKEEPER, 8, 8, 0);
        assertEquals(1, day.used(paper));
        var loaded = TenguMarketData.CODEC.parse(JsonOps.INSTANCE,
                TenguMarketData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()).getOrThrow();
        day = loaded.current(MERCHANT);
        for (int i = 1; i < paper.dailyLimit(); i++) {
            assertTrue(loaded.complete(MERCHANT, day, paper.id())); day = loaded.current(MERCHANT);
        }
        assertFalse(loaded.complete(MERCHANT, day, paper.id()));
        assertFalse(loaded.complete(MERCHANT, day, "unknown"));
        var tomorrow = loaded.open(MERCHANT, day.role(), 9, 8, 12);
        assertEquals(0, tomorrow.used(paper));
        assertSame(tomorrow, loaded.open(MERCHANT, day.role(), 7, 8, 12));
        assertFalse(loaded.complete(MERCHANT, day, paper.id()));
    }
    @Test void upgradeCarriesLegacyDepletionAndClockHighWaterMark() {
        var data = new TenguMarketData();
        var day = data.open(MERCHANT, TenguResidentData.Role.TAVERN, 4, 7, 12);
        assertEquals(7, day.day());
        assertFalse(data.canTake(MERCHANT, day, "tengu_dance"));
        assertTrue(data.canTake(MERCHANT, day, "green_tea"));
        assertSame(day, data.open(MERCHANT, day.role(), 7, 7, 0));
        var next = data.open(MERCHANT, day.role(), 8, 7, 12);
        assertTrue(data.canTake(MERCHANT, next, "tengu_dance"));
    }
    @Test void eachMerchantHasDistinctCatalogAndBoundedBuybacksWithoutRetailArbitrage() {
        assertTrue(TenguMarketCatalog.offers(TenguResidentData.Role.GUARD).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new TenguMarketData().open(MERCHANT, TenguResidentData.Role.RESIDENT, 0, 0, 0));
        for (var role : new TenguResidentData.Role[]{TenguResidentData.Role.TAVERN, TenguResidentData.Role.SHOPKEEPER}) {
            var ids = new HashSet<String>();
            var offers = TenguMarketCatalog.offers(role);
            assertTrue(offers.size() >= 5);
            assertTrue(offers.stream().anyMatch(TenguMarketCatalog.Offer::buying));
            for (var offer : offers) {
                assertTrue(ids.add(offer.id()));
                assertTrue(offer.coins() > 0 && offer.coins() <= 64);
                assertTrue(offer.count() > 0 && offer.count() <= 64);
                assertTrue(offer.dailyLimit() > 0 && offer.dailyLimit() <= 12);
                if (offer.buying()) {
                    assertTrue(offer.coins() * offer.dailyLimit() <= 24);
                    for (var sell : offers) if (!sell.buying() && offer.id().equals("buy/" + sell.id()))
                        assertTrue(offer.coins() * sell.count() < sell.coins() * offer.count());
                }
            }
        }
        assertFalse(TenguMarketCatalog.offers(TenguResidentData.Role.TAVERN).equals(TenguMarketCatalog.offers(TenguResidentData.Role.SHOPKEEPER)));
    }
}

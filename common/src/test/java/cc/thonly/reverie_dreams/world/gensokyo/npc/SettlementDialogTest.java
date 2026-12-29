package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.settlement.HumanEconomyData.Profession;
import org.junit.jupiter.api.Test;

import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.*;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.*;
import static org.junit.jupiter.api.Assertions.*;

class SettlementDialogTest {
    @Test void calendarsStayStableAndPricesNeverDiscountBuybackOrReachZero() {
        var days = new java.util.HashSet<Integer>();
        for (long day = 0; day < 100; day++) {
            int event = SettlementOccasion.roll(42, day, "oni");
            assertEquals(event, SettlementOccasion.roll(42, day, "oni"));
            days.add(event);
        }
        assertEquals(6, days.size());
        assertFalse(SettlementLife.friendly(4));
        assertTrue(SettlementLife.friendly(5));
        assertEquals(7, SettlementLife.price(8, false, true));
        assertEquals(8, SettlementLife.price(8, true, true));
        assertEquals(8, SettlementLife.price(8, false, false));
        assertEquals(1, SettlementLife.price(1, false, true));
    }

    @Test void merchantsKeepTradeFirstAndOtherResidentsNeverOfferIt() {
        for (var state : State.values()) {
            assertEquals(TRADE, choices(Page.HOME, true, state, false, true).getFirst());
            assertFalse(choices(Page.HOME, false, state, true, false).contains(TRADE));
        }
        assertEquals(List.of(CHAT), choices(Page.HOME, false, State.NONE, false, false));
        assertEquals(List.of(TRADE, OFFER, CHAT, DIRECTIONS), choices(Page.HOME, true, State.AVAILABLE, true, false));
    }

    @Test void mutatingChoicesRequireTheRightPageAndState() {
        for (var state : State.values()) {
            var home = choices(Page.HOME, true, state, true, true);
            assertTrue(home.contains(JOURNAL));
            assertFalse(home.contains(SUBMIT) || home.contains(ACCEPT) || home.contains(CONFIRM));
            var detail = choices(Page.DETAILS, true, state, true, true);
            assertEquals(state == State.AVAILABLE, detail.contains(ACCEPT));
            assertEquals(state == State.READY, detail.contains(SUBMIT));
            assertFalse(detail.contains(CONFIRM));
            assertEquals(detail.contains(DROP), choices(Page.CONFIRM_DROP, false, state, false, false).contains(CONFIRM));
        }
    }

    @Test void readyStillRequiresReviewingMaterialsAndDecliningRequiresConfirmation() {
        assertEquals(List.of(READY, CHAT), choices(Page.HOME, false, State.READY, false, false));
        assertEquals(List.of(SUBMIT, DROP, BACK), choices(Page.DETAILS, false, State.READY, false, false));
        assertEquals(List.of(CONFIRM, BACK), choices(Page.CONFIRM_DROP, false, State.ACTIVE, false, false));
        assertEquals(List.of(BACK), choices(Page.JOURNAL, true, State.READY, true, true));
    }

    @Test void onlyTofuSellersTakeSoybeans() {
        for (var job : Profession.values()) {
            assertEquals(job == Profession.TOFU_MAKER || job == Profession.BAKER, humanRequest(job) == SettlementRequest.SOYBEANS);
            assertEquals(job == Profession.BEAN_GROWER, humanRequest(job) == SettlementRequest.BREAKFAST);
        }
    }
}

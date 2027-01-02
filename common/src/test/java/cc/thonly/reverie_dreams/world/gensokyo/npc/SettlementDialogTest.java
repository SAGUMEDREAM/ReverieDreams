package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.settlement.HumanEconomyData.Profession;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData.Role;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Page;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.State;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.choices;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.humanRequest;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.messageTarget;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.needsMessage;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.ACCEPT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.BACK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.CHAT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.CONFIRM;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.DIRECTIONS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.DROP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.JOURNAL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.OFFER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.READY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.SUBMIT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementDialog.Choice.TRADE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettlementDialogTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void messagesRequireAnAcceptedRequestAndOnlyOfferTheMissingRole() {
        for (var role : Role.values()) {
            assertFalse(needsMessage(null, role));
            assertFalse(needsMessage(ResidentQuestProfile.EMPTY, role));
        }
        var accepted = ResidentQuestProfile.EMPTY.withActive(SettlementRequest.ROUNDS.id(), Map.of());
        for (var role : Role.values())
            assertEquals(role == Role.REPORTER || role == Role.SHOPKEEPER, needsMessage(accepted, role));

        // Existing save counters and either collection order retain their meaning.
        for (var first : List.of(Role.REPORTER, Role.SHOPKEEPER)) {
            var progress = accepted.withActive(SettlementRequest.ROUNDS.id(), Map.of(messageTarget(first), 1));
            assertFalse(needsMessage(progress, first));
            var other = first == Role.REPORTER ? Role.SHOPKEEPER : Role.REPORTER;
            assertTrue(needsMessage(progress, other));
            var ready = progress.withActive(SettlementRequest.ROUNDS.id(), Map.of(messageTarget(first), 1, messageTarget(other), 1));
            for (var role : Role.values()) assertFalse(needsMessage(ready, role));
            var abandoned = progress.withActive(SettlementRequest.ROUNDS.id(), null);
            assertFalse(needsMessage(abandoned, other));
        }
    }

    @Test void calendarsStayStableAndPricesNeverDiscountBuybackOrReachZero() {
        var days = new HashSet<Integer>();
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

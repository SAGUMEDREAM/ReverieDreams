package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.gui.MerchantGui;
import eu.pb4.sgui.impl.virtual.merchant.VirtualTradeOutputSlot;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.Optional;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Physical settlement offers and isolated daily catalogs share one validated merchant session.
 */
final class SettlementTradeGui extends MerchantGui {
    private static final int OUTPUT_SLOT = 2;

    private final ServerPlayer customer;
    private final HumanEntity resident;
    private final MerchantOffer merchantOffer;
    private final boolean physicalStock;
    private final Map<MerchantOffer, String> marketOffers = new IdentityHashMap<>();
    private SettlementTradeSession.Status stockStatus = SettlementTradeSession.Status.OPEN;

    SettlementTradeGui(ServerPlayer customer, HumanEntity resident, SettlementTrade offer) {
        super(customer, false);
        this.customer = customer;
        this.resident = resident;
        this.physicalStock = offer.stockroom().isPresent();

        ItemStack payment = offer.payment();
        ItemCost cost = new ItemCost(payment.getItem().builtInRegistryHolder(), payment.getCount(),
                DataComponentExactPredicate.allOf(payment.getComponents()));
        this.merchantOffer = new MerchantOffer(cost, Optional.empty(), offer.result(), offer.stock(), 0, 0);
        for (int i = 0; i < offer.uses(); i++) {
            this.merchantOffer.increaseUses();
        }

        this.setTitle(resident.getName());
        this.addTrade(this.merchantOffer);
        this.installOutputSlot();
    }

    SettlementTradeGui(ServerPlayer customer, HumanEntity resident, HumanMarketData.Day day) {
        super(customer, false);
        this.customer = customer; this.resident = resident;
        this.physicalStock = false; this.merchantOffer = null;
        this.setTitle(resident.getName().copy().append(" · " + day.profession().label));
        for (var entry : day.offers()) {
            ItemStack payment = entry.payment();
            ItemCost cost = new ItemCost(payment.getItem().builtInRegistryHolder(), payment.getCount(),
                    DataComponentExactPredicate.allOf(payment.getComponents()));
            var offer = new MerchantOffer(cost, Optional.empty(), entry.result(), entry.dailyLimit(), 0, 0);
            for (int i = 0; i < day.used(entry); i++) offer.increaseUses();
            this.addTrade(offer); this.marketOffers.put(offer, entry.id());
        }

        this.installOutputSlot();
    }

    private void installOutputSlot() {
        var customer = this.customer;
        this.setSlot(OUTPUT_SLOT, new VirtualTradeOutputSlot(customer, this.merchant, this.merchantInventory,
                OUTPUT_SLOT, 0, 0) {
            @Override
            public boolean mayPickup(Player player) {
                MerchantOffer active = SettlementTradeGui.this.merchantInventory.getActiveOffer();
                return SettlementTradeGui.this.canTake(active, player) && super.mayPickup(player);
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                MerchantOffer active = SettlementTradeGui.this.merchantInventory.getActiveOffer();
                int usesBefore = active == null ? -1 : active.getUses();
                ItemStack payment = SettlementTradeGui.this.paymentBatch();
                super.onTake(player, stack);
                int usesAfter = active == null ? -1 : active.getUses();
                if (active != null && usesAfter > usesBefore) {
                    String marketId = SettlementTradeGui.this.marketOffers.get(active);
                    if (marketId != null) SettlementTradeSession.completeMarket(SettlementTradeGui.this.resident,
                            SettlementTradeGui.this.customer, SettlementTradeGui.this, marketId, usesAfter - usesBefore);
                    else SettlementTradeSession.complete(SettlementTradeGui.this.resident, SettlementTradeGui.this.customer,
                                SettlementTradeGui.this, usesAfter - usesBefore, payment);
                    cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestEvents.traded(
                            SettlementTradeGui.this.customer, active, usesAfter - usesBefore);
                    if (SettlementTradeGui.this.physicalStock) {
                        active.resetUses();
                        SettlementTradeGui.this.refreshStock();
                    }
                }
            }
        });
    }

    private boolean canTake(MerchantOffer offer, Player player) {
        String marketId = this.marketOffers.get(offer);
        if (marketId != null) return player == this.customer && !offer.isOutOfStock()
                && SettlementTradeSession.canTakeMarket(this.resident, this.customer, this, marketId, offer.getUses());
        return offer == this.merchantOffer && player == this.customer
                && this.merchantOffer != null
                && !this.merchantOffer.isOutOfStock()
                && SettlementTradeSession.canTake(this.resident, this.customer, this, this.paymentBatch());
    }

    private ItemStack paymentBatch() {
        if (!this.physicalStock)
            return ItemStack.EMPTY;
        ItemStack first = this.merchantInventory.getItem(0);
        ItemStack second = this.merchantInventory.getItem(1);
        if (!first.isEmpty() && !second.isEmpty())
            return ItemStack.EMPTY;
        ItemStack supplied = first.isEmpty() ? second : first;
        var cost = this.merchantOffer.getItemCostA();
        return supplied.getCount() >= cost.count() && cost.test(supplied)
                ? supplied.copyWithCount(cost.count()) : ItemStack.EMPTY;
    }

    @Override
    public boolean onAnyClick(int index, ClickType type, ContainerInput action) {
        if (index == OUTPUT_SLOT) {
            if (!this.canTake(this.merchantInventory.getActiveOffer(), this.customer)) {
                if (this.marketOffers.containsKey(this.merchantInventory.getActiveOffer())
                        && this.merchantInventory.getActiveOffer().isOutOfStock())
                    this.customer.sendSystemMessage(net.minecraft.network.chat.Component.translatable("shop.reverie_dreams.market_sold_out"), true);
                else this.resident.settlementTradeSession().feedback(this.resident, this.customer);
            }
            return type == ClickType.MOUSE_LEFT
                    && action == ContainerInput.PICKUP
                    && this.customer.containerMenu.getCarried().isEmpty()
                    && this.canTake(this.merchantInventory.getActiveOffer(), this.customer)
                    && super.onAnyClick(index, type, action);
        }
        return super.onAnyClick(index, type, action);
    }

    @Override
    public boolean onTrade(MerchantOffer offer) {
        return this.canTake(offer, this.customer) && super.onTrade(offer);
    }

    @Override
    public void onTick() {
        if (!SettlementTradeSession.valid(this.resident, this.customer, this)) {
            this.resident.settlementTradeSession().feedback(this.resident, this.customer);
            this.close();
            return;
        }
        if (this.physicalStock && this.resident.tickCount % 10 == 0) this.refreshStock();
        super.onTick();
        this.resident.getLookControl().setLookAt(this.customer, 30, 30);
    }

    private void refreshStock() {
        var status = this.resident.settlementTradeSession().status(this.resident, this.customer);
        if (status == SettlementTradeSession.Status.OPEN) this.merchantOffer.resetUses();
        else this.merchantOffer.setToOutOfStock();
        this.merchantInventory.updateSellItem();
        if (this.stockStatus != status) {
            this.stockStatus = status;
            this.resident.settlementTradeSession().feedback(this.resident, this.customer);
            this.sendUpdate();
        }
    }

    @Override
    public void onRemoved() {
        super.onRemoved();
        SettlementTradeSession.close(this.resident, this);
    }
}

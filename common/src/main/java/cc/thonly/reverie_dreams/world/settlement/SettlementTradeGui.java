package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.advancement.JourneyEvents;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestEvents;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementLife;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.gui.MerchantGui;
import eu.pb4.sgui.impl.virtual.merchant.VirtualTradeOutputSlot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.IdentityHashMap;
import java.util.Map;

/** The server accepts only the exact offer objects issued by this window. */
final class SettlementTradeGui<E> extends MerchantGui {
    private static final int OUTPUT_SLOT = 2;

    private final ServerPlayer customer;
    private final SettlementTradeSource<E> source;
    private final SettlementTradeSession session;
    private final boolean discounted;
    private final Map<MerchantOffer, E> entries = new IdentityHashMap<>();
    private SettlementTradeSession.Status stockStatus = SettlementTradeSession.Status.OPEN;

    SettlementTradeGui(ServerPlayer customer, SettlementTradeSource<E> source) {
        super(customer, false);
        this.customer = customer;
        this.source = source;
        this.session = SettlementTradeSession.session(source.seller);
        this.discounted = source.market() && SettlementLife.discount(customer, source.seller);
        setTitle(source.title());
        for (var entry : source.entries()) {
            var offer = source.quote(entry).offer(discounted);
            entries.put(offer, entry);
            addTrade(offer);
        }
        installOutputSlot();
    }

    ServerPlayer customer() { return customer; }

    boolean quoteCurrent() {
        return source.seller.level() == source.level && !SettlementLife.refuses(customer, source.seller)
                && (!source.market() || discounted == SettlementLife.discount(customer, source.seller))
                && source.valid(customer);
    }

    private void installOutputSlot() {
        setSlot(OUTPUT_SLOT, new VirtualTradeOutputSlot(customer, merchant, merchantInventory, OUTPUT_SLOT, 0, 0) {
            @Override
            public boolean mayPickup(Player player) {
                return player == SettlementTradeGui.this.customer
                        && canTake(SettlementTradeGui.this.merchantInventory.getActiveOffer())
                        && super.mayPickup(player);
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                var active = SettlementTradeGui.this.merchantInventory.getActiveOffer();
                int before = active == null ? -1 : active.getUses();
                ItemStack payment = paymentBatch(active);
                super.onTake(player, stack);
                if (active != null && active.getUses() > before) {
                    settle(active, before, payment);
                }
            }
        });
    }

    private boolean canTake(MerchantOffer offer) {
        var entry = entries.get(offer);
        return entry != null && !offer.isOutOfStock() && session.valid(source.seller, this)
                && source.canTake(entry, offer.getUses(), paymentBatch(offer));
    }

    // Vanilla consumes the input synchronously between preflight and this callback.
    private void settle(MerchantOffer offer, int before, ItemStack payment) {
        var entry = entries.get(offer);
        if (entry == null || offer.getUses() != before + 1 || !session.valid(source.seller, this)
                || !source.canTake(entry, before, payment)) {
            throw new IllegalStateException("Settlement trade changed during payment");
        }
        source.complete(entry, before, payment, customer);
        JourneyEvents.merchant(customer, source.seller, offer);
        ResidentQuestEvents.traded(customer, offer, 1, source.questOffer(entry));
        if (source.physicalStock()) {
            refreshStock();
        }
    }

    private ItemStack paymentBatch(MerchantOffer offer) {
        if (!source.physicalStock() || offer == null) {
            return ItemStack.EMPTY;
        }
        ItemStack first = merchantInventory.getItem(0);
        ItemStack second = merchantInventory.getItem(1);
        if (!first.isEmpty() && !second.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack supplied = first.isEmpty() ? second : first;
        var cost = offer.getItemCostA();
        return supplied.getCount() >= cost.count() && cost.test(supplied)
                ? supplied.copyWithCount(cost.count()) : ItemStack.EMPTY;
    }

    @Override
    public boolean onAnyClick(int index, ClickType type, ContainerInput action) {
        if (index != OUTPUT_SLOT) {
            return super.onAnyClick(index, type, action);
        }
        var offer = merchantInventory.getActiveOffer();
        if (!canTake(offer)) {
            if (source.market() && entries.containsKey(offer) && offer.isOutOfStock()) {
                customer.sendSystemMessage(Component.translatable("shop.reverie_dreams.market_sold_out"), true);
            } else {
                session.feedback(source.seller, customer);
            }
            return false;
        }
        return type == ClickType.MOUSE_LEFT && action == ContainerInput.PICKUP
                && customer.containerMenu.getCarried().isEmpty() && super.onAnyClick(index, type, action);
    }

    @Override
    public boolean onTrade(MerchantOffer offer) {
        return canTake(offer) && super.onTrade(offer);
    }

    @Override
    public void onTick() {
        if (!session.valid(source.seller, this)) {
            session.feedback(source.seller, customer);
            close();
            return;
        }
        if (source.physicalStock() && source.seller.tickCount % 10 == 0) {
            refreshStock();
        }
        super.onTick();
        source.seller.getLookControl().setLookAt(customer, 30, 30);
    }

    private void refreshStock() {
        var status = session.status(source.seller, customer);
        var offer = entries.keySet().iterator().next(); // Physical shops have one chest-backed line.
        if (status == SettlementTradeSession.Status.OPEN) {
            offer.resetUses();
        } else {
            offer.setToOutOfStock();
        }
        merchantInventory.updateSellItem();
        if (stockStatus != status) {
            stockStatus = status;
            session.feedback(source.seller, customer);
            sendUpdate();
        }
    }

    @Override
    public void onRemoved() {
        try {
            super.onRemoved();
        } finally {
            session.removed(this);
        }
    }
}

package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.MoonbowMerchant;
import cc.thonly.reverie_dreams.entity.Tengu;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementLife;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarLife;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarMarket;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** Each open window pins one seller's catalog and the credentials required to settle it. */
sealed abstract class SettlementTradeSource<E> {
    final ServerLevel level;
    final Mob seller;

    SettlementTradeSource(ServerLevel level, Mob seller) {
        this.level = level;
        this.seller = seller;
    }

    abstract Component title();
    abstract List<E> entries();
    abstract Quote quote(E entry);
    abstract boolean valid(ServerPlayer customer);
    abstract boolean canTake(E entry, int uses, ItemStack payment);
    abstract void complete(E entry, int previousUses, ItemStack payment, ServerPlayer customer);

    boolean physicalStock() { return false; }
    boolean market() { return true; }
    @Nullable Identifier questOffer(E entry) { return null; }

    boolean currentPosting(SettlementPilotData data, SettlementTrade posting, ServerPlayer customer) {
        return SettlementPilotData.existingFor(seller) == data && data.trade(seller.getUUID()) == posting
                && SettlementTradeSession.eligible(level, seller, customer, data, posting);
    }

    enum Price {
        FIXED, BUYBACK, RETAIL, NEWSPAPER;

        static Price market(boolean buying) {
            return buying ? BUYBACK : RETAIL;
        }
    }

    record Quote(ItemStack payment, ItemStack result, int limit, int used, Price price) {
        MerchantOffer offer(boolean discounted) {
            int count = price == Price.FIXED ? payment.getCount()
                    : SettlementLife.price(payment.getCount(), price == Price.BUYBACK, discounted);
            // The client's newspaper preview matches ordinary coins without serializing their default components.
            var cost = price == Price.NEWSPAPER ? new ItemCost(payment.getItem(), count)
                    : new ItemCost(payment.getItem().builtInRegistryHolder(), count,
                            DataComponentExactPredicate.allOf(payment.getComponents()));
            return new MerchantOffer(cost, Optional.empty(), result, used, limit, 0, 0);
        }
    }

    static final class Fixed extends SettlementTradeSource<SettlementTrade> {
        private final SettlementPilotData data;
        private SettlementTrade posting;

        Fixed(ServerLevel level, Mob seller, SettlementPilotData data, SettlementTrade posting) {
            super(level, seller);
            this.data = data;
            this.posting = posting;
        }

        @Override Component title() { return seller.getName(); }
        @Override List<SettlementTrade> entries() { return List.of(posting); }
        @Override boolean market() { return false; }
        @Override boolean physicalStock() { return posting.stockroom().isPresent(); }

        @Override Quote quote(SettlementTrade trade) {
            return new Quote(trade.payment(), trade.result(), trade.stock(), trade.uses(), Price.FIXED);
        }

        @Override boolean valid(ServerPlayer customer) {
            return currentPosting(data, posting, customer);
        }

        @Override boolean canTake(SettlementTrade entry, int uses, ItemStack payment) {
            return uses == posting.uses() && uses < posting.stock()
                    && SettlementTradeSession.canExchange(level, posting, payment);
        }

        @Override void complete(SettlementTrade entry, int previousUses, ItemStack payment, ServerPlayer customer) {
            var room = posting.stockroom().orElse(null);
            if (room != null) {
                if (!SettlementChestInventory.exchange(level, room.goods(), posting.result(), room.till(), payment)) {
                    throw new IllegalStateException("Settlement stock changed during payment");
                }
            } else {
                data.completeTrade(seller.getUUID(), posting, 1);
                posting = data.trade(seller.getUUID());
            }
        }
    }

    static final class Village extends SettlementTradeSource<HumanMarketCatalog.Offer> {
        private final HumanMarketData market;
        private HumanMarketData.Day day;

        Village(ServerLevel level, HumanEntity seller, HumanMarketData market, HumanMarketData.Day day) {
            super(level, seller);
            this.market = market;
            this.day = day;
        }

        @Override Component title() { return seller.getName().copy().append(" · " + day.profession().label); }
        @Override List<HumanMarketCatalog.Offer> entries() { return day.offers(); }
        @Override Identifier questOffer(HumanMarketCatalog.Offer entry) { return SettlementRequest.humanOffer(entry.id()); }

        @Override Quote quote(HumanMarketCatalog.Offer entry) {
            return new Quote(entry.payment(), entry.result(), entry.dailyLimit(), day.used(entry), Price.market(entry.buying()));
        }

        @Override boolean valid(ServerPlayer customer) {
            return level.getDataStorage().get(HumanMarketData.TYPE) == market
                    && market.current(seller.getUUID()) == day
                    && Math.floorDiv(level.getOverworldClockTime(), 24000L) <= day.day()
                    && SettlementTradeSession.eligibleMarket(level, (HumanEntity) seller, customer);
        }

        @Override boolean canTake(HumanMarketCatalog.Offer entry, int uses, ItemStack payment) {
            return day.used(entry) == uses && market.canTake(seller.getUUID(), day, entry.id());
        }

        @Override void complete(HumanMarketCatalog.Offer entry, int previousUses, ItemStack payment, ServerPlayer customer) {
            if (!market.complete(seller.getUUID(), day, entry.id())) {
                throw new IllegalStateException("Player market changed during payment");
            }
            day = market.current(seller.getUUID());
        }
    }

    static final class TenguShop extends SettlementTradeSource<TenguMarketCatalog.Offer> {
        private final SettlementPilotData data;
        private final SettlementTrade posting;
        private final TenguMarketData market;
        private TenguMarketData.Day day;

        TenguShop(ServerLevel level, Tengu seller, SettlementPilotData data, SettlementTrade posting,
                  TenguMarketData market, TenguMarketData.Day day) {
            super(level, seller);
            this.data = data;
            this.posting = posting;
            this.market = market;
            this.day = day;
        }

        @Override Component title() { return Component.translatable(day.role().translationKey()); }
        @Override List<TenguMarketCatalog.Offer> entries() { return day.offers(); }

        @Override Quote quote(TenguMarketCatalog.Offer entry) {
            var price = entry.id().startsWith(TenguMarketData.NEWS) ? Price.NEWSPAPER : Price.market(entry.buying());
            return new Quote(entry.payment(), day.result(entry), entry.dailyLimit(),
                    Math.min(day.used(entry), entry.dailyLimit()), price);
        }

        @Override boolean valid(ServerPlayer customer) {
            var resident = TenguResidents.resident((Tengu) seller);
            return resident != null && resident.slot().role() == day.role()
                    && level.getDataStorage().get(TenguMarketData.TYPE) == market
                    && market.current(seller.getUUID()) == day
                    && Math.floorDiv(level.getOverworldClockTime(), 24000L) <= day.day()
                    && currentPosting(data, posting, customer);
        }

        @Override boolean canTake(TenguMarketCatalog.Offer entry, int uses, ItemStack payment) {
            return day.used(entry) == uses && market.canTake(seller.getUUID(), day, entry.id());
        }

        @Override void complete(TenguMarketCatalog.Offer entry, int previousUses, ItemStack payment, ServerPlayer customer) {
            if (!market.complete(seller.getUUID(), day, entry.id())) {
                throw new IllegalStateException("Tengu shop changed during payment");
            }
            day = market.current(seller.getUUID());
            TenguSecurity.helped(customer);
        }
    }

    static final class Moonbow extends SettlementTradeSource<MoonbowShop.Offer> {
        private final MoonbowMerchant merchant;
        private final MoonbowShop.Stall stall;
        private final boolean bookseller;

        Moonbow(ServerLevel level, MoonbowMerchant merchant) {
            super(level, merchant);
            this.merchant = merchant;
            this.stall = merchant.stall();
            this.bookseller = merchant.isBookseller();
        }

        @Override Component title() {
            var title = Component.translatable(stall.key());
            return bookseller ? title.append(" · ").append(Items.ENCHANTED_BOOK.getDefaultInstance().getHoverName()) : title;
        }

        @Override List<MoonbowShop.Offer> entries() { return merchant.shop().offers(level, stall, bookseller); }

        @Override Quote quote(MoonbowShop.Offer entry) {
            return new Quote(entry.cost(), entry.result(), entry.limit(), merchant.shop().used(entry), Price.FIXED);
        }

        @Override boolean valid(ServerPlayer customer) {
            return merchant.stall() == stall && merchant.isBookseller() == bookseller
                    && merchant.atCounter(customer) && merchant.shop().current(merchant.day());
        }

        @Override boolean canTake(MoonbowShop.Offer entry, int uses, ItemStack payment) {
            return merchant.shop().used(entry) == uses && uses < entry.limit();
        }

        @Override void complete(MoonbowShop.Offer entry, int previousUses, ItemStack payment, ServerPlayer customer) {
            merchant.shop().take(entry, previousUses);
        }
    }

    static final class Lunar extends SettlementTradeSource<LunarMarket.Offer> {
        private final LunarLife life;
        private final LunarMarket.Stall stall;

        Lunar(ServerLevel level, Mob seller, LunarLife life, LunarMarket.Stall stall) {
            super(level, seller);
            this.life = life;
            this.stall = stall;
        }

        @Override Component title() { return Component.translatable(stall.key()); }
        @Override List<LunarMarket.Offer> entries() { return stall.offers(); }

        @Override Quote quote(LunarMarket.Offer entry) {
            return new Quote(entry.payment(), entry.result(), entry.limit(), life.market().used(entry), Price.market(entry.buying()));
        }

        @Override boolean valid(ServerPlayer customer) {
            return life.stall() == stall && life.status(customer) == SettlementTradeSession.Status.OPEN
                    && life.market().current(life.day());
        }

        @Override boolean canTake(LunarMarket.Offer entry, int uses, ItemStack payment) {
            return uses == life.market().used(entry) && uses < entry.limit();
        }

        @Override void complete(LunarMarket.Offer entry, int previousUses, ItemStack payment, ServerPlayer customer) {
            if (!life.market().take(entry, previousUses)) {
                throw new IllegalStateException("Lunar quota exhausted");
            }
        }
    }
}

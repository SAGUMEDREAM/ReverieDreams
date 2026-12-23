package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Runtime ownership of a single merchant menu.
 */
public final class SettlementTradeSession {
    public enum Status { OPEN, BUSY, CLOSED, AWAY, SOLD_OUT, STORAGE_UNAVAILABLE }
    private @Nullable SettlementTradeGui gui;
    private @Nullable ServerPlayer customer;
    private @Nullable SettlementTrade expected;
    private @Nullable SettlementPilotData data;
    private @Nullable HumanMarketData market;
    private @Nullable HumanMarketData.Day marketDay;

    /** A registered merchant always handles the interaction, including refusal feedback. */
    public boolean interact(HumanEntity resident, ServerPlayer player) {
        if (resident.isChild()) return false;
        var current = SettlementPilotData.existingFor(resident);
        if ((current == null || current.trade(resident.getUUID()) == null) && !marketResident(resident)) return false;
        if (!this.open(resident, player)) this.feedback(resident, player);
        return true;
    }

    public Status status(HumanEntity resident, ServerPlayer player) {
        if (resident.isChild()) return Status.CLOSED;
        var current = SettlementPilotData.existingFor(resident);
        var offer = current == null ? null : current.trade(resident.getUUID());
        if (!(resident.level() instanceof ServerLevel level)) return Status.AWAY;
        if (this.gui != null && this.customer != player) return Status.BUSY;
        if (offer == null && marketResident(resident)) {
            if (!HumanEconomy.working(resident)) return Status.CLOSED;
            return eligibleMarket(level, resident, player) ? Status.OPEN : Status.AWAY;
        }
        if (offer == null) return Status.AWAY;
        var member = current.member(resident.getUUID());
        var layout = current.layoutFor(member);
        var routine = layout == null || member == null ? null : layout.routines().get(member.role());
        if (routine != null && !routine.isWorking(level.getOverworldClockTime())) return Status.CLOSED;
        if (!eligible(level, resident, player, current, offer)) return Status.AWAY;
        var room = offer.stockroom().orElse(null);
        if (room != null) {
            if (!SettlementChestInventory.isAvailable(level, room.goods())
                    || !SettlementChestInventory.isAvailable(level, room.till())) return Status.STORAGE_UNAVAILABLE;
            if (!SettlementChestInventory.hasBatch(level, room.goods(), offer.result())) return Status.SOLD_OUT;
            if (!canExchange(level, offer, offer.payment())) return Status.STORAGE_UNAVAILABLE;
        } else if (offer.uses() >= offer.stock()) return Status.SOLD_OUT;
        return Status.OPEN;
    }

    void feedback(HumanEntity resident, ServerPlayer player) {
        var state = this.status(resident, player);
        if (state != Status.OPEN) player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                "shop.reverie_dreams." + (marketResident(resident) && state == Status.CLOSED
                        ? "market_closed" : state.name().toLowerCase(java.util.Locale.ROOT))), true);
    }

    public boolean open(HumanEntity resident, ServerPlayer player) {
        if (resident.isChild()) return false;
        if (this.gui != null || !(resident.level() instanceof ServerLevel level))
            return false;
        HumanVillageShop.migrateDefaultPrice(resident);
        var currentData = SettlementPilotData.existingFor(resident);
        var offer = currentData == null ? null : currentData.trade(resident.getUUID());
        if (offer == null && marketResident(resident)) return this.openMarket(level, resident, player);
        if (offer == null || offer.uses() >= offer.stock() || !eligible(level, resident, player, currentData, offer)
                || !canExchange(level, offer, offer.payment())) {
            return false;
        }
        var menu = new SettlementTradeGui(player, resident, offer);
        this.gui = menu;
        this.customer = player;
        this.expected = offer;
        this.data = currentData;
        if (!menu.open()) {
            this.clear();
            return false;
        }
        resident.getNavigation().stop();
        return true;
    }

    public boolean isActive() {
        return this.gui != null;
    }

    public void tick(HumanEntity resident) {
        if (this.gui != null && !valid(resident, this.customer, this.gui)) {
            this.feedback(resident, this.customer);
            this.close();
        }
    }

    public void close() {
        var menu = this.gui;
        this.clear();
        if (menu != null)
            menu.close();
    }

    private void clear() {
        this.gui = null;
        this.customer = null;
        this.expected = null;
        this.data = null;
        this.market = null;
        this.marketDay = null;
    }

    static boolean valid(HumanEntity resident, ServerPlayer player, SettlementTradeGui gui) {
        if (resident.isChild()) return false;
        var session = resident.settlementTradeSession();
        var data = session.data;
        var expected = session.expected;
        if (session.market != null) return session.gui == gui && session.customer == player
                && resident.level() instanceof ServerLevel level
                && level.getDataStorage().get(HumanMarketData.TYPE) == session.market
                && session.market.current(resident.getUUID()) == session.marketDay
                && Math.floorDiv(level.getOverworldClockTime(), 24000L) <= session.marketDay.day()
                && eligibleMarket(level, resident, player);
        return session.gui == gui && session.customer == player && data != null && expected != null
                && resident.level() instanceof ServerLevel level && SettlementPilotData.existingFor(resident) == data
                && data.trade(resident.getUUID()) == expected && eligible(level, resident, player, data, expected);
    }

    static boolean canTake(HumanEntity resident, ServerPlayer player, SettlementTradeGui gui, ItemStack payment) {
        return valid(resident, player, gui) && canExchange((ServerLevel) resident.level(),
                resident.settlementTradeSession().expected, payment);
    }

    private static boolean canExchange(ServerLevel level, SettlementTrade offer, ItemStack payment) {
        var room = offer.stockroom().orElse(null);
        return room == null || (!payment.isEmpty() && SettlementChestInventory.canExchange(level,
                room.goods(), offer.result(), room.till(), payment));
    }

    static void complete(HumanEntity resident, ServerPlayer player, SettlementTradeGui gui, int count, ItemStack payment) {
        var session = resident.settlementTradeSession();
        if (!valid(resident, player, gui))
            throw new IllegalStateException("Settlement trade session changed during payment");
        var room = session.expected.stockroom().orElse(null);
        if (room != null) {
            // Slot preflight and vanilla payment run synchronously on this same server thread.
            if (count != 1 || !SettlementChestInventory.exchange((ServerLevel) resident.level(),
                    room.goods(), session.expected.result(), room.till(), payment)) {
                throw new IllegalStateException("Settlement stock changed during payment");
            }
            return;
        }
        session.data.completeTrade(resident.getUUID(), session.expected, count);
        session.expected = session.data.trade(resident.getUUID());
    }

    static void close(HumanEntity resident, SettlementTradeGui gui) {
        var session = resident.settlementTradeSession();
        if (session.gui == gui)
            session.clear();
    }

    private static boolean marketResident(HumanEntity resident) {
        return resident.residenceBed() != null && !resident.isTame() && resident.economy().enrolled()
                && !SettlementPilotData.hasAssignment(resident);
    }

    private static boolean eligibleMarket(ServerLevel level, HumanEntity resident, ServerPlayer player) {
        return level.getServer().isSameThread() && marketResident(resident) && HumanEconomy.working(resident)
                && player.isAlive() && !player.isSpectator() && player.level() == level
                && resident.distanceToSqr(player) <= 64 && resident.hasLineOfSight(player)
                && level.isPositionEntityTicking(resident.blockPosition())
                && !SettlementDutyGoal.isInterrupted(resident) && !resident.isOnFire() && resident.hurtTime == 0
                && !SettlementDutyGoal.hasNearbyFuse(level, resident);
    }

    private boolean openMarket(ServerLevel level, HumanEntity resident, ServerPlayer player) {
        if (!eligibleMarket(level, resident, player)) return false;
        var market = level.getDataStorage().computeIfAbsent(HumanMarketData.TYPE);
        var account = HumanEconomy.existing(level).account(resident.getUUID());
        var day = market.open(resident.getUUID(), account.profession(), Math.floorDiv(level.getOverworldClockTime(), 24000L), level.getSeed());
        var menu = new SettlementTradeGui(player, resident, day);
        this.gui = menu; this.customer = player; this.market = market; this.marketDay = day;
        if (!menu.open()) { this.clear(); return false; }
        resident.economy().cancelVisit();
        resident.getNavigation().stop(); return true;
    }

    static boolean canTakeMarket(HumanEntity resident, ServerPlayer player, SettlementTradeGui gui, String id, int uses) {
        var session = resident.settlementTradeSession();
        return valid(resident, player, gui) && session.market != null
                && session.marketDay.uses().getOrDefault(id, 0) == uses
                && session.market.canTake(resident.getUUID(), session.marketDay, id);
    }

    static void completeMarket(HumanEntity resident, ServerPlayer player, SettlementTradeGui gui, String id, int count) {
        var session = resident.settlementTradeSession();
        if (count != 1 || !valid(resident, player, gui)
                || !session.market.complete(resident.getUUID(), session.marketDay, id))
            throw new IllegalStateException("Player market changed during payment");
        session.marketDay = session.market.current(resident.getUUID());
    }

    private static boolean eligible(ServerLevel level, HumanEntity resident, ServerPlayer player,
                                    SettlementPilotData data, SettlementTrade offer) {
        if (!level.getServer().isSameThread() || !player.isAlive() || player.isSpectator() || player.level() != level
                || SettlementDutyGoal.isInterrupted(resident) || resident.isOnFire() || resident.hurtTime > 0
                || SettlementDutyGoal.hasNearbyFuse(level, resident)
                || resident.distanceToSqr(player) > 64 || !level.isPositionEntityTicking(offer.position())
                || resident.position().distanceToSqr(Vec3.atBottomCenterOf(offer.position())) > 1.0
                || data.haul(resident.getUUID()) != null)
            return false;
        var member = data.member(resident.getUUID());
        var layout = data.layoutFor(member);
        var duty = data.resolveDuty(member);
        if (!offer.matches(member, layout) || duty == null || duty.behavior() != SettlementPilotData.Behavior.HOLD_POST
                || !duty.sites().getFirst().equals(offer.site()))
            return false;
        var routine = layout.routines().get(member.role());
        return routine == null || routine.isWorking(level.getOverworldClockTime());
    }
}

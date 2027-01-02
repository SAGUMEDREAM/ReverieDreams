package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.advancement.JourneyEvents;
import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.MoonbowMerchant;
import cc.thonly.reverie_dreams.entity.Tengu;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementLife;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarResident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/** The active window owns its customer and exactly one typed source of offers. */
public final class SettlementTradeSession {
    public interface Merchant { SettlementTradeSession settlementTradeSession(); }
    static SettlementTradeSession session(Mob resident) {
        return ((Merchant) resident).settlementTradeSession();
    }
    private static boolean child(Mob resident) { return resident instanceof HumanEntity human && human.isChild(); }
    public enum Status { OPEN, BUSY, CLOSED, AWAY, SOLD_OUT, STORAGE_UNAVAILABLE }
    private @Nullable SettlementTradeGui<?> current;

    public static boolean offersTrade(Mob resident) {
        if (resident instanceof MoonbowMerchant) return true;
        if (child(resident)) return false;
        if (resident instanceof LunarResident local) return local.life().stall() != null;
        var data = SettlementPilotData.existingFor(resident);
        return (data != null && data.trade(resident.getUUID()) != null) || marketResident(resident);
    }

    /** A registered merchant always handles the interaction, including refusal feedback. */
    public boolean interact(Mob resident, ServerPlayer player) {
        if (!offersTrade(resident)) return false;
        if (!this.open(resident, player)) this.feedback(resident, player);
        return true;
    }

    public Status status(Mob resident, ServerPlayer player) {
        if (child(resident) || SettlementLife.refuses(player, resident)) return Status.CLOSED;
        if (current != null && current.customer() != player) return Status.BUSY;
        if (resident instanceof MoonbowMerchant merchant)
            return merchant.atCounter(player) ? Status.OPEN : Status.AWAY;
        if (resident instanceof LunarResident local) {
            return local.life().status(player);
        }
        var data = SettlementPilotData.existingFor(resident);
        var offer = data == null ? null : data.trade(resident.getUUID());
        if (!(resident.level() instanceof ServerLevel level)) return Status.AWAY;
        if (offer == null && marketResident(resident)) {
            if (!HumanEconomy.working((HumanEntity) resident)) return Status.CLOSED;
            return eligibleMarket(level, (HumanEntity) resident, player) ? Status.OPEN : Status.AWAY;
        }
        if (offer == null) return Status.AWAY;
        var member = data.member(resident.getUUID());
        var layout = data.layoutFor(member);
        var routine = layout == null || member == null ? null : layout.routines().get(member.role());
        if (routine != null && !routine.isWorking(level.getOverworldClockTime())) return Status.CLOSED;
        if (!eligible(level, resident, player, data, offer)) return Status.AWAY;
        if (resident instanceof Tengu tengu && TenguResidents.resident(tengu) != null)
            return Status.OPEN; // Individual catalog lines, not the obsolete single quote, own sold-out state.
        var room = offer.stockroom().orElse(null);
        if (room != null) {
            if (!SettlementChestInventory.isAvailable(level, room.goods())
                    || !SettlementChestInventory.isAvailable(level, room.till())) return Status.STORAGE_UNAVAILABLE;
            if (!SettlementChestInventory.hasBatch(level, room.goods(), offer.result())) return Status.SOLD_OUT;
            if (!canExchange(level, offer, offer.payment())) return Status.STORAGE_UNAVAILABLE;
        } else if (offer.uses() >= offer.stock()) return Status.SOLD_OUT;
        return Status.OPEN;
    }

    void feedback(Mob resident, ServerPlayer player) {
        if (resident instanceof MoonbowMerchant merchant && merchant.getTarget() != null) {
            player.sendSystemMessage(Component.translatable("shop.reverie_dreams.moonbow.alarm"), true);
            return;
        }
        if (resident instanceof Tengu tengu && TenguSecurity.refuses(tengu, player)) {
            TenguSecurity.feedback(player, "refused");
            return;
        }
        if (SettlementLife.refuses(player, resident)) {
            player.sendSystemMessage(Component.translatable("dialog.reverie_dreams.settlement.refused"), true);
            return;
        }
        var state = this.status(resident, player);
        if (state != Status.OPEN) player.sendSystemMessage(Component.translatable(
                "shop.reverie_dreams." + (marketResident(resident) && state == Status.CLOSED
                        ? "market_closed" : state.name().toLowerCase(Locale.ROOT))), true);
    }

    public boolean open(Mob resident, ServerPlayer player) {
        if (current != null || !(resident.level() instanceof ServerLevel level)
                || child(resident) || SettlementLife.refuses(player, resident)) {
            return false;
        }
        var source = source(level, resident, player);
        if (source == null) {
            return false;
        }
        var menu = new SettlementTradeGui<>(player, source);
        current = menu;
        boolean opened = false;
        try {
            opened = menu.open();
            if (!opened || current != menu) {
                return false;
            }
            if (source instanceof SettlementTradeSource.Village && resident instanceof HumanEntity human) {
                human.economy().cancelVisit();
                JourneyEvents.shop(player, resident);
            }
            resident.getNavigation().stop();
            return true;
        } finally {
            if (!opened) {
                removed(menu);
            }
        }
    }

    private static @Nullable SettlementTradeSource<?> source(ServerLevel level, Mob resident, ServerPlayer player) {
        if (resident instanceof MoonbowMerchant merchant) {
            if (!merchant.atCounter(player)) return null;
            merchant.shop().open(merchant.day());
            return new SettlementTradeSource.Moonbow(level, merchant);
        }
        if (resident instanceof LunarResident local) {
            var life = local.life();
            var stall = life.stall();
            if (stall == null || life.status(player) != Status.OPEN) {
                return null;
            }
            life.market().begin(life.day());
            return new SettlementTradeSource.Lunar(level, resident, life, stall);
        }
        if (resident instanceof HumanEntity human) {
            HumanVillageShop.migrateDefaultPrice(human);
        }
        var data = SettlementPilotData.existingFor(resident);
        var posting = data == null ? null : data.trade(resident.getUUID());
        if (posting == null) {
            if (!(resident instanceof HumanEntity human) || !eligibleMarket(level, human, player)) {
                return null;
            }
            var market = level.getDataStorage().computeIfAbsent(HumanMarketData.TYPE);
            var account = HumanEconomy.existing(level).account(human.getUUID());
            var day = market.open(human.getUUID(), account.profession(),
                    Math.floorDiv(level.getOverworldClockTime(), 24000L), level.getSeed());
            return new SettlementTradeSource.Village(level, human, market, day);
        }
        if (!eligible(level, resident, player, data, posting)) {
            return null;
        }
        if (resident instanceof Tengu tengu) {
            var member = TenguResidents.resident(tengu);
            if (member != null) {
                if (!member.slot().role().merchant()) {
                    return null;
                }
                var market = level.getDataStorage().computeIfAbsent(TenguMarketData.TYPE);
                var day = market.open(tengu.getUUID(), member.slot().role(),
                        Math.floorDiv(level.getOverworldClockTime(), 24000L), member.stockedDay(), posting.uses());
                return new SettlementTradeSource.TenguShop(level, tengu, data, posting, market, day);
            }
        }
        if (posting.uses() >= posting.stock() || !canExchange(level, posting, posting.payment())) {
            return null;
        }
        return new SettlementTradeSource.Fixed(level, resident, data, posting);
    }

    public boolean isActive() {
        return current != null;
    }

    public void tick(Mob resident) {
        var menu = current;
        if (menu != null && !valid(resident, menu)) {
            feedback(resident, menu.customer());
            close();
        }
    }

    public void close() {
        var menu = current;
        current = null;
        if (menu != null) {
            menu.close();
        }
    }

    // A delayed removal from an old window must never release its successor.
    void removed(SettlementTradeGui<?> menu) {
        if (current == menu) {
            current = null;
        }
    }

    boolean valid(Mob resident, SettlementTradeGui<?> menu) {
        return current == menu && !child(resident) && menu.quoteCurrent();
    }

    static boolean canExchange(ServerLevel level, SettlementTrade offer, ItemStack payment) {
        var room = offer.stockroom().orElse(null);
        return room == null || (!payment.isEmpty() && SettlementChestInventory.canExchange(level,
                room.goods(), offer.result(), room.till(), payment));
    }

    private static boolean marketResident(Mob resident) {
        return resident instanceof HumanEntity human && human.residenceBed() != null && !human.isTame()
                && human.economy().enrolled() && !SettlementPilotData.hasAssignment(resident);
    }

    static boolean eligibleMarket(ServerLevel level, HumanEntity resident, ServerPlayer player) {
        return level.getServer().isSameThread() && marketResident(resident) && HumanEconomy.working(resident)
                && player.isAlive() && !player.isSpectator() && player.level() == level
                && resident.distanceToSqr(player) <= 64 && resident.hasLineOfSight(player)
                && level.isPositionEntityTicking(resident.blockPosition())
                && !SettlementDutyGoal.isInterrupted(resident) && !resident.isOnFire() && resident.hurtTime == 0
                && !SettlementDutyGoal.hasNearbyFuse(level, resident);
    }

    static boolean eligible(ServerLevel level, Mob resident, ServerPlayer player,
                                    SettlementPilotData data, SettlementTrade offer) {
        if (!level.getServer().isSameThread() || !player.isAlive() || player.isSpectator() || player.level() != level
                || resident instanceof Tengu tengu && (tengu.isTame() || TenguSecurity.refuses(tengu, player)
                || TenguSecurity.nearbyAlert(tengu))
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

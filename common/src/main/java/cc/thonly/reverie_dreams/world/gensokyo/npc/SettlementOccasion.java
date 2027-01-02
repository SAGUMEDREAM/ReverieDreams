package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.entity.ForestYoukai;
import cc.thonly.reverie_dreams.entity.Kappa;
import cc.thonly.reverie_dreams.entity.KappaProfession;
// import cc.thonly.reverie_dreams.entity.Ghost;
import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.entity.Tengu;
import cc.thonly.reverie_dreams.entity.Yousei;
import cc.thonly.reverie_dreams.world.settlement.HumanMarketData;
import cc.thonly.reverie_dreams.world.settlement.SettlementTradeSession;
import cc.thonly.reverie_dreams.world.settlement.TenguMarketData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.BANQUET;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.DEFENCE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.DRILL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.GROVE_GOODS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.GUARD;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.MOON_GOODS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.MOUNTAIN_GOODS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.NIGHT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.ONI_GOODS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.PAPER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.PRANK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.VENDOR;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.VILLAGE_GOODS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.WATCH;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.WINE;

/** A regional calendar needs no timers, forced chunks or per-NPC random rolls. */
final class SettlementOccasion {
    private SettlementOccasion() {}

    static int roll(long seed, long day, String region) {
        return new Random(seed ^ day * 0x9E3779B97F4A7C15L ^ region.hashCode()).nextInt(6);
    }

    private static long day(ServerLevel level) { return Math.floorDiv(level.getOverworldClockTime(), 24000L); }

    private static int today(ServerLevel level, String region) {
        return roll(level.getSeed(), day(level), region);
    }

    static boolean fair(ServerLevel level) { return today(level, "human") == 0; }

    static boolean lowTofu(ServerLevel level, Mob resident) {
        var market = level.getDataStorage().get(HumanMarketData.TYPE);
        var stock = market == null ? null : market.current(resident.getUUID());
        return stock != null && stock.day() == day(level) && stock.uses().getOrDefault("tofu", 0) >= 6;
    }

    private static int sold(ServerLevel level, Mob resident, String product) {
        var market = level.getDataStorage().get(TenguMarketData.TYPE);
        var stock = market == null ? null : market.current(resident.getUUID());
        return stock != null && stock.day() == day(level) ? stock.uses().getOrDefault(product, 0) : 0;
    }

    private static boolean threat(LivingEntity entity) {
        if (entity instanceof TamableAnimal tame && tame.isTame()) return false;
        return entity instanceof Enemy || /* entity instanceof Ghost || */ entity instanceof Yousei
                || entity instanceof ForestYoukai youkai && youkai.getTarget() != null;
    }

    static void defended(ServerPlayer player, LivingEntity victim) {
        if (!threat(victim) || player.level() != victim.level()) return;
        var profile = ResidentPrototype.get(player.level().getServer()).questProfile(player);
        if (profile == null || !profile.active().containsKey(WATCH.id())) return;
        if (!player.level().getEntitiesOfClass(HumanEntity.class, victim.getBoundingBox().inflate(24),
                human -> human.isAlive() && SettlementLife.villager(human)).isEmpty())
            ResidentQuestEvents.report(player, ResidentQuest.Event.PROTECT, DEFENCE, 1);
    }

    static void checkIn(ServerPlayer player, LunarRabbit rabbit) {
        switch (rabbit.duty()) {
            case GUARD, HONOUR_GUARD -> ResidentQuestEvents.report(player, ResidentQuest.Event.DIALOGUE, GUARD, 1);
            case VENDOR -> ResidentQuestEvents.report(player, ResidentQuest.Event.DIALOGUE, VENDOR, 1);
            default -> {}
        }
    }

    static List<SettlementRequest> offers(ServerPlayer player, Mob mob, SettlementDialog.Speaker speaker,
                                           ResidentQuestProfile profile) {
        var result = new ArrayList<SettlementRequest>();
        if (profile == null || profile.pending().isPresent()) return result;
        var level = player.level();
        int roll = today(level, speaker.community());
        var special = switch (speaker.community()) {
            case "kappa" -> {
                int standing = SettlementLife.points(profile, "kappa");
                for (var item : ((Kappa) mob).job().offers)
                    if (standing >= KappaProfession.requiredStanding(item)) result.add(item);
                yield null;
            }
            case "human" -> {
                if (profile.active().containsKey(WATCH.id()) || !level.getEntitiesOfClass(Mob.class,
                        mob.getBoundingBox().inflate(24), other -> other.isAlive() && threat(other)).isEmpty())
                    result.add(WATCH);
                yield VILLAGE_GOODS;
            }
            case "tengu" -> {
                var role = TenguResidents.resident((Tengu) mob).slot().role();
                if (role == TenguResidentData.Role.TAVERN && (profile.active().containsKey(WINE.id())
                        || sold(level, mob, "tengu_dance") >= 8)) result.add(WINE);
                if (role == TenguResidentData.Role.SHOPKEEPER && (profile.active().containsKey(PAPER.id())
                        || roll == 0 || sold(level, mob, "paper") >= 10)) result.add(PAPER);
                yield MOUNTAIN_GOODS;
            }
            case "moon" -> {
                if (mob instanceof LunarRabbit && (roll == 0 || profile.active().containsKey(DRILL.id()))) result.add(DRILL);
                yield MOON_GOODS;
            }
            case "oni" -> {
                if (roll == 0 || profile.active().containsKey(BANQUET.id())) result.add(BANQUET);
                if (roll == 1 && Math.floorMod(level.getOverworldClockTime(), 24000L) >= 12000) result.add(NIGHT);
                yield ONI_GOODS;
            }
            case "rabbit" -> {
                if (roll == 0 || profile.active().containsKey(PRANK.id())) result.add(PRANK);
                yield GROVE_GOODS;
            }
            default -> null;
        };
        if (SettlementLife.refuses(player, mob)) result.removeIf(SettlementRequest::sale);
        else if (special != null && (speaker.merchant() || special == ONI_GOODS)
                && SettlementLife.friendly(SettlementLife.standing(player, mob))
                && (!(mob instanceof SettlementTradeSession.Merchant seller)
                || seller.settlementTradeSession().status(mob, player) == SettlementTradeSession.Status.OPEN))
            result.add(special);
        return result;
    }
}

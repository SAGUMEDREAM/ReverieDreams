package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.Kappa;
import cc.thonly.reverie_dreams.entity.OldCapitalResident;
import cc.thonly.reverie_dreams.entity.Tengu;
import cc.thonly.reverie_dreams.entity.YoukaiRabbit;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarResident;
import cc.thonly.reverie_dreams.world.settlement.HumanMarketData;
import cc.thonly.reverie_dreams.world.settlement.SettlementPilotData;
import cc.thonly.reverie_dreams.world.settlement.TenguMarketData;
import cc.thonly.reverie_dreams.world.settlement.TenguRelationsData;
import cc.thonly.reverie_dreams.world.settlement.TenguSecurity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;

/** Local goodwill belongs to the player. Tengu keep their existing security and daily help limits. */
public final class SettlementLife {
    private SettlementLife() {}

    static String region(Mob resident) {
        if (resident instanceof Kappa) return "kappa";
        if (resident instanceof HumanEntity) return "human";
        if (resident instanceof Tengu) return "tengu";
        if (resident instanceof LunarResident) return "moon";
        if (resident instanceof OldCapitalResident) return "oni";
        if (resident instanceof YoukaiRabbit) return "rabbit";
        return "";
    }

    private static Identifier key(String region) { return SettlementRequest.key("standing/" + region); }

    static int points(ResidentQuestProfile profile, String region) {
        if (profile == null) return 0;
        try {
            return Math.clamp(Integer.parseInt(profile.journal().facts().getOrDefault(key(region), "0")), -25, 25);
        } catch (NumberFormatException invalid) {
            return 0;
        }
    }

    public static int standing(ServerPlayer player, Mob resident) {
        if (resident instanceof Tengu) {
            var relations = player.level().getDataStorage().get(TenguRelationsData.TYPE);
            return relations == null ? 0 : relations.standing(player.getUUID()).value();
        }
        return points(ResidentPrototype.get(player.level().getServer()).questProfile(player), region(resident));
    }

    public static boolean refuses(ServerPlayer player, Mob resident) {
        if (resident instanceof Tengu tengu) return TenguSecurity.refuses(tengu, player);
        return standing(player, resident) <= TenguRelationsData.REFUSE_AT;
    }

    /** A player can earn gift credit once per day across the entire river community. */
    public static boolean kappaGift(ServerPlayer player, int value) {
        var book = ResidentPrototype.get(player.level().getServer()).questBook();
        return book.gift(player, key("kappa"), SettlementRequest.key("genbu_ravine/last_gift"),
                Math.floorDiv(player.level().getOverworldClockTime(), 24000L), value);
    }

    static boolean friendly(int points) { return points >= 5; }

    public static boolean discount(ServerPlayer player, Mob resident) {
        return friendly(standing(player, resident)) || resident instanceof HumanEntity && SettlementOccasion.fair(player.level());
    }

    /** Only retail prices change. No additional discount for stacking market day with goodwill. */
    public static int price(int normal, boolean buying, boolean discounted) {
        return buying || !discounted ? normal : Math.max(1, normal - Math.max(1, normal / 8));
    }

    static boolean villager(HumanEntity human) {
        return !human.isTame() && (human.residenceBed() != null || SettlementPilotData.hasAssignment(human));
    }

    public static void hurt(Mob resident, DamageSource source) {
        if (resident instanceof Tengu || resident instanceof TamableAnimal pet && pet.isTame()
                || resident instanceof HumanEntity human && !villager(human)
                || resident instanceof LunarResident local && local.post() == null
                || resident instanceof OldCapitalResident oni && !oni.settled()) return;
        var attacker = source.getEntity();
        if (attacker instanceof TamableAnimal pet) attacker = pet.getOwner();
        if (!(attacker instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()) return;
        String region = region(resident);
        if (region.isEmpty()) return;
        var book = ResidentPrototype.get(player.level().getServer()).questBook();
        int score = Math.max(-25, points(book.load(player), region) - (resident.isAlive() ? 5 : 25));
        if (book.fact(player, key(region), Integer.toString(score)))
            player.sendSystemMessage(SettlementDialog.text("standing", score), true);
    }

    static ResidentQuestProfile reward(ResidentQuestProfile profile, Identifier id) {
        for (var request : SettlementRequest.values()) {
            if (!request.id().equals(id) || request.sale() || request.community().equals("tengu")) continue;
            String region = request.community();
            int score = Math.min(25, points(profile, region) + 2);
            var journal = profile.journal().fact(key(region), Integer.toString(score));
            return journal.facts().size() <= 4096 ? profile.journal(journal) : profile;
        }
        return profile;
    }

    static boolean restock(MinecraftServer server, ResidentQuestSettlement settlement) {
        if (settlement.merchant().isEmpty() || settlement.stamp().day().isEmpty()) return false;
        var level = server.getLevel(settlement.origin().dimension());
        if (level == null) return false;
        var seller = settlement.merchant().get();
        long day = settlement.stamp().day().get();
        if (settlement.quest().equals(SettlementRequest.SOYBEANS.id())) {
            var market = level.getDataStorage().get(HumanMarketData.TYPE);
            return market != null && market.restock(seller, day, "tofu", 3, settlement.id());
        }
        var market = level.getDataStorage().get(TenguMarketData.TYPE);
        if (market == null) return false;
        if (settlement.quest().equals(SettlementRequest.WINE.id()))
            return market.restock(seller, day, "tengu_dance", 4, settlement.id());
        return settlement.quest().equals(SettlementRequest.PAPER.id())
                && market.restock(seller, day, "paper", 2, settlement.id());
    }

    static void finished(ServerPlayer player, ResidentQuestSettlement settlement, boolean stocked) {
        if (stocked) player.sendSystemMessage(SettlementDialog.text("restocked"));
        for (var request : SettlementRequest.values()) {
            if (!request.id().equals(settlement.quest()) || request.sale()) continue;
            if (request.community().equals("tengu")) TenguSecurity.helped(player);
            if (request == SettlementRequest.PRANK) {
                player.level().sendParticles(ParticleTypes.POOF, player.getX(), player.getEyeY(), player.getZ(),
                        18, 0.45, 0.2, 0.45, 0.03);
                player.sendSystemMessage(SettlementDialog.text("prank"), true);
            }
            return;
        }
    }
}

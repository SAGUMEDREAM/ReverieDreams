package cc.thonly.reverie_dreams.advancement;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.entity.ai.YoukaiRelations;
import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.item.weapon.LunarBulletDamageSource;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarks;
import cc.thonly.reverie_dreams.registry.content.advancement.RDBuiltInAdvancements;
import cc.thonly.reverie_dreams.registry.tag.RDEntityTypeTags;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentEntity;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import dev.architectury.event.EventResult;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;

import static cc.thonly.reverie_dreams.advancement.JourneyGoal.APPROACH;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.ATLAS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CHIREIDEN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CRASH;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.DEITY_FRIEND;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.DIPLOMAT;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.EIENTEI;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.EXORCIST;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.FAIRY_FRIEND;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.FURNACE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.GENBU;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.GENSOKYO;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HAKUGYOKUROU;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HIGAN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HOMECOMING;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HUMAN_FRIEND;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.KIRISAME;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.LOST;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.LOST_BAMBOO;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.LUNAR_HIT;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.MAGIC_FOREST;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.MANSION_BLAST;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.MISTY_LAKE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.MOONBOW;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.MORIYA;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.MUENZUKA;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.NETHERWORLD;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.NEWSPAPER;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.OFFERING;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.OLD_CAPITAL;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.ONI_FRIEND;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PALANQUIN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PHOTOGRAPHER;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PORTRAITS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.POSTCARDS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.RETHINKING;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SCARLET_MANSION;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SELFIE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SHRINE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SUNFLOWERS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.TEAMWORK;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.TENGU_VILLAGE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.TRAVELLER;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.UNDERGROUND;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.VILLAGE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.WAKE_UP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.WORLDS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.WRONG_TURN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.YOUKAI_FRIEND;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.YOUKAI_MOUNTAIN;

public final class JourneyTravel {
    private JourneyTravel() {}

    private record Site(JourneyGoal goal, Identifier id, int radius) {
        Site(JourneyGoal goal, String id, int radius) { this(goal, ReverieDreams.id(id), radius); }

        boolean contains(ServerPlayer player) {
            var point = GensokyoLandmarks.get(id).orElse(null);
            if (point == null) return false;
            int height = player.getBlockY() - player.level().getSeaLevel();
            if (point.seaLevelOffset().isPresent() ? Math.abs(height - point.seaLevelOffset().get()) > 75 : height < -120)
                return false;
            return point.horizontalDistance(player.getX(), player.getZ()) <= radius;
        }
    }

    private static final Site HAKUREI = new Site(SHRINE, "hakurei_shrine", 100);
    private static final Site SCARLET = new Site(SCARLET_MANSION, "scarlet_devil_mansion", 135);
    private static final Site BAMBOO = new Site(LOST_BAMBOO, "bamboo_forest_of_the_lost", 460);
    private static final List<Site> SITES = List.of(HAKUREI, SCARLET, BAMBOO,
            new Site(VILLAGE, "human_village", 280), new Site(MAGIC_FOREST, "forest_of_magic", 450),
            new Site(KIRISAME, "kirisame_residence", 80), new Site(EIENTEI, "house_of_eternity", 135),
            new Site(SUNFLOWERS, "sunflower_field", 240), new Site(YOUKAI_MOUNTAIN, "youkai_mountain_peak", 260),
            new Site(MORIYA, "moriya_shrine", 120), new Site(MOONBOW, "lunar_rainbow_market", 100),
            new Site(TENGU_VILLAGE, "tengu_settlement", 175), new Site(GENBU, "genbu_ravine", 200),
            new Site(MUENZUKA, "muenzuka", 100), new Site(RETHINKING, "road_of_rethinking", 140),
            new Site(PALANQUIN, "palanquin_ship", 100), new Site(HIGAN, "sanzu_river", 200),
            new Site(CHIREIDEN, "chireiden", 125), new Site(FURNACE, "nuclear_fusion_furnace", 120));

    public static void tick(MinecraftServer server) {
        for (var player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || !player.isAlive() || player.tickCount % 20 != 0) continue;
            var log = JourneyLog.of(player);
            reputation(player, log);
            if (player.level().dimension().equals(RDBuiltinLevels.NETHERWORLD) && Math.abs(player.getBlockX()) <= 94) {
                int z = player.getBlockZ();
                if (z >= 44 && z <= 282 && player.getBlockY() >= 75) APPROACH.grant(player);
                if (z >= -82 && z < 44 && player.getBlockY() >= 140) HAKUGYOKUROU.grant(player);
            }
            if (!GensokyoWorlds.isGensokyo(player.level())) continue;
            locations(player, log, false);
            log.put("bamboo_ticks", BAMBOO.contains(player) ? log.get("bamboo_ticks") + 20 : 0);
            if (log.get("bamboo_ticks") == 24000) LOST.grant(player);
        }
    }

    private static void reputation(ServerPlayer p, JourneyLog.History log) {
        var rep = YoukaiRelations.reputation(p);
        standing(p, log, HUMAN_FRIEND, rep.getHuman());
        standing(p, log, YOUKAI_FRIEND, rep.getYokai());
        standing(p, log, FAIRY_FRIEND, rep.getFairy());
        standing(p, log, DEITY_FRIEND, rep.getDeity());
        standing(p, log, ONI_FRIEND, rep.getOni());
    }

    private static void standing(ServerPlayer p, JourneyLog.History log, JourneyGoal goal, int points) {
        if (points < 50 || log.has("standing", goal)) return;
        goal.grant(p);
        if (log.collect("standing", goal) == 4) {
            DIPLOMAT.grant(p);
            JourneyEvents.citizen(p);
        }
    }

    public static void change(ServerPlayer player, ResourceKey<Level> from, ResourceKey<Level> to) {
        if (from.equals(RDBuiltinLevels.GENSOKYO) && to.equals(Level.OVERWORLD)) HOMECOMING.grant(player);
        if (from.equals(RDBuiltinLevels.DREAM_WORLD) && (to.equals(Level.OVERWORLD) || to.equals(RDBuiltinLevels.GENSOKYO)))
            WAKE_UP.grant(player);
        JourneyLog.of(player).put("bamboo_ticks", 0);
        JourneyLog.of(player).put("last_flight", 0);
        arrive(player);
    }

    public static void arrive(ServerPlayer player) {
        var log = JourneyLog.of(player);
        var dimension = player.level().dimension();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++)
            JourneyEvents.obtained(player, player.getInventory().getItem(i));
        if (GensokyoWorlds.isGensokyo(player.level())) {
            if (log.get("first_visit") == 0) log.put("first_visit", player.level().getGameTime() + 1);
            GENSOKYO.grant(player);
            log.collect("worlds", "gensokyo");
            locations(player, log, false);
        } else if (dimension.equals(RDBuiltinLevels.NETHERWORLD)) {
            NETHERWORLD.grant(player);
            log.collect("worlds", "netherworld");
        } else if (dimension.equals(RDBuiltinLevels.THE_MOON) || dimension.equals(RDBuiltinLevels.DREAM_WORLD)) {
            log.collect("worlds", dimension.identifier());
        }
        if (log.get("worlds") >= 4) WORLDS.grant(player);
    }

    private static void locations(ServerPlayer player, JourneyLog.History log, boolean photo) {
        for (Site site : SITES) {
            if (site.contains(player)) visit(player, log, site.goal, photo);
        }
        int x = player.getBlockX(), z = player.getBlockZ(), height = player.getBlockY() - player.level().getSeaLevel();
        if (height >= -80 && height <= 120 && Math.hypot(x - 5400, z - 7470) < 700)
            visit(player, log, MISTY_LAKE, photo);
        if (height < -280 && x >= 3000 && x <= 4600 && z >= 7000 && z <= 8900) {
            visit(player, log, UNDERGROUND, photo);
            if (Math.abs(height + 400) < 60 && x >= 3500 && x <= 4000 && z >= 7790 && z <= 8050)
                visit(player, log, OLD_CAPITAL, photo);
        }
    }

    private static void visit(ServerPlayer player, JourneyLog.History log, JourneyGoal goal, boolean photo) {
        if (!log.has("places", goal)) {
            goal.grant(player);
            long count = log.collect("places", goal);
            if (count == 10) TRAVELLER.grant(player);
            if (count == SITES.size() + 3) ATLAS.grant(player);
        }
        if (photo && log.collect("views", goal) == 5) POSTCARDS.grant(player);
    }

    public static void offering(ServerPlayer player) {
        if (GensokyoWorlds.isGensokyo(player.level()) && HAKUREI.contains(player)) OFFERING.grant(player);
    }

    public static void photo(ServerPlayer player, boolean selfie) {
        SimpleTrigger.trigger(player, RDBuiltInAdvancements.TAKING_PHOTO.identifier());
        var log = JourneyLog.of(player);
        if (log.add("photos", 1) == 5) PHOTOGRAPHER.grant(player);
        if (selfie) SELFIE.grant(player);
        if (GensokyoWorlds.isGensokyo(player.level())) locations(player, log, true);
        if (!selfie && log.get("portraits") < 5) {
            var aim = player.getLookAngle();
            var eye = player.getEyePosition();
            player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(32)).stream()
                    .filter(e -> e instanceof BaseNPCLikeEntity || e instanceof ResidentEntity)
                    .filter(e -> player.hasLineOfSight(e) && aim.dot(e.getEyePosition().subtract(eye).normalize()) > .985)
                    .max(Comparator.comparingDouble(e -> aim.dot(e.getEyePosition().subtract(eye).normalize())))
                    .ifPresent(e -> log.collect("portraits", e.getUUID()));
            if (log.get("portraits") == 5) PORTRAITS.grant(player);
        }
        if (log.get("portraits") >= 5 && log.get("views") >= 5) NEWSPAPER.grant(player);
    }

    public static EventResult hurt(LivingEntity target, DamageSource source, float damage) {
        if (damage <= 0) return EventResult.pass();
        if (source instanceof LunarBulletDamageSource && source.getEntity() instanceof ServerPlayer owner) LUNAR_HIT.grant(owner);
        if (target instanceof ServerPlayer player && source.is(DamageTypeTags.IS_EXPLOSION)
                && GensokyoWorlds.isGensokyo(player.level()) && SCARLET.contains(player)) MANSION_BLAST.grant(player);
        return EventResult.pass();
    }

    public static EventResult death(LivingEntity target, DamageSource source) {
        if (target instanceof ServerPlayer p) {
            var log = JourneyLog.of(p);
            long now = p.level().getGameTime();
            if (GensokyoWorlds.isGensokyo(p.level()) && log.get("first_visit") > 0
                    && now - log.get("first_visit") < 1199) WRONG_TURN.grant(p);
            if (source.is(DamageTypes.FALL) && log.get("last_flight") > 0 && now - log.get("last_flight") < 200)
                CRASH.grant(p);
        }
        if (source.getEntity() instanceof ServerPlayer p && target.getType().builtInRegistryHolder().is(RDEntityTypeTags.YOKAI)
                && JourneyLog.of(p).collect("subdued", BuiltInRegistries.ENTITY_TYPE.getKey(target.getType())) == 10)
            EXORCIST.grant(p);
        if (source.getEntity() instanceof BaseNPCLikeEntity npc && npc.getOwner() instanceof ServerPlayer owner
                && owner.distanceToSqr(target) <= 32 * 32) TEAMWORK.grant(owner);
        return EventResult.pass();
    }
}

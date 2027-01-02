package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.entity.Lunarian;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cc.thonly.reverie_dreams.entity.Lunarian.Profession.ARCHIVIST;
import static cc.thonly.reverie_dreams.entity.Lunarian.Profession.ASTRONOMER;
import static cc.thonly.reverie_dreams.entity.Lunarian.Profession.CITIZEN;
import static cc.thonly.reverie_dreams.entity.Lunarian.Profession.ENGINEER;
import static cc.thonly.reverie_dreams.entity.Lunarian.Profession.OFFICIAL;
import static cc.thonly.reverie_dreams.entity.Lunarian.Profession.PHYSICIAN;

/** Add the civic population to loaded V5 streets, including existing worlds. Never infer death from absence. */
public final class LunarPopulation extends SavedData {
    record Post(Lunarian.Profession job, int u, int y, int v) {
        BlockPos position(LunarCoast site) { return new BlockPos(site.worldX(u, v), y, site.worldZ(u, v)); }
    }

    static final List<Post> POSTS = List.of(
            new Post(CITIZEN, -331, -9, 1), new Post(CITIZEN, -194, -9, -75),
            new Post(CITIZEN, -135, 5, 7), new Post(CITIZEN, -103, 5, -9),
            new Post(CITIZEN, -56, 11, 10), new Post(CITIZEN, -38, 11, 128),
            new Post(CITIZEN, -20, 11, 117), new Post(CITIZEN, -22, 12, -58),
            new Post(CITIZEN, 197, 18, 123), new Post(CITIZEN, 197, 18, 151),
            new Post(CITIZEN, 207, 17, 86), new Post(CITIZEN, -106, 5, -57),
            new Post(ARCHIVIST, 24, 20, -106), new Post(ARCHIVIST, 42, 20, -108),
            new Post(ARCHIVIST, -102, 5, -17), new Post(ARCHIVIST, -7, 11, -17),
            new Post(PHYSICIAN, -39, 13, 70), new Post(PHYSICIAN, -46, 11, 16),
            new Post(PHYSICIAN, -17, 11, 140), new Post(PHYSICIAN, -18, 12, 152),
            new Post(ENGINEER, 37, 18, -153), new Post(ENGINEER, 19, 18, -140),
            new Post(ENGINEER, 90, 19, -125), new Post(ENGINEER, -191, -9, 43),
            new Post(ASTRONOMER, 78, 19, -115), new Post(ASTRONOMER, 152, 21, -121),
            new Post(ASTRONOMER, 231, 18, 0), new Post(ASTRONOMER, 184, 19, -118),
            new Post(OFFICIAL, 61, 17, 7), new Post(OFFICIAL, -146, 5, 4),
            new Post(OFFICIAL, 165, 23, 0), new Post(OFFICIAL, 211, 23, -4),
            new Post(OFFICIAL, 131, 17, -88), new Post(OFFICIAL, 125, 17, 86),
            new Post(OFFICIAL, 49, 17, -23), new Post(OFFICIAL, -146, 5, -4));

    static final long REPLACEMENT_DELAY = 24000;
    private static final long FILLED = Long.MAX_VALUE;
    static final Codec<LunarPopulation> CODEC = Codec.unboundedMap(Codec.STRING, Codec.LONG)
            .xmap(LunarPopulation::new, population -> Map.copyOf(population.slots));
    private static final SavedDataType<LunarPopulation> TYPE = new SavedDataType<>(
            Identifier.parse("reverie_dreams:lunar_population"), LunarPopulation::new, CODEC, DataFixTypes.LEVEL);

    // Keys are absolute posts, never list indices. A rabbit without a record is owned by chunk generation.
    private final Map<String, Long> slots = new LinkedHashMap<>();

    public LunarPopulation() {}
    private LunarPopulation(Map<String, Long> saved) { slots.putAll(saved); }

    boolean due(BlockPos pos, boolean rabbit, long now) {
        return slots.getOrDefault(key(pos, rabbit), rabbit ? FILLED : 0L) <= now;
    }

    private static String key(BlockPos pos, boolean rabbit) {
        return (rabbit ? "rabbit/" : "citizen/") + pos.asLong();
    }

    void set(BlockPos pos, boolean rabbit, long time) {
        slots.put(key(pos, rabbit), time);
        setDirty();
    }

    public static <T extends Mob & LunarResident> void vacated(T entity) {
        if (!(entity.level() instanceof ServerLevel level) || entity.post() == null
                || !(level.getChunkSource().getGenerator() instanceof MoonChunkGenerator moon)) return;
        var site = moon.lunarCoast();
        if (site == null || site.layoutVersion() != 5) return;
        var pos = entity.post();
        boolean rabbit = entity instanceof LunarRabbit;
        boolean assigned = rabbit ? LunarPlan.get().residents().stream().anyMatch(p ->
                p.y() == pos.getY() && site.worldX(p.u(), p.v()) == pos.getX() && site.worldZ(p.u(), p.v()) == pos.getZ())
                : POSTS.stream().anyMatch(p -> p.position(site).equals(pos));
        if (assigned) level.getDataStorage().computeIfAbsent(TYPE).set(pos, rabbit, level.getGameTime() + REPLACEMENT_DELAY);
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 40 != 0) return;
        var level = server.getLevel(RDBuiltinLevels.THE_MOON);
        if (level == null || level.players().isEmpty()
                || !(level.getChunkSource().getGenerator() instanceof MoonChunkGenerator moon)) return;
        var site = moon.lunarCoast();
        if (site == null || site.layoutVersion() != 5 ||
                level.players().stream().noneMatch(p -> site.near(p.getBlockX(), p.getBlockZ()))) return;
        level.getDataStorage().computeIfAbsent(TYPE).populate(level, site);
    }

    private void populate(ServerLevel level, LunarCoast site) {
        int budget = 6;
        for (int i = 0; i < POSTS.size(); i++) {
            var post = POSTS.get(i);
            var pos = post.position(site);
            if (!due(pos, false, level.getGameTime()) || !ready(level, pos)) continue;
            var citizen = RDEntityTypes.LUNARIAN.value().create(level, EntitySpawnReason.STRUCTURE);
            if (citizen == null) continue;
            citizen.station(post.job(), pos, i + (int) level.getSeed(), site.arrivalYaw() + 180);
            if (level.addFreshEntity(citizen)) set(pos, false, FILLED);
            if (--budget == 0) return;
        }
        if (slots.entrySet().stream().noneMatch(e -> e.getKey().startsWith("rabbit/") && e.getValue() <= level.getGameTime()))
            return;
        for (var post : LunarPlan.get().residents()) {
            var pos = new BlockPos(site.worldX(post.u(), post.v()), post.y(), site.worldZ(post.u(), post.v()));
            if (!due(pos, true, level.getGameTime()) || !ready(level, pos)) continue;
            var rabbit = RDEntityTypes.LUNAR_RABBIT.value().create(level, EntitySpawnReason.STRUCTURE);
            if (rabbit == null) continue;
            rabbit.station(post.duty(), pos, (site.turns() + post.turns()) * 90F);
            if (level.addFreshEntity(rabbit)) set(pos, true, FILLED);
            if (--budget == 0) return;
        }
    }

    private static boolean ready(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos) || !level.isPositionEntityTicking(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !level.getBlockState(pos.below()).isCollisionShapeFullBlock(level, pos.below())
                || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) return false;
        var area = new AABB(pos).expandTowards(0, 1, 0);
        return level.getEntitiesOfClass(Entity.class, area, e -> e.isAlive() && !e.isSpectator()).isEmpty();
    }
}

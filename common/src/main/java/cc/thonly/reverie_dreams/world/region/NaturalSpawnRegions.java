package cc.thonly.reverie_dreams.world.region;

import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarkKeys;
import cc.thonly.reverie_dreams.world.RDBuiltInGameRules;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.registry.tag.RDEntityTypeTags;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.architectury.platform.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Natural-spawn policy, independent of polygon geometry. Each server loads
 * config/reverie_dreams/regions.json once; edits take effect on explicit region reload or restart.
 * Missing configuration is copied from the generated data/reverie_dreams/regions.json;
 * older configurations receive new building defaults once, preserving custom regions.
 */
public final class NaturalSpawnRegions {
    public static final int VILLAGE_BUFFER = 32;
    private static final Identifier DEFAULTS = Identifier.parse("reverie_dreams:regions.json");
    private record Loaded(List<Region> regions, Set<String> buildings) {}

    private static final Map<MinecraftServer, Loaded> SERVERS = Collections.synchronizedMap(new WeakHashMap<>());
    public record Region(String id, Identifier dimension, Polygon2D polygon,
                         boolean vanillaMonstersOnly, int minY, int maxY, Optional<SpawnVolume> interior) {
        public Region(String id, Identifier dimension, Polygon2D polygon,
                      boolean vanillaMonstersOnly, int minY, int maxY) {
            this(id, dimension, polygon, vanillaMonstersOnly, minY, maxY, Optional.empty());
        }

        public boolean matches(Identifier level, BlockPos pos, Identifier entity, MobCategory category) {
            return dimension.equals(level) && pos.getY() >= minY && pos.getY() <= maxY
                    && (!vanillaMonstersOnly || category == MobCategory.MONSTER && entity.getNamespace().equals("minecraft"))
                    && polygon.contains(pos.getX(), pos.getZ())
                    && (interior.isEmpty() || interior.get().contains(pos, minY));
        }
    }

    private NaturalSpawnRegions() {}

    public static boolean denies(EntityType<?> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return false;
        if (type.builtInRegistryHolder().is(RDEntityTypeTags.NPC_ROLE)) return false;
        if (type.getCategory() != MobCategory.MONSTER && !type.builtInRegistryHolder().is(RDEntityTypeTags.YOKAI) && !type.builtInRegistryHolder().is(RDEntityTypeTags.YOUSEI)) return false;
        var serverLevel = level.getLevel();
        if (reason == EntitySpawnReason.NATURAL && type.getCategory() == MobCategory.MONSTER
                && underShiningNeedleCastle(serverLevel, pos)) return true;
        var loaded = SERVERS.computeIfAbsent(serverLevel.getServer(), NaturalSpawnRegions::load);
        var dimension = serverLevel.dimension().identifier();
        var entity = type.builtInRegistryHolder().key().identifier();
        for (var region : loaded.regions()) {
            if (region.matches(dimension, pos, entity, type.getCategory())
                    && (!loaded.buildings().contains(region.id())
                    || serverLevel.getGameRules().get(RDBuiltInGameRules.PROTECT_GENSOKYO_BUILDINGS.value()))) return true;
        }
        return false;
    }

    private static boolean underShiningNeedleCastle(ServerLevel level, BlockPos pos) {
        if (!GensokyoWorlds.isGensokyo(level)
                || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)
                || !generator.mapId().equals(GensokyoChunkGenerator.DEFAULT_MAP)) return false;
        int x = pos.getX(), z = pos.getZ();
        var castle = generator.authoredStructures(level)
                .boundsInColumn(GensokyoLandmarkKeys.SHINING_NEEDLE_CASTLE.identifier(), x, z);
        if (castle.isEmpty()) return false;
        var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (chunk == null) return false;
        // Empty columns in the template and transparent roofs must still admit ordinary night spawns.
        int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
        return castleShadowSurface(castle.get(), generator.mapData().heightAt(x, z), pos.getY(), top)
                && level.getBrightness(LightLayer.SKY, pos) < 15;
    }

    static boolean castleShadowSurface(BoundingBox castle, int ground, int feet, int top) {
        // Feet stand one block above authored ground, allowing up to two extra blocks of surface cover.
        return feet > ground && feet <= ground + 3 && feet < castle.minY()
                && top >= castle.minY() && top <= castle.maxY();
    }

    public static boolean contains(List<Region> regions, Identifier dimension, double x, double z) {
        for (int i=0; i<regions.size(); i++) {
            var region = regions.get(i);
            if (region.dimension.equals(dimension) && region.polygon.contains(x,z)) return true;
        }
        return false;
    }

    /** Keep one tenth of otherwise valid vanilla hostile natural spawns below authored terrain. */
    public static boolean thinsUnderground(EntityType<?> type, ServerLevelAccessor level,
                                          EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        var dimension = GensokyoWorlds.isGensokyo(level.getLevel())
                ? RDBuiltinLevels.GENSOKYO.identifier() : level.getLevel().dimension().identifier();
        if (!undergroundCandidate(dimension,
                type.builtInRegistryHolder().key().identifier(), type.getCategory(), reason)) return false;
        if (!(level.getLevel().getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)) return false;
        var map = generator.mapData();
        return map.contains(pos.getX(), pos.getZ()) && pos.getY() < map.heightAt(pos.getX(), pos.getZ())
                && random.nextInt(10) != 0;
    }

    static boolean undergroundCandidate(Identifier dimension, Identifier entity, MobCategory category, EntitySpawnReason reason) {
        return dimension.equals(Identifier.parse("reverie_dreams:gensokyo"))
                && entity.getNamespace().equals("minecraft") && category == MobCategory.MONSTER
                && (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION);
    }

    public static List<Region> parse(JsonObject root) {
        return SpawnRegionConfig.CODEC.parse(JsonOps.INSTANCE, root).getOrThrow(IllegalArgumentException::new).compile();
    }

    /** Upgrade old installations once, without replacing user-authored regions or overrides. */
    static boolean upgradeDefaults(JsonObject config, JsonObject defaults) {
        int revision = config.has("default_revision") ? config.get("default_revision").getAsInt() : 0;
        if (revision >= SpawnRegionConfig.CURRENT_REVISION) return false;
        var regions = config.getAsJsonArray("regions");
        Set<String> existing = new HashSet<>();
        for (var value : regions) existing.add(value.getAsJsonObject().get("id").getAsString());
        for (var value : heightsIn(defaults, coordinateSea(config)).getAsJsonArray("regions")) {
            String id = value.getAsJsonObject().get("id").getAsString();
            // Preserve removals of earlier defaults, as well as same-id overrides.
            if (id.equals("human_village") || (revision >= 1 && id.equals("three_fairies_new_house"))) continue;
            if (existing.add(id)) regions.add(value);
        }
        config.addProperty("default_revision", SpawnRegionConfig.CURRENT_REVISION);
        return true;
    }

    private static int coordinateSea(JsonObject root) {
        return root.has("gensokyo_sea_level") ? root.get("gensokyo_sea_level").getAsInt() : 1024;
    }

    /** Keep persisted custom coordinates intact; translate finite Gensokyo bands only in memory. */
    static JsonObject heightsIn(JsonObject source, int targetSea) {
        var result=source.deepCopy();int delta=Math.subtractExact(targetSea,coordinateSea(source));
        for(var value:result.getAsJsonArray("regions")) {
            var region=value.getAsJsonObject();
            if(!region.get("dimension").getAsString().equals("reverie_dreams:gensokyo"))continue;
            for(String field:new String[]{"min_y","max_y"})if(region.has(field)) {
                int y=region.get(field).getAsInt();
                if(y!=Integer.MIN_VALUE&&y!=Integer.MAX_VALUE)region.addProperty(field,Math.addExact(y,delta));
            }
        }
        result.addProperty("gensokyo_sea_level",targetSea);return result;
    }

    public static int count(MinecraftServer server) {
        return SERVERS.computeIfAbsent(server, NaturalSpawnRegions::load).regions().size();
    }

    public static void reload(MinecraftServer server) {
        Loaded replacement = load(server);
        SERVERS.put(server, replacement);
    }

    private static Loaded load(MinecraftServer server) {
        Path file = Platform.getConfigFolder().resolve("reverie_dreams/regions.json");
        Path legacy = Platform.getConfigFolder().resolve("reverie_dreams-regions.json");
        Path source = Files.notExists(file) && Files.exists(legacy) ? legacy : file;
        try {
            JsonObject defaults;
            try (var input = server.getResourceManager().getResourceOrThrow(DEFAULTS).open()) {
                defaults = JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            }
            JsonObject config;
            boolean fresh = Files.notExists(source);
            if (fresh) config = defaults.deepCopy();
            else try (var reader = Files.newBufferedReader(source, StandardCharsets.UTF_8)) {
                config = JsonParser.parseReader(reader).getAsJsonObject();
            }
            parse(config);
            boolean upgraded = upgradeDefaults(config, defaults);
            var result = parse(heightsIn(config, coordinateSea(defaults)));
            if (fresh || upgraded || !source.equals(file)) {
                Files.createDirectories(file.getParent());
                Path pending = Files.createTempFile(file.getParent(), "reverie-regions-", ".tmp");
                try {
                    Files.writeString(pending, new GsonBuilder().setPrettyPrinting().create().toJson(config), StandardCharsets.UTF_8);
                    Files.move(pending, file, StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(pending);
                }
            }
            // Map IDs in authored config follow the active world without rewriting user configuration.
            var dimension = GensokyoWorlds.levelKey(server).identifier();
            var buildings = new HashSet<String>();
            for (var value : defaults.getAsJsonArray("regions")) {
                String id = value.getAsJsonObject().get("id").getAsString();
                if (!id.equals("human_village") && !id.equals("three_fairies_new_house")) buildings.add(id);
            }
            var active = result.stream().map(region -> region.dimension().equals(RDBuiltinLevels.GENSOKYO.identifier())
                    ? new Region(region.id(), dimension, region.polygon(), region.vanillaMonstersOnly(), region.minY(), region.maxY(), region.interior()) : region).toList();
            return new Loaded(active, Set.copyOf(buildings));
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Could not load natural spawn regions: "+file,e);
        }
    }
}

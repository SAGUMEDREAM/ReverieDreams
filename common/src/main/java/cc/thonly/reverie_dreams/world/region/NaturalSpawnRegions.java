package cc.thonly.reverie_dreams.world.region;

import cc.thonly.reverie_dreams.registry.tag.RDEntityTypeTags;
import com.google.gson.*;
import dev.architectury.platform.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ServerLevelAccessor;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.util.RandomSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Natural-spawn policy, independent of polygon geometry. Each server loads
 * config/reverie_dreams-regions.json once; edits take effect after a server restart.
 * Missing configuration is copied from the generated data/reverie_dreams/regions.json;
 * older configurations receive the treehouse default once, preserving custom regions.
 */
public final class NaturalSpawnRegions {
    public static final int VILLAGE_BUFFER = 32;
    private static final Identifier DEFAULTS = Identifier.parse("reverie_dreams:regions.json");
    private static final Map<MinecraftServer, List<Region>> SERVERS = Collections.synchronizedMap(new WeakHashMap<>());
    public record Region(String id, Identifier dimension, Polygon2D polygon,
                         boolean vanillaMonstersOnly, int minY, int maxY) {
        public boolean matches(Identifier level, BlockPos pos, Identifier entity, MobCategory category) {
            return dimension.equals(level) && pos.getY() >= minY && pos.getY() <= maxY
                    && (!vanillaMonstersOnly || category == MobCategory.MONSTER && entity.getNamespace().equals("minecraft"))
                    && polygon.contains(pos.getX(), pos.getZ());
        }
    }

    private NaturalSpawnRegions() {}

    public static boolean denies(EntityType<?> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return false;
        if (type.builtInRegistryHolder().is(RDEntityTypeTags.NPC_ROLE)) return false;
        if (type.getCategory() != MobCategory.MONSTER && !type.builtInRegistryHolder().is(RDEntityTypeTags.YOKAI) && !type.builtInRegistryHolder().is(RDEntityTypeTags.YOUSEI)) return false;
        var serverLevel = level.getLevel();
        var regions = SERVERS.computeIfAbsent(serverLevel.getServer(), NaturalSpawnRegions::load);
        for (var region : regions)
            if (region.matches(serverLevel.dimension().identifier(), pos,
                    type.builtInRegistryHolder().key().identifier(), type.getCategory())) return true;
        return false;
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
        if (!undergroundCandidate(level.getLevel().dimension().identifier(),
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
        var result = new ArrayList<Region>();var ids = new HashSet<String>();
        for (var value : root.getAsJsonArray("regions")) {
            var region = value.getAsJsonObject();String id = region.get("id").getAsString();
            if (!ids.add(id)) throw new IllegalArgumentException("Duplicate region id: "+id);
            var vertices = region.getAsJsonArray("vertices");double[] xs = new double[vertices.size()], zs = new double[vertices.size()];
            for (int i=0; i<xs.length; i++) {
                var p = vertices.get(i).getAsJsonArray();
                if (p.size()!=2) throw new IllegalArgumentException("Region vertex must contain X/Z: "+id);
                xs[i]=p.get(0).getAsDouble();zs[i]=p.get(1).getAsDouble();
            }
            int minY = region.has("min_y") ? region.get("min_y").getAsInt() : Integer.MIN_VALUE;
            int maxY = region.has("max_y") ? region.get("max_y").getAsInt() : Integer.MAX_VALUE;
            if (minY > maxY) throw new IllegalArgumentException("Inverted region height range: " + id);
            result.add(new Region(id, Identifier.parse(region.get("dimension").getAsString()),
                    new Polygon2D(xs,zs,region.has("buffer") ? region.get("buffer").getAsDouble() : 0),
                    region.has("vanilla_monsters_only") && region.get("vanilla_monsters_only").getAsBoolean(), minY, maxY));
        }
        return List.copyOf(result);
    }

    /** Upgrade old installations once, without replacing user-authored regions or overrides. */
    static boolean upgradeDefaults(JsonObject config, JsonObject defaults) {
        if (config.has("default_revision") && config.get("default_revision").getAsInt() >= 1) return false;
        var regions = config.getAsJsonArray("regions");
        boolean exists = false;
        for (var value : regions)
            if (value.getAsJsonObject().get("id").getAsString().equals("three_fairies_new_house")) exists = true;
        if (!exists) {
            for (var value : defaults.getAsJsonArray("regions"))
                if (value.getAsJsonObject().get("id").getAsString().equals("three_fairies_new_house")) {
                    var source = defaults.deepCopy();
                    source.add("regions", new JsonArray());source.getAsJsonArray("regions").add(value.deepCopy());
                    regions.add(heightsIn(source, coordinateSea(config)).getAsJsonArray("regions").get(0));
                    exists = true;
                    break;
                }
            if (!exists) throw new IllegalArgumentException("Missing default treehouse spawn region");
        }
        config.addProperty("default_revision", 1);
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

    private static List<Region> load(MinecraftServer server) {
        Path file = Platform.getConfigFolder().resolve("reverie_dreams-regions.json");
        try {
            JsonObject defaults;
            try (var input = server.getResourceManager().getResourceOrThrow(DEFAULTS).open()) {
                defaults = JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            }
            JsonObject config;
            boolean fresh = !Files.exists(file);
            if (fresh) config = defaults.deepCopy();
            else try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                config = JsonParser.parseReader(reader).getAsJsonObject();
            }
            parse(config);
            boolean upgraded = upgradeDefaults(config, defaults);
            var result = parse(heightsIn(config, coordinateSea(defaults)));
            if (fresh || upgraded) {
                Files.createDirectories(file.getParent());
                Path pending = Files.createTempFile(file.getParent(), "reverie-regions-", ".tmp");
                try {
                    Files.writeString(pending, new GsonBuilder().setPrettyPrinting().create().toJson(config), StandardCharsets.UTF_8);
                    Files.move(pending, file, java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(pending);
                }
            }
            return result;
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Could not load natural spawn regions: "+file,e);
        }
    }
}

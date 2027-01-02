package cc.thonly.reverie_dreams.config;

import cc.thonly.reverie_dreams.ReverieDreamsConfiguration;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.serializer.ConfigSerializer;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** AutoConfig adapter. Decode and validate a private candidate before publishing it. */
public final class ConfigFiles implements ConfigSerializer<ReverieDreamsConfiguration> {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String MAIN = "reverie_dreams.json";
    private static final Set<String> NPC = Set.of(
            "npcWorkRange", "npcWorkVerticalRange", "npcWorkUnloadThreshold",
            "chestSortReserveFood", "chestSortReserveTools", "chestSortCategoryTags",
            "npcBreedMaxAnimals", "npcBreedFoodReserve", "npcHoneyProduct",
            "npcHoneyRequireSmoke", "npcMusicPlaylist", "npcMusicLoop",
            "npcMusicVolume", "npcMusicRange", "npcCombatPatrol",
            "npcCombatTargetPriority", "maxCustomerTickTime", "maxCustomerCooldownTickTime");
    private static final Set<String> COMPAT = Set.of(
            "enableVanillaWoolAliases", "enableVanillaPoplarAliases", "enableVanillaSulfurAliases",
            "enableDanmakuGlow");
    private static final Set<String> STARTUP = Set.of(
            "enableGensokyoChunkZstd", "gensokyoChunkZstdLevel", "enableGensokyoFarLands", "gensokyoFarLandsStart");
    private static final Set<String> LEGACY = Set.of(
            "enableTimeStoppingMultiplayer", "maxUpgradedHealthValue", "maxNpcUpgradedHealthValue",
            "enableYouseiSpawn", "enableGensokyoNpcs", "enableGhostSpawn",
            "enableAquaticSpawn", "enableManualCustomerMode", "npcWorkAutoLogistics",
            "chestSortClaimEmptyChests", "npcCustomerResetTimerPerOrder");

    public enum Scope { ALL, AI, NPC, REGIONS }

    // Error messages may be sent to operators. Never include user input or parser exceptions.
    public static final class Invalid extends RuntimeException {
        Invalid(String field) { super(field); }
    }

    private final Path root;
    private boolean writable;
    private boolean badAI;
    private boolean pendingRestart;

    // The local settings screen edits the next launch, never the running generator.
    public record FarLands(boolean enabled, int start) {
        static FarLands of(ReverieDreamsConfiguration config) {
            return new FarLands(config.enableGensokyoFarLands, config.gensokyoFarLandsStart);
        }
    }
    private FarLands configuredFarLands = FarLands.of(new ReverieDreamsConfiguration());
    private FarLands editedFarLands;

    public synchronized FarLands configuredFarLands() {
        return configuredFarLands;
    }

    public synchronized void editFarLands(FarLands settings) {
        if (settings.start() < 1 || settings.start() > 29_999_983) throw new Invalid("gensokyoFarLandsStart");
        editedFarLands = settings.equals(configuredFarLands) ? null : settings;
    }

    public ConfigFiles(Path root) { this.root = root; }
    public boolean pendingRestart() { return pendingRestart; }
    public boolean badAI() { return badAI; }

    private Path file(String name) {
        return name.equals(MAIN) ? root.resolve(name) : root.resolve("reverie_dreams").resolve(name);
    }

    private JsonObject read(String name, boolean optional) {
        Path path = file(name);
        if (optional && Files.notExists(path)) return new JsonObject();
        try (var reader = Files.newBufferedReader(path)) {
            var doc = JsonParser.parseReader(reader).getAsJsonObject();
            if (doc.has("configVersion")) {
                int v = doc.get("configVersion").getAsBigDecimal().intValueExact();
                if (v < 1 || v > (name.equals(MAIN) ? 2 : 1)) throw new Invalid(name + "/configVersion");
            }
            return doc;
        } catch (Invalid e) { throw e; }
        catch (IOException | RuntimeException e) { throw new Invalid(name); }
    }

    static void copy(JsonElement value, JsonObject target, String key, String field) {
        var sample = target.get(key);
        try {
            if (sample == null || sample.isJsonNull()) {
                if (!value.isJsonNull() && !value.getAsJsonPrimitive().isBoolean()) throw new Invalid(field);
            } else if (sample.isJsonArray()) {
                for (var entry : value.getAsJsonArray())
                    if (!entry.getAsJsonPrimitive().isString()) throw new Invalid(field);
            } else {
                var expected = sample.getAsJsonPrimitive();
                var actual = value.getAsJsonPrimitive();
                if (expected.isBoolean() != actual.isBoolean() || expected.isString() != actual.isString())
                    throw new Invalid(field);
                if (expected.isNumber() && !key.equals("temperature")) actual.getAsBigDecimal().intValueExact();
            }
            target.add(key, value);
        } catch (RuntimeException e) { throw new Invalid(field); }
    }

    private void group(String name, Set<String> keys, JsonObject original, JsonObject flat, boolean startup) {
        var doc = startup && Files.notExists(file(name)) ? original : read(name, false);
        for (String key : keys) if (doc.has(key)) copy(doc.get(key), flat, key, name + "/" + key);
    }

    @Override public ReverieDreamsConfiguration createDefault() { return new ReverieDreamsConfiguration(); }

    @Override public synchronized ReverieDreamsConfiguration deserialize() throws SerializationException {
        writable = false;
        badAI = false;
        try {
            var result = candidate(Scope.ALL, null);
            writable = true;
            return result;
        } catch (Invalid e) { throw new SerializationException(e); }
        catch (RuntimeException e) { throw new SerializationException(new Invalid(MAIN)); }
    }

    public synchronized ReverieDreamsConfiguration candidate(Scope scope, ReverieDreamsConfiguration active) {
        boolean startup = active == null;
        boolean all = scope == Scope.ALL;
        JsonObject flat = JSON.toJsonTree(createDefault()).getAsJsonObject();
        JsonObject current = startup ? new JsonObject() : JSON.toJsonTree(active).getAsJsonObject();
        if (!all) current.entrySet().forEach(e -> flat.add(e.getKey(), e.getValue()));
        JsonObject original = all ? read(MAIN, startup) : new JsonObject();
        boolean restart = pendingRestart;
        FarLands nextFarLands = configuredFarLands;
        if (all) {
            if (original.has("legacyGameplay") && !original.get("legacyGameplay").isJsonObject())
                throw new Invalid(MAIN + "/legacyGameplay");
            for (String key : Set.copyOf(flat.keySet())) {
                if (NPC.contains(key) || COMPAT.contains(key) || AIConfig.PATHS.containsKey(key)) continue;
                var source = LEGACY.contains(key) && original.has("legacyGameplay")
                        ? original.getAsJsonObject("legacyGameplay") : original;
                if (source.has(key)) copy(source.get(key), flat, key, MAIN + "/" + key);
            }
            flat.addProperty("configVersion", 2);
            group("compatibility.json", COMPAT, original, flat, startup);
            checkRange(flat, "gensokyoFarLandsStart", 1, 29_999_983);
            nextFarLands = new FarLands(flat.get("enableGensokyoFarLands").getAsBoolean(),
                    flat.get("gensokyoFarLandsStart").getAsInt());
            if (!startup) {
                restart = false;
                for (var keys : List.of(STARTUP, COMPAT)) for (var key : keys) {
                    restart |= !Objects.equals(flat.get(key), current.get(key));
                    if (current.has(key)) flat.add(key, current.get(key));
                    else flat.remove(key);
                }
            }
        }
        if (all) {
            checkRange(flat, "aquaticLocalPopulationLimit", 0, 16);
            checkRange(flat, "gensokyoChunkZstdLevel", 1, 19);
        }
        if (all || scope == Scope.NPC) {
            if (!all) reset(flat, NPC);
            group("npc.json", NPC, original, flat, startup);
        }
        if (all || scope == Scope.AI) {
            reset(flat, AIConfig.PATHS.keySet());
            try {
                if (startup && Files.notExists(file("ai.json"))) {
                    for (String key : AIConfig.PATHS.keySet()) if (original.has(key))
                        copy(original.get(key), flat, key, MAIN + "/" + key);
                } else AIConfig.read(read("ai.json", false), flat);
                AIConfig.validate(JSON.fromJson(flat, ReverieDreamsConfiguration.class));
            } catch (RuntimeException e) {
                String problem = e instanceof Invalid ? e.getMessage() : "ai.json";
                if (!startup) throw new Invalid(problem);
                reset(flat, AIConfig.PATHS.keySet());
                badAI = true;
                LoggerFactory.getLogger(ConfigFiles.class).warn("AI disabled. Check {}", problem);
            }
        }
        var result = JSON.fromJson(flat, ReverieDreamsConfiguration.class);
        try { result.validatePostLoad(); }
        catch (ConfigData.ValidationException e) { throw new Invalid(e.getMessage()); }
        configuredFarLands = nextFarLands;
        pendingRestart = restart;
        return result;
    }

    public void reloaded(Scope scope) {
        if (scope == Scope.AI || scope == Scope.ALL) badAI = false;
    }

    private static void checkRange(JsonObject flat, String key, int min, int max) {
        int value = flat.get(key).getAsInt();
        if (value < min || value > max) throw new Invalid(key);
    }

    private void reset(JsonObject flat, Set<String> keys) {
        JsonObject defaults = JSON.toJsonTree(createDefault()).getAsJsonObject();
        for (String key : keys) flat.add(key, defaults.get(key));
    }

    private void save(String name, JsonObject doc) throws IOException {
        Path path = file(name);
        Files.createDirectories(path.getParent());
        Path tmp = Files.createTempFile(path.getParent(), name, ".tmp");
        try {
            Files.writeString(tmp, JSON.toJson(doc));
            Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
    }

    @Override public synchronized void serialize(ReverieDreamsConfiguration value) throws SerializationException {
        var terrain = editedFarLands;
        editedFarLands = null;
        if (!writable) return;
        try {
            var main = read(MAIN, true);
            var flat = JSON.toJsonTree(value).getAsJsonObject();
            var npc = read("npc.json", true);
            npc.addProperty("configVersion", 1);
            var compat = read("compatibility.json", true);
            compat.addProperty("configVersion", 1);
            var legacy = main.has("legacyGameplay") ? main.getAsJsonObject("legacyGameplay") : new JsonObject();
            for (String key : LEGACY) if (main.has(key)) legacy.add(key, main.remove(key));
            if (!legacy.isEmpty()) main.add("legacyGameplay", legacy);
            for (String key : COMPAT) if (main.has(key)) {
                if (!compat.has(key)) compat.add(key, main.get(key));
                main.remove(key);
            }
            for (var entry : flat.entrySet()) {
                String key = entry.getKey();
                if (NPC.contains(key)) {
                    npc.add(key, entry.getValue());
                    main.remove(key);
                } else if (AIConfig.PATHS.containsKey(key)) {
                    if (!badAI) main.remove(key);
                } else if (!LEGACY.contains(key) && !COMPAT.contains(key)
                        && !(STARTUP.contains(key) && main.has(key))) main.add(key, entry.getValue());
            }
            if (!badAI && Files.notExists(file("ai.json"))) save("ai.json", AIConfig.export(flat));
            if (Files.notExists(file("compatibility.json"))) {
                if (!compat.has("enableDanmakuGlow")) compat.addProperty("enableDanmakuGlow", value.enableDanmakuGlow);
                save("compatibility.json", compat);
            }
            save("npc.json", npc);
            if (terrain != null) {
                main.addProperty("enableGensokyoFarLands", terrain.enabled());
                main.addProperty("gensokyoFarLandsStart", terrain.start());
            }
            save(MAIN, main);
            if (terrain != null) configuredFarLands = terrain;
        } catch (IOException | RuntimeException e) {
            throw new SerializationException(new Invalid("reverie_dreams"));
        }
    }
}

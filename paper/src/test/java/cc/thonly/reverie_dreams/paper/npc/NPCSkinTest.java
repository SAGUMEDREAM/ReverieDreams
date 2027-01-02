package cc.thonly.reverie_dreams.paper.npc;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NPCSkinTest {
    private static final String SLIM = "slim";
    private static final NPCOutfit OUTFIT = new NPCOutfit("reverie_dreams:motoori_kosuzu_variant_no_apron", SLIM,
            "skin_variant.reverie_dreams.no_apron", "无围裙");
    private static final String URL = "https://textures.minecraft.net/texture/" + "a".repeat(64);

    private static JsonObject data(String url, boolean slim) {
        JsonObject property = new JsonObject();
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\""
                + (slim ? ",\"metadata\":{\"model\":\"slim\"}" : "") + "}}}";
        property.addProperty("value", Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8)));
        property.addProperty("signature", Base64.getEncoder().encodeToString("synthetic".getBytes(StandardCharsets.UTF_8)));
        return property;
    }

    private static MineSkinClient.Reply success() {
        return new MineSkinClient.Reply(200, 0, "{\"success\":true,\"skin\":{\"texture\":{\"data\":"
                + data(URL, true) + "}}}");
    }

    @Test void allBoundImagesMatchTheOriginalRuntimeAndDigestManifest() throws Exception {
        var packed = new PackedSkins();
        var expected = new HashMap<String, String>();
        var manifest = Path.of(System.getProperty("mod.sourceDirectory"), "test/resources/pak-skins.sha256");
        for (var line : Files.readAllLines(manifest)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            var columns = line.strip().split("\\s+");
            assertNull(expected.put("reverie_dreams:" + columns[0], columns[1]));
        }
        assertEquals(280, expected.size());
        assertEquals(expected.keySet(), packed.ids());
        var choices = new HashMap<String, String>();
        try (var input = getClass().getResourceAsStream("/migration/npc-domain.json")) {
            var roles = JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(input), StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("roles");
            int sets = 0;
            for (var role : roles.entrySet()) {
                var source = role.getValue().getAsJsonObject();
                var skin = source.getAsJsonObject("skin");
                assertNull(choices.put(skin.get("id").getAsString(), skin.getAsJsonObject("sourceConfig").get("type").getAsString()));
                if (source.has("outfits")) {
                    sets++;
                    for (var row : source.getAsJsonArray("outfits")) {
                        var alt = row.getAsJsonObject();
                        assertNull(choices.put(alt.get("id").getAsString(), alt.get("model").getAsString()));
                    }
                }
            }
            assertEquals(195, roles.size());
            assertEquals(36, sets);
        }
        assertEquals(expected.keySet(), choices.keySet());
        var keys = new HashSet<SkinCache.Key>();
        for (var row : choices.entrySet()) {
            var option = new NPCOutfit(row.getKey(), row.getValue(), "label", "name");
            byte[] png = packed.read(option);
            try {
                var key = SkinCache.Key.from(png, option.variant());
                assertEquals(expected.get(option.id()), key.hash(), option.id());
                assertTrue(keys.add(key));
            } finally { Arrays.fill(png, (byte) 0); }
        }
    }

    @Test void cacheIsSealedAndBoundToImageAndModel(@TempDir Path directory) throws Exception {
        var cache = new SkinCache(directory, new PackedSkins().runtime());
        var key = SkinCache.Key.from(new byte[]{1, 2}, SLIM);
        var property = SkinTexture.parse(data(URL, true), SLIM);
        assertNull(cache.load(key));
        cache.save(key, property);
        assertEquals(property, cache.load(key));
        var path = directory.resolve(key.fileName() + ".pak");
        byte[] original = Files.readAllBytes(path);
        var raw = new String(original, StandardCharsets.ISO_8859_1);
        assertFalse(raw.contains(property.value()) || raw.contains(property.signature()) || raw.contains(URL));
        for (var other : List.of(SkinCache.Key.from(new byte[]{3}, SLIM), new SkinCache.Key(key.hash(), "classic"))) {
            assertNull(cache.load(other));
            Files.copy(path, directory.resolve(other.fileName() + ".pak"));
            assertThrows(IOException.class, () -> cache.load(other));
        }
        original[original.length - 1] ^= 1;
        Files.write(path, original);
        assertThrows(IOException.class, () -> cache.load(key));
        cache.save(key, property);
        assertEquals(property, cache.load(key));
        try (var files = Files.list(directory)) { assertTrue(files.allMatch(file -> file.toString().endsWith(".pak"))); }
    }

    @Test void validationRejectsMissingSignatureNonMojangAndWrongModel() throws Exception {
        assertEquals("classic", new NPCOutfit("reverie_dreams:test", "wide", "k", "n").variant());
        assertNotNull(SkinTexture.parse(data(URL, false), "classic"));
        assertThrows(IOException.class, () -> SkinTexture.parse(data(URL, false), SLIM));
        assertThrows(IOException.class, () -> SkinTexture.parse(data(URL.replace(".net", ".net.example.org"), true), SLIM));
        var missing = data(URL, true);
        missing.remove("signature");
        assertThrows(IOException.class, () -> SkinTexture.parse(missing, SLIM));
        assertThrows(IllegalArgumentException.class, () -> new NPCOutfit("reverie_dreams:../x", SLIM, "k", "n"));
        assertThrows(IllegalArgumentException.class, () -> SkinResolver.Mode.parse("public"));
    }

    private static String body(HttpRequest request) throws IOException {
        var subscriber = HttpResponse.BodySubscribers.ofString(StandardCharsets.ISO_8859_1);
        request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<>() {
            public void onSubscribe(Flow.Subscription subscription) { subscriber.onSubscribe(subscription); }
            public void onNext(ByteBuffer part) { subscriber.onNext(List.of(part)); }
            public void onComplete() { subscriber.onComplete(); }
            public void onError(Throwable failure) { subscriber.onError(failure); }
        });
        return subscriber.getBody().toCompletableFuture().join();
    }

    @Test void queueUsesAnonymousUnlistedMultipartAndOnlyPollsSameOrigin() throws Exception {
        var calls = new AtomicInteger();
        try (var client = new MineSkinClient(request -> {
            assertEquals("api.mineskin.org", request.uri().getHost());
            assertEquals("https", request.uri().getScheme());
            assertTrue(request.headers().firstValue("Authorization").isEmpty());
            if (calls.incrementAndGet() == 1) {
                assertEquals("POST", request.method());
                assertEquals("/v2/queue", request.uri().getPath());
                String raw = body(request);
                assertTrue(raw.contains("name=\"visibility\"\r\n\r\nunlisted\r\n"));
                assertTrue(raw.contains("name=\"variant\"\r\n\r\nslim\r\n"));
                assertTrue(raw.contains("name=\"file\"; filename=\"skin.png\"\r\nContent-Type: image/png\r\n\r\nfixture"));
                return new MineSkinClient.Reply(202, 0,
                        "{\"success\":true,\"job\":{\"id\":\"unit-test_1\",\"status\":\"waiting\"}}");
            }
            assertEquals("GET", request.method());
            assertEquals("/v2/queue/unit-test_1", request.uri().getPath());
            return success();
        })) {
            assertEquals(SkinTexture.parse(data(URL, true), SLIM),
                    client.sign("fixture".getBytes(StandardCharsets.UTF_8), SLIM));
            assertEquals(2, calls.get());
        }
    }

    @Test void badJobsDoNotRedirectAndServiceLimitsBlockNewSubmissions() {
        var attempts = new AtomicInteger();
        try (var client = new MineSkinClient(request -> {
            attempts.incrementAndGet();
            return new MineSkinClient.Reply(202, 0, "{\"job\":{\"id\":\"../evil\",\"status\":\"pending\"}}");
        })) {
            assertThrows(IOException.class, () -> client.sign(new byte[]{1}, SLIM));
            assertEquals(1, attempts.get());
        }
        try (var client = new MineSkinClient(request -> {
            attempts.incrementAndGet();
            return new MineSkinClient.Reply(429, 65,
                    "{\"rateLimit\":{\"next\":{\"relative\":91000}},\"error\":\"test-secret\"}");
        })) {
            var failure = assertThrows(IOException.class, () -> client.sign(new byte[]{1}, SLIM));
            assertFalse(failure.getMessage().contains("test-secret"));
            assertTrue(client.delayMillis() > 85000);
            assertThrows(IOException.class, () -> client.sign(new byte[]{1}, SLIM));
            assertEquals(2, attempts.get());
        }
    }

    private static void until(BooleanSupplier complete) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (!complete.getAsBoolean() && System.nanoTime() < deadline) Thread.sleep(10);
        assertTrue(complete.getAsBoolean(), "Timed out waiting for skin worker");
    }

    @Test void coalescesVisibleRequestsAndReusesCacheAfterRestart(@TempDir Path directory) throws Exception {
        var sends = new AtomicInteger();
        var warnings = new CopyOnWriteArrayList<String>();
        var gate = new CountDownLatch(1);
        var client = new MineSkinClient(request -> {
            sends.incrementAndGet();
            if (!gate.await(5, TimeUnit.SECONDS)) throw new IOException();
            return success();
        });
        try (var resolver = new SkinResolver(SkinResolver.Mode.ON_DEMAND, directory, client, t -> true, warnings::add)) {
            resolver.track(Set.of());
            assertEquals(0, sends.get());
            resolver.track(Set.of(OUTFIT));
            until(() -> sends.get() > 0);
            var departed = new NPCOutfit("reverie_dreams:aki_minoriko", SLIM, "k", "n");
            for (int n = 0; n < 30; n++) resolver.track(Set.of(OUTFIT, departed));
            resolver.track(Set.of(OUTFIT));
            gate.countDown();
            until(() -> resolver.find(OUTFIT) != null && resolver.status().contains("pending=0"));
            assertEquals(1, sends.get());
            assertNull(resolver.find(departed));
        }
        var offline = new MineSkinClient(request -> { sends.incrementAndGet(); throw new IOException(); });
        try (var resolver = new SkinResolver(SkinResolver.Mode.CACHE_ONLY, directory, offline, t -> true, warnings::add)) {
            resolver.track(Set.of(OUTFIT));
            until(() -> resolver.find(OUTFIT) != null);
            assertTrue(resolver.status().contains("cacheHits=1"));
            assertEquals(1, sends.get());
        }
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    @Test void invalidSignaturesNeverReachMemoryOrDisk(@TempDir Path directory) throws Exception {
        var warnings = new CopyOnWriteArrayList<String>();
        var client = new MineSkinClient(request -> success());
        try (var resolver = new SkinResolver(SkinResolver.Mode.ON_DEMAND, directory, client, t -> false, warnings::add)) {
            resolver.track(Set.of(OUTFIT));
            until(() -> resolver.status().contains("failures=1") && resolver.status().contains("pending=0"));
            resolver.track(Set.of(OUTFIT));
            assertTrue(resolver.status().contains("pending=0"));
            assertNull(resolver.find(OUTFIT));
            try (var files = Files.list(directory)) { assertEquals(0, files.count()); }
            assertEquals(1, warnings.size());
            assertTrue(warnings.getFirst().contains("signature verification"));
        }
    }

    private static Path declare(Path root, String file, String skin, String fields) throws IOException {
        var config = root.resolve("data/example/custom_skin_config/nested/" + file + ".json");
        Files.createDirectories(config.getParent());
        Files.writeString(config, "{\"id\":\"" + skin + "\"" + fields + "}");
        if (!NPCOutfit.validId(skin)) return null;
        String[] parts = skin.split(":");
        var image = root.resolve("assets/" + parts[0] + "/textures/entity/player/skin/" + parts[1] + ".png");
        Files.createDirectories(image.getParent());
        if (!Files.exists(image)) Files.copy(Path.of(System.getProperty("mod.sourceDirectory"),
                "main/resources/assets/reverie_dreams/textures/entity/player/skin/test/test_custom_skin.png"), image);
        return image;
    }

    @Test void privateRegistryRejectsCollisionsBadIdsAndMismatchedFiles(@TempDir Path root) throws Exception {
        var warnings = new CopyOnWriteArrayList<String>();
        Path good = declare(root, "a", "example:folder/name", "");
        declare(root, "b", "example:folder/name", ",\"model_type\":\"slim\"");
        declare(root, "c", OUTFIT.id(), "");
        declare(root, "d", CustomSkins.RECOVERY, "");
        declare(root, "e", "example:../escape", "");
        declare(root, "f", "example:bad", ",\"model_type\":\"invalid\"");
        Files.delete(declare(root, "g", "example:missing", ""));
        for (String bad : List.of("a:/outside", "a:b/../d", ".:escape", "a:./b", "a:b//c", "a:\\drive", "a:b:c"))
            assertFalse(NPCOutfit.validId(bad), bad);
        var registry = CustomSkins.load(root, Set.of(OUTFIT.id()), warnings::add);
        assertEquals(6, warnings.size());
        assertEquals(1, registry.choices().size());
        var entry = registry.find("example:folder/name");
        assertEquals("minecraft:villager_spawn_egg", entry.icon());
        assertEquals("entity.example.folder.name", entry.outfit().translationKey());
        assertEquals("classic", entry.outfit().variant());
        Files.writeString(good, "not a PNG");
        assertThrows(IOException.class, entry::read);
        Files.write(good, new byte[1024 * 1024 + 1]);
        assertThrows(IOException.class, entry::read);
    }

    @Test void sameImageWithTwoNamesSignsOnceAndSurvivesAnOfflineRename(@TempDir Path root) throws Exception {
        var warnings = new CopyOnWriteArrayList<String>();
        var sends = new AtomicInteger();
        var gate = new CountDownLatch(1);
        var client = new MineSkinClient(request -> {
            sends.incrementAndGet();
            if (!gate.await(5, TimeUnit.SECONDS)) throw new IOException();
            return success();
        });
        var cache = root.resolve("cache");
        String fields = ",\"model_type\":\"slim\",\"icon\":\"minecraft:feather\"";
        declare(root, "one", "addon:a", fields);
        declare(root, "two", "addon:folder/b", fields);
        var catalog = CustomSkins.load(root, Set.of(), warnings::add);
        var first = catalog.find("addon:a").outfit();
        var second = catalog.find("addon:folder/b").outfit();
        assertEquals("minecraft:feather", catalog.find("addon:a").icon());
        try (var resolver = new SkinResolver(SkinResolver.Mode.ON_DEMAND, cache, client, t -> true, warnings::add, catalog)) {
            resolver.track(Set.of(first, second));
            until(() -> sends.get() > 0 && resolver.status().contains("lookups=2"));
            gate.countDown();
            until(() -> resolver.find(first) != null && resolver.find(second) != null);
            assertEquals(resolver.find(first), resolver.find(second));
            assertEquals(1, sends.get());
        }
        declare(root, "three", "new_owner:renamed", fields);
        var next = CustomSkins.load(root, Set.of(), warnings::add);
        var renamed = next.find("new_owner:renamed").outfit();
        var offline = new MineSkinClient(request -> { sends.incrementAndGet(); throw new IOException(); });
        try (var resolver = new SkinResolver(SkinResolver.Mode.CACHE_ONLY, cache, offline, t -> true, warnings::add, next)) {
            resolver.track(Set.of(renamed));
            until(() -> resolver.find(renamed) != null);
            assertTrue(resolver.status().contains("cacheHits=1"));
            assertEquals(1, sends.get());
        }
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    @Test void outfitMenuCentersPartialPagesWithoutGapsOrDuplicates() {
        for (int choices = 2; choices < 40; choices++) {
            var seen = new HashSet<Integer>();
            for (int page = 0; page < Math.ceilDiv(choices - 1, 7); page++) {
                assertEquals(0, NPCOutfitMenu.optionIndex(choices, page, 4));
                for (int slot = 0; slot < 27; slot++) {
                    if (slot == 4) continue;
                    int index = NPCOutfitMenu.optionIndex(choices, page, slot);
                    if (index < 0) continue;
                    assertTrue(slot >= 10 && slot <= 16 && index > 0 && index < choices);
                    assertTrue(seen.add(index));
                }
            }
            assertEquals(choices - 1, seen.size());
        }
        assertEquals(1, NPCOutfitMenu.optionIndex(2, 0, 13));
        assertEquals(8, NPCOutfitMenu.optionIndex(9, 1, 13));
    }
}

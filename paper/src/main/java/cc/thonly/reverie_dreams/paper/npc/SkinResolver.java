package cc.thonly.reverie_dreams.paper.npc;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/** Only receives server-declared outfits. Neither slow signing nor PAK reads run on the tick thread. */
final class SkinResolver implements AutoCloseable {
    enum Mode {
        ON_DEMAND, CACHE_ONLY, OFF;

        static Mode parse(String value) {
            return switch (value) {
                case "on-demand" -> ON_DEMAND;
                case "cache-only" -> CACHE_ONLY;
                case "off" -> OFF;
                default -> throw new IllegalArgumentException("Unknown npc.skins mode");
            };
        }
    }

    interface Verifier {
        boolean valid(SkinTexture texture) throws Exception;
    }

    private final Mode mode;
    private final CustomSkins custom;
    private final Path directory;
    private final Verifier verifier;
    private final MineSkinClient client;
    private final Consumer<String> warning;
    private final ExecutorService local = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("Reverie-skin-cache").factory());
    private final ExecutorService signing = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("Reverie-skin-signing").factory());
    private final Map<NPCOutfit, SkinTexture> ready = new ConcurrentHashMap<>();
    // The single signing worker checks the digest again after waiting in the queue:
    // two custom IDs can refer to the same PNG before either cache write has finished.
    private final Map<SkinCache.Key, SkinTexture> byContent = new ConcurrentHashMap<>();
    private final Set<NPCOutfit> pending = ConcurrentHashMap.newKeySet();
    private final Map<NPCOutfit, Long> retryAfter = new ConcurrentHashMap<>();
    private final AtomicInteger lookups = new AtomicInteger();
    private final AtomicInteger hits = new AtomicInteger(), submissions = new AtomicInteger(), failures = new AtomicInteger();
    private volatile Set<NPCOutfit> visible = Set.of();
    private volatile boolean closed;
    private PackedSkins packed;
    private SkinCache cache;

    static SkinResolver create(JavaPlugin plugin, Set<String> reserved) {
        Mode mode;
        try { mode = Mode.parse(plugin.getConfig().getString("npc.skins", "on-demand")); }
        catch (IllegalArgumentException unknown) {
            plugin.getLogger().warning("Invalid npc.skins setting, skin loading disabled");
            mode = Mode.OFF;
        }
        var root = plugin.getDataFolder().toPath();
        var custom = mode == Mode.OFF ? CustomSkins.EMPTY :
                CustomSkins.load(root.resolve("custom-skins"), reserved, plugin.getLogger()::warning);
        return new SkinResolver(mode, root.resolve("skin-cache"),
                new MineSkinClient(), texture -> Bukkit.getScheduler().callSyncMethod(plugin, () -> {
                    var profile = Bukkit.createProfileExact(UUID.randomUUID(), "ReverieNPC");
                    profile.setProperty(texture.property());
                    return profile.getTextures().isSigned();
                }).get(10, TimeUnit.SECONDS), plugin.getLogger()::warning, custom);
    }

    SkinResolver(Mode mode, Path directory, MineSkinClient client, Verifier verifier, Consumer<String> warning) {
        this(mode, directory, client, verifier, warning, CustomSkins.EMPTY);
    }

    SkinResolver(Mode mode, Path directory, MineSkinClient client, Verifier verifier, Consumer<String> warning,
                 CustomSkins custom) {
        this.custom = custom;
        this.mode = mode;
        this.directory = directory;
        this.client = client;
        this.verifier = verifier;
        this.warning = warning;
    }

    String status() {
        return "mode=" + mode + " custom=" + custom.choices().size() + " ready=" + ready.size() + " pending=" + pending.size()
                + " lookups=" + lookups + " cacheHits=" + hits + " submissions=" + submissions + " failures=" + failures;
    }

    SkinTexture find(NPCOutfit outfit) { return ready.get(outfit); }
    CustomSkins custom() { return custom; }

    private byte[] read(NPCOutfit outfit) throws IOException {
        var entry = custom.find(outfit.id());
        return entry == null ? packed.read(outfit) : entry.read();
    }
    boolean enabled() { return !closed && mode != Mode.OFF; }

    /** Replaces the demand snapshot, so queued requests for departed viewers/outfits can be skipped. */
    void track(Set<NPCOutfit> outfits) {
        if (!enabled()) return;
        visible = Set.copyOf(outfits);
        long now = System.currentTimeMillis();
        for (var outfit : visible) {
            if (!ready.containsKey(outfit) && now >= retryAfter.getOrDefault(outfit, 0L) && pending.add(outfit))
                local.execute(() -> resolve(outfit));
        }
    }

    private void resolve(NPCOutfit outfit) {
        boolean queued = false;
        try {
            if (!visible.contains(outfit) || closed) return;
            if (packed == null) {
                packed = new PackedSkins();
                cache = new SkinCache(directory, packed.runtime());
            }
            byte[] png = read(outfit);
            SkinCache.Key key;
            try { key = SkinCache.Key.from(png, outfit.variant()); }
            finally { Arrays.fill(png, (byte) 0); }
            lookups.incrementAndGet();
            if (reuse(outfit, key)) return;
            SkinTexture cached = null;
            try { cached = cache.load(key); }
            catch (IOException broken) { warning.accept("Discarding unreadable sealed skin for " + outfit.id()); }
            if (cached != null && verifier.valid(cached)) {
                hits.incrementAndGet();
                publish(outfit, key, cached);
            } else if (mode == Mode.ON_DEMAND && !closed) {
                signing.execute(() -> sign(outfit, key));
                queued = true;
            } else {
                retryAfter.put(outfit, System.currentTimeMillis() + 300000);
            }
        } catch (Exception | LinkageError failure) {
            failed(outfit, "local skin", failure);
        } finally {
            if (!queued) pending.remove(outfit);
        }
    }

    private void sign(NPCOutfit outfit, SkinCache.Key key) {
        try {
            if (closed || !visible.contains(outfit)) return;
            if (reuse(outfit, key)) return;
            long delay = client.delayMillis();
            if (delay > 0) Thread.sleep(delay);
            if (closed || !visible.contains(outfit)) return;
            byte[] png = read(outfit);
            SkinTexture signed;
            try {
                if (!key.equals(SkinCache.Key.from(png, outfit.variant()))) throw new IOException("Skin changed");
                submissions.incrementAndGet();
                signed = client.sign(png, key.variant());
            } finally {
                Arrays.fill(png, (byte) 0);
            }
            if (closed) return;
            if (!verifier.valid(signed)) {
                failed(outfit, "Mojang signature verification", new IOException());
                return;
            }
            try { cache.save(key, signed); }
            catch (IOException problem) { warning.accept("Skin cache unavailable, keeping in memory for " + outfit.id()); }
            publish(outfit, key, signed);
        } catch (Exception | LinkageError failure) {
            failed(outfit, "MineSkin", failure);
        } finally {
            pending.remove(outfit);
        }
    }

    private boolean reuse(NPCOutfit outfit, SkinCache.Key key) {
        var existing = byContent.get(key);
        if (existing == null) return false;
        hits.incrementAndGet();
        publish(outfit, key, existing);
        return true;
    }

    private void publish(NPCOutfit outfit, SkinCache.Key key, SkinTexture texture) {
        if (closed) return;
        byContent.put(key, texture);
        ready.put(outfit, texture);
        retryAfter.remove(outfit);
    }

    private void failed(NPCOutfit outfit, String step, Throwable failure) {
        if (closed) return;
        retryAfter.put(outfit, System.currentTimeMillis() + 120000);
        failures.incrementAndGet();
        // Exceptions from HTTP, JSON and native libraries can include payloads. Never print them.
        warning.accept("NPC " + step + " failed for " + outfit.id() + " (" + failure.getClass().getSimpleName()
                + "), using fallback and delaying retry");
    }

    @Override public void close() {
        closed = true;
        visible = Set.of();
        local.shutdownNow();
        signing.shutdownNow();
        client.close();
        pending.clear();
        ready.clear();
        byContent.clear();
        retryAfter.clear();
    }
}

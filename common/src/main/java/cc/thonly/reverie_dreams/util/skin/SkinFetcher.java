package cc.thonly.reverie_dreams.util.skin;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.api.resource.AssetContainer;
import cc.thonly.reverie_dreams.api.resource.ResourceLocatorApi;
import cc.thonly.reverie_dreams.data.skin.SkinConfig;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.properties.Property;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.IoSupplier;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
public class SkinFetcher {
    private static final Set<Class<?>> SCAN_LIST = new CopyOnWriteArraySet<>(Set.of(ReverieDreams.class));
    private static final String GENERATE = "https://api.mineskin.org/v2/generate";
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build();
    private static final ThreadPoolExecutor WORKER = new ThreadPoolExecutor(0, 1, 30, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(512), Thread.ofPlatform().daemon().name("Reverie skin cache").factory());

    public static void registerScanClasses(Class<?>... classes) {
        SCAN_LIST.addAll(Arrays.asList(classes));
    }

    /** Blocking compatibility entry point for callers outside the server thread. */
    @Deprecated
    public static Optional<Property> getSkinFromNPCSkin(SkinConfig config) {
        var server = ReverieDreams.getServer();
        if (server != null && server.isSameThread()) {
            throw new IllegalStateException("Use SkinFetcher.request on the server thread");
        }
        Identifier id = BuiltInRegistryProviders.SKIN_CONFIG.getKey(config);
        return id == null ? Optional.empty() : loadSkin(id, config.getType() == SkinConfig.ModelType.SLIM);
    }

    public static CompletableFuture<Optional<Property>> request(SkinConfig config) {
        // Snapshot registry data on the caller thread. The worker never reads a live registry.
        Identifier id = BuiltInRegistryProviders.SKIN_CONFIG.getKey(config);
        boolean slim = config.getType() == SkinConfig.ModelType.SLIM;
        if (id == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        try {
            return CompletableFuture.supplyAsync(() -> loadSkin(id, slim), WORKER);
        } catch (RejectedExecutionException busy) {
            return CompletableFuture.failedFuture(busy);
        }
    }

    private static Optional<Property> loadSkin(Identifier id, boolean slim) {
        SkinFetcherCaches.load();
        return readSkin(id).flatMap(bytes -> uploadSkin(bytes, slim));
    }

    // Close the resource pack and its streams before a potentially slow request.
    private static Optional<byte[]> readSkin(Identifier id) {
        String path = "textures/entity/player/skin/" + id.getPath() + ".png";
        try (AssetContainer assets = ResourceLocatorApi.createGlobalAssetContainer()) {
            for (IoSupplier<InputStream> asset : assets.getAllAssets(id.getNamespace(), path)) {
                try (InputStream in = asset.get()) {
                    return Optional.of(in.readAllBytes());
                } catch (IOException failure) {
                    log.warn("Cannot read skin resource {}", id, failure);
                }
            }
        } catch (Exception failure) {
            log.warn("Cannot open skin resources for {}", id, failure);
        }

        String assetPath = "/assets/" + id.getNamespace() + "/" + path;
        for (Class<?> source : SCAN_LIST) {
            try (InputStream in = source.getResourceAsStream(assetPath)) {
                if (in != null) {
                    return Optional.of(in.readAllBytes());
                }
            } catch (IOException failure) {
                log.warn("Cannot read {} from {}", assetPath, source, failure);
            }
        }
        try {
            return PakSkinAssets.decrypt(id.getPath());
        } catch (IOException | RuntimeException | LinkageError failure) {
            log.warn("Cannot read encrypted skin {}", id, failure);
            return Optional.empty();
        }
    }

    static Optional<Property> uploadSkin(byte[] png, boolean slim) {
        try {
            String md5 = SkinFetcherCaches.getMD5FromInputStream(new ByteArrayInputStream(png));
            if (md5 != null) {
                SkinFetcherCaches.Entry cached = SkinFetcherCaches.MD5_CACHED.get(md5);
                if (cached != null && isSignedTexture(cached.property())) {
                    return Optional.of(cached.property());
                }
            }
            Optional<Property> skin = generate(png, slim);
            if (skin.isPresent() && md5 != null) {
                SkinFetcherCaches.MD5_CACHED.put(md5, new SkinFetcherCaches.Entry(skin.get()));
                SkinFetcherCaches.save();
            }
            return skin;
        } catch (IOException failure) {
            log.error("Cannot upload skin", failure);
            return Optional.empty();
        } finally {
            Arrays.fill(png, (byte) 0);
        }
    }

    private static Optional<Property> generate(byte[] png, boolean slim) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        if (image == null || image.getWidth() != 64 || (image.getHeight() != 64 && image.getHeight() != 32)) {
            log.warn("Skin must be a 64x64 or 64x32 image");
            return Optional.empty();
        }
        RequestBody body = new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("variant", slim ? "slim" : "classic")
                .addFormDataPart("file", "skin.png", RequestBody.create(png, MediaType.get("image/png")))
                .build();
        return getSkinFromReply(execute(new Request.Builder().url(GENERATE).post(body).build()));
    }

    /**
     * Gets skin data from file.
     *
     * @param skinFilePath file path
     * @param useSlim      whether slim format should be used
     * @return signed texture property if available.
     */
    public static Optional<Property> getSkinFromFile(String skinFilePath, boolean useSlim) {
        log.debug("Fetching skin from file: " + skinFilePath);
        File skinFile = new File(skinFilePath);
        return getSkinFromFile(skinFile, useSlim);
    }

    public static Optional<Property> getSkinFromFile(Path path, boolean useSlim) {
        log.debug("Fetching skin from file: " + path);
        File skinFile = new File(path.toUri());
        return getSkinFromFile(skinFile, useSlim);
    }

    public static Optional<Property> getSkinFromFile(File skinFile, boolean useSlim) {
        try {
            return generate(Files.readAllBytes(skinFile.toPath()), useSlim);
        } catch (IOException failure) {
            log.error("Cannot upload skin {}", skinFile, failure);
            return Optional.empty();
        }
    }

    /**
     * Sets skin setting from the provided URL.
     *
     * @param skinUrl string url of the skin
     * @return signed texture property if available.
     */
    public static Optional<Property> fetchSkinByUrl(String skinUrl, boolean useSlim) {
        log.debug("Fetching skin from URL: " + skinUrl);
        try {
            JsonObject fields = new JsonObject();
            fields.addProperty("url", skinUrl);
            fields.addProperty("variant", useSlim ? "slim" : "classic");
            RequestBody body = RequestBody.create(fields.toString(), MediaType.get("application/json"));
            return getSkinFromReply(execute(new Request.Builder().url(GENERATE).post(body).build()));
        } catch (IOException failure) {
            log.warn("Cannot fetch skin by URL", failure);
            return Optional.empty();
        }
    }

    /**
     * Sets skin by playername.
     *
     * @param playername name of the player who has the skin wanted
     * @return signed texture property if available.
     */
    public static Optional<Property> fetchSkinByName(String playername) {
        log.debug("Fetching Mojang skin of player: " + playername);
        try {
            Request lookup = new Request.Builder()
                    .url("https://api.mojang.com/users/profiles/minecraft/" + playername).build();
            String profile;
            try (Response response = CLIENT.newCall(lookup).execute()) {
                profile = response.code() == 404 || response.code() == 204 ? "" : readResponse(response);
            }
            JsonObject player = profile.isBlank() ? null : JsonParser.parseString(profile).getAsJsonObject();
            if (player == null || !player.has("id")) {
                // Preserve the existing alternative skin source for non-Mojang accounts.
                return getSkinFromReply(execute(new Request.Builder()
                        .url("https://skinsystem.ely.by/textures/signed/" + playername + ".png?proxy=true").build()));
            }
            String uuid = player.get("id").getAsString();
            return getSkinFromReply(execute(new Request.Builder()
                    .url("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid + "?unsigned=false").build()));
        } catch (IOException | RuntimeException failure) {
            log.warn("Cannot fetch skin for {}", playername, failure);
            return Optional.empty();
        }
    }

    /**
     * Sets skin from reply that was got from API.
     * Used internally only.
     *
     * @param reply API reply
     * @return signed texture property if available.
     */
    protected static Optional<Property> getSkinFromReply(String reply) {
        if (reply == null || reply.isBlank()) {
            return Optional.empty();
        }
        try {
            JsonObject root = JsonParser.parseString(reply).getAsJsonObject();
            if (root.has("error") || root.has("errors") && !root.getAsJsonArray("errors").isEmpty()) {
                return Optional.empty();
            }
            if (root.has("skin")) {
                root = root.getAsJsonObject("skin");
            }
            if (root.has("texture")) {
                root = root.getAsJsonObject("texture");
            }
            if (root.has("data")) {
                root = root.getAsJsonObject("data");
            }
            if (root.has("properties")) {
                for (JsonElement element : root.getAsJsonArray("properties")) {
                    JsonObject property = element.getAsJsonObject();
                    if (property.has("name") && "textures".equals(property.get("name").getAsString())) {
                        return signedProperty(property);
                    }
                }
                return Optional.empty();
            }
            return signedProperty(root);
        } catch (RuntimeException failure) {
            log.warn("Malformed skin service reply", failure);
            return Optional.empty();
        }
    }

    private static Optional<Property> signedProperty(JsonObject data) {
        JsonElement value = data.get("value");
        JsonElement signature = data.get("signature");
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()
                || signature == null || !signature.isJsonPrimitive() || !signature.getAsJsonPrimitive().isString()) {
            return Optional.empty();
        }
        Property property = new Property("textures", value.getAsString(), signature.getAsString());
        return isSignedTexture(property) ? Optional.of(property) : Optional.empty();
    }

    private static boolean isSignedTexture(Property property) {
        return "textures".equals(property.name()) && !property.value().isBlank()
                && property.signature() != null && !property.signature().isBlank();
    }

    private static String execute(Request request) throws IOException {
        try (Response response = CLIENT.newCall(request).execute()) {
            return readResponse(response);
        }
    }

    private static String readResponse(Response response) throws IOException {
        if (!response.isSuccessful() || response.body() == null) {
            throw new IOException("Skin request to " + response.request().url().host() + " returned HTTP " + response.code());
        }
        return response.body().string();
    }
}

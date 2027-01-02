package cc.thonly.reverie_dreams.util.network;

import cc.thonly.reverie_dreams.util.PlatformContext;
import com.google.gson.Gson;
import lombok.Getter;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.SharedConstants;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@Slf4j
public class ModrinthAPI {
    public static final String API = "https://api.modrinth.com/v2/project/gensokyo-reverie-of-lost-dreams/version";
    public static final String USER_AGENT = "SAGUMEDREAM/ReverieDreams (helper@thonly.cc)";

    public static int compareVersion(String v1, String v2) {
        String[] split1 = v1.split("\\+", 2);
        String[] split2 = v2.split("\\+", 2);

        String main1 = split1[0];
        String main2 = split2[0];
        String suffix1 = split1.length > 1 ? split1[1] : "";
        String suffix2 = split2.length > 1 ? split2[1] : "";

        int cmp = compareNumericVersion(main1, main2);
        if (cmp != 0)
            return cmp;

        String[] mc1 = suffix1.split("-", 2);
        String[] mc2 = suffix2.split("-", 2);

        String mcVer1 = mc1.length > 0 ? mc1[0] : "";
        String mcVer2 = mc2.length > 0 ? mc2[0] : "";

        cmp = compareNumericVersion(mcVer1, mcVer2);
        if (cmp != 0)
            return cmp;

        String tag1 = mc1.length > 1 ? mc1[1] : "";
        String tag2 = mc2.length > 1 ? mc2[1] : "";

        return compareTag(tag1, tag2);
    }

    private static int compareNumericVersion(String v1, String v2) {
        if (v1.isEmpty() && v2.isEmpty())
            return 0;
        if (v1.isEmpty())
            return -1;
        if (v2.isEmpty())
            return 1;

        String[] parts1 = v1.split("\\.");
        String[] parts2 = v2.split("\\.");

        int len = Math.max(parts1.length, parts2.length);
        for (int i = 0; i < len; i++) {
            int num1 = i < parts1.length ? parseSafe(parts1[i]) : 0;
            int num2 = i < parts2.length ? parseSafe(parts2[i]) : 0;
            if (num1 != num2)
                return Integer.compare(num1, num2);
        }
        return 0;
    }

    private static int parseSafe(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static int compareTag(String t1, String t2) {
        return Integer.compare(tagRank(t1), tagRank(t2));
    }

    private static int tagRank(String tag) {
        return switch (tag.toLowerCase()) {
            case "alpha" -> 0;
            case "beta" -> 1;
            case "", "stable", "release" -> 2;
            case "lts" -> 3;
            default -> 4;
        };
    }


    public static Entry get() {
        Request request = new Request.Builder().url(API)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build();
        try (Response response = Http.CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                log.warn("Modrinth update check returned HTTP {}", response.code());
                return null;
            }
            Entry[] entries = new Gson().fromJson(response.body().charStream(), Entry[].class);
            String loader = PlatformContext.isFabric() ? "fabric" : "neoforge";
            return selectCompatible(entries, getMinecraftVersion(), loader);
        } catch (IOException | RuntimeException failure) {
            log.warn("Could not read Modrinth versions", failure);
            return null;
        }
    }

    private static final class Http {
        static final OkHttpClient CLIENT = new OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build();
    }

    static Entry selectCompatible(Entry[] entries, String minecraftVersion, String loader) {
        if (entries == null) {
            return null;
        }
        for (Entry entry : entries) {
            if (entry != null && entry.version_number != null && !entry.version_number.isBlank()
                    && entry.game_versions != null && Arrays.asList(entry.game_versions).contains(minecraftVersion)
                    && entry.loaders != null && Arrays.asList(entry.loaders).contains(loader)) {
                return entry;
            }
        }
        return null;
    }

    public static String getMinecraftVersion() {
        return SharedConstants.getCurrentVersion().name();
    }

    @Getter
    @ToString
    public static class Entry {
        String id;
        String name;
        String version_number;
        String changelog;
        String date_published;
        String[] game_versions;
        String[] loaders;
        int downloads;

        FileInfo[] files;

        @Getter
        @ToString
        public static class FileInfo {
            String url;
            String filename;
            long size;
        }
    }
}

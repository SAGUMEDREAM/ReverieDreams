package cc.thonly.reverie_dreams.client.renderer;

import java.util.regex.Pattern;

/** Adapts Solas' shared cloud, lighting and shadow setting before Iris expands its macros. */
public final class SolasCloudHeight {
    private static final Pattern HEIGHT = Pattern.compile(
            "(?m)^#define[ \\t]+VC_HEIGHT[ \\t]+([0-9]+\\.[0-9]+)[ \\t]*(?=//|$)");
    private static final Pattern CLOUD_HEIGHT = Pattern.compile("\\bcloudHeight\\b");

    private SolasCloudHeight() {}

    public static String adapt(String source) {
        if (!source.contains("float height = VC_HEIGHT;") || !source.contains("#define OVERWORLD")
                || !source.contains("VC_DYNAMIC_WEATHER") || !source.contains("VC_SHADOWS")
                || CLOUD_HEIGHT.matcher(source).find()) {
            return source;
        }
        var setting = HEIGHT.matcher(source);
        if (!setting.find()) {
            return source;
        }
        // Iris can reuse the same program for the Overworld and Gensokyo. Select per frame.
        // Solas 3.9 defaults to 190 and its slider ends at 300. Keep its offset and weather.
        return setting.replaceFirst("uniform float cloudHeight;\n"
                + "#define VC_HEIGHT (cloudHeight > 300.0 ? cloudHeight + ($1 - 190.0) : $1) ");
    }
}

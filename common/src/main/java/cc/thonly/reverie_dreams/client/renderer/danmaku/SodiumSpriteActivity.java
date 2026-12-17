package cc.thonly.reverie_dreams.client.renderer.danmaku;

import cc.thonly.reverie_dreams.ReverieDreamsClient;
import dev.architectury.platform.Platform;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

/** Optional Sodium API: custom GPU draws must keep visible atlas animations ticking. */
final class SodiumSpriteActivity {
    private static final boolean PRESENT = Platform.isModLoaded("sodium");
    private static boolean checked;
    private static MethodHandle marker;

    static boolean available() {
        if (!checked) {
            checked = true;
            if (PRESENT) {
                try {
                    Class<?> api = Class.forName("net.caffeinemc.mods.sodium.api.texture.SpriteUtil");
                    marker = MethodHandles.publicLookup().unreflect(api.getMethod("markSpriteActive", TextureAtlasSprite.class))
                            .bindTo(api.getField("INSTANCE").get(null));
                } catch (ReflectiveOperationException | LinkageError failure) {
                    ReverieDreamsClient.LOGGER.warn("Sodium sprite API unavailable; keeping native danmaku rendering", failure);
                }
            }
        }
        return !PRESENT || marker != null;
    }

    static void mark(OrbSpriteCache.Sprite sprite) {
        if (marker == null) return;
        try {
            for (TextureAtlasSprite texture : sprite.textures()) marker.invokeExact(texture);
        } catch (Throwable failure) {
            marker = null;
            throw new IllegalStateException("Cannot keep Sodium danmaku sprites active", failure);
        }
    }
}

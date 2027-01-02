package cc.thonly.reverie_dreams.client.renderer.danmaku;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;

@Config(name = "reverie_dreams-danmaku-client")
public final class DanmakuRenderOptions implements ConfigData {
    private static DanmakuRenderOptions options;

    public boolean batchedOrbRendering = true;
    public boolean spriteRendering = true;
    /** Strength of the emissive layer when using a shader pack, in percent. */
    public int shaderGlow = 100;
    public enum LockCamera { FREE, SOFT, TRACK }

    public LockCamera lockCamera = LockCamera.FREE;
    public boolean cameraMotion = true;
    public boolean flashes = true;
    public boolean threats = true;
    public boolean fadePlayer = true;
    public int friendlyVisibility = 65;

    public LockCamera lockCamera() {
        return lockCamera == null ? LockCamera.FREE : lockCamera;
    }

    public static DanmakuRenderOptions current() {
        return options != null ? AutoConfig.getConfigHolder(DanmakuRenderOptions.class).getConfig() : Defaults.VALUE;
    }

    private static class Defaults {
        static final DanmakuRenderOptions VALUE = new DanmakuRenderOptions();
    }

    public static void save() {
        AutoConfig.getConfigHolder(DanmakuRenderOptions.class).save();
    }

    public static void initialize() {
        if (options == null) {
            options = AutoConfig.register(DanmakuRenderOptions.class, GsonConfigSerializer::new).getConfig();
        }
    }

    public static boolean batchOrbs() {
        return options != null && AutoConfig.getConfigHolder(DanmakuRenderOptions.class).getConfig().batchedOrbRendering;
    }

    public static void setBatchOrbs(boolean enabled) {
        AutoConfig.getConfigHolder(DanmakuRenderOptions.class).getConfig().batchedOrbRendering = enabled;
        AutoConfig.getConfigHolder(DanmakuRenderOptions.class).save();
    }

    public static boolean spriteRendering() {
        return batchOrbs() && spriteRenderingPreference();
    }

    /** Stored preference, even when high performance rendering temporarily disables it. */
    public static boolean spriteRenderingPreference() {
        return options != null && AutoConfig.getConfigHolder(DanmakuRenderOptions.class).getConfig().spriteRendering;
    }

    public static void setSpriteRendering(boolean enabled) {
        AutoConfig.getConfigHolder(DanmakuRenderOptions.class).getConfig().spriteRendering = enabled;
        AutoConfig.getConfigHolder(DanmakuRenderOptions.class).save();
    }
}

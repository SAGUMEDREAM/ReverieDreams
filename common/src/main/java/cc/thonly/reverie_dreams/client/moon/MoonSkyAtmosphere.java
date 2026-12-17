package cc.thonly.reverie_dreams.client.moon;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.moon.MoonBiomes;
import cc.thonly.reverie_dreams.world.moon.MoonTerrain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.FogType;

public final class MoonSkyAtmosphere {
    private MoonSkyAtmosphere() {}

    public static boolean isMoon(ClientLevel level) {
        return level != null && level.dimension().equals(RDBuiltinLevels.THE_MOON);
    }

    public static float seaWeight(ClientLevel level, double x, double z) {
        var sample = new BlockPos.MutableBlockPos();
        return MoonSkyProfile.seaWeight(x, z, (sx, sz) ->
                level.getBiome(sample.set((int) sx, MoonTerrain.SEA_LEVEL, (int) sz))
                        .is(MoonBiomes.LUNAR_OCEAN) ? 1 : 0);
    }

    public static void extractFog() {
        var client = Minecraft.getInstance();
        if (!isMoon(client.level)) return;
        var camera = client.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
        if (camera.fogType != FogType.NONE || camera.entityRenderState.doesMobEffectBlockSky) return;
        float sea = seaWeight(client.level, camera.pos.x, camera.pos.z);
        // Retain native visibility/effect adjustments; tint only the sea's horizon fog.
        camera.fogData.color.x *= 1 - 0.65f * sea;
        camera.fogData.color.y *= 1 - 0.30f * sea;
    }
}

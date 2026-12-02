package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;

/** Keep the surface sky out of Old Hell's chambers when their roofs exceed view distance. */
public final class OldCapitalAtmosphere {
    private static boolean hadHeatGlow;
    private OldCapitalAtmosphere() {}

    public static boolean active() {
        var client=Minecraft.getInstance();
        if(client.level==null||!client.level.dimension().equals(RDBuiltinLevels.GENSOKYO))return false;
        var camera=client.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
        if(camera.fogType!=FogType.NONE||camera.entityRenderState.doesMobEffectBlockSky)return false;
        var pos=camera.pos;
        return GensokyoOldHellTerrain.inDeepChamber(pos.x,pos.y,pos.z,client.level.getSeaLevel());
    }

    public static void extractFog() {
        var client=Minecraft.getInstance();
        var state=client.gameRenderer.getGameRenderState();var camera=state.levelRenderState.cameraRenderState;
        boolean underground=active();
        if(underground)camera.fogData.color.set(.015f,.012f,.025f,1f);
        float heat=underground?GensokyoOldHellTerrain.prisonWarmth(camera.pos.x,camera.pos.y,camera.pos.z,client.level.getSeaLevel()):0;
        if(heat>0||hadHeatGlow) {
            // Restore the current environment attribute on exit, including real water/lava and other dimensions.
            int rgb=client.gameRenderer.getMainCamera().attributeProbe().getValue(net.minecraft.world.attribute.EnvironmentAttributes.AMBIENT_LIGHT_COLOR,1f);
            var base=net.minecraft.util.ARGB.vector3fFromRGB24(rgb);
            state.lightmapRenderState.ambientColor=new org.joml.Vector3f(Math.max(base.x(),.11f*heat),Math.max(base.y(),.065f*heat),Math.max(base.z(),.04f*heat));
            state.lightmapRenderState.needsUpdate=true;
        }
        hadHeatGlow=heat>0;
    }
}

package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector3f;

/** Keep the surface sky out of Old Hell's chambers when their roofs exceed view distance. */
public final class OldCapitalAtmosphere {
    private static boolean hadHeatGlow;
    private OldCapitalAtmosphere() {}

    public static boolean active() {
        var client=Minecraft.getInstance();
        if(client.level==null||!GensokyoWorlds.isGensokyo(client.level))return false;
        var camera=client.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
        if(BloodPond.submerged(client,camera))return true;
        if(camera.fogType!=FogType.NONE||camera.entityRenderState.doesMobEffectBlockSky)return false;
        var pos=camera.pos;
        return GensokyoOldHellTerrain.inDeepChamber(pos.x,pos.y,pos.z,client.level.getSeaLevel());
    }

    public static void extractFog() {
        var client=Minecraft.getInstance();
        var state=client.gameRenderer.getGameRenderState();var camera=state.levelRenderState.cameraRenderState;
        boolean underground=active();
        if (underground) {
            var fog=camera.fogData;
            fog.color.set(.015f,.012f,.025f,1f);
            var pos=camera.pos;
            if (BloodPond.submerged(client,camera)) BloodPond.extractFog(camera);
            else if (GensokyoOldHellTerrain.inCapitalSpace(pos.x,pos.y,pos.z,client.level.getSeaLevel())) {
                // The clear pass and distance fog share this colour. At the cavern scale
                // a near-black clear behind a night-lit wall makes unloaded space look cut out.
                float vision=client.getCameraEntity() instanceof LivingEntity living
                        && living.hasEffect(MobEffects.NIGHT_VISION)
                        ? GameRenderer.getNightVisionScale(living,0) : 0;
                fog.color.set(.065f+.15f*vision,.055f+.14f*vision,.076f+.15f*vision,1f);
                float end=Math.min(fog.renderDistanceEnd,client.options.getEffectiveRenderDistance()*16f-8);
                if (end>12) {
                    fog.renderDistanceStart=Math.min(fog.renderDistanceStart,end*.48f);
                    fog.renderDistanceEnd=end;
                }
            }
        }
        float heat=underground?GensokyoOldHellTerrain.prisonWarmth(camera.pos.x,camera.pos.y,camera.pos.z,client.level.getSeaLevel()):0;
        if(heat>0||hadHeatGlow) {
            // Restore the current environment attribute on exit, including real water/lava and other dimensions.
            int rgb=client.gameRenderer.getMainCamera().attributeProbe().getValue(EnvironmentAttributes.AMBIENT_LIGHT_COLOR,1f);
            var base=ARGB.vector3fFromRGB24(rgb);
            state.lightmapRenderState.ambientColor=new Vector3f(Math.max(base.x(),.11f*heat),Math.max(base.y(),.065f*heat),Math.max(base.z(),.04f*heat));
            state.lightmapRenderState.needsUpdate=true;
        }
        hadHeatGlow=heat>0;
    }
}

package cc.thonly.reverie_dreams.client.renderer.danmaku;

import cc.thonly.reverie_dreams.client.renderer.entity.state.DanmakuEntityRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;

/** Iris routes the eyes layer through the pack's emissive shader, including its own bloom. */
public final class DanmakuGlow {
    private DanmakuGlow() {}

    public static RenderType layer() {
        return RenderTypes.eyes(TextureAtlas.LOCATION_ITEMS);
    }

    public static int alpha(int strength, int opacity) {
        // Keep headroom for the original lit item and the overlap of the base and dye layers.
        return Math.round(Math.clamp(strength, 0, 100) * .0012f * opacity);
    }

    public static void submit(DanmakuEntityRenderState state, PoseStack matrices, SubmitNodeCollector output) {
        var faces = state.glowFaces;
        int alpha = state.glowAlpha;
        if (faces == null || alpha == 0) return;
        var dye = state.itemStack.get(DataComponents.DYED_COLOR);
        // On additive packs, replaying sRGB colors directly washes the colored rim out.
        // Weaken secondary channels in the light only, leaving the item's actual dye intact.
        int pigment = dye == null ? -1 : ARGB.multiply(dye.rgb(), dye.rgb());
        int tint = ARGB.color(alpha / 2, pigment);
        int core = ARGB.color(alpha, ARGB.srgbLerp(.5f, -1, pigment));
        output.submitCustomGeometry(matrices, layer(), (pose, vertices) -> {
            for (var face : faces) {
                int color = face.dyed() ? tint : core;
                float[] data = face.vertices();
                // The instanced body and this CPU pass round transforms differently.
                // Lift each side slightly along its normal without disabling the depth test.
                float offset = face.normalZ() * .001f;
                for (int i = 0; i < data.length; i += OrbSpriteCache.Face.STRIDE) {
                    vertices.addVertex(pose, data[i], data[i + 1], data[i + 2] + offset)
                            .setColor(color).setUv(data[i + 3], data[i + 4])
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
                            .setNormal(pose, face.normalX(), face.normalY(), face.normalZ());
                }
            }
        });
    }
}

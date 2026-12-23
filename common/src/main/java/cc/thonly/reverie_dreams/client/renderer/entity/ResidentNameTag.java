package cc.thonly.reverie_dreams.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;

/** Distance fading for the fixed-map NPC name, retaining vanilla nameplate transforms and passes. */
final class ResidentNameTag {
    private ResidentNameTag() {}

    static float opacity(double distanceSquared) {
        if (!Double.isFinite(distanceSquared) || distanceSquared >= 48 * 48) return 0;
        if (distanceSquared <= 32 * 32) return 1;
        double t = (Math.sqrt(distanceSquared) - 32) / 16;
        return (float) (1 - t * t * (3 - 2 * t));
    }

    static void submit(EntityRenderState state, int textWidth, float backgroundOpacity,
                       PoseStack poses, SubmitNodeCollector nodes, CameraRenderState camera) {
        float opacity = opacity(state.distanceToCameraSq);
        int normalAlpha = Math.round(255 * opacity);
        // Font treats nearly-zero alpha as an unspecified (opaque) text color.
        if (normalAlpha < 4 || state.nameTag == null || state.nameTagAttachment == null) return;
        int softAlpha = Math.round(128 * opacity);
        int background = Math.round(255 * backgroundOpacity * opacity) << 24;
        poses.pushPose();
        try {
            var anchor = state.nameTagAttachment;
            poses.translate(anchor.x, anchor.y + 0.5, anchor.z);
            poses.mulPose(camera.orientation);
            poses.scale(0.025F, -0.025F, 0.025F);
            var text = state.nameTag.getVisualOrderText();
            float x = -textWidth / 2F;
            if (softAlpha >= 4) {
                nodes.submitText(poses, x, 0, text, false,
                        state.isDiscrete ? Font.DisplayMode.NORMAL : Font.DisplayMode.SEE_THROUGH,
                        state.lightCoords, softAlpha << 24 | 0xFFFFFF, background, 0);
            }
            if (!state.isDiscrete) {
                nodes.submitText(poses, x, 0, text, false, Font.DisplayMode.NORMAL,
                        LightCoordsUtil.lightCoordsWithEmission(state.lightCoords, 2),
                        normalAlpha << 24 | 0xFFFFFF, 0, 0);
            }
        } finally {
            poses.popPose();
        }
    }
}
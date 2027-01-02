package cc.thonly.reverie_dreams.client.renderer.danmaku;

import cc.thonly.reverie_dreams.client.renderer.entity.state.DanmakuEntityRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import org.joml.Vector3f;

/** Cached mixed-material meshes still enter vanilla buffers, including its translucent quad sorting. */
public final class CachedDanmakuRenderer {
    private CachedDanmakuRenderer() {}

    public static boolean submit(DanmakuEntityRenderState state, PoseStack matrices, SubmitNodeCollector collector) {
        var sprite = state.cachedSprite;
        try {
            SodiumSpriteActivity.mark(sprite);
        } catch (RuntimeException failure) {
            return false;
        }
        var dye = state.itemStack.get(DataComponents.DYED_COLOR);
        int white = (state.opacity << 24) | 0xffffff;
        int tint = dye == null ? white : white & (0xff000000 | dye.rgb());
        int light = state.lightCoords;
        for (var part : sprite.parts()) {
            var type = state.opacity < 255 ? Sheets.translucentItemSheet() : part.renderType();
            collector.submitCustomGeometry(matrices, type, (pose, consumer) -> {
                Vector3f normal = new Vector3f(), vertex = new Vector3f();
                for (var face : part.faces()) {
                    pose.transformNormal(face.normalX(), face.normalY(), face.normalZ(), normal);
                    int color = face.dyed() ? tint : white;
                    float[] data = face.vertices();
                    for (int i = 0; i < data.length; i += OrbSpriteCache.Face.STRIDE) {
                        pose.pose().transformPosition(data[i], data[i + 1], data[i + 2], vertex);
                        consumer.addVertex(vertex.x, vertex.y, vertex.z, color, data[i + 3], data[i + 4],
                                OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
                    }
                }
            });
        }
        return true;
    }
}

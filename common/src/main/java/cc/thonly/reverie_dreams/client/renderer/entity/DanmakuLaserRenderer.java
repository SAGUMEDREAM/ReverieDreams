package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions;
import cc.thonly.reverie_dreams.client.renderer.entity.state.DanmakuLaserRenderState;
import cc.thonly.reverie_dreams.entity.misc.DanmakuLaserEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Native beam geometry: a narrow warning line, then a colored sheath with a bright core.
 */
public class DanmakuLaserRenderer extends EntityRenderer<DanmakuLaserEntity, DanmakuLaserRenderState> {
    private static final int DEFAULT_COLOR = 0x7DDFFF;
    private static final Identifier SHORT_CORE = ReverieDreams.id("textures/item/danmaku/short_laser.png");
    private static final Identifier SHORT_SHEATH = ReverieDreams.id("textures/item/danmaku/short_laser_overlay.png");

    public DanmakuLaserRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(DanmakuLaserEntity entity, Frustum frustum, double x, double y, double z) {
        // Cull against the whole beam even when the emitter is outside the camera frustum.
        Vec3 ray = entity.beamDirection();
        Vec3 toCamera = new Vec3(x - entity.getX(), y - entity.getY(), z - entity.getZ());
        double along = Math.clamp(toCamera.dot(ray), 0.0, entity.getBeamLength());
        return entity.shouldRenderAtSqrDistance(toCamera.subtract(ray.scale(along)).lengthSqr())
                && frustum.isVisible(entity.beamVolume().bounds());
    }

    @Override
    public void extractRenderState(DanmakuLaserEntity entity, DanmakuLaserRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.pitch = entity.getPitch();
        state.yaw = entity.getYaw();
        state.beamLength = entity.getBeamLength();
        state.beamWidth = entity.getBeamWidth();
        state.active = entity.getState() == DanmakuLaserEntity.STATE_ACTIVE;
        state.remaining = entity.visualDeadline() == 0 ? 20 : Math.max(0,
                entity.visualDeadline() - entity.level().getGameTime() - partialTick);
        state.traveling = entity.hasMovingBeamArt();
        var dye = entity.getDisplayItem().get(DataComponents.DYED_COLOR);
        state.color = dye == null ? DEFAULT_COLOR : dye.rgb();
    }

    @Override
    public void submit(DanmakuLaserRenderState state,
                       PoseStack matrices,
                       SubmitNodeCollector nodeCollector,
                       CameraRenderState cameraRenderState
    ) {
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        matrices.mulPose(Axis.XP.rotationDegrees(state.pitch));
        if (state.traveling) {
            submitTraveling(matrices, nodeCollector, state.beamWidth * 0.5f, state.beamLength, state.color);
            matrices.popPose();
            return;
        }
        float radius = state.beamWidth * .5f;
        float length = state.beamLength;
        int color = state.color;
        boolean active = state.active;
        float remaining = state.remaining;
        float age = state.ageInTicks;
        nodeCollector.submitCustomGeometry(matrices, RenderTypes.lightning(), (pose, vertices) -> {
            if (active) {
                // Keep the damaging width visible until the very last active tick.
                prism(pose, vertices, radius, length, color, 125);
                prism(pose, vertices, radius * .37f * Math.clamp(remaining / 3, .15f, 1), length, 0xffffff, 255);
                float stride = Math.max(3, length / 64);
                for (float z = age * .55f % stride; z < length; z += stride) {
                    band(pose, vertices, radius, z, Math.min(z + .38f, length), 0xffffff, 90);
                }
            } else {
                float thickness = Math.min(.03f, radius * .15f);
                int guide = color == DEFAULT_COLOR || color == 0xffffff ? 0xffb449 : color;
                for (int sign = -1; sign <= 1; sign += 2) {
                    float x = radius * sign;
                    strip(pose, vertices, x - thickness, x + thickness, 0, length, guide, 176);
                }
                float gap = .52f * Math.clamp((remaining - 3) / 9, 0, 1);
                int warning = remaining < 3 && DanmakuRenderOptions.current().flashes
                        ? 0xffffff : guide;
                float stride = Math.max(1, length / 96);
                for (float z = 0; z < length; z += stride) {
                    strip(pose, vertices, -thickness, thickness, z, Math.min(length, z + stride * (1 - gap)), warning, 230);
                }
                // Edge-on views still see a warning.
                prism(pose, vertices, thickness * .65f, length, warning, 55);
            }
        });
        matrices.popPose();
    }

    /**
     * Two intersecting strips give the sprite its original taper from any side without billboarding its heading.
     */
    private static void submitTraveling(PoseStack matrices, SubmitNodeCollector collector, float radius,
                                        float length, int color) {
        collector.submitCustomGeometry(matrices, RenderTypes.entityCutout(SHORT_SHEATH), (pose, vertices) ->
                travelingStrips(pose, vertices, radius, length, color));
        collector.submitCustomGeometry(matrices, RenderTypes.entityCutout(SHORT_CORE), (pose, vertices) ->
                travelingStrips(pose, vertices, radius, length, 0xFFFFFF));
    }

    private static void travelingStrips(PoseStack.Pose pose, VertexConsumer vertices, float r, float length, int color) {
        // The active band of the 32px dyeItem texture is rows 12 through 19.
        for (int face : new int[]{1, -1}) {
            float v0 = face > 0 ? 12f / 32f : 20f / 32f;
            float v1 = face > 0 ? 20f / 32f : 12f / 32f;
            float lo = -face * r;
            float hi = face * r;
            travelingVertex(vertices, pose, lo, 0, 0, 0, v0, color, 0, face);
            travelingVertex(vertices, pose, hi, 0, 0, 0, v1, color, 0, face);
            travelingVertex(vertices, pose, hi, 0, length, 1, v1, color, 0, face);
            travelingVertex(vertices, pose, lo, 0, length, 1, v0, color, 0, face);
            travelingVertex(vertices, pose, 0, lo, 0, 0, v0, color, face, 0);
            travelingVertex(vertices, pose, 0, hi, 0, 0, v1, color, face, 0);
            travelingVertex(vertices, pose, 0, hi, length, 1, v1, color, face, 0);
            travelingVertex(vertices, pose, 0, lo, length, 1, v0, color, face, 0);
        }
    }

    private static void travelingVertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float z,
                                        float u, float v, int rgb, float nx, float ny) {
        vertices.addVertex(pose, x, y, z).setColor(rgb | 0xFF000000).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, nx, ny, 0);
    }

    private static void strip(PoseStack.Pose pose, VertexConsumer vertices, float left, float right, float from, float to, int color, int alpha) {
        // Lightning culls back faces. Show the same warning from above and below.
        vertex(pose, vertices, left, 0, from, color, alpha);
        vertex(pose, vertices, left, 0, to, color, alpha);
        vertex(pose, vertices, right, 0, to, color, alpha);
        vertex(pose, vertices, right, 0, from, color, alpha);
        vertex(pose, vertices, left, 0, from, color, alpha);
        vertex(pose, vertices, right, 0, from, color, alpha);
        vertex(pose, vertices, right, 0, to, color, alpha);
        vertex(pose, vertices, left, 0, to, color, alpha);
    }

    private static void prism(PoseStack.Pose pose, VertexConsumer vertices, float r, float length, int color, int alpha) {
        band(pose, vertices, r, 0, length, color, alpha);
        vertex(pose, vertices, -r, r, 0, color, alpha);
        vertex(pose, vertices, r, r, 0, color, alpha);
        vertex(pose, vertices, r, -r, 0, color, alpha);
        vertex(pose, vertices, -r, -r, 0, color, alpha);
        vertex(pose, vertices, -r, -r, length, color, alpha);
        vertex(pose, vertices, r, -r, length, color, alpha);
        vertex(pose, vertices, r, r, length, color, alpha);
        vertex(pose, vertices, -r, r, length, color, alpha);
    }

    private static void band(PoseStack.Pose pose, VertexConsumer vertices, float r, float start, float length, int color, int alpha) {
        for (int side = 0; side < 4; side++) {
            float x = side == 0 || side == 3 ? -r : r;
            float y = side < 2 ? -r : r;
            int next = (side + 1) & 3;
            float nx = next == 0 || next == 3 ? -r : r;
            float ny = next < 2 ? -r : r;
            vertex(pose, vertices, x, y, start, color, alpha);
            vertex(pose, vertices, nx, ny, start, color, alpha);
            vertex(pose, vertices, nx, ny, length, color, alpha);
            vertex(pose, vertices, x, y, length, color, alpha);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer vertices, float x, float y, float z, int color, int alpha) {
        vertices.addVertex(pose, x, y, z).setColor(color | (alpha << 24));
    }

    @Override
    public DanmakuLaserRenderState createRenderState() {
        return new DanmakuLaserRenderState();
    }
}

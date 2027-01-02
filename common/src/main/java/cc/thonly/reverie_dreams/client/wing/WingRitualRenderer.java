package cc.thonly.reverie_dreams.client.wing;

import cc.thonly.reverie_dreams.block.entity.GensokyoAltarBlockEntity;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;

/** One short, client-only reveal. Models are cached for the lifetime of the altar renderer. */
public final class WingRitualRenderer {
    public static final int GATHER = 20;
    public static final int REVEAL = 44;
    private static final float HEIGHT = 2.35f;
    private final Map<WingAccessory, WingModel> models = new EnumMap<>(WingAccessory.class);

    private static float ease(float value) {
        float t = Mth.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public static void moveIngredient(PoseStack pose, Vec3 offset, boolean core, float time) {
        float t = ease(time / GATHER);
        float scale;
        if (core) {
            pose.translate(.5, Mth.lerp(t, 1, HEIGHT), .5);
            scale = (1 + t * .8f) * (1 - ease((time - REVEAL + 5) / 5));
        } else {
            Vec3 spiral = offset.yRot(t * 1.35f).scale(1 - t);
            pose.translate(.5 + spiral.x, Mth.lerp(t, 3.2f, HEIGHT) + .55f * Mth.sin(t * Mth.PI), .5 + spiral.z);
            scale = 1 - t * t;
        }
        scale = Math.max(.01f, scale);
        pose.scale(scale, scale, scale);
    }

    public void submit(WingAccessory wing, float time, PoseStack pose, SubmitNodeCollector submit) {
        if (time < GATHER) return;
        Minecraft mc = Minecraft.getInstance();
        ParticleStatus particles = WingParticles.particleStatus(mc);
        WingModel model = models.computeIfAbsent(wing, key -> WingModel.load(mc.getResourceManager(), key));
        float open = ease((time - REVEAL) / 10);
        float shrink = ease((GensokyoAltarBlockEntity.RITUAL_DURATION - time) / 9);
        float reveal = ease((time - REVEAL) / 5);
        float scale = (time < REVEAL ? .55f + .7f * ease((time - GATHER) / (REVEAL - GATHER)) : 1.25f + .5f * open) * shrink;
        if (scale < .01f) return;
        var frame = new WingModel.Frame(time, 0, 0, time < REVEAL ? .75f : 2 * open - 1);
        pose.pushPose();
        try {
            pose.translate(.5, 1 + (HEIGHT - 1) * shrink + .42f * open * shrink, .5);
            if (particles != ParticleStatus.MINIMAL && time >= REVEAL && time < REVEAL + 16) {
                var ring = new Burst((time - REVEAL) / 16, particles == ParticleStatus.ALL ? 32 : 16);
                submit.submitCustomGeometry(pose, WingParticles.layer(), ring);
            }
            // Minecraft humanoid models use downward Y. Pivot at the wing mounts, not at the feet.
            pose.mulPose(Axis.YP.rotationDegrees(16 * Mth.sin(time * .13f)));
            pose.scale(-scale, -scale, scale);
            pose.translate(0, -3f / 16, -2f / 16);
            if (reveal > 0) {
                pose.pushPose();
                pose.scale(reveal, reveal, reveal);
                submit.submitModel(model, frame, pose, WingRenderer.texture(wing), LightCoordsUtil.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, 0, null);
                pose.popPose();
            }
            WingParticles.emit(wing, model, frame, pose, particles, time,
                    (transform, effect) -> submit.submitCustomGeometry(transform, WingParticles.layer(), effect));
        } finally {
            pose.popPose();
        }
    }

    private record Burst(float age, int count) implements SubmitNodeCollector.CustomGeometryRenderer {
        @Override
        public void render(PoseStack.Pose pose, VertexConsumer out) {
            float radius = .25f + 2.8f * (1 - (1 - age) * (1 - age));
            float size = .17f * (1 - age);
            for (int i = 0; i < count; i++) {
                float a = 2 * Mth.PI * i / count + age * .4f;
                float nx = Mth.cos(a), nz = Mth.sin(a);
                float x = radius * nx, z = radius * nz;
                float y = .28f * Mth.sin(a * 4) * age;
                float dx = size * nz, dz = -size * nx;
                int edge = i % 2 == 0 ? 0xebffa54c : 0xffffde78;
                WingParticles.vertex(pose, out, x, y + size * 1.7f, z, edge, nx, nz);
                WingParticles.vertex(pose, out, x + dx, y, z + dz, 0xfffffff2, nx, nz);
                WingParticles.vertex(pose, out, x, y - size * 1.7f, z, edge, nx, nz);
                WingParticles.vertex(pose, out, x - dx, y, z - dz, 0xfffffff2, nx, nz);
            }
        }
    }
}

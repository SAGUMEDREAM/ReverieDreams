package cc.thonly.reverie_dreams.client.moon;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.OptionalDouble;
import java.util.OptionalInt;

public final class MoonSkyRenderer implements AutoCloseable {
    private static final Identifier EARTH = ReverieDreams.id("textures/environment/earth.png");
    private static final Identifier SUN = Identifier.withDefaultNamespace("textures/environment/celestial/sun.png");
    private static final Identifier PHANTOM = Identifier.withDefaultNamespace("textures/environment/celestial/moon/full_moon.png");
    // Opaque earth pixels must cover stars; vanilla celestial blending is additive.
    private static final RenderPipeline EARTH_PIPELINE = RenderPipeline.builder()
            .withLocation(ReverieDreams.id("pipeline/lunar_earth"))
            .withVertexShader("core/position_tex")
            .withFragmentShader("core/position_tex")
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
            .build();
    private final GpuBuffer quad;

    public MoonSkyRenderer() {
        try (var bytes = ByteBufferBuilder.exactlySized(4 * DefaultVertexFormat.POSITION_TEX.getVertexSize())) {
            var builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            // The camera views this sky plane from below: reverse U to preserve the source's handedness.
            builder.addVertex(-1, 0, -1).setUv(1, 0);
            builder.addVertex(1, 0, -1).setUv(0, 0);
            builder.addVertex(1, 0, 1).setUv(0, 1);
            builder.addVertex(-1, 0, 1).setUv(1, 1);
            try (MeshData mesh = builder.buildOrThrow()) {
                quad = RenderSystem.getDevice().createBuffer(() -> "Lunar celestial quad", GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
            }
        }
    }

    public void render(PoseStack pose, float seaWeight) {
        draw(pose, SUN, RenderPipelines.CELESTIAL,
                MoonSkyProfile.SUN_AZIMUTH, MoonSkyProfile.SUN_ALTITUDE, MoonSkyProfile.SUN_RADIUS, new Vector4f(1));
        // An authored sea apparition, independent of the world's normal lunar phases.
        if (seaWeight > 0) {
            draw(pose, PHANTOM, RenderPipelines.CELESTIAL,
                    MoonSkyProfile.PHANTOM_AZIMUTH, MoonSkyProfile.PHANTOM_ALTITUDE, MoonSkyProfile.PHANTOM_RADIUS,
                    new Vector4f(1, 1.05f, 1.12f, seaWeight));
        }
        draw(pose, EARTH, EARTH_PIPELINE,
                MoonSkyProfile.EARTH_AZIMUTH, MoonSkyProfile.EARTH_ALTITUDE, MoonSkyProfile.EARTH_RADIUS, new Vector4f(1));
    }

    private void draw(PoseStack pose, Identifier textureId, RenderPipeline pipeline,
                      float azimuth, float altitude, float radius, Vector4f color) {
        pose.pushPose();
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            pose.mulPose(Axis.YP.rotationDegrees(azimuth));
            pose.mulPose(Axis.XP.rotationDegrees(90 - altitude));
            modelView.mul(pose.last().pose()).translate(0, 100, 0).scale(radius, 1, radius);
            var transform = RenderSystem.getDynamicUniforms().writeTransform(
                    modelView, color, new Vector3f(), new Matrix4f());
            var client = Minecraft.getInstance();
            var target = client.getMainRenderTarget();
            var texture = client.getTextureManager().getTexture(textureId);
            var indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
            var indexBuffer = indices.getBuffer(6);
            try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "Lunar celestial", target.getColorTextureView(), OptionalInt.empty(),
                    target.getDepthTextureView(), OptionalDouble.empty())) {
                pass.setPipeline(pipeline);
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", transform);
                pass.bindTexture("Sampler0", texture.getTextureView(),
                        RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.setVertexBuffer(0, quad);
                pass.setIndexBuffer(indexBuffer, indices.type());
                pass.drawIndexed(0, 0, 6, 1);
            }
        } finally {
            modelView.popMatrix();
            pose.popPose();
        }
    }

    @Override
    public void close() {
        quad.close();
    }
}

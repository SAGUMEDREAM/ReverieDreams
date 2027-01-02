package cc.thonly.reverie_dreams.client.renderer;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.ReverieDreamsClient;
import cc.thonly.reverie_dreams.client.renderer.danmaku.IrisShaderStatus;
import cc.thonly.reverie_dreams.world.time.TimeFields;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

import java.util.Optional;
import java.util.OptionalInt;

public final class TimeFieldRenderer {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
            .withLocation(ReverieDreams.id("pipeline/time_field"))
            .withVertexShader("core/screenquad")
            .withFragmentShader(ReverieDreams.id("post/time_field"))
            .withUniform("TimeField", UniformType.UNIFORM_BUFFER)
            .withSampler("WorldDepth")
            .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.INVERT), 7))
            .build();
    private static boolean unavailable;

    public static void draw(Matrix4f projection, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || unavailable) return;
        var fields = TimeFields.fields(level);
        long now = level.getGameTime();
        fields.removeIf(field -> field.end() <= now);
        if (fields.isEmpty() || IrisShaderStatus.active()) return;
        var state = mc.gameRenderer.getGameRenderState();
        float scale = state.optionsRenderState.screenEffectScale;
        var target = mc.getMainRenderTarget();
        if (scale <= 0 || target.getDepthTextureView() == null || target.getColorTextureView() == null) return;
        var camera = state.levelRenderState.cameraRenderState;
        var inverse = new Matrix4f(projection).mul(camera.viewRotationMatrix).invert();
        var device = RenderSystem.getDevice();
        var encoder = device.createCommandEncoder();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var params = stack.calloc(96);
            inverse.get(0, params);
            params.putFloat(76, TimeFields.RADIUS);
            params.putFloat(84, device.isZZeroToOne() ? 1 : 0);
            for (var field : fields) {
                float fade = Math.clamp(Math.min(now - field.start() + partialTick, field.end() - now - partialTick) / 10f, 0f, 1f);
                if (fade <= 0) continue;
                var center = field.center();
                if (!camera.cullFrustum.isVisible(new AABB(center).inflate(TimeFields.RADIUS))) continue;
                params.putFloat(64, (float)(center.getX() + 0.5 - camera.pos.x));
                params.putFloat(68, (float)(center.getY() + 0.5 - camera.pos.y));
                params.putFloat(72, (float)(center.getZ() + 0.5 - camera.pos.z));
                params.putFloat(80, scale * fade);
                try (var buffer = device.createBuffer(() -> "Time field parameters", GpuBuffer.USAGE_UNIFORM, params);
                     var pass = encoder.createRenderPass(() -> "Time field inversion", target.getColorTextureView(), OptionalInt.empty())) {
                    pass.setPipeline(PIPELINE);
                    pass.setUniform("TimeField", buffer);
                    pass.bindTexture("WorldDepth", target.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                    pass.draw(0, 3);
                }
            }
        } catch (RuntimeException error) {
            unavailable = true;
            ReverieDreamsClient.LOGGER.warn("Could not draw the time field with this renderer", error);
        }
    }

    private TimeFieldRenderer() {}
}

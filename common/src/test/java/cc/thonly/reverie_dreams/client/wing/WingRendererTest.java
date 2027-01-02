package cc.thonly.reverie_dreams.client.wing;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WingRendererTest {
    @Test
    void mirroredEffectsUseCompleteTwoSidedEntityQuads() {
        var layer = WingParticles.layer();
        assertSame(RenderPipelines.ENTITY_TRANSLUCENT_EMISSIVE, layer.pipeline());
        assertFalse(layer.pipeline().isCull());
        assertSame(VertexFormat.Mode.QUADS, layer.mode());
        var format = layer.format();
        assertSame(DefaultVertexFormat.ENTITY, format);
        var poses = new PoseStack();
        poses.scale(-1 / 16f, 1 / 16f, 1 / 16f);
        var vertex = new EffectVertex();
        WingParticles.vertex(poses.last(), vertex, 1, 0, 0, 0xd586dfff, 0, 1);
        assertEquals(format.getElements(), vertex.elements);
    }

    // Common tests have no native graphics libraries. Record a vertex before GPU packing.
    private static final class EffectVertex implements VertexConsumer {
        final List<VertexFormatElement> elements = new ArrayList<>();

        @Override public VertexConsumer addVertex(float x, float y, float z) {
            assertEquals(-1 / 16f, x);
            elements.add(VertexFormatElement.POSITION);
            return this;
        }

        @Override public VertexConsumer setColor(int color) {
            assertEquals(0xd586dfff, color);
            elements.add(VertexFormatElement.COLOR);
            return this;
        }

        @Override public VertexConsumer setColor(int r, int g, int b, int a) {
            return setColor(a << 24 | r << 16 | g << 8 | b);
        }

        @Override public VertexConsumer setUv(float u, float v) {
            assertEquals(.5f, u);
            assertEquals(.5f, v);
            elements.add(VertexFormatElement.UV0);
            return this;
        }

        @Override public VertexConsumer setUv1(int u, int v) {
            assertEquals(OverlayTexture.NO_OVERLAY, u | v << 16);
            elements.add(VertexFormatElement.UV1);
            return this;
        }

        @Override public VertexConsumer setUv2(int u, int v) {
            assertEquals(LightCoordsUtil.FULL_BRIGHT, u | v << 16);
            elements.add(VertexFormatElement.UV2);
            return this;
        }

        @Override public VertexConsumer setNormal(float x, float y, float z) {
            assertEquals(1, z, .0001f);
            elements.add(VertexFormatElement.NORMAL);
            return this;
        }

        @Override public VertexConsumer setLineWidth(float width) {
            throw new AssertionError("Unexpected line vertex");
        }
    }

    @Test
    void lazyModelFailureRestoresTheCallersPose() {
        var poses = new PoseStack();
        poses.pushPose();
        var parent = poses.last();
        var error = new IllegalStateException("missing wing model");
        Supplier<Object> model = () -> { throw error; };

        var thrown = assertThrows(IllegalStateException.class, () -> WingRenderer.withWingPose(poses, () -> {
            poses.translate(0, 0, 1f / 16);
            model.get();
        }));

        assertSame(error, thrown);
        assertSame(parent, poses.last());
        poses.popPose();
        assertTrue(poses.isEmpty());
    }
}

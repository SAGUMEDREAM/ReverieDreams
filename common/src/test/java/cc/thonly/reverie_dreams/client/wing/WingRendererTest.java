package cc.thonly.reverie_dreams.client.wing;

import com.mojang.blaze3d.vertex.PoseStack;
import org.junit.jupiter.api.Test;

import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WingRendererTest {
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

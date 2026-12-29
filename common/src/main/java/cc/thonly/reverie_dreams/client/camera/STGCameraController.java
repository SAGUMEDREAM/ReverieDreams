package cc.thonly.reverie_dreams.client.camera;

import cc.thonly.reverie_dreams.client.DanmakuCombatClient;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

public final class STGCameraController {
    private CameraType previous;
    private float from, blend, previousZoom, zoom;

    public float blend(float partial) {
        float t = from + (blend - from) * partial;
        return t * t * (3 - 2 * t);
    }

    public float zoom(float partial) {
        return previousZoom + (zoom - previousZoom) * partial;
    }

    private STGCameraController() {}

    public boolean isEnabled() {
        return previous != null;
    }

    public void toggle(Minecraft mc) {
        if (isEnabled()) {
            restore(mc);
        } else {
            previous = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    public void check(Minecraft mc) {
        if (isEnabled() && mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            previous = null; // Respect an explicit vanilla perspective change.
            from = blend = 0;
        }
        var target = DanmakuCombatClient.lockTarget();
        if (target == null || mc.getCameraEntity() != mc.player) {
            if (isEnabled()) restore(mc);
            from = blend = previousZoom = zoom = 0;
            return;
        }
        if (!mc.isPaused()) {
            from = blend;
            blend = Math.clamp(blend + (isEnabled() ? .125f : -.125f), 0, 1);
            previousZoom = zoom;
            float desired = Math.clamp((mc.player.distanceTo(target) - 7) * .28f, 0, 4);
            zoom += (desired - zoom) * .15f;
        }
    }

    private void restore(Minecraft mc) {
        mc.options.setCameraType(previous);
        previous = null;
    }

    public enum Instance {
        INSTANCE();

        private final STGCameraController controller =
                new STGCameraController();

        public static STGCameraController get() {
            return INSTANCE.controller;
        }
    }
}

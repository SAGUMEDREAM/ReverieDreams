package cc.thonly.reverie_dreams.client.camera;

import cc.thonly.reverie_dreams.client.DanmakuCombatClient;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

public final class STGCameraController {
    private CameraType previous;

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
        if (!isEnabled()) return;
        if (mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            previous = null; // Respect an explicit vanilla perspective change.
        } else if (!DanmakuCombatClient.active() || mc.getCameraEntity() != mc.player) {
            restore(mc);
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
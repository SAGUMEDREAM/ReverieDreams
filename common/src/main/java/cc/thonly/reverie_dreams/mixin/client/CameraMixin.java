package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.camera.STGCameraController;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);


    @Inject(
            method = "alignWithEntity",
            at = @At("TAIL")
    )
    private void reverie_dreams$stgCamera(
            float partialTicks,
            CallbackInfo ci
    ) {
        STGCameraController controller = STGCameraController.Instance.get();
        if (!controller.isEnabled()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Entity player = minecraft.player;
        if (player == null || minecraft.getCameraEntity() != player || !cc.thonly.reverie_dreams.client.DanmakuCombatClient.active()) return;
        float yaw = player.getViewYRot(partialTicks);
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        Vec3 start = player.getEyePosition(partialTicks);
        Vec3 offset = forward.scale(-3.5).add(0, 7, 0);
        double length = offset.length();
        // Clip the camera corners as well as the centre under ceilings and next to walls.
        for (int i = 0; i < 8; i++) {
            Vec3 from = start.add((i & 1) == 0 ? -.12 : .12, (i & 2) == 0 ? -.12 : .12, (i & 4) == 0 ? -.12 : .12);
            var hit = player.level().clip(new ClipContext(from, from.add(offset), ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) length = Math.min(length, from.distanceTo(hit.getLocation()) - .15);
        }
        if (length < 1.0) return;
        Vec3 eye = start.add(offset.normalize().scale(length));
        this.setPosition(eye.x, eye.y, eye.z);
        this.setRotation(yaw, 52.0F);
    }
}
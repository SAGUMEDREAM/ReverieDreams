package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.DanmakuCombatClient;
import cc.thonly.reverie_dreams.client.camera.STGCameraController;
import cc.thonly.reverie_dreams.client.camera.ReporterCapture;
import cc.thonly.reverie_dreams.client.CombatEffects;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow public abstract float yRot();
    @Shadow public abstract float xRot();
    @Shadow public abstract Vec3 position();
    @Shadow private boolean detached;

    @Inject(method = "alignWithEntity", at = @At("HEAD"), cancellable = true)
    private void reverieDreams$reporterEye(float partial, CallbackInfo ci) {
        var lens = ReporterCapture.active();
        if (lens == null) return;
        detached = true;
        setPosition(lens.origin().x, lens.origin().y, lens.origin().z);
        setRotation(lens.yaw(), lens.pitch());
        ci.cancel();
    }

    @Inject(method = "calculateFov", at = @At("HEAD"), cancellable = true)
    private void reverieDreams$reporterLens(float partial, CallbackInfoReturnable<Float> cir) {
        var lens = ReporterCapture.active();
        if (lens != null) cir.setReturnValue(lens.fov());
    }


    @Inject(
            method = "alignWithEntity",
            at = @At("TAIL")
    )
    private void reverie_dreams$stgCamera(
            float partialTicks,
            CallbackInfo ci
    ) {
        STGCameraController controller = STGCameraController.Instance.get();
        Minecraft minecraft = Minecraft.getInstance();
        Entity player = minecraft.player;
        if (player == null || minecraft.getCameraEntity() != player || !DanmakuCombatClient.active()) return;
        float shake = CombatEffects.shake(partialTicks);
        if (shake != 0) this.setRotation(yRot(), xRot() + shake);
        float blend = controller.blend(partialTicks);
        if (blend <= 0) return;
        float yaw = player.getViewYRot(partialTicks);
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        Vec3 start = player.getEyePosition(partialTicks);
        float zoom = controller.zoom(partialTicks);
        Vec3 stg = forward.scale(-3.5 - zoom * .4).add(0, 7 + zoom, 0);
        Vec3 offset = position().subtract(start).lerp(stg, blend);
        double length = offset.length();
        // Clip the camera corners as well as the centre under ceilings and next to walls.
        for (int i = 0; i < 8; i++) {
            Vec3 from = start.add((i & 1) == 0 ? -.12 : .12, (i & 2) == 0 ? -.12 : .12, (i & 4) == 0 ? -.12 : .12);
            var hit = player.level().clip(new ClipContext(from, from.add(offset), ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) length = Math.min(length, from.distanceTo(hit.getLocation()) - .15);
        }
        if (length < .15) return;
        Vec3 eye = start.add(offset.normalize().scale(length));
        this.setPosition(eye.x, eye.y, eye.z);
        this.setRotation(Mth.rotLerp(blend, yRot(), yaw),
                xRot() + (52 + shake - xRot()) * blend);
    }
}

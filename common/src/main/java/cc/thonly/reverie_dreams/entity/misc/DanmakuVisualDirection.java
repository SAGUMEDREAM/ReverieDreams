package cc.thonly.reverie_dreams.entity.misc;

import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuMath;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionfc;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Client-only heading samples, independent of projectile look-angle conventions and position corrections. */
public final class DanmakuVisualDirection {
    private float previousPitch;
    private float previousYaw;
    private float pitch;
    private float yaw;
    private float screenRotation;
    private float previousScreenRotation;

    public DanmakuVisualDirection(Vec3 velocity) {
        this.sample(velocity);
        this.previousPitch = this.pitch;
        this.previousYaw = this.yaw;
        this.previousScreenRotation = this.screenRotation;
    }

    public void sample(Vec3 velocity) {
        this.previousPitch = this.pitch;
        this.previousYaw = this.yaw;
        this.previousScreenRotation = this.screenRotation;
        if (velocity.lengthSqr() < 1.0E-8D) {
            return;
        }
        double horizontal = velocity.horizontalDistance();
        if (horizontal > 1.0E-8D) {
            this.yaw = DanmakuMath.yawOf(velocity);
        }
        this.pitch = (float) -Math.toDegrees(Math.atan2(velocity.y, horizontal));
    }

    public Vec3 direction(float partialTick) {
        return DanmakuMath.direction(Mth.rotLerp(partialTick, this.previousPitch, this.pitch),
                Mth.rotLerp(partialTick, this.previousYaw, this.yaw));
    }

    public Quaternionf orientation(float partialTick) {
        float pitch = Mth.rotLerp(partialTick, this.previousPitch, this.pitch);
        float yaw = Mth.rotLerp(partialTick, this.previousYaw, this.yaw);
        // The directional textures point along local +Y; keep that axis on the world-space flight path.
        return new Quaternionf().rotationY(-yaw * Mth.DEG_TO_RAD)
                .rotateX((90f + pitch) * Mth.DEG_TO_RAD);
    }

    public float rotation(Quaternionfc camera, float partialTick) {
        float from = this.projectedRotation(camera, this.direction(0), this.previousScreenRotation);
        float to = this.projectedRotation(camera, this.direction(1), from);
        // Interpolate in the sprite plane: a 180-degree redirect must not turn through the camera axis.
        this.screenRotation = Mth.rotLerpRad(partialTick, from, to);
        return this.screenRotation;
    }

    private float projectedRotation(Quaternionfc camera, Vec3 direction, float fallback) {
        Vector3f screen = camera.transformInverse(new Vector3f((float) direction.x, (float) direction.y, (float) direction.z));
        // End-on shots have no screen heading; retain the last one instead of snapping upright.
        if (screen.x * screen.x + screen.y * screen.y > 1.0E-8F) {
            return (float) Math.atan2(-screen.x, screen.y);
        }
        return fallback;
    }
}

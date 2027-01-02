package cc.thonly.reverie_dreams.client.camera;

import cc.thonly.reverie_dreams.client.util.PhotoScreenshotHelper;
import cc.thonly.reverie_dreams.entity.CrowTengu;
import cc.thonly.reverie_dreams.networking.payload.ReporterPhotoPacket;
import cc.thonly.reverie_dreams.networking.payload.ScreenshotMapPacket;
import com.mojang.blaze3d.pipeline.TextureTarget;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** One world-only pass on the render thread. Never sample the player's framebuffer or switch their view. */
public final class ReporterCapture {
    private static final Logger LOGGER = LoggerFactory.getLogger(ReporterCapture.class);
    private static ReporterPhotoPacket pending;
    private static long nextCapture;
    private static Lens active;

    private ReporterCapture() {}
    public record Lens(TextureTarget target, Vec3 origin, float yaw, float pitch, float fov) {}

    public static Lens active() { return active; }
    public static boolean requested() { return pending != null; }

    public static void request(ReporterPhotoPacket packet) {
        var mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null && mc.screen == null && mc.getOverlay() == null
                && System.nanoTime() - nextCapture >= 0) pending = packet;
    }

    public static void render(Minecraft mc, Runnable drawWorld) {
        var packet = pending;
        if (packet == null || active != null) return;
        pending = null;
        ClientLevel level = mc.level;
        if (mc.player == null || level == null || mc.screen != null || mc.getOverlay() != null
                || mc.getCameraEntity() != mc.player || mc.gameRenderer.getMainCamera().isPanoramicMode()
                || !(level.getEntity(packet.reporter()) instanceof CrowTengu reporter)
                || !(level.getEntity(packet.subject()) instanceof LivingEntity subject)
                || !reporter.isAlive() || !reporter.isReporter() || !subject.isAlive() || reporter == subject
                || reporter.distanceToSqr(mc.player) > 25 * 25 || reporter.distanceToSqr(subject) > 17 * 17
                || subject.isInvisible() || subject.isSpectator() || !reporter.hasLineOfSight(subject)) return;
        nextCapture = System.nanoTime() + 1_000_000_000L;
        var eye = reporter.getEyePosition();
        var aim = subject.getBoundingBox().getCenter().subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(aim.y, aim.horizontalDistance()));
        double radius = Math.max(subject.getBbHeight(), subject.getBbWidth()) * .80;
        float fov = Mth.clamp((float) Math.toDegrees(2 * Math.atan2(radius, aim.length())), 14, 90);
        var scene = mc.gameRenderer.getGameRenderState().levelRenderState;
        var camera = mc.gameRenderer.getMainCamera();
        var target = new TextureTarget("Tengu reporter", 512, 512, true);
        try {
            active = new Lens(target, eye, yaw, pitch, fov);
            camera.update(DeltaTracker.ONE);
            if (camera.position().distanceToSqr(eye) > .0001 || mc.getMainRenderTarget() != target
                    || Math.abs(Mth.wrapDegrees(camera.yRot() - yaw)) > .1F || Math.abs(camera.xRot() - pitch) > .1F) return;
            mc.levelRenderer.update(camera);
            drawWorld.run();
            Screenshot.takeScreenshot(target, 4, image -> {
                try (image) {
                    if (mc.level != level || mc.getConnection() == null) return;
                    byte[] pixels = PhotoScreenshotHelper.getImageBytes(image);
                    NetworkManager.sendToServer(new ScreenshotMapPacket(packet.session(), pixels));
                }
            });
        } catch (RuntimeException failure) {
            LOGGER.warn("Could not expose reporter photo", failure);
        } finally {
            active = null;
            scene.reset();
            target.destroyBuffers();
            // The normal GameRenderer.update immediately updates camera, culling and projection for the player.
        }
    }
}

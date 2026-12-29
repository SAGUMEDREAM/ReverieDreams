package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.camera.ReporterCapture;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class ReporterWorldMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private CrossFrameResourcePool resourcePool;
    @Shadow @Final private FogRenderer fogRenderer;
    @Shadow @Final private ProjectionMatrixBuffer levelProjectionMatrixBuffer;
    @Shadow protected abstract void extractCamera(DeltaTracker delta, float partial, float cameraPartial);

    @Inject(method = "update", at = @At("HEAD"))
    private void reverieDreams$takePhoto(DeltaTracker delta, boolean advance, CallbackInfo ci) {
        if (advance && ReporterCapture.requested()) ReporterCapture.render(minecraft, this::reverieDreams$drawScene);
    }

    @Unique
    private void reverieDreams$drawScene() {
        var renderer = minecraft.gameRenderer;
        var scene = renderer.getGameRenderState().levelRenderState;
        var camera = renderer.getMainCamera();
        extractCamera(DeltaTracker.ONE, 1, 1);
        var view = scene.cameraRenderState;
        view.isPanoramicMode = true;
        view.projectionMatrix.m00(view.projectionMatrix.m11());
        minecraft.levelRenderer.extractLevel(DeltaTracker.ONE, camera, 1);
        // The detached camera keeps the local subject visible. Omit the photographer
        // containing the lens and all client nameplates, highlights and overlays.
        scene.entityRenderStates.removeIf(e -> view.pos.distanceToSqr(e.x, e.y + e.eyeHeight, e.z) < .16);
        for (var e : scene.entityRenderStates) {
            e.nameTag = null;
            e.scoreText = null;
            e.outlineColor = 0;
        }
        scene.haveGlowingEntities = false;
        RenderSystem.setProjectionMatrix(levelProjectionMatrixBuffer.getBuffer(view.projectionMatrix), ProjectionType.PERSPECTIVE);
        fogRenderer.updateBuffer(view.fogData);
        minecraft.levelRenderer.renderLevel(resourcePool, DeltaTracker.ONE, false, view, view.viewRotationMatrix,
                fogRenderer.getBuffer(FogRenderer.FogMode.WORLD), view.fogData.color, true, scene.chunkSectionsToRender);
    }
}

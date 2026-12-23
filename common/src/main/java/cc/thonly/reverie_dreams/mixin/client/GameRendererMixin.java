package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.OldCapitalAtmosphere;
import cc.thonly.reverie_dreams.client.renderer.TimeFieldRenderer;
import cc.thonly.reverie_dreams.client.renderer.HakureiVeilRenderer;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;D)V"), require = 0)
    private void reverie_dreams$drawWorldEffects(DeltaTracker delta, CallbackInfo ci, @Local Matrix4f projection) {
        float tick = delta.getGameTimeDeltaPartialTick(false);
        HakureiVeilRenderer.draw(projection, tick);
        TimeFieldRenderer.draw(projection, tick);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void reverie_dreams$releaseVeil(CallbackInfo ci) {
        HakureiVeilRenderer.close();
    }

    @Inject(method = "extractCamera", at = @At("TAIL"))
    private void reverie_dreams$capitalFog(CallbackInfo ci) {
        OldCapitalAtmosphere.extractFog();
    }
}

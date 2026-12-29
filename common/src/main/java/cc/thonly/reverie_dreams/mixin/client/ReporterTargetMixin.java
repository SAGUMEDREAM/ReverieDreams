package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.camera.ReporterCapture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class ReporterTargetMixin {
    @Inject(method = "getMainRenderTarget", at = @At("HEAD"), cancellable = true)
    private void reverieDreams$reporterTarget(CallbackInfoReturnable<RenderTarget> cir) {
        var lens = ReporterCapture.active();
        if (lens != null && ((Minecraft)(Object)this).isSameThread()) cir.setReturnValue(lens.target());
    }
}

package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.renderer.danmaku.IrisDanmakuBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.blaze3d.opengl.GlCommandEncoder")
public abstract class DanmakuGlDrawMixin {
    @Inject(method = "drawFromBuffers", at = @At("HEAD"), cancellable = true)
    private void reverie$draw(CallbackInfo ci) {
        if (IrisDanmakuBridge.INSTANCE.drawCurrent()) ci.cancel();
    }
}

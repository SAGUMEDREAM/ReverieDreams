package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.renderer.danmaku.IrisDanmakuBridge;
import com.mojang.blaze3d.opengl.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlStateManager.class)
public abstract class DanmakuGlProgramMixin {
    @Inject(method = "glLinkProgram", at = @At("TAIL"))
    private static void reverie$capture(int program, CallbackInfo ci) {
        IrisDanmakuBridge.INSTANCE.captureProgram(program);
    }

    @Inject(method = "glDeleteProgram", at = @At("HEAD"))
    private static void reverie$release(int program, CallbackInfo ci) {
        IrisDanmakuBridge.INSTANCE.releaseProgram(program);
    }
}

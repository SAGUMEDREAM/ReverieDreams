package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuInstancedRenderer;
import cc.thonly.reverie_dreams.client.renderer.danmaku.IrisDanmakuBridge;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Use Iris' own shadow frustum and extracted states, independently of the main view. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.ShadowRenderer", remap = false)
public abstract class DanmakuIrisShadowMixin {
    @Shadow private LevelRenderState levelRenderState;

    @Inject(method = "extractVisibleEntities", at = @At("RETURN"), require = 0)
    private void reverie$prepare(CallbackInfo ci) {
        IrisDanmakuBridge.INSTANCE.beginShadow();
        DanmakuInstancedRenderer.prepare(levelRenderState);
    }

    @Inject(method = "renderShadows", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endBatch()V"), require = 0)
    private void reverie$draw(CallbackInfo ci) {
        DanmakuInstancedRenderer.draw(levelRenderState);
    }
}

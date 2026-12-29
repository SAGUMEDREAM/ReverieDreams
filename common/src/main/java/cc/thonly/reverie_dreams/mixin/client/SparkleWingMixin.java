package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.wing.SparkleWingRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.micaftic.morpher.client.renderer.layer.CustomPlayerElytraLayer", remap = false)
abstract class SparkleWingMixin {
    @Unique
    private final SparkleWingRenderer reverieDreams$wings = new SparkleWingRenderer();

    // Select the concrete overload, not the compiler-generated bridge.
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "ILcom/micaftic/morpher/client/entity/CustomPlayerEntity;FFFFFF)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void reverieDreams$drawWings(PoseStack poses, MultiBufferSource buffers, int light, @Coerce Object model,
                                         float walk, float speed, float partialTick, float age, float yaw, float pitch,
                                         CallbackInfo ci) {
        // Suppress the mantle's substitute elytra only when a cosmetic pair was actually drawn.
        if (reverieDreams$wings.render(model, poses, buffers, light, partialTick)) ci.cancel();
    }
}

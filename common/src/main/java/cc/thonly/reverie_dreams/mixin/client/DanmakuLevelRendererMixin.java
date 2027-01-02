package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.DanmakuCombatClient;
import cc.thonly.reverie_dreams.client.renderer.RopewayLines;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class DanmakuLevelRendererMixin {
    @Inject(method = "submitEntities", at = @At("TAIL"))
    private void reverie_dreams$combatEffects(PoseStack poses, LevelRenderState level, SubmitNodeCollector output, CallbackInfo ci) {
        DanmakuCombatClient.submit(poses, level.cameraRenderState.pos, output);
        RopewayLines.submit(poses, level.cameraRenderState, output);
    }
}

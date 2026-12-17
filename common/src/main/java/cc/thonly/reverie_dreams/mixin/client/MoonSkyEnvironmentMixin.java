package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.moon.MoonSkyAtmosphere;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class MoonSkyEnvironmentMixin {
    @Inject(method = "extractLevel", at = @At("TAIL"))
    private void reverie_dreams$moonClouds(CallbackInfo ci) {
        var client = Minecraft.getInstance();
        if (MoonSkyAtmosphere.isMoon(client.level)) {
            client.gameRenderer.getGameRenderState().levelRenderState.cloudColor = 0;
        }
    }
}

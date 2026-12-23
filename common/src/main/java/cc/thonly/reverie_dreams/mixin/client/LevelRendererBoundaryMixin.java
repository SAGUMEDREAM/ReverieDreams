package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.OldCapitalAtmosphere;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererBoundaryMixin {
    @Inject(method = "addSkyPass", at = @At("HEAD"), cancellable = true)
    private void reverie_dreams$capitalSky(CallbackInfo ci) {
        if(OldCapitalAtmosphere.active())ci.cancel();
    }
}

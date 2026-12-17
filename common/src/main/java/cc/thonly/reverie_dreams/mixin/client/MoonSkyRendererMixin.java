package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.moon.MoonSkyAtmosphere;
import cc.thonly.reverie_dreams.client.moon.MoonSkyProfile;
import cc.thonly.reverie_dreams.client.moon.MoonSkyRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class MoonSkyRendererMixin {
    @Unique private boolean reverie_dreams$lunarSky;
    @Unique private MoonSkyRenderer reverie_dreams$celestials;
    @Unique private float reverie_dreams$seaWeight;

    @Shadow protected abstract void renderStars(float brightness, PoseStack pose);

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void reverie_dreams$extractMoon(ClientLevel level, float partialTick, Camera camera,
                                           SkyRenderState state, CallbackInfo ci) {
        reverie_dreams$lunarSky = MoonSkyAtmosphere.isMoon(level);
        reverie_dreams$seaWeight = 0;
        if (!reverie_dreams$lunarSky) return;
        var position = camera.position();
        float sea = MoonSkyAtmosphere.seaWeight(level, position.x, position.z);
        reverie_dreams$seaWeight = sea;
        state.skyColor = 0xFF000000;
        state.sunriseAndSunsetColor = 0;
        state.shouldRenderDarkDisc = false;
        state.starAngle = 0;
        state.starBrightness = MoonSkyProfile.starBrightness(sea);
    }

    @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), cancellable = true)
    private void reverie_dreams$drawMoonSky(PoseStack pose, float sunAngle, float moonAngle, float starAngle,
                                          MoonPhase phase, float rainBrightness, float starBrightness, CallbackInfo ci) {
        if (!reverie_dreams$lunarSky) return;
        renderStars(starBrightness, pose);
        if (reverie_dreams$celestials == null) reverie_dreams$celestials = new MoonSkyRenderer();
        reverie_dreams$celestials.render(pose, reverie_dreams$seaWeight);
        ci.cancel();
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void reverie_dreams$closeMoonSky(CallbackInfo ci) {
        if (reverie_dreams$celestials != null) {
            reverie_dreams$celestials.close();
            reverie_dreams$celestials = null;
        }
    }
}

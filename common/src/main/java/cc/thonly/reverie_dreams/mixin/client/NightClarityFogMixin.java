package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.registry.content.effect.RDStatusEffects;
import cc.thonly.reverie_dreams.world.gensokyo.bamboo.BambooForestBootstrap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class NightClarityFogMixin {
    @Inject(method = "extractCamera", at = @At("TAIL"))
    private void reverie_dreams$nightClarity(CallbackInfo ci) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (player == null || client.level == null || client.getCameraEntity() != player) return;
        var effect = player.getEffect(RDStatusEffects.NIGHT_CLARITY.builtInHolder());
        if (effect == null || player.hasEffect(MobEffects.BLINDNESS) || player.hasEffect(MobEffects.DARKNESS)) return;

        var camera = client.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
        if (camera.fogType != FogType.NONE || camera.entityRenderState.doesMobEffectBlockSky
                || !client.level.getBiome(camera.blockPos).is(BambooForestBootstrap.BIOME)) return;

        // Remove the bamboo fog up to the normal render-distance fog, rather than
        // replacing it with another short-range fog. Fade back over the last two seconds.
        float strength = effect.isInfiniteDuration() ? 1F : Math.clamp(effect.getDuration() / 40F, 0F, 1F);
        var fog = camera.fogData;
        fog.environmentalStart += strength * Math.max(0F, fog.renderDistanceStart - fog.environmentalStart);
        fog.environmentalEnd += strength * Math.max(0F, fog.renderDistanceEnd - fog.environmentalEnd);
        fog.skyEnd += strength * Math.max(0F, fog.renderDistanceEnd - fog.skyEnd);
    }
}

package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.BloodPond;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.ColorResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Biomes cannot colour a single cave, so the water resolver itself knows where the blood pond is. */
@Mixin(BiomeColors.class)
public abstract class BloodPondColorMixin {
    @Shadow @Final @Mutable public static ColorResolver WATER_COLOR_RESOLVER;

    @Inject(method="<clinit>",at=@At("TAIL"))
    private static void reverie_dreams$bloodPond(CallbackInfo info) {
        ColorResolver biome=WATER_COLOR_RESOLVER;
        WATER_COLOR_RESOLVER=(key,x,z)->BloodPond.tint(biome.getColor(key,x,z),x,z);
    }
}

package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.FireflyLight;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockLightEngine.class)
abstract class FireflyLightMixin {
    @ModifyReturnValue(method = "getEmission", at = @At("RETURN"))
    private int reverieDreams$fireflyLight(int original, long pos, BlockState state) {
        return FireflyLight.emission(this, pos, original);
    }
}

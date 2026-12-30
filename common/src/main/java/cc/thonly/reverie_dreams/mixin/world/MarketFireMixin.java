package cc.thonly.reverie_dreams.mixin.world;

import cc.thonly.reverie_dreams.world.gensokyo.gen.MoonbowMarket;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireBlock.class)
abstract class MarketFireMixin {
    // NeoForge appends the face to checkBurnOut. The first two arguments are shared.
    @Inject(method = "checkBurnOut", at = @At("HEAD"), cancellable = true)
    private void protectStalls(CallbackInfo ci, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        if (level instanceof ServerLevel server && MoonbowMarket.protectedBlock(server, pos)) ci.cancel();
    }
}

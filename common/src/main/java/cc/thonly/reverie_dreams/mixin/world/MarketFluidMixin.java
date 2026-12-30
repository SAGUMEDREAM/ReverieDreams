package cc.thonly.reverie_dreams.mixin.world;

import cc.thonly.reverie_dreams.world.gensokyo.gen.MoonbowMarket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlowingFluid.class)
abstract class MarketFluidMixin {
    // Cancel before water breaks a fitting and produces drops.
    @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
    private void protectStalls(LevelAccessor level, BlockPos pos, BlockState state, Direction direction,
                               FluidState fluid, CallbackInfo ci) {
        if (level instanceof ServerLevel server && MoonbowMarket.blockedPlacement(server, pos)) ci.cancel();
    }
}

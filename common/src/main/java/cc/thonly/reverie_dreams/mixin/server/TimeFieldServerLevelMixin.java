package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.time.TimeFields;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class TimeFieldServerLevelMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void reverie_dreams$bindTickQueues(CallbackInfo ci) {
        ServerLevel level = (ServerLevel)(Object)this;
        ((TimeFields.TickQueue)level.getBlockTicks()).reverie_dreams$bindTimeFieldLevel(level);
        ((TimeFields.TickQueue)level.getFluidTicks()).reverie_dreams$bindTimeFieldLevel(level);
    }

    @WrapWithCondition(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;randomTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"))
    private boolean reverie_dreams$allowBlockTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        return TimeFields.remaining(level, pos) == 0;
    }

    @WrapWithCondition(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;randomTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"))
    private boolean reverie_dreams$allowFluidTick(FluidState state, ServerLevel level, BlockPos pos, RandomSource random) {
        return TimeFields.remaining(level, pos) == 0;
    }

    // Vanilla samples a column near Y=0, then resolves separate surface positions for snow and ice.
    @WrapOperation(method = "tickPrecipitation", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"),
            @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;shouldSnow(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z")
    })
    private boolean reverie_dreams$allowSurfaceChange(Biome biome, LevelReader level, BlockPos surface, Operation<Boolean> original) {
        return TimeFields.remaining((ServerLevel)(Object)this, surface) == 0 && original.call(biome, level, surface);
    }

    @WrapWithCondition(method = "tickPrecipitation", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;handlePrecipitation(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/biome/Biome$Precipitation;)V"))
    private boolean reverie_dreams$allowPrecipitation(Block block, BlockState state, Level level, BlockPos surface, Biome.Precipitation precipitation) {
        return TimeFields.remaining(level, surface) == 0;
    }
}

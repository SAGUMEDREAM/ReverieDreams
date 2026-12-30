package cc.thonly.reverie_dreams.mixin.world;

import cc.thonly.reverie_dreams.world.gensokyo.BoundaryActionContext;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoBoundary;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaProtection;
import cc.thonly.reverie_dreams.world.gensokyo.gen.MoonbowMarket;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldGateProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Reject any block write outside the Gensokyo map while a player action is
 * running. This covers indirect writes from items such as buckets, bone meal,
 * hoes, and block placement, while leaving world generation untouched.
 */
@SuppressWarnings("ConstantValue")
@Mixin(Level.class)
public abstract class LevelBoundaryWriteMixin {
    // Reject before vanilla calculates loot, even if a tool bypasses ServerPlayerGameMode.
    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z",
            at = @At("HEAD"), cancellable = true)
    private void reverie_dream$protectArenaDrops(BlockPos pos, boolean drops, Entity source, int recursion,
                                                CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerLevel level
                && (ArenaProtection.isArena(level) || NetherworldGateProtection.protectedBlock(level, pos)
                || MoonbowMarket.protectedBlock(level, pos))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void reverie_dream$protectPlayerWrites(
            BlockPos pos, BlockState state, int flags,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (((Object) this) instanceof ServerLevel serverLevel
                && BoundaryActionContext.active()
                && GensokyoBoundary.isOutsideMap(serverLevel, pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void reverie_dream$protectPlayerWritesWithRecursion(
            BlockPos pos, BlockState state, int flags, int recursion,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (((Object) this) instanceof ServerLevel serverLevel
                && (ArenaProtection.protectedBlock(serverLevel, pos, state)
                || NetherworldGateProtection.blockedWrite(serverLevel, pos, state)
                || MoonbowMarket.blockedWrite(serverLevel, pos, state)
                || BoundaryActionContext.active() && GensokyoBoundary.isOutsideMap(serverLevel, pos))) {
            cir.setReturnValue(false);
        }
    }
}

package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.gensokyo.BoundaryActionContext;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoBoundary;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaProtection;
import cc.thonly.reverie_dreams.world.gensokyo.gen.MoonbowMarket;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldGateProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Player-only boundary protection: block breaking, block placement/dyeItem use,
 * and dyeItem use on blocks are all prevented outside the fixed Gensokyo map.
 * The context flag lets Level.setBlock distinguish these actions from world
 * generation and non-player writes.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeBoundaryMixin {
    @Shadow
    @Final
    protected ServerLevel level;

    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"), cancellable = true)
    private void reverie_dream$protectGateAttack(BlockPos pos, ServerboundPlayerActionPacket.Action action,
                                                Direction direction, int maxY, int sequence, CallbackInfo ci) {
        if (action != ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK
                && this.player.isWithinBlockInteractionRange(pos, 1.0)
                && (NetherworldGateProtection.protectedBlock(this.level, pos) || MoonbowMarket.protectedBlock(this.level, pos))) {
            NetherworldGateProtection.correctPrediction(this.player, this.level, pos);
            ci.cancel();
        }
    }

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void reverie_dream$protectGensokyoDestroy(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (ArenaProtection.isArena(this.level) || GensokyoBoundary.isOutsideMap(this.level, pos)
                || NetherworldGateProtection.protectedBlock(this.level, pos) || MoonbowMarket.protectedBlock(this.level, pos)) {
            cir.setReturnValue(false);
            return;
        }
        BoundaryActionContext.enter();
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void reverie_dream$endProtectGensokyoDestroy(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        BoundaryActionContext.exit();
    }

    @Inject(method = "useItem", at = @At("HEAD"))
    private void reverie_dream$enterPlayerItemUse(
            ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        BoundaryActionContext.enterUse(stack);
    }

    @Inject(method = "useItem", at = @At("RETURN"))
    private void reverie_dream$exitPlayerItemUse(
            ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        BoundaryActionContext.exit();
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void reverie_dream$protectGensokyoUseOn(
            ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir
    ) {
        BlockPos clicked = hit.getBlockPos();
        BlockPos placement = clicked.relative(hit.getDirection());
        if (ArenaProtection.blockedInteraction(this.level, clicked, stack) || GensokyoBoundary.isOutsideMap(this.level, clicked)
                || GensokyoBoundary.isOutsideMap(this.level, placement)
                || MoonbowMarket.blockedUse(this.level, clicked, hit.getDirection(), stack)
                || NetherworldGateProtection.blockedUse(this.level, player, clicked, hit.getDirection(), stack, hand)) {
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }
        BoundaryActionContext.enterUse(stack);
    }

    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void reverie_dream$exitPlayerUseOn(
            ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir
    ) {
        BoundaryActionContext.exit();
    }
}

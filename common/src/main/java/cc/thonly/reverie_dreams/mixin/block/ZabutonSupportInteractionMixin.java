package cc.thonly.reverie_dreams.mixin.block;

import cc.thonly.reverie_dreams.block.decor.ZabutonSupportInteraction;
import cc.thonly.reverie_dreams.block.kitchen.PlateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class ZabutonSupportInteractionMixin {
    @Inject(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("RETURN"), cancellable = true)
    private void reverie_dreams$cushionOutline(BlockGetter level, BlockPos pos, CollisionContext context,
                                              CallbackInfoReturnable<VoxelShape> cir) {
        BlockState state = (BlockState) (Object) this;
        VoxelShape shape = ZabutonSupportInteraction.outline(state, level, pos, cir.getReturnValue(), context);
        if (level != null && state.getBlock() instanceof SlabBlock)
            shape = PlateBlock.slabOutline(level, pos, shape);
        cir.setReturnValue(shape);
    }

    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void reverie_dreams$cushionUse(Level level, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        var target = ZabutonSupportInteraction.targetForHit((BlockState) (Object) this, level, hit);
        if (target != null) cir.setReturnValue(target.state().useWithoutItem(level, player, target.hostHit(hit)));
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void reverie_dreams$cushionUseItem(ItemStack stack, Level level, Player player, InteractionHand hand,
                                              BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        var target = ZabutonSupportInteraction.targetForHit((BlockState) (Object) this, level, hit);
        if (target != null) cir.setReturnValue(target.state().useItemOn(stack, level, player, hand, target.hostHit(hit)));
    }

    @Inject(method = "updateShape", at = @At("RETURN"))
    private void reverie_dreams$cushionSupport(LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                               Direction side, BlockPos neighborPos, BlockState neighborState,
                                               RandomSource random, CallbackInfoReturnable<BlockState> cir) {
        ZabutonSupportInteraction.supportChanged((BlockState) (Object) this, level, ticks, pos, side);
    }
}

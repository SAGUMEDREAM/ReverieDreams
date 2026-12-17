package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestEvents;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.CropBlock;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ServerPlayerGameMode.class)
abstract class ResidentQuestHarvestMixin {
    @Shadow protected ServerLevel level;
    @Shadow @Final protected ServerPlayer player;
    @WrapMethod(method = "destroyBlock")
    private boolean reverieDreams$harvested(BlockPos position, Operation<Boolean> original) {
        var before = level.getBlockState(position);
        boolean mature = reverieDreams$mature(before);
        boolean result = original.call(position);
        if (result && mature && !player.isCreative() && !level.getBlockState(position).equals(before))
            ResidentQuestEvents.harvested(player, before);
        return result;
    }
    @WrapMethod(method = "useItemOn")
    private net.minecraft.world.InteractionResult reverieDreams$activityInteraction(ServerPlayer actor, net.minecraft.world.level.Level world,
            net.minecraft.world.item.ItemStack stack, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit,
            Operation<net.minecraft.world.InteractionResult> original) {
        var before = world.getBlockState(hit.getBlockPos());
        var result = original.call(actor, world, stack, hand, hit);
        var after = world.getBlockState(hit.getBlockPos());
        boolean picked = before.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH)
                || before.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.BERRIES);
        if (result.consumesAction() && picked && reverieDreams$mature(before) && !reverieDreams$mature(after) && !before.equals(after))
            ResidentQuestEvents.harvested(actor, before);
        if (result != net.minecraft.world.InteractionResult.FAIL)
            cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype.activitySignal(actor, hit.getBlockPos());
        return result;
    }
    private static boolean reverieDreams$mature(net.minecraft.world.level.block.state.BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) return crop.isMaxAge(state);
        if (state.is(net.minecraft.world.level.block.Blocks.NETHER_WART)) return state.getValue(net.minecraft.world.level.block.NetherWartBlock.AGE) == 3;
        if (state.is(net.minecraft.world.level.block.Blocks.COCOA)) return state.getValue(net.minecraft.world.level.block.CocoaBlock.AGE) == 2;
        if (state.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH)) return state.getValue(net.minecraft.world.level.block.SweetBerryBushBlock.AGE) >= 2;
        if (state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.BERRIES)) return state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.BERRIES);
        return state.is(net.minecraft.world.level.block.Blocks.MELON) || state.is(net.minecraft.world.level.block.Blocks.PUMPKIN);
    }
}

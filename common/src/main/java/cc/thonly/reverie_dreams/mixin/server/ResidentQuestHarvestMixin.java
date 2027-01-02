package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.data.accessory.KeepsakeUtility;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestEvents;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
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
        if (result && !player.isCreative()) KeepsakeUtility.replant(player, position, before);
        return result;
    }
    @WrapMethod(method = "useItemOn")
    private InteractionResult reverieDreams$activityInteraction(ServerPlayer actor, Level world,
            ItemStack stack, InteractionHand hand, BlockHitResult hit,
            Operation<InteractionResult> original) {
        var before = world.getBlockState(hit.getBlockPos());
        var result = original.call(actor, world, stack, hand, hit);
        var after = world.getBlockState(hit.getBlockPos());
        boolean picked = before.is(Blocks.SWEET_BERRY_BUSH)
                || before.hasProperty(BlockStateProperties.BERRIES);
        if (result.consumesAction() && picked && reverieDreams$mature(before) && !reverieDreams$mature(after) && !before.equals(after))
            ResidentQuestEvents.harvested(actor, before);
        if (result != InteractionResult.FAIL)
            ResidentPrototype.activitySignal(actor, hit.getBlockPos());
        return result;
    }
    private static boolean reverieDreams$mature(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) return crop.isMaxAge(state);
        if (state.is(Blocks.NETHER_WART)) return state.getValue(NetherWartBlock.AGE) == 3;
        if (state.is(Blocks.COCOA)) return state.getValue(CocoaBlock.AGE) == 2;
        if (state.is(Blocks.SWEET_BERRY_BUSH)) return state.getValue(SweetBerryBushBlock.AGE) >= 2;
        if (state.hasProperty(BlockStateProperties.BERRIES)) return state.getValue(BlockStateProperties.BERRIES);
        return state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN);
    }
}

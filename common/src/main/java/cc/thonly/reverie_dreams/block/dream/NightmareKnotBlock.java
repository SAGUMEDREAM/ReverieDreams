package cc.thonly.reverie_dreams.block.dream;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamNightmareEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class NightmareKnotBlock extends Block {
    public NightmareKnotBlock(Properties properties){super(properties);}
    @Override public InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if(!level.dimension().equals(RDBuiltinLevels.DREAM_WORLD))return InteractionResult.PASS;
        if(!player.isShiftKeyDown()){
            if(!level.isClientSide())player.sendOverlayMessage(Component.translatable("message.reverie_dreams.nightmare.knot"));
            return InteractionResult.SUCCESS;
        }
        if(level instanceof ServerLevel server && player.mayInteract(server,pos)&&player.mayBuild()
                &&level.getBlockState(pos).is(this)&&level.removeBlock(pos,false))harvest(server,pos,player);
        return InteractionResult.SUCCESS;
    }
    @Override public void playerDestroy(Level level,Player player,BlockPos pos,BlockState state,BlockEntity entity,ItemStack tool) {
        super.playerDestroy(level,player,pos,state,entity,tool);
        if(level instanceof ServerLevel server && level.dimension().equals(RDBuiltinLevels.DREAM_WORLD))harvest(server,pos,player);
    }
    private static void harvest(ServerLevel level,BlockPos pos,Player player){
        var reward=RDItems.NIGHTMARE_CRYSTAL.toStack();if(!player.addItem(reward))player.drop(reward,false);
        DreamNightmareEvents.wake(level,pos);
    }
}

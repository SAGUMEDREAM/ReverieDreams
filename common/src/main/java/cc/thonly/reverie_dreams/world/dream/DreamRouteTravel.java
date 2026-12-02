package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import java.util.EnumSet;

/** One physical bookmark on each spool; it records a place the holder has reached. */
public final class DreamRouteTravel {
    private static final String ANCHOR="ReverieDreamRoute";
    private DreamRouteTravel() {}

    public static boolean bind(ServerPlayer player, ItemStack stack, BlockPos floor) {
        if (!(player.level() instanceof ServerLevel level) || !level.dimension().equals(RDBuiltinLevels.DREAM_WORLD)
                || !player.onGround() || player.isPassenger() || !level.getBlockState(floor).is(RDBlocks.DREAM_STONE_BRICK.block().asBlock())
                || player.position().distanceToSqr(Vec3.atCenterOf(floor))>25
                || !player.mayInteract(level,floor) || !player.mayUseItemAt(floor,Direction.UP,stack)
                || !safe(level,player,floor.above())) return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->tag.putLong(ANCHOR,floor.above().asLong()));
        player.sendSystemMessage(Component.translatable("message.reverie_dreams.dream_spool.bound",floor.getX(),floor.getY()+1,floor.getZ()),true);
        return true;
    }

    public static BlockPos anchor(ItemStack stack) {
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        return tag.contains(ANCHOR)?BlockPos.of(tag.getLongOr(ANCHOR,0)):null;
    }

    public static boolean revisit(ServerPlayer player,ItemStack stack) {
        BlockPos pos=anchor(stack);
        if(pos==null || !(player.level() instanceof ServerLevel level) || !level.dimension().equals(RDBuiltinLevels.DREAM_WORLD)
                || !player.isAlive() || !player.onGround() || player.isPassenger() || player.getCooldowns().isOnCooldown(stack)
                || !level.getWorldBorder().isWithinBounds(pos) || pos.getY()<=level.getMinY() || pos.getY()+2>=level.getMaxY()) return false;
        level.getChunkAt(pos);
        if(!safe(level,player,pos))return false;
        if(!player.teleportTo(level,pos.getX()+.5,pos.getY(),pos.getZ()+.5,EnumSet.noneOf(Relative.class),player.getYRot(),player.getXRot(),true))return false;
        player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;
        player.getCooldowns().addCooldown(stack,20*20);
        return true;
    }

    private static boolean safe(ServerLevel level,ServerPlayer player,BlockPos pos) {
        return level.getFluidState(pos).isEmpty() && level.getFluidState(pos.above()).isEmpty()
                && level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)
                && level.noBlockCollision(player,player.getBoundingBox().move(pos.getX()+.5-player.getX(),pos.getY()-player.getY(),pos.getZ()+.5-player.getZ()));
    }
}

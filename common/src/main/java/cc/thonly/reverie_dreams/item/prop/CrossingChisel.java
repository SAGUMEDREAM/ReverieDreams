package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class CrossingChisel extends Item {
    public static final Integer DEFAULT_VALUE = 16;

    public CrossingChisel(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        Level world = context.getLevel();
        Player player = context.getPlayer();
        BlockPos origin = context.getClickedPos();
        Direction direction = context.getClickedFace();
        Integer maxDistance = stack.get(RDDataComponentTypes.MAX_DISTANCE.value());
        maxDistance = maxDistance != null ? maxDistance : DEFAULT_VALUE;

        if (player == null) return InteractionResult.PASS;
        BlockPos destination = getTravelPos(world, origin, direction.getOpposite(), maxDistance);
        if (destination == null) return InteractionResult.FAIL;
        if (world.isClientSide()) return InteractionResult.SUCCESS;

        player.teleportTo(destination.getX() + 0.5, destination.getY(), destination.getZ() + 0.5);
        world.levelEvent(2001, origin, 0);
        world.playSound(null, destination, SoundEvents.CHORUS_FRUIT_TELEPORT, player.getSoundSource(), 1.0f, 1.0f);
        player.swing(context.getHand());
        stack.hurtAndBreak(1, player, context.getHand() == InteractionHand.MAIN_HAND
                ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        return InteractionResult.SUCCESS_SERVER;
    }

    private static BlockPos getTravelPos(Level world, BlockPos origin, Direction travel, int maxDistance) {
        for (int offset = 0; offset <= maxDistance; offset++) {
            BlockPos feet = origin.relative(travel, offset);
            if (!world.isInWorldBounds(feet) || !world.getWorldBorder().isWithinBounds(feet)) return null;
            BlockState state = world.getBlockState(feet);
            if (state.is(Blocks.OBSIDIAN) || state.getDestroySpeed(world, feet) < 0) return null;
            if (state.isAir() && world.isInWorldBounds(feet.above()) && world.getBlockState(feet.above()).isAir()
                    && world.getBlockState(feet.below()).isFaceSturdy(world, feet.below(), Direction.UP)) return feet;
        }
        return null;
    }
}

package cc.thonly.reverie_dreams.block.decor.workshop;

import cc.thonly.reverie_dreams.block.cooking.AbstractKitchenwareBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

public class WorkshopCounterBlock extends WorkshopStorageBlock {
    public static final MapCodec<WorkshopCounterBlock> CODEC = simpleCodec(WorkshopCounterBlock::new);

    public WorkshopCounterBlock(Properties properties) {
        super(WorkshopKind.CONNECTED_COUNTER, properties);
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                       Player player, InteractionHand hand, BlockHitResult hit) {
        // Let the block item place the appliance instead of depositing it in the display.
        if (hit.getDirection() == Direction.UP && stack.getItem() instanceof BlockItem item
                && item.getBlock() instanceof AbstractKitchenwareBlock) {
            return InteractionResult.PASS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WorkshopConnections.PROPERTIES);
    }

    private BlockState connect(BlockState state, LevelReader level, BlockPos pos) {
        return WorkshopConnections.update(state, level, pos, (direction, other) -> other.getBlock() instanceof WorkshopCounterBlock);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connect(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return direction.getAxis().isHorizontal() ? connect(state, level, pos) : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }

    @Override
    protected String model(BlockState state) {
        return kind.id() + "_" + WorkshopConnections.localMask(state) + (state.getValue(OPEN) ? "_open" : "");
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return WorkshopConnections.rotate(state, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return WorkshopConnections.mirror(state, mirror);
    }
}

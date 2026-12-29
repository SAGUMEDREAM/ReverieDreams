package cc.thonly.reverie_dreams.block.decor.workshop;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Function;

public class WorkshopBridgeBlock extends WorkshopDecorBlock implements SimpleWaterloggedBlock {
    // Local sides travel with the facing when a structure rotates.
    public static final BooleanProperty LEFT_JOINED = BooleanProperty.create("left_joined");
    public static final BooleanProperty RIGHT_JOINED = BooleanProperty.create("right_joined");
    private final Function<BlockState, VoxelShape> shapes;

    public static final MapCodec<WorkshopBridgeBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            StringRepresentable.fromEnum(WorkshopKind::values).fieldOf("kind").forGetter(block -> block.kind), propertiesCodec()).apply(instance, WorkshopBridgeBlock::new));

    public WorkshopBridgeBlock(WorkshopKind kind, Properties properties) {
        super(kind, properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false)
                .setValue(LEFT_JOINED, false).setValue(RIGHT_JOINED, false));
        shapes = getShapeForEachState(this::bridgeShape, BlockStateProperties.WATERLOGGED);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.WATERLOGGED, LEFT_JOINED, RIGHT_JOINED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = super.getStateForPlacement(context);
        Direction facing = state.getValue(FACING);
        return state.setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER)
                .setValue(LEFT_JOINED, joins(facing, level.getBlockState(pos.relative(facing.getCounterClockWise()))))
                .setValue(RIGHT_JOINED, joins(facing, level.getBlockState(pos.relative(facing.getClockWise()))));
    }

    private boolean joins(Direction facing, BlockState neighbor) {
        if (!neighbor.is(this)) return false;
        Direction other = neighbor.getValue(FACING);
        return other == facing || (kind == WorkshopKind.TAIKO_BRIDGE_CROWN && other == facing.getOpposite());
    }

    private VoxelShape bridgeShape(BlockState state) {
        Direction facing = state.getValue(FACING);
        VoxelShape shape = WorkshopShapes.shape(kind.id() + "_deck", facing);
        if (!state.getValue(LEFT_JOINED)) shape = Shapes.or(shape, WorkshopShapes.shape(kind.id() + "_left", facing));
        if (!state.getValue(RIGHT_JOINED)) shape = Shapes.or(shape, WorkshopShapes.shape(kind.id() + "_right", facing));
        return shape;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.apply(state);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) return state;
        return super.mirror(state, mirror)
                .setValue(LEFT_JOINED, state.getValue(RIGHT_JOINED))
                .setValue(RIGHT_JOINED, state.getValue(LEFT_JOINED));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (state.getValue(BlockStateProperties.WATERLOGGED))
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        Direction facing = state.getValue(FACING);
        if (direction == facing.getCounterClockWise()) return state.setValue(LEFT_JOINED, joins(facing, neighbor));
        if (direction == facing.getClockWise()) return state.setValue(RIGHT_JOINED, joins(facing, neighbor));
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }
}

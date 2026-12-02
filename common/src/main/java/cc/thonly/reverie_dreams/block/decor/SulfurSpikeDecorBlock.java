package cc.thonly.reverie_dreams.block.decor;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Original 26.2 dimensions/state names and placement, with no decorative growth/damage ticks. */
public final class SulfurSpikeDecorBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<SulfurSpikeDecorBlock> CODEC = simpleCodec(SulfurSpikeDecorBlock::new);
    public static final EnumProperty<Direction> TIP_DIRECTION = BlockStateProperties.VERTICAL_DIRECTION;
    public static final EnumProperty<DripstoneThickness> THICKNESS = BlockStateProperties.DRIPSTONE_THICKNESS;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape MERGE = Block.column(6, 0, 16), UP = Block.column(6, 0, 11), DOWN = Block.column(6, 5, 16),
            FRUSTUM = Block.column(8, 0, 16), MIDDLE = Block.column(10, 0, 16), BASE = Block.column(12, 0, 16);

    public SulfurSpikeDecorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(TIP_DIRECTION, Direction.UP).setValue(THICKNESS, DripstoneThickness.TIP).setValue(WATERLOGGED, false));
    }
    @Override public MapCodec<SulfurSpikeDecorBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(TIP_DIRECTION, THICKNESS, WATERLOGGED); }
    private boolean directed(BlockState state, Direction direction) { return state.is(this) && state.getValue(TIP_DIRECTION) == direction; }
    private boolean supported(LevelReader level, BlockPos pos, Direction direction) {
        var behind = pos.relative(direction.getOpposite()); var state = level.getBlockState(behind);
        return state.isFaceSturdy(level, behind, direction) || directed(state, direction);
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) { return supported(level, pos, state.getValue(TIP_DIRECTION)); }
    private DripstoneThickness thickness(LevelReader level, BlockPos pos, Direction direction, boolean merge) {
        var front = level.getBlockState(pos.relative(direction));
        if (directed(front, direction.getOpposite())) return !merge && front.getValue(THICKNESS) != DripstoneThickness.TIP_MERGE ? DripstoneThickness.TIP : DripstoneThickness.TIP_MERGE;
        if (!directed(front, direction)) return DripstoneThickness.TIP;
        if (front.getValue(THICKNESS) == DripstoneThickness.TIP || front.getValue(THICKNESS) == DripstoneThickness.TIP_MERGE) return DripstoneThickness.FRUSTUM;
        return directed(level.getBlockState(pos.relative(direction.getOpposite())), direction) ? DripstoneThickness.MIDDLE : DripstoneThickness.BASE;
    }
    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        var level = context.getLevel(); var pos = context.getClickedPos(); var direction = context.getNearestLookingVerticalDirection().getOpposite();
        if (!supported(level, pos, direction)) direction = direction.getOpposite();
        if (!supported(level, pos, direction)) return null;
        return defaultBlockState().setValue(TIP_DIRECTION, direction).setValue(THICKNESS, thickness(level, pos, direction, !context.isSecondaryUseActive()))
                .setValue(WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
    }
    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        if (direction.getAxis() != Direction.Axis.Y) return state;
        return state.setValue(THICKNESS, thickness(level, pos, state.getValue(TIP_DIRECTION), state.getValue(THICKNESS) == DripstoneThickness.TIP_MERGE));
    }
    @Override protected FluidState getFluidState(BlockState state) { return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        var shape = switch (state.getValue(THICKNESS)) {
            case TIP_MERGE -> MERGE;
            case TIP -> state.getValue(TIP_DIRECTION) == Direction.DOWN ? DOWN : UP;
            case FRUSTUM -> FRUSTUM;
            case MIDDLE -> MIDDLE;
            case BASE -> BASE;
        };
        return shape.move(state.getOffset(pos));
    }
    @Override protected float getMaxHorizontalOffset() { return .125F; }
    @Override protected boolean isCollisionShapeFullBlock(BlockState state, BlockGetter level, BlockPos pos) { return false; }
    @Override protected boolean isPathfindable(BlockState state, PathComputationType type) { return false; }
}

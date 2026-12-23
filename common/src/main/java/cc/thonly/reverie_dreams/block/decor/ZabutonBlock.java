package cc.thonly.reverie_dreams.block.decor;

import cc.thonly.reverie_dreams.block.base.SeatBlock;
import cc.thonly.reverie_dreams.entity.CushionSeatEntity;
import cc.thonly.reverie_dreams.entity.SeatEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.Half;
import java.util.EnumMap;
import java.util.Map;

/**
 * A floor cushion: a one pixel thick decoration that a player can sit on.
 * Sitting reuses the shared seat entity, so it behaves like the kitchen
 * chairs (shift-click or shift to stand up).
 */
public class ZabutonBlock extends ThinDecorBlock implements SeatBlock {
    public static final MapCodec<ZabutonBlock> CODEC = simpleCodec(ZabutonBlock::new);
    public static final EnumProperty<Support> SUPPORT = EnumProperty.create("support", Support.class);

    public enum Support implements StringRepresentable {
        FLOOR("floor", 0), HALF("half", 8), BED("bed", 7), BELOW("below", 16);
        private final String name;
        private final int drop;
        Support(String name, int drop) { this.name = name; this.drop = drop; }
        @Override public String getSerializedName() { return name; }
        public int dropPixels() { return drop; }
        public double offsetY() { return -drop / 16.0; }
    }

    private static final VoxelShape CUSHION = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);
    private final DyeColor color;
    private final Map<Support, Map<Direction, VoxelShape>> visualShapes = new EnumMap<>(Support.class);
    private final Map<Support, Map<Direction, VoxelShape>> collisionShapes = new EnumMap<>(Support.class);

    public ZabutonBlock(Properties properties) {
        this(DyeColor.BLUE, properties);
    }

    public ZabutonBlock(DyeColor color, Properties properties) {
        this(color, properties, CUSHION, true);
    }

    public ZabutonBlock(Properties properties, VoxelShape northShape, boolean hasCollision) {
        this(DyeColor.BLUE, properties, northShape, hasCollision);
    }

    private ZabutonBlock(DyeColor color, Properties properties, VoxelShape northShape, boolean hasCollision) {
        super(properties, northShape, hasCollision);
        this.color = color;
        this.registerDefaultState(this.defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(OCCUPIED, false).setValue(SUPPORT, Support.FLOOR));
        for (Support support : Support.values()) {
            var visual = new EnumMap<Direction, VoxelShape>(Direction.class);
            var collision = new EnumMap<Direction, VoxelShape>(Direction.class);
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                var state = defaultBlockState().setValue(FACING, facing);
                visual.put(facing, super.getVisualShape(state, null, BlockPos.ZERO, CollisionContext.empty())
                        .move(0, support.offsetY(), 0));
                collision.put(facing, super.getCollisionShape(state, null, BlockPos.ZERO, CollisionContext.empty())
                        .move(0, support.offsetY(), 0));
            }
            visualShapes.put(support, visual);
            collisionShapes.put(support, collision);
        }
    }

    public DyeColor color() {
        return this.color;
    }

    @Override
    public double seatHeight() {
        return 1.0 / 16.0;
    }

    @Override public double seatHeight(BlockState state) {
        return seatHeight() + state.getValue(SUPPORT).offsetY();
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = super.getStateForPlacement(context);
        Support support = Support.FLOOR;
        if (context.getClickedFace() == Direction.UP) {
            int drop = (int) Math.round((context.getClickedPos().getY() - context.getClickLocation().y) * 16);
            if (drop == 8) support = Support.HALF;
            else if (drop == 7) support = Support.BED;
        }
        return state.setValue(SUPPORT, support);
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return switch (state.getValue(SUPPORT)) {
            case FLOOR -> true; // Preserve existing floor-cushion behavior and old saved states.
            case HALF -> (below.getBlock() instanceof SlabBlock && below.getValue(SlabBlock.TYPE) == SlabType.BOTTOM)
                    || (below.getBlock() instanceof StairBlock && below.getValue(StairBlock.HALF) == Half.BOTTOM);
            case BED -> below.getBlock() instanceof BedBlock;
            // Authored cushions alongside wall banners need a separate host cell above the banner.
            case BELOW -> below.getBlock() instanceof AbstractBannerBlock
                    && level.getBlockState(pos.below(2)).isFaceSturdy(level, pos.below(2), Direction.UP);
        };
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                               BlockPos pos, Direction side, BlockPos neighborPos,
                                               BlockState neighborState, RandomSource random) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) level.destroyBlock(pos, true);
    }

    @Override
    public SeatEntity createSeat(Level level) {
        return new CushionSeatEntity(level);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return visualShapes.get(state.getValue(SUPPORT)).get(state.getValue(FACING));
    }

    @Override protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return visualShapes.get(state.getValue(SUPPORT)).get(state.getValue(FACING));
    }

    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return collisionShapes.get(state.getValue(SUPPORT)).get(state.getValue(FACING));
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                            BlockHitResult hitResult) {
        if (!level.isClientSide()) {
            if (player.isShiftKeyDown()) {
                return SeatBlock.ejectSeat(state, level, pos)
                        ? InteractionResult.SUCCESS_SERVER
                        : InteractionResult.FAIL;
            }

            if (state.getValue(OCCUPIED) && SeatBlock.unlockIfFree(state, level, pos)) {
                state = level.getBlockState(pos);
            }

            if (state.getValue(OCCUPIED)) {
                return InteractionResult.FAIL;
            }

            return SeatBlock.sit(state, level, pos, player)
                    ? InteractionResult.SUCCESS_SERVER
                    : InteractionResult.FAIL;
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OCCUPIED, SUPPORT);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }
}

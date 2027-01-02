package cc.thonly.reverie_dreams.block.kitchen;

import cc.thonly.reverie_dreams.block.entity.PlateBlockEntity;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.Vec3;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import cc.thonly.reverie_dreams.block.decor.DirtPathSlabBlock;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.InteractionHand;

import java.util.EnumMap;
import java.util.Map;

@Setter
@Getter
public class PlateBlock extends BaseEntityBlock {
    public static final MapCodec<PlateBlock> CODEC = PlateBlock.simpleCodec(PlateBlock::new);
    public static final VoxelShape SHAPE = Block.column(14.0, 0.0, 2.0);

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty HAS_DRINK = BooleanProperty.create("has_drink");
    // Local coordinates in model pixels, viewed from the front (south).
    public static final double SIDE_SCALE = 10.0 / 14.0;
    public static final double DISH_X = 5.5;
    public static final double CUP_X = 13.25;
    public static final double CUP_WIDTH = 4.5;
    public static final double CUP_HEIGHT = 7.5;
    public static final EnumProperty<Support> SUPPORT = EnumProperty.create("support", Support.class);

    public enum Support implements StringRepresentable {
        FLOOR("floor", 0), SLAB("slab", 8), PATH("path", 9);

        private final String name;
        public final int dropPixels;
        final VoxelShape shape;
        private final Map<Direction, VoxelShape> settings = new EnumMap<>(Direction.class);

        Support(String name, int dropPixels) {
            this.name = name;
            this.dropPixels = dropPixels;
            this.shape = SHAPE.move(0, offset(), 0);
            for (Direction front : Direction.Plane.HORIZONTAL) {
                Direction right = front.getCounterClockWise();
                VoxelShape dish = Block.column(10, 0, 2).move(right.getStepX() * (DISH_X - 8) / 16,
                        offset(), right.getStepZ() * (DISH_X - 8) / 16);
                VoxelShape cup = Block.column(CUP_WIDTH, 0, CUP_HEIGHT).move(right.getStepX() * (CUP_X - 8) / 16,
                        offset(), right.getStepZ() * (CUP_X - 8) / 16);
                settings.put(front, Shapes.or(dish, cup));
            }
        }

        public double offset() { return -dropPixels / 16.0; }
        @Override public String getSerializedName() { return name; }

        static Support of(BlockState below) {
            if (!(below.getBlock() instanceof SlabBlock) || below.getValue(SlabBlock.TYPE) != SlabType.BOTTOM)
                return FLOOR;
            return below.getBlock() instanceof DirtPathSlabBlock ? PATH : SLAB;
        }
    }

    public PlateBlock(Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(SUPPORT, Support.FLOOR)
                .setValue(FACING, Direction.SOUTH).setValue(HAS_DRINK, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SUPPORT, FACING, HAS_DRINK);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState below = context.getLevel().getBlockState(context.getClickedPos().below());
        return defaultBlockState().setValue(SUPPORT, Support.of(below))
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction side, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (side != Direction.DOWN) return state;
        Support next = Support.of(neighborState);
        // A merged double slab raises the plate in place, keeping its block entity.
        if (state.getValue(SUPPORT) != Support.FLOOR && next == Support.FLOOR
                && !neighborState.isFaceSturdy(level, neighborPos, Direction.UP))
            return Blocks.AIR.defaultBlockState();
        return state.setValue(SUPPORT, next);
    }

    // The vanilla ray traverses the slab cell even when it never enters the host cell.
    public static VoxelShape slabOutline(BlockGetter level, BlockPos pos, VoxelShape original) {
        BlockState above = level.getBlockState(pos.above());
        if (above.getBlock() instanceof PlateBlock && above.getValue(SUPPORT) != Support.FLOOR)
            return Shapes.or(original, outline(above).move(0, 1, 0));
        return original;
    }

    public static BlockHitResult resolveHit(BlockGetter level, BlockHitResult hit) {
        if (hit.getType() != HitResult.Type.BLOCK) return hit;
        BlockPos pos = hit.getBlockPos();
        if (!(level.getBlockState(pos).getBlock() instanceof SlabBlock)) return hit;
        BlockPos host = pos.above();
        BlockState above = level.getBlockState(host);
        if (!(above.getBlock() instanceof PlateBlock)) return hit;
        Support support = above.getValue(SUPPORT);
        var point = hit.getLocation();
        if (support == Support.FLOOR || point.y <= host.getY() + support.offset()
                || outline(above).toAabbs().stream().noneMatch(box -> box.move(host).inflate(1e-6).contains(point))) return hit;
        // Keep side hits on the 7px path tread within vanilla's use packet bounds.
        return new BlockHitResult(point.add(0, Math.max(0, host.getY() - 0.5 - point.y), 0),
                hit.getDirection(), host, hit.isInside());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return outline(state);
    }

    private static VoxelShape outline(BlockState state) {
        Support support = state.getValue(SUPPORT);
        return state.getValue(HAS_DRINK) ? support.settings.get(state.getValue(FACING)) : support.shape;
    }

    static boolean hitsDrink(BlockState state, BlockPos pos, BlockHitResult hit) {
        if (!state.getValue(HAS_DRINK) || hit == null) return false;
        Direction right = state.getValue(FACING).getCounterClockWise();
        Vec3 delta = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        return (delta.x * right.getStepX() + delta.z * right.getStepZ()) * 16 >= CUP_X - CUP_WIDTH / 2 - 8 - 1e-5;
    }

    @Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                       Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof PlateBlockEntity plate))
            return InteractionResult.PASS;
        boolean cup = hitsDrink(state, pos, hit);
        if (player.isShiftKeyDown()) return consume(world, pos, player, cup);
        if (stack.isEmpty())
            return removeServing(world, pos, plate, cup, InteractionResult.TRY_WITH_EMPTY_HAND);

        // A drink can be added to an occupied plate, or a dish to an occupied setting.
        boolean drink = isBeverage(stack);
        if (drink ? !plate.getDrink().isEmpty() : !plate.getItem().isEmpty())
            return removeServing(world, pos, plate, drink || cup, InteractionResult.PASS);
        if (world instanceof ServerLevel && !world.isClientSide()) {
            var serving = IngredientStack.of(stack.copyWithCount(1));
            if (drink) {
                plate.setDrink(serving);
            } else {
                plate.setYaw(state.getValue(FACING).toYRot());
                plate.setItem(serving);
            }
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    public static boolean isBeverage(ItemStack stack) {
        return !stack.isEmpty() && (stack.getUseAnimation() == ItemUseAnimation.DRINK || stack.is(RDItemTags.BEVERAGE));
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        boolean cup = hitsDrink(state, pos, hit);
        if (player.isShiftKeyDown()) return consume(world, pos, player, cup);
        if (!(world.getBlockEntity(pos) instanceof PlateBlockEntity plate)) return InteractionResult.PASS;
        return removeServing(world, pos, plate, cup, InteractionResult.PASS);
    }

    private InteractionResult removeServing(Level world, BlockPos pos, PlateBlockEntity plate, boolean cup,
                                             InteractionResult emptyResult) {
        var contents = cup ? plate.getDrink() : plate.getItem();
        if (contents.isEmpty()) return emptyResult;
        if (!world.isClientSide() && world instanceof ServerLevel server) {
            BlockState state = world.getBlockState(pos);
            Support support = state.getValue(SUPPORT);
            boolean paired = state.getValue(HAS_DRINK);
            double center = !paired && support == Support.FLOOR ? 0 : 0.5;
            Direction right = state.getValue(FACING).getCounterClockWise();
            double shift = paired ? ((cup ? CUP_X : DISH_X) - 8) / 16 : 0;
            ItemEntity dropped = new ItemEntity(server, pos.getX() + center + right.getStepX() * shift,
                    pos.getY() + support.offset() + (center == 0 ? 0 : 0.15),
                    pos.getZ() + center + right.getStepZ() * shift, contents.build(), 0, 0.2, 0);
            if (!server.addFreshEntity(dropped)) return InteractionResult.FAIL;
            if (cup) plate.setDrink(IngredientStack.empty());
            else plate.setItem(IngredientStack.empty());
        }
        return world.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    /** The sneak-use event lacks exact coordinates. Reconstruct the target only for paired settings. */
    public InteractionResult consumeFood(Level world, BlockPos pos, Player player) {
        var state = world.getBlockState(pos);
        boolean cup = false;
        if (state.getValue(HAS_DRINK)) {
            if (!(player.pick(player.blockInteractionRange() + 1, 1, false) instanceof BlockHitResult hit)
                    || !resolveHit(world, hit).getBlockPos().equals(pos) || hit.getType() != HitResult.Type.BLOCK)
                return InteractionResult.PASS;
            cup = hitsDrink(state, pos, hit);
        }
        return consume(world, pos, player, cup);
    }

    private InteractionResult consume(Level world, BlockPos pos, Player player, boolean cup) {
        if (!(world.getBlockEntity(pos) instanceof PlateBlockEntity plate))
            return InteractionResult.PASS;
        ItemStack content = (cup ? plate.getDrink() : plate.getItem()).build();
        Consumable consumable = content.get(DataComponents.CONSUMABLE);
        if (content.isEmpty() || consumable == null || (!cup && !content.has(DataComponents.FOOD))
                || !consumable.canConsume(player, content))
            return InteractionResult.PASS;
        if (!world.isClientSide() && world instanceof ServerLevel) {
            var remainder = IngredientStack.of(content.finishUsingItem(world, player));
            if (cup) plate.setDrink(remainder);
            else plate.setItem(remainder);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlateBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, RDBlockEntityTypes.PLATE.value(), PlateBlockEntity::tick);
    }

}

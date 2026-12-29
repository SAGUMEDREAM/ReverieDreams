package cc.thonly.reverie_dreams.block.decor.shrine;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A lit statue remembers the offering. The gate itself only stays open briefly. */
public final class BoundaryStatueBlock extends ShrineBlock {
    public static final MapCodec<BoundaryStatueBlock> CODEC = simpleCodec(BoundaryStatueBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 2, 15),
            Block.box(2, 2, 2, 14, 3, 14),
            Block.box(5, 3, 5, 11, 7, 11),
            Block.box(4, 3, 6, 5, 6, 12),
            Block.box(11, 3, 6, 12, 6, 12),
            Block.box(4, 3, 12, 7, 6, 14),
            Block.box(3, 6, 12, 6, 8, 14),
            Block.box(3, 8, 11, 5, 9, 13),
            Block.box(5, 3, 3, 7, 5, 5),
            Block.box(5, 5, 4, 7, 7, 5),
            Block.box(9, 3, 3, 11, 5, 5),
            Block.box(9, 5, 4, 11, 7, 5),
            Block.box(6, 5, 3, 10, 8, 4),
            Block.box(4, 7, 4, 12, 8, 12),
            Block.box(4, 8, 3, 12, 13, 10),
            Block.box(6, 9, 1, 10, 11, 3),
            Block.box(4, 13, 5, 6, 15, 8),
            Block.box(4, 15, 6, 5, 16, 8),
            Block.box(10, 13, 5, 12, 15, 8),
            Block.box(11, 15, 6, 12, 16, 8));

    public BoundaryStatueBlock(Properties properties) {
        super(properties, SHAPE, SHAPE);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected MapCodec<BoundaryStatueBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }
}

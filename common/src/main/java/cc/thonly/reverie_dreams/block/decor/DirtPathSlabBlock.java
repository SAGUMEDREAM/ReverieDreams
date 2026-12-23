package cc.thonly.reverie_dreams.block.decor;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class DirtPathSlabBlock extends SlabBlock {
    public static final MapCodec<DirtPathSlabBlock> CODEC = simpleCodec(DirtPathSlabBlock::new);
    // A dirt path ends at 15/16. Its intermediate tread is half a block below that.
    private static final VoxelShape TREAD = Block.box(0, 0, 0, 16, 7, 16);

    public DirtPathSlabBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<DirtPathSlabBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(TYPE) == SlabType.BOTTOM ? TREAD : super.getShape(state, level, pos, context);
    }
}

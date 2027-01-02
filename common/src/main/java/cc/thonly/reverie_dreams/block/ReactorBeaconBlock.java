package cc.thonly.reverie_dreams.block;

import cc.thonly.reverie_dreams.block.entity.ReactorBeaconBlockEntity;
import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

public class ReactorBeaconBlock extends BaseEntityBlock {
    private static final MapCodec<ReactorBeaconBlock> CODEC = simpleCodec(ReactorBeaconBlock::new);

    public ReactorBeaconBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.ENABLED, true));
    }

    @Override protected MapCodec<ReactorBeaconBlock> codec() { return CODEC; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.ENABLED);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReactorBeaconBlockEntity(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, RDBlockEntityTypes.REACTOR_BEACON.value(), ReactorBeaconBlockEntity::tick);
    }

    @Override public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.mayBuild()) return InteractionResult.PASS;
        if (!level.isClientSide()) level.setBlock(pos, state.cycle(BlockStateProperties.ENABLED), Block.UPDATE_ALL);
        return InteractionResult.SUCCESS;
    }
}

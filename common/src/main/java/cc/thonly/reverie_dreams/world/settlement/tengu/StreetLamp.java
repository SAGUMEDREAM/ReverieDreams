package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.block.decor.ThinDecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.ticks.ScheduledTick;

/** Only the road builder opts in. Crafted lamps and indoor decorations retain their original light level. */
public final class StreetLamp extends ThinDecorBlock {
    public static final BooleanProperty AUTOMATIC = BooleanProperty.create("automatic");
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public StreetLamp(Properties settings, VoxelShape shape) {
        super(settings, shape, true);
        registerDefaultState(defaultBlockState().setValue(AUTOMATIC, false).setValue(LIT, true));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AUTOMATIC, LIT);
    }

    public static void schedule(ChunkAccess chunk, BlockPos pos, BlockState state) {
        chunk.getBlockTicks().schedule(new ScheduledTick<>(state.getBlock(), pos.immutable(), 1L, 0L));
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(AUTOMATIC)) return;
        int time = Math.floorMod(level.getOverworldClockTime(), 24000);
        boolean lit = time >= 12000 && time < 23500 || level.isThundering();
        if (lit != state.getValue(LIT))
            level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, 60 + random.nextInt(40));
    }
}

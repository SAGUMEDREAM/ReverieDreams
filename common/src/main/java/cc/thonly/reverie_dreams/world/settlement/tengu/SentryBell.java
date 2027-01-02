package cc.thonly.reverie_dreams.world.settlement.tengu;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

public final class SentryBell extends Block {
    public static final MapCodec<SentryBell> CODEC = simpleCodec(SentryBell::new);
    public SentryBell(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.POWERED, false));
    }
    @Override public MapCodec<SentryBell> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.POWERED); }
    @Override protected boolean isSignalSource(BlockState state) { return true; }
    @Override protected int getSignal(BlockState state, BlockGetter view, BlockPos pos, Direction side) {
        return state.getValue(BlockStateProperties.POWERED) ? 15 : 0;
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide() && !old.is(this)) level.scheduleTick(pos, this, 1);
    }
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean danger = !level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(12),
                m -> m instanceof Enemy && m.isAlive() && !m.isNoAi()).isEmpty();
        if (danger != state.getValue(BlockStateProperties.POWERED)) {
            level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.POWERED, danger));
            if (danger) {
                level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2f, 1.15f);
                Newsroom.record(level, pos, Newsroom.Event.ALARM, 1);
            }
        }
        level.scheduleTick(pos, this, 20);
    }
}

package cc.thonly.reverie_dreams.block.decor;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** 26.2 structure-state compatibility; intentionally decorative, without gas/geysers. */
public final class PotentSulfurDecorBlock extends Block {
    public static final MapCodec<PotentSulfurDecorBlock> CODEC = simpleCodec(PotentSulfurDecorBlock::new);
    public static final EnumProperty<State> STATE = EnumProperty.create("potent_sulfur_state", State.class);

    public PotentSulfurDecorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STATE, State.DRY));
    }

    @Override public MapCodec<PotentSulfurDecorBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(STATE); }

    public enum State implements StringRepresentable {
        DRY("dry"), WET("wet"), DORMANT("dormant"), ERUPTING("erupting"), CONTINUOUS("continuous");
        private final String name;
        State(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
        @Override public String toString() { return name; }
    }
}

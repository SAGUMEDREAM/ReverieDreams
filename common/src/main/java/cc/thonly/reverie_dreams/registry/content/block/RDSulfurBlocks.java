package cc.thonly.reverie_dreams.registry.content.block;

import cc.thonly.reverie_dreams.block.decor.PotentSulfurDecorBlock;
import cc.thonly.reverie_dreams.block.decor.SulfurSpikeDecorBlock;
import cc.thonly.reverie_dreams.registry.content.sound.RDSulfurSounds;
import cc.thonly.reverie_dreams.registry.delegate.BlockDelegate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.List;

public final class RDSulfurBlocks {
    public static final BlockDelegate SULFUR = RDBlocks.registerSimpleBlock("sulfur", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(1.5F, 6).sound(RDSulfurSounds.SULFUR));
    public static final BlockDelegate POTENT_SULFUR = RDBlocks.registerSimpleBlock("potent_sulfur", PotentSulfurDecorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(1.5F, 6).sound(RDSulfurSounds.POTENT));
    public static final BlockDelegate SULFUR_SPIKE = RDBlocks.registerSimpleBlock("sulfur_spike", SulfurSpikeDecorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).forceSolidOn().instrument(NoteBlockInstrument.BASEDRUM)
                    .noOcclusion().sound(RDSulfurSounds.SPIKE).randomTicks().strength(1.5F, 3).dynamicShape()
                    .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY).isRedstoneConductor((state, level, pos) -> false));
    public static final List<BlockDelegate> ALL = List.of(SULFUR, POTENT_SULFUR, SULFUR_SPIKE);
    private RDSulfurBlocks() {}
    public static void initialize() {}
}

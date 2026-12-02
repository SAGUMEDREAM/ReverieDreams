package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Material substitutions preserve the shape and direction of the familiar dream fragments. */
public final class DreamNightmarePalette {
    private DreamNightmarePalette() {}
    public static BlockState apply(BlockState state) {
        if(state.isAir())return state;
        if(state.getBlock() instanceof StairBlock)return Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.withPropertiesOf(state);
        if(state.getBlock() instanceof SlabBlock)return Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.withPropertiesOf(state);
        if(state.getBlock() instanceof FenceBlock)return Blocks.PALE_OAK_FENCE.withPropertiesOf(state);
        if(state.is(BlockTags.LEAVES))return Blocks.PALE_OAK_LEAVES.withPropertiesOf(state);
        if(state.is(BlockTags.LOGS))return Blocks.STRIPPED_PALE_OAK_LOG.withPropertiesOf(state);
        if(state.is(BlockTags.PLANKS)||state.is(RDBlocks.DREAM_STONE_BRICK.block().asBlock()))return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        if(state.is(RDBlocks.DREAM_STONE.block().asBlock()))return Blocks.DEEPSLATE.defaultBlockState();
        if(state.is(Blocks.MOSS_BLOCK))return Blocks.PALE_MOSS_BLOCK.defaultBlockState();
        if(state.is(Blocks.DIRT))return Blocks.TUFF.defaultBlockState();
        if(state.is(Blocks.SMOOTH_QUARTZ))return Blocks.CALCITE.defaultBlockState();
        return state;
    }
}

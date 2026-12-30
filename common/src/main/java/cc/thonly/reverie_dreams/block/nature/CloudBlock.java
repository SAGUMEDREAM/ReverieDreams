package cc.thonly.reverie_dreams.block.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.TransparentBlock;

/** A walkable cloud. Like glass, stacked layers transmit the full sky light. */
public final class CloudBlock extends TransparentBlock {
    public static final MapCodec<CloudBlock> CODEC = simpleCodec(CloudBlock::new);

    public CloudBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CloudBlock> codec() {
        return CODEC;
    }
}

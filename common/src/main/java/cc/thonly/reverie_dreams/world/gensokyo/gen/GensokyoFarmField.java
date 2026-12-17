package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

public record GensokyoFarmField(int parcel, BlockPos center, int area, Block crop) {
    public GensokyoFarmField {
        center = center.immutable();
    }
}

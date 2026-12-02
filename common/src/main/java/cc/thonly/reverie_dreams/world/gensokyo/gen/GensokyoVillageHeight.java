package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;

/** The authored village floor is 24 blocks above the map's sea datum. */
final class GensokyoVillageHeight {
    private GensokyoVillageHeight() {}
    static int ground(GensokyoMapData map) { return Math.addExact(map.seaLevel(), 24); }

    /** Preserve the authored world's random stream when the whole map moves vertically. */
    static BlockPos seedPosition(GensokyoMapData map, BlockPos position) {
        return position.offset(0, Math.subtractExact(GensokyoVerticalLayout.LEGACY.seaLevel(), map.seaLevel()), 0);
    }
}

package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.HashMap;
import java.util.Map;

/** A sample is only active on its marked copper plinth at the surveyed position. */
enum MineStation {
    ENTRY(4369, 827, 6050, Blocks.LODESTONE),
    FORK(4355, 811, 6020, Blocks.LODESTONE),
    ROCK(4320, 807, 6025, Blocks.TUFF),
    GEM(4324, 807, 6025, Blocks.AMETHYST_BLOCK),
    VOID(4328, 807, 6025, Blocks.CHISELED_DEEPSLATE),
    LEFT(4293, 809, 6002, Blocks.CALCITE),
    MIDDLE(4293, 809, 6004, Blocks.CALCITE),
    RIGHT(4293, 809, 6006, Blocks.CALCITE),
    ORE(4324, 803, 5980, Blocks.AMETHYST_BLOCK),
    WASTE(4313, 803, 5985, Blocks.TUFF),
    CRACK(4336, 803, 5986, Blocks.CHISELED_DEEPSLATE),
    VALVE(4354, 807, 5985, Blocks.WAXED_WEATHERED_CHISELED_COPPER);

    final BlockPos pos;
    final Block block;

    MineStation(int x, int y, int z, Block block) {
        this.pos = new BlockPos(x, y, z);
        this.block = block;
    }

    private static final Map<BlockPos, MineStation> SITES = new HashMap<>();
    static {
        for (var site : values()) {
            if (SITES.put(site.pos, site) != null) throw new IllegalStateException("Duplicate mine site " + site.pos);
        }
    }

    static MineStation at(BlockPos pos) {
        return SITES.get(pos);
    }
}

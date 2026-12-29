package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.tags.FluidTags;

/** Fixed map 63 plant. Offsets are relative to the turbine hall. The anchors never rotate. */
public final class GenbuPlant {
    private GenbuPlant() {}
    private static BlockPos at(int x, int y, int z) { return GenbuWorkplaces.MILL.pos().offset(x, y-690, z); }
    public static final BlockPos AXLE = at(23,698,24), CLUTCH = at(18,700,17), INTAKE = at(22,692,24);
    public static final BlockPos PRESS = at(6,699,11), TOWER = at(19,727,10), AERIAL = at(38,717,4);
    public static final BlockPos BELT = at(40,699,29), HOOK = at(37,707,33);
    public static final BlockPos RANGE = at(15,694,13), ARM = at(4,694,8), CLOAK = at(25,694,9);
    public static final BlockPos SCAN = at(22,692,6), RESEARCH = at(15,693,5), GUILD = at(3,694,31);
    public static final BlockPos PICKUP = at(48,699,28), STORE = at(54,699,30), FIELD = at(65,695,26);

    public static boolean matches(Level level, BlockPos pos, Block block) {
        return level.hasChunkAt(pos) && level.getBlockState(pos).is(block);
    }

    public static boolean installed(Level level) {
        // The pre-upgrade wheel has a solid spoke where the new paddles sweep past the axle.
        return matches(level, AXLE, Blocks.WAXED_CHISELED_COPPER) && matches(level, AXLE.south(), Blocks.SEA_LANTERN)
                && matches(level, AXLE.above(2), Blocks.AIR);
    }

    public static boolean powered(Level level) {
        return matches(level, CLUTCH, Blocks.LEVER) && level.getBlockState(CLUTCH).getValue(LeverBlock.POWERED)
                && matches(level, CLUTCH.south(), Blocks.WAXED_CHISELED_COPPER)
                && level.hasChunkAt(INTAKE) && level.getFluidState(INTAKE).is(FluidTags.WATER);
    }
}

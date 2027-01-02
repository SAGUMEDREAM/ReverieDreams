package cc.thonly.reverie_dreams.world.gensokyo.tenjo;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Locale;

/** The origin of each hall is its central grass block. All times use the overworld clock. */
public enum TenjoHouse {
    WEST(4080, 814, 6176),
    SOUTH(4160, 815, 6182),
    NORTH(4188, 816, 6128);

    public static final Block TABLE = Blocks.RED_GLAZED_TERRACOTTA;
    public static final Block LINTEL = Blocks.STRIPPED_DARK_OAK_LOG;
    private static final List<TenjoHouse> ROTATION = List.of(SOUTH, WEST, NORTH);
    private static final int INTERVAL = 3 * 24000;
    private static final int START = 12000;
    private static final int END = 18000;

    private final BlockPos origin;
    private final BlockPos table;
    private final BlockPos lintel;

    TenjoHouse(int x, int y, int z) {
        origin = new BlockPos(x, y, z);
        table = pos(0, 2, -3);
        lintel = pos(0, 6, 10);
    }

    public BlockPos pos(int x, int y, int z) { return origin.offset(x, y, z); }
    public BlockPos table() { return table; }
    public Component label() {
        return Component.translatable("tenjo.reverie_dreams." + name().toLowerCase(Locale.ROOT));
    }

    private static boolean onPlateauMap(ServerLevel level) {
        return GensokyoWorlds.isGensokyo(level)
                && level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator
                && generator.mapId().equals(GensokyoChunkGenerator.DEFAULT_MAP);
    }

    /** Do not request chunks or install evening props at an unbuilt site in an older world. */
    public boolean present(ServerLevel level) {
        return onPlateauMap(level) && level.hasChunkAt(table) && level.hasChunkAt(lintel)
                && level.getBlockState(table).is(TABLE)
                && level.getBlockState(lintel).is(LINTEL);
    }

    public boolean isOpen(ServerLevel level) { return open(level) == this && present(level); }

    public static TenjoHouse open(ServerLevel level) {
        return onPlateauMap(level) ? activeAt(level.getOverworldClockTime()) : null;
    }

    public static TenjoHouse next(ServerLevel level) { return nextAt(level.getOverworldClockTime()); }

    public static long untilOpening(ServerLevel level) { return waitAt(level.getOverworldClockTime()); }

    static TenjoHouse activeAt(long clock) {
        return waitAt(clock) == 0 ? nextAt(clock) : null;
    }

    static TenjoHouse nextAt(long clock) {
        long index = Math.floorDiv(clock, INTERVAL);
        if (Math.floorMod(clock, INTERVAL) >= END) index++;
        return ROTATION.get(Math.floorMod(index, ROTATION.size()));
    }

    static int waitAt(long clock) {
        int t = Math.floorMod(clock, INTERVAL);
        if (t >= END) return INTERVAL - t + START;
        return Math.max(0, START - t);
    }
}

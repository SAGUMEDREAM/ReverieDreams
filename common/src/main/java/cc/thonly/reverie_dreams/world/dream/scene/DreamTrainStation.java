package cc.thonly.reverie_dreams.world.dream.scene;

import cc.thonly.reverie_dreams.world.dream.DreamChestLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A fixed train on a short suspended viaduct. The car and its platform share a level sill. */
public final class DreamTrainStation extends DreamRuinBuilder {
    public static final String ID = "sleeping_train";
    public static final BlockPos PLATFORM = new BlockPos(-12, 0, -4);
    public static final BlockPos CAR = new BlockPos(-12, 0, 4);
    private static final Block IRON = Blocks.POLISHED_BLACKSTONE;
    private static final Block COAL = Blocks.BLACK_CONCRETE;
    private static final Block LIVERY = Blocks.MANGROVE_PLANKS;
    private static final Block BRASS = Blocks.WAXED_CUT_COPPER;
    private static final Block CAB = Blocks.STRIPPED_DARK_OAK_LOG;

    private DreamTrainStation() {}

    public static DreamScene create(long seed) {
        var station = new DreamTrainStation();
        station.viaduct(seed);
        station.platform();
        station.coach();
        station.locomotive();
        return station.finish(ID);
    }

    private void viaduct(long seed) {
        // Blue sleepers and red lower chords echo the two layers of dream paths below.
        for (int x : new int[]{-24, -8, 8, 24}) {
            spur(x, -12, 1, 7, 13, seed + x);
            for (int z : new int[]{-4, 6}) {
                fill(x - 1, -11, z - 1, x + 1, -5, z + 1, Blocks.DEEPSLATE_BRICKS);
                fill(x - 2, -6, z - 2, x + 2, -5, z + 2, IRON);
                for (int side : new int[]{-1, 1})
                    for (int d = 2; d <= 6; d++)
                        fill(x + side * d, d - 11, z, x + side * d, d - 10, z, Blocks.RED_NETHER_BRICKS);
                put(x, -9, z + (z < 0 ? -2 : 2), Blocks.SEA_LANTERN);
            }
        }
        fill(-31, -4, 0, 31, -4, 9, Blocks.DEEPSLATE_TILES);
        for (int x = -31; x <= 31; x += 2) {
            beamZ(x, -3, 0, 8, CAB);
            put(x, -3, 9, Math.floorMod(x, 8) == 1 ? Blocks.SEA_LANTERN : Blocks.BLUE_TERRACOTTA);
        }
        for (int z : new int[]{1, 7}) fill(-31, -3, z, 31, -3, z, Blocks.POLISHED_ANDESITE);
        for (int x : new int[]{-31, 31}) {
            fill(x, -2, 1, x, -1, 7, IRON);
            beamZ(x, 0, 0, 8, CAB);
            for (int z : new int[]{x < 0 ? 4 : 1, 7}) put(x, 1, z, Blocks.OCHRE_FROGLIGHT);
        }
        for (int x : new int[]{-20, -16, -9, -5, 2, 7, 12, 17, 22}) {
            for (int z : new int[]{1, 7}) {
                fill(x - 1, -2, z, x + 1, -1, z, COAL);
                put(x, -2, z, Blocks.WAXED_CHISELED_COPPER);
            }
            fill(x, -2, 2, x, -2, 6, IRON);
        }
        fill(-23, -1, 2, 25, -1, 6, IRON);
        for (int z : new int[]{0, 8}) {
            fill(6, -2, z, 23, -2, z, Blocks.POLISHED_ANDESITE_SLAB);
            for (int x : new int[]{7, 12, 17, 22}) put(x, -2, z, BRASS);
        }
    }

    private void platform() {
        fill(-34, -1, -3, -26, -1, 3, IRON);
        fill(-34, 0, -3, -26, 0, 3, Blocks.SPRUCE_PLANKS);
        for (int z : new int[]{-3, 3}) railX(-34, -28, 1, z);
        fill(-28, -3, -13, 27, -1, 0, Blocks.DEEPSLATE_BRICKS);
        fill(-28, 0, -13, 27, 0, 0, Blocks.POLISHED_ANDESITE);
        fill(-28, 0, -1, 27, 0, -1, Blocks.YELLOW_TERRACOTTA);
        railX(-28, 27, 1, -13);
        railZ(27, 1, -13, 0);
        railZ(-28, 1, -13, -4);
        railX(-27, -14, 1, 0);
        railX(-10, 27, 1, 0);
        for (int x = -26; x <= 22; x += 8) {
            for (int z : new int[]{-12, -3}) {
                fill(x, 1, z, x, 6, z, CAB);
                put(x, 1, z, IRON);
                put(x, 6, z, LIVERY);
            }
            beamZ(x, 7, -14, -1, CAB);
            hangingLight(x, 7, -5, 1);
        }
        for (int z : new int[]{-12, -3}) beamX(-27, 23, 7, z, CAB);
        for (int d = -7; d <= 6; d++) {
            int y = 11 - (d >= 0 ? d : -1 - d) / 2;
            fill(-28, y, -7 + d, 24, y, -7 + d, Blocks.DEEPSLATE_TILES);
            if (d == 6 || d == -7) beamX(-28, 24, y - 1, -7 + d, Blocks.STRIPPED_MANGROVE_LOG);
        }
        fill(-29, 12, -8, 25, 12, -7, Blocks.DEEPSLATE_TILE_SLAB);
        // Ticket office with a window looking down the platform and a recessed supply case.
        fill(-25, 1, -12, -16, 5, -12, LIVERY);
        fill(-25, 1, -11, -25, 5, -7, LIVERY);
        fill(-25, 1, -7, -21, 1, -7, CAB);
        fill(-25, 2, -7, -21, 4, -7, Blocks.WHITE_STAINED_GLASS);
        beamX(-25, -16, 5, -7, CAB);
        fill(-16, 1, -11, -16, 5, -7, LIVERY);
        fill(-16, 2, -10, -16, 4, -8, Blocks.WHITE_STAINED_GLASS);
        fill(-25, 6, -12, -16, 6, -7, Blocks.SPRUCE_PLANKS);
        put(-22, 5, -10, Blocks.OCHRE_FROGLIGHT);
        treasure(-18, 1, -9, DreamChestLoot.SUPPLY);
        for (int x : new int[]{-5, 3, 11, 19}) {
            fill(x - 2, 1, -11, x + 2, 1, -11, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
            put(x, 1, -9, Blocks.DARK_OAK_SLAB);
            put(x + 2, 1, -2, Blocks.SEA_LANTERN);
        }
        fill(-13, 0, -6, -11, 0, 0, Blocks.BLUE_GLAZED_TERRACOTTA);
    }

    private void coach() {
        fill(-23, 0, 1, -3, 0, 7, Blocks.SPRUCE_PLANKS);
        for (int z : new int[]{1, 7}) {
            fill(-23, 1, z, -3, 4, z, LIVERY);
            beamX(-23, -3, 4, z, CAB);
            for (int x : new int[]{-21, -18, -15, -9, -6})
                fill(x, 2, z, x + 1, 3, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        for (int x : new int[]{-23, -3}) {
            fill(x, 1, 2, x, 4, 6, LIVERY);
            fill(x, 2, 3, x, 3, 5, Blocks.YELLOW_STAINED_GLASS);
            for (int z : new int[]{1, 7}) fill(x, 1, z, x, 4, z, CAB);
        }
        fill(-13, 1, 1, -11, 3, 1, Blocks.AIR);
        for (int x : new int[]{-14, -10}) fill(x, 1, 1, x, 4, 1, BRASS);
        fill(-13, 0, 2, -11, 0, 6, Blocks.ORANGE_GLAZED_TERRACOTTA);
        for (int x : new int[]{-20, -16, -7}) {
            for (int z : new int[]{2, 6}) {
                put(x - 1, 1, z, stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
                put(x + 1, 1, z, stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
                put(x, 1, z, Blocks.SPRUCE_SLAB);
            }
        }
        fill(-24, 5, 0, -2, 5, 8, IRON);
        fill(-23, 6, 1, -3, 6, 7, Blocks.DEEPSLATE_TILES);
        fill(-22, 7, 3, -4, 7, 5, Blocks.DEEPSLATE_TILE_SLAB);
        for (int x : new int[]{-20, -16, -12, -8}) put(x, 4, 4, Blocks.OCHRE_FROGLIGHT);
        for (int z : new int[]{1, 7}) put(-24, 2, z, Blocks.RED_STAINED_GLASS);
    }

    private void locomotive() {
        fill(-2, 0, 1, 25, 0, 7, IRON);
        fill(0, 1, 1, 6, 6, 7, Blocks.GREEN_TERRACOTTA);
        fill(1, 1, 2, 5, 5, 6, Blocks.AIR);
        fill(-3, 1, 3, 0, 3, 5, Blocks.AIR);
        for (int z : new int[]{2, 6}) {
            railX(-2, -1, 1, z);
            put(4, 1, z, stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
        }
        put(3, 5, 4, Blocks.OCHRE_FROGLIGHT);
        fill(5, 1, 3, 5, 1, 5, Blocks.BLAST_FURNACE.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        put(5, 2, 4, Blocks.WAXED_CHISELED_COPPER);
        for (int z : new int[]{1, 7}) {
            fill(1, 3, z, 5, 5, z, Blocks.YELLOW_STAINED_GLASS);
            fill(3, 3, z, 3, 5, z, CAB);
            beamX(0, 2, 2, z, CAB);
        }
        fill(-1, 7, 0, 7, 7, 8, IRON);
        fill(0, 8, 1, 6, 8, 7, Blocks.DEEPSLATE_TILE_SLAB);
        for (int x = 7; x <= 24; x++) {
            Block shell = x == 7 || x == 13 || x == 19 || x == 24 ? BRASS : COAL;
            for (int dz = -3; dz <= 3; dz++) {
                int half = Math.abs(dz) == 3 ? 1 : Math.abs(dz) == 2 ? 2 : 3;
                fill(x, 4 - half, 4 + dz, x, 4 + half, 4 + dz, shell);
            }
        }
        fill(25, 2, 3, 25, 6, 5, IRON);
        fill(25, 3, 2, 25, 5, 6, IRON);
        put(26, 4, 4, Blocks.OCHRE_FROGLIGHT);
        for (int z : new int[]{2, 6}) put(25, 1, z, Blocks.LANTERN);
        for (int n = 0; n < 3; n++) fill(26 + n, -2, 1 + n, 26 + n, -n, 7 - n, LIVERY);
        fill(10, 8, 3, 12, 9, 5, BRASS);
        fill(11, 10, 3, 11, 10, 5, IRON);
        fill(19, 8, 3, 21, 12, 5, IRON);
        fill(18, 12, 2, 22, 13, 6, COAL);
        fill(19, 13, 3, 21, 13, 5, Blocks.AIR);
        fill(18, 11, 2, 22, 11, 6, BRASS);
    }
}

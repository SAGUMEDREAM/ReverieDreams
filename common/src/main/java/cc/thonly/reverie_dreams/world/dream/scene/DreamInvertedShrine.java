package cc.thonly.reverie_dreams.world.dream.scene;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.dream.DreamChestLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The main hall hangs from the rock above. A second path follows the underside of its roof. */
public final class DreamInvertedShrine extends DreamRuinBuilder {
    public static final String ID = "inverted_shrine";
    public static final BlockPos BELL_FLOOR = new BlockPos(7, -12, 0);
    public static final BlockPos BELL = new BlockPos(7, -7, 0);

    private static final Block RED = Blocks.STRIPPED_MANGROVE_LOG;
    private static final Block TIMBER = Blocks.STRIPPED_DARK_OAK_LOG;
    private static final Block TILE = Blocks.DEEPSLATE_TILES;
    private static final Block BRASS = Blocks.WAXED_CUT_COPPER;
    private static final Block PAPER = Blocks.SMOOTH_QUARTZ;

    private DreamInvertedShrine() {}

    public static DreamScene create(long seed) {
        var shrine = new DreamInvertedShrine();
        shrine.skyRock(seed);
        shrine.forecourt(seed);
        shrine.invertedGate();
        shrine.hall();
        shrine.roof();
        shrine.bellCourt(seed);
        return shrine.finish(ID);
    }

    private void skyRock(long seed) {
        double phase = (seed & 255) * .0245;
        for (int x = -12; x <= 28; x++) {
            for (int z = -19; z <= 19; z++) {
                double radius = Math.hypot((x - 8) / 19.0, z / 16.0)
                        + .041 * Math.sin(phase + x * .7) + .036 * Math.cos(z * .9);
                if (radius > 1 && (x < -2 || x > 18 || Math.abs(z) > 10)) continue;
                int top = 18 + (int) (Math.max(0, 1 - radius) * 8);
                fill(x, 17, z, x, top, z, RDBlocks.DREAM_STONE.block().asBlock());
                put(x, top, z, radius < .43 ? Blocks.AMETHYST_BLOCK : Blocks.MOSS_BLOCK);
            }
        }
        // Crystal spires grow away from the shrine's inverted foundation.
        for (int[] p : new int[][]{{7, 0, 29}, {5, 2, 27}, {9, -2, 28}, {11, 0, 26}}) {
            fill(p[0], 23, p[1], p[0], p[2], p[1], Blocks.AMETHYST_BLOCK);
            put(p[0], p[2], p[1], Blocks.PEARLESCENT_FROGLIGHT);
        }
    }

    private void forecourt(long seed) {
        spur(-23, -2, 0, 8, 11, seed);
        fill(-34, -1, -3, -17, -1, 3, TILE);
        fill(-34, 0, -3, -17, 0, 3, Blocks.SPRUCE_PLANKS);
        fill(-27, -1, -13, -17, -1, 13, TILE);
        fill(-27, 0, -13, -17, 0, 13, Blocks.SPRUCE_PLANKS);
        fill(-28, 0, -2, -26, 0, 2, Blocks.RED_GLAZED_TERRACOTTA);
        for (int side : new int[]{-1, 1}) {
            railX(-34, -27, 1, side * 3);
            railX(-27, -17, 1, side * 13);
            railZ(-27, 1, side < 0 ? -13 : 3, side < 0 ? -3 : 13);
            railZ(-17, 1, side < 0 ? -8 : 3, side < 0 ? -3 : 8);
            railZ(-17, 1, side < 0 ? -13 : 12, side < 0 ? -12 : 13);
            beamX(-26, -17, 0, side * 8, RED);
            for (int x : new int[]{-25, -19}) {
                put(x, 1, side * 7, Blocks.POLISHED_BLACKSTONE_BRICKS);
                put(x, 2, side * 7, Blocks.LANTERN);
            }
            // The two ascending flights skirt the gate, flanking the downward pilgrimage.
            int z = side * 10;
            for (int n = 0; n < 9; n++) {
                int x = -16 + n;
                fill(x, n - 1, z - 2, x, n, z + 2, TIMBER);
                fill(x, n + 1, z - 1, x, n + 1, z + 1,
                        stair(Blocks.MANGROVE_STAIRS, Direction.EAST, false));
                for (int edge : new int[]{z - 2, z + 2}) {
                    put(x, n + 1, edge, RED);
                    put(x, n + 2, edge, n % 4 == 0 ? BRASS : Blocks.DARK_OAK_PLANKS);
                }
            }
        }
        for (int n = 0; n < 12; n++) {
            int x = -16 + n;
            fill(x, -n - 2, -3, x, -n - 1, 3, TILE);
            fill(x, -n, -2, x, -n, 2, stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.WEST, false));
            for (int z : new int[]{-3, 3}) {
                put(x, -n, z, RED);
                put(x, 1 - n, z, n % 4 == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.MANGROVE_PLANKS);
            }
        }
    }

    private void invertedGate() {
        for (int side : new int[]{-1, 1}) {
            int z = side * 5;
            beamX(-16, 0, 17, z, TIMBER);
            beamX(-16, -1, 16, z, RED);
            fill(-16, 4, z, -16, 16, z, Blocks.RED_CONCRETE);
            fill(-16, 14, z, -16, 16, z, TILE);
            put(-16, 13, z, BRASS);
            for (int n = 0; n <= 3; n++)
                fill(-15 + n, 12 + n, z, -15 + n, 13 + n, z, RED);
            put(-16, 3, side * 8, TILE);
            put(-16, 4, side * 8, RED);
            hangingLight(-16, 4, side * 3, 1);
        }
        beamZ(-16, 7, -7, 7, RED);
        beamZ(-16, 5, -8, 8, RED);
        fill(-16, 4, -8, -16, 4, 8, TILE);
        put(-16, 6, 0, BRASS);
        put(-17, 6, 0, Blocks.WAXED_CHISELED_COPPER);
    }

    private void hall() {
        fill(-7, 8, -12, 21, 8, 12, TIMBER);
        fill(-7, 9, -12, 21, 9, 12, Blocks.SPRUCE_PLANKS);
        fill(-1, 9, -8, 17, 9, 8, Blocks.BAMBOO_MOSAIC);
        fill(-7, 9, -1, 13, 9, 1, Blocks.RED_TERRACOTTA);
        fill(-2, 16, -10, 18, 16, 10, Blocks.MANGROVE_PLANKS);
        for (int side : new int[]{-1, 1}) {
            int z = side * 9;
            railX(-7, 21, 10, side * 12);
            fill(-1, 10, z, 17, 14, z, PAPER);
            for (int x : new int[]{2, 8, 14}) {
                fill(x - 1, 11, z, x + 1, 13, z, Blocks.WHITE_STAINED_GLASS);
                beamX(x - 2, x + 2, 10, z, RED);
                beamX(x - 2, x + 2, 14, z, RED);
                put(x, 11, z, RED);
                put(x, 12, z, RED);
                put(x, 13, z, RED);
            }
            beamX(-5, 15, 15, z, TIMBER);
            for (int x : new int[]{-1, 5, 11, 17}) {
                fill(x, 10, z, x, 16, z, RED);
                put(x, 10, z, BRASS);
                beamZ(x, 15, -11, 11, TIMBER);
                hangingLight(x, 15, side * 6, 1);
            }
            int lo = side < 0 ? -8 : 4;
            fill(-1, 10, lo, -1, 14, lo + 4, PAPER);
            fill(-1, 12, lo, -1, 13, lo + 4, Blocks.PINK_STAINED_GLASS);
            fill(-1, 10, side * 3, -1, 14, side * 3, RED);
            for (int x : new int[]{3, 9}) {
                fill(x - 1, 10, side * 5, x + 1, 10, side * 5,
                        stair(Blocks.DARK_OAK_STAIRS, side > 0 ? Direction.SOUTH : Direction.NORTH, false));
                fill(x - 1, 10, side * 3, x + 1, 10, side * 3, Blocks.DARK_OAK_SLAB);
            }
        }
        railZ(-7, 10, -8, 8);
        railZ(21, 10, -12, 12);
        fill(17, 10, -8, 17, 14, 8, PAPER);
        fill(17, 11, -3, 17, 14, 3, Blocks.RED_TERRACOTTA);
        for (int z : new int[]{-6, -3, 3, 6}) fill(16, 10, z, 16, 15, z, RED);
        fill(16, 11, -1, 16, 13, 1, BRASS);
        put(16, 12, 0, Blocks.OCHRE_FROGLIGHT);
        fill(14, 10, -4, 14, 10, 4, Blocks.DARK_OAK_PLANKS);
        for (int z : new int[]{-3, 3}) put(14, 11, z, Blocks.LANTERN);
        fill(13, 10, -1, 13, 10, 1, Blocks.MANGROVE_PLANKS);
        fill(12, 10, -1, 12, 10, 1, stair(Blocks.MANGROVE_STAIRS, Direction.EAST, false));
        treasure(14, 11, 0, DreamChestLoot.INVERTED_SHRINE);
    }

    private void roof() {
        // Flared, upside-down tiled gable. At the ends a white tympanum frames the red rafters.
        for (int z = -15; z <= 15; z++) {
            int dz = Math.abs(z);
            int skin = -3 + Math.min(dz, 6) + Math.max(0, dz - 6) / 2;
            int end = dz > 12 ? 2 : 0;
            int x0 = -5 - end, x1 = 21 + end;
            if (dz < 13) {
                for (int face : new int[]{-4, 20}) {
                    fill(face, skin + 1, z, face, 7, z, PAPER);
                    if (dz == 0 || dz == 4 || dz == 8)
                        fill(face, skin + 1, z, face, 7, z, RED);
                }
            }
            fill(x0, skin, z, x1, skin + 1, z, TILE);
            if (dz > 0)
                fill(x0, skin, z, x1, skin, z,
                        stair(Blocks.DEEPSLATE_TILE_STAIRS, z > 0 ? Direction.NORTH : Direction.SOUTH, true));
            if (dz == 15) {
                beamX(x0, x1, skin - 1, z, RED);
                for (int x : new int[]{x0, x1}) put(x, skin - 2, z, BRASS);
            }
        }
        fill(-7, -4, 0, 23, -4, 0, Blocks.POLISHED_BLACKSTONE_BRICKS);
        for (int x : new int[]{-7, -6, 22, 23}) put(x, -5, 0, BRASS);
        for (int x : new int[]{-5, 21}) beamZ(x, 7, -13, 13, RED);
    }

    private void bellCourt(long seed) {
        spur(7, -14, 0, 8, 10, seed + 9);
        fill(-4, -13, -3, 0, -12, 3, TILE);
        for (int x = 0; x <= 14; x++) {
            int width = Math.min(7, 4 + Math.min(x, 14 - x));
            fill(x, -13, -width, x, -13, width, TILE);
            fill(x, -12, -width, x, -12, width, Blocks.SPRUCE_PLANKS);
            for (int side : new int[]{-1, 1}) {
                int z = width * side;
                put(x, -11, z, RED);
                if (x == 3 || x == 11) {
                    fill(x, -10, z, x, 3, z, Blocks.IRON_CHAIN);
                    put(x, -9, z, Blocks.OCHRE_FROGLIGHT);
                }
            }
        }
        for (int z : new int[]{-3, 3}) railX(-4, 0, -11, z);
        railZ(14, -11, -4, 4);
        fill(5, -12, -2, 9, -12, 2, BRASS);
        int cx = BELL_FLOOR.getX(), cz = BELL_FLOOR.getZ(), y = BELL_FLOOR.getY();
        fill(cx - 1, y, cz - 1, cx + 1, y, cz + 1, Blocks.YELLOW_GLAZED_TERRACOTTA);
        put(7, -5, 0, Blocks.IRON_CHAIN);
        fill(6, -6, -1, 8, -6, 1, BRASS);
        for (int z : new int[]{-1, 1}) put(7, -7, z, Blocks.WAXED_CHISELED_COPPER);
        for (int x : new int[]{6, 8}) put(x, -7, 0, Blocks.WAXED_CHISELED_COPPER);
        put(BELL.getX(), BELL.getY(), BELL.getZ(), Blocks.OCHRE_FROGLIGHT);
    }
}

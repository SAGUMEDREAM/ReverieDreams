package cc.thonly.reverie_dreams.world.dream.scene;

import cc.thonly.reverie_dreams.world.dream.DreamChestLoot;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Two long galleries look alike from the entry. Their moon windows tell which one repeats. */
public final class DreamEndlessGallery extends DreamRuinBuilder {
    public static final String ID = "endless_gallery";
    public static final int AISLE = 16;
    public static final int LOOP_X = 1;
    public static final int RETURN_X = -17;
    public static final int MOON_HEIGHT = 6;
    private static final Block BEAM = Blocks.STRIPPED_DARK_OAK_LOG;
    private static final Block FLOOR = Blocks.SPRUCE_PLANKS;
    private static final Block ROOF = Blocks.DARK_PRISMARINE;
    private static final Block COPPER = Blocks.WAXED_WEATHERED_CUT_COPPER;
    private static final Block TRIM = Blocks.WAXED_CUT_COPPER;

    private DreamEndlessGallery() {}

    public static DreamScene create(long seed) {
        var gallery = new DreamEndlessGallery();
        gallery.arrival(seed);
        int closed = (seed & 1) == 0 ? -1 : 1;
        for (int side : new int[]{-1, 1}) {
            gallery.arcade(side, side == closed);
            gallery.staircase(side);
            gallery.highWalk(side, seed);
        }
        gallery.moon();
        gallery.observatory(seed);
        return gallery.finish(ID);
    }

    private void arrival(long seed) {
        spur(-19, -2, 0, 7, 13, seed);
        fill(-34, -1, -3, -22, -1, 3, ROOF);
        fill(-34, 0, -3, -22, 0, 3, FLOOR);
        fill(-28, 0, -2, -26, 0, 2, Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA);
        fill(-22, -1, -20, -14, -1, 20, ROOF);
        fill(-22, 0, -20, -14, 0, 20, FLOOR);
        railZ(-14, 1, -12, 12);
        beamZ(-20, 0, -19, 19, BEAM);
        beamZ(-16, 0, -19, 19, BEAM);
        beamZ(-22, 8, -20, 20, BEAM);
        beamZ(-14, 8, -20, 20, BEAM);
        for (int side : new int[]{-1, 1}) {
            railX(-34, -22, 1, side * 3);
            railZ(-22, 1, side < 0 ? -20 : 3, side < 0 ? -3 : 20);
            railX(-22, -14, 1, side * 20);
            int z = side * AISLE;
            spur(-18, -2, z, 6, 16, seed + side);
            // Alcoves overlook the moon well on the approach to each wing.
            for (int x : new int[]{-22, -14}) {
                for (int d : new int[]{4, 12, 20}) {
                    pillar(x, 1, side * d, 7);
                }
            }
            fill(-21, 1, side * 8 - 2, -21, 1, side * 8 + 2,
                    stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
            put(-20, 1, side * 8, Blocks.SPRUCE_SLAB);
            for (int d : new int[]{4, 12, 20}) beamX(-23, -13, 7, side * d, BEAM);
            hangingLight(-18, 7, side * 12, 2);
        }
        beamX(-23, -13, 7, 0, BEAM);
        for (int t = -6; t <= 6; t++) {
            int y = 11 - Math.abs(t) / 2;
            fill(-18 + t, y, -22, -18 + t, y, 22, Math.abs(t) == 6 ? COPPER : ROOF);
            if (t != 0 && t % 2 == 0)
                fill(-18 + t, y + 1, -22, -18 + t, y + 1, 22,
                        stair(Blocks.DARK_PRISMARINE_STAIRS, t < 0 ? Direction.EAST : Direction.WEST, false));
        }
        fill(-18, 12, -23, -18, 12, 23, Blocks.DARK_PRISMARINE_SLAB);
    }

    private void pillar(int x, int y, int z, int height) {
        put(x, y, z, COPPER);
        fill(x, y + 1, z, x, y + height - 2, z, BEAM);
        put(x, y + height - 1, z, TRIM);
    }

    private void arcade(int side, boolean closed) {
        int z = side * AISLE;
        fill(-13, -1, z - 4, 3, -1, z + 4, ROOF);
        fill(-13, 0, z - 4, 3, 0, z + 4, FLOOR);
        for (int edge : new int[]{-1, 1}) {
            int wall = z + edge * 4;
            railX(-14, 3, 1, wall);
            beamX(-14, 3, 0, z + edge * 2, BEAM);
            beamX(-14, 3, 7, wall, BEAM);
            for (int x : new int[]{-14, -9, -4, LOOP_X}) {
                pillar(x, 1, wall, 6);
                beamZ(x, 7, z - 5, z + 5, BEAM);
                put(x, 6, wall - edge, stair(Blocks.DARK_OAK_STAIRS,
                        edge > 0 ? Direction.SOUTH : Direction.NORTH, true));
                put(x, 5, wall - edge, COPPER);
            }
            // Narrow blue windows outside. The inner colonnade keeps the central moon in sight.
            if (edge == side) {
                for (int x : new int[]{-12, -7, -2}) {
                    fill(x, 2, wall, x + 1, 5, wall, Blocks.LIGHT_BLUE_STAINED_GLASS);
                    beamX(x, x + 1, 1, wall, BEAM);
                    beamX(x, x + 1, 6, wall, BEAM);
                }
            }
        }
        for (int x : new int[]{-14, -9, -4}) {
            hangingLight(x, 7, z, 1);
            put(x, 0, z, Blocks.SEA_LANTERN);
        }
        for (int t = -5; t <= 5; t++) {
            int h = 10 - Math.abs(t) / 2;
            fill(-14, h, z + t, 3, h, z + t, Math.abs(t) == 5 ? COPPER : ROOF);
            if (t != 0 && t % 2 == 0)
                fill(-14, h + 1, z + t, 3, h + 1, z + t,
                        stair(Blocks.DARK_PRISMARINE_STAIRS, t > 0 ? Direction.NORTH : Direction.SOUTH, false));
        }
        // The open arch is missing its keystone. Keep the centre passable in either direction.
        for (int edge : new int[]{-1, 1}) {
            fill(LOOP_X, 1, z + 3 * edge, LOOP_X, 4, z + 3 * edge, COPPER);
            put(LOOP_X, 4, z + 2 * edge, TRIM);
            put(LOOP_X, 5, z + 2 * edge, Blocks.OCHRE_FROGLIGHT);
            put(LOOP_X, 5, z + edge, TRIM);
            put(LOOP_X, 6, z + edge, COPPER);
        }
        if (closed) put(LOOP_X, MOON_HEIGHT, z, Blocks.OCHRE_FROGLIGHT);
        fill(0, 0, z - 3, 3, 0, z + 3, Blocks.CYAN_GLAZED_TERRACOTTA);
    }

    private void staircase(int side) {
        int z = side * AISLE;
        for (int step = 0; step < 8; step++) {
            int x = 4 + step;
            fill(x, step - 1, z - 4, x, step, z + 4, ROOF);
            fill(x, step + 1, z - 3, x, step + 1, z + 3,
                    stair(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
            for (int edge : new int[]{z - 4, z + 4}) {
                put(x, step + 1, edge, BEAM);
                put(x, step + 2, edge, step % 4 == 0 ? Blocks.SEA_LANTERN : COPPER);
            }
        }
    }

    private void highWalk(int side, long seed) {
        int z = side * AISLE;
        spur(17, -1, z, 5, 12, seed ^ side);
        fill(12, 7, z - 4, 22, 7, z + 4, ROOF);
        fill(12, 8, z - 4, 22, 8, z + 4, FLOOR);
        railX(12, 22, 9, side * 20);
        railZ(22, 9, z - 4, z + 4);
        for (int x : new int[]{14, 20}) {
            for (int dz : new int[]{-3, 3}) {
                pillar(x, 0, z + dz, 7);
                pillar(x, 9, z + dz, 6);
            }
            beamZ(x, 15, z - 4, z + 4, BEAM);
            hangingLight(x, 15, z, 1);
        }
        for (int d = 0; d <= 5; d++) {
            int y = 15 + d / 2;
            fill(11 + d, y, z - 5 + d, 23 - d, y, z + 5 - d, d == 0 ? COPPER : ROOF);
        }
        put(17, 18, z, TRIM);
        put(17, 19, z, Blocks.SEA_LANTERN);
    }

    private void moon() {
        // A suspended moon dial seen edge-on from the repeating bays and face-on from the entry.
        int x = 1;
        for (int z = -11; z <= 11; z++) {
            for (int y = -1; y <= 21; y++) {
                int dy = y - 10;
                int radius2 = dy * dy + z * z;
                if (radius2 > 121) continue;
                if (radius2 >= 90) {
                    put(x, y, z, TRIM);
                    if (radius2 <= 104) put(x - 1, y, z, COPPER);
                } else if ((z + 4) * (z + 4) + (dy - 2) * (dy - 2) >= 72) {
                    put(x, y, z, radius2 < 80 ? Blocks.SMOOTH_QUARTZ : Blocks.PEARLESCENT_FROGLIGHT);
                }
            }
        }
        for (int side : new int[]{-1, 1}) {
            int z = side * 11;
            fill(x, 8, z, x, 10, z, ROOF);
            put(x, 11, z, Blocks.SEA_LANTERN);
        }
        for (int z : new int[]{-5, 0, 5}) {
            int start = z == 0 ? -2 : 0;
            int end = z == 0 ? -10 : -6;
            fill(x, end, z, x, start, z, Blocks.IRON_CHAIN);
            put(x, end - 1, z, Blocks.SEA_LANTERN);
            put(x, end - 2, z, Blocks.AMETHYST_BLOCK);
        }
    }

    private void observatory(long seed) {
        spur(20, -1, 0, 8, 17, seed ^ 17);
        fill(12, 7, -12, 26, 7, 12, ROOF);
        fill(12, 8, -12, 26, 8, 12, FLOOR);
        fill(14, 8, -10, 24, 8, 10, Blocks.BAMBOO_MOSAIC);
        fill(15, 8, -2, 21, 8, 2, Blocks.BLUE_TERRACOTTA);
        railZ(12, 9, -12, 12);
        railZ(26, 9, -12, 12);
        for (int x : new int[]{14, 19, 24}) beamZ(x, 17, -9, 9, BEAM);
        for (int side : new int[]{-1, 1}) {
            int z = side * 8;
            for (int x : new int[]{14, 19, 24}) {
                pillar(x, 9, z, 8);
                hangingLight(x, 17, side * 5, 2);
                pillar(x, 0, side * 4, 7);
            }
            beamX(13, 25, 16, z, BEAM);
            railX(22, 26, 9, side * 12);
            fill(24, 9, side * 5 - 2, 24, 14, side * 5 + 2, Blocks.BOOKSHELF);
            fill(20, 9, side * 4 - 1, 20, 9, side * 4 + 1, Blocks.SPRUCE_SLAB);
            fill(22, 9, side * 4 - 1, 22, 9, side * 4 + 1,
                    stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
            put(21, 9, side * 2, Blocks.SEA_LANTERN);
        }
        fill(24, 9, -2, 24, 15, 2, Blocks.BLUE_STAINED_GLASS);
        beamZ(24, 16, -8, 8, BEAM);
        // Two offset roof tiers leave a glazed clerestory over the spindle.
        for (int d = 0; d <= 4; d++) {
            int y = 18 + d / 2;
            fill(10 + d, y, -11 + d, 28 - d, y, 11 - d, d == 0 ? COPPER : ROOF);
        }
        fill(15, 21, -6, 23, 22, 6, Blocks.CYAN_STAINED_GLASS);
        for (int x : new int[]{15, 23})
            for (int z : new int[]{-6, 6})
                fill(x, 21, z, x, 22, z, BEAM);
        for (int d = 0; d <= 6; d++) {
            int y = 23 + d / 2;
            fill(12 + d, y, -8 + d, 26 - d, y, 8 - d, d == 0 ? TRIM : ROOF);
        }
        fill(19, 27, -1, 19, 27, 1, TRIM);
        put(19, 28, 0, Blocks.SEA_LANTERN);
        treasure(21, 9, 0, DreamChestLoot.ENDLESS_GALLERY);
    }
}

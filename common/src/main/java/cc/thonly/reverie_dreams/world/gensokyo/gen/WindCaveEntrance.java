package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.RouteSample;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

/** The surface approach, the timber lintel and the narrowing end of the Wind Cave. */
final class WindCaveEntrance {
    static final int START_Z = 8620;
    private static final int FRAME_Z = 8628;
    private static final int TRAIL_END_Z = 8713;
    private static final int AXIS_X = 3424;

    private WindCaveEntrance() {}

    static void column(List<Span> spans, GensokyoMapData map, int x, int z, RouteSample row) {
        if (row.distanceSquared() > 32 * 32) return;
        int side = Math.abs(x - AXIS_X);
        int terrain = map.heightAt(x, z);
        // Round just once for the paving, curb and foundations, including the level runout.
        int halfSteps = (int) Math.round(row.grade() * 2);
        boolean slab = (halfSteps & 1) != 0;
        int floor = map.seaLevel() + Math.floorDiv(halfSteps + 1, 2);
        int frameBase = map.seaLevel() + 32;

        if (z < FRAME_Z) {
            vault(spans, x, z, side, terrain, floor, slab, frameBase);
            return;
        }

        int depth = z - FRAME_Z;
        if (side <= 2 && z <= TRAIL_END_Z || side == 3 && z <= 8708) {
            pave(spans, side, z, terrain, floor, slab);
            fill(spans, floor + 1, Math.max(terrain, floor) + 8, Blocks.AIR);
        } else if (side == 4 && depth <= 2) {
            fill(spans, Math.min(terrain, frameBase - 2), frameBase + 1, Blocks.TUFF_BRICKS);
            fill(spans, frameBase + 1, Math.max(terrain, frameBase) + 8, Blocks.AIR);
        } else if (side == 4 && (z == 8656 || x < AXIS_X && z == 8641 || x > AXIS_X && z == 8680
                || x < AXIS_X && z == 8698)) {
            marker(spans, terrain, floor, z == 8656);
        } else {
            bank(spans, row, x, z, terrain, map.seaLevel() + row.floor());
        }
        if (depth <= 4 && side <= 6) frame(spans, side, depth, frameBase);
    }

    private static void pave(List<Span> spans, int side, int z, int terrain, int floor, boolean slab) {
        fill(spans, terrain, floor - 2, Blocks.STONE_BRICKS);
        fill(spans, floor - 2, floor, Blocks.STONE);
        Block surface;
        if (z >= TRAIL_END_Z - 1) surface = Blocks.GRASS_BLOCK;
        else if (side == 3) surface = slab ? Blocks.STONE_BRICK_SLAB : Blocks.STONE_BRICKS;
        else if (z == FRAME_Z || z == 8656) surface = slab ? Blocks.POLISHED_ANDESITE_SLAB : Blocks.POLISHED_ANDESITE;
        else surface = slab ? Blocks.COBBLESTONE_SLAB : Blocks.COBBLESTONE;
        fill(spans, floor, floor + 1, surface);
    }

    private static void vault(List<Span> spans, int x, int z, int side, int terrain,
                              int floor, boolean slab, int frameBase) {
        int depth = FRAME_Z - z;
        int width = 3 + depth / 2;
        if (side > 8) return;
        Block rock = rock(x, z);
        if (side > width) {
            fill(spans, floor - 1, terrain - 1, rock);
            return;
        }
        // Carry the hillside over the stair. The arch contracts from the cavern walls
        // to the seven-block opening between the posts, with rock above the crown.
        int roof = frameBase + 7 + depth - Math.max(0, side - 1);
        if (side <= 3) {
            pave(spans, side, z, terrain, floor, slab);
        } else {
            fill(spans, floor - 2, floor + 1, rock);
        }
        fill(spans, floor + 1, roof, Blocks.AIR);
        fill(spans, roof, roof + 2, rock);
        if (side == 4 && z == 8624) {
            fill(spans, floor + 1, floor + 2, Blocks.MOSSY_COBBLESTONE);
            fill(spans, floor + 2, floor + 3, Blocks.LANTERN);
        }
    }

    private static Block rock(int x, int z) {
        double vein = GensokyoOldHellTerrain.rockNoise(x, z, 4, 719);
        return vein < -.35 ? Blocks.MOSSY_COBBLESTONE : vein > .3 ? Blocks.ANDESITE : Blocks.TUFF;
    }

    private static void bank(List<Span> spans, RouteSample row, int x, int z, int terrain, int grade) {
        double offset = Math.sqrt(row.distanceSquared()) - 3;
        int top = terrain > grade ? Math.min(terrain, grade + (int) Math.ceil(offset * 1.5))
                : Math.max(terrain, grade - (int) Math.ceil(offset));
        // Leave rock cheeks on both sides of the porch, feathering into the grass banks.
        int depth = z - FRAME_Z;
        if (depth < 10 && offset >= 2) {
            int rise = (int) Math.round((10 - depth) * (.67 + .25 * GensokyoOldHellTerrain.rockNoise(x, z, 5, 727)));
            top = Math.min(terrain, top + rise);
            if (offset <= 3 && depth <= 4) top = Math.min(top, grade + 5 - depth);
            if (offset <= 7 && top > grade + 2) {
                fill(spans, grade - 1, top + 1, rock(x, z));
                if (top < terrain) fill(spans, top + 1, terrain + 8, Blocks.AIR);
                return;
            }
        }
        if (top == terrain) return;
        fill(spans, terrain, top - 3, Blocks.STONE);
        fill(spans, Math.min(terrain, top - 3), top, Blocks.DIRT);
        fill(spans, top, top + 1, Blocks.GRASS_BLOCK);
        if (top < terrain) fill(spans, top + 1, terrain + 8, Blocks.AIR);
    }

    private static void marker(List<Span> spans, int terrain, int floor, boolean crest) {
        fill(spans, Math.min(terrain, floor - 1), floor + 1, Blocks.TUFF_BRICKS);
        fill(spans, floor + 1, terrain + 8, Blocks.AIR);
        int cap = floor + (crest ? 3 : 1);
        fill(spans, floor + 1, cap, Blocks.STRIPPED_MANGROVE_LOG);
        fill(spans, cap, cap + 1, Blocks.CHISELED_TUFF_BRICKS);
        fill(spans, cap + 1, cap + 2, Blocks.LANTERN);
    }

    private static void frame(List<Span> spans, int side, int depth, int base) {
        if (depth == 0 || depth == 2) {
            if (side == 4) {
                fill(spans, base + 1, base + 2, Blocks.CHISELED_TUFF_BRICKS);
                fill(spans, base + 2, base + 5, Blocks.STRIPPED_MANGROVE_LOG);
            }
            if (side >= 3 && side <= 5) beam(spans, base + 5, Direction.Axis.X);
            if (side <= 5) beam(spans, base + 6, Direction.Axis.X);
        }
        if (side == 4 && (depth == 1 || depth == 3)) beam(spans, base + 6, Direction.Axis.Z);
        if (side == 3 && depth == 3) {
            beam(spans, base + 6, Direction.Axis.Z);
            fill(spans, base + 5, base + 6, Blocks.IRON_CHAIN);
            spans.add(new Span(base + 4, base + 5, Blocks.LANTERN.defaultBlockState()
                    .setValue(BlockStateProperties.HANGING, true)));
        }

        // Tile courses lap towards the hillside. Lift the ends of the eaves above the cheeks.
        int eave = base + 7 + (side == 6 ? 1 : 0);
        if (depth <= 2) fill(spans, base + 7, eave + 1, Blocks.DEEPSLATE_TILES);
        if (depth == 0) fill(spans, eave + 1, eave + 2, Blocks.DEEPSLATE_TILES);
        if (depth == 1 || depth == 3) {
            int y = depth == 1 ? eave + 1 : eave;
            spans.add(new Span(y, y + 1, Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)));
        }
        if (depth == 4) fill(spans, eave, eave + 1, Blocks.DEEPSLATE_TILE_SLAB);
    }

    private static void beam(List<Span> spans, int y, Direction.Axis axis) {
        spans.add(new Span(y, y + 1, Blocks.DARK_OAK_LOG.defaultBlockState()
                .setValue(BlockStateProperties.AXIS, axis)));
    }

    private static void fill(List<Span> spans, int bottom, int top, Block block) {
        if (top > bottom) spans.add(new Span(bottom, top, block.defaultBlockState()));
    }
}

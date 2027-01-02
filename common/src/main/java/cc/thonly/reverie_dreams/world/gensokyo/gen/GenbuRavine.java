package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuRavineRelief.EAST;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuRavineRelief.Joint;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuRavineRelief.NORTH;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuRavineRelief.SIZE;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuRavineRelief.SOUTH;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuRavineRelief.WEST;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuRavineRelief.contains;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuRavineRelief.index;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuRavineRelief.strength;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoRiverbed.noise;

/** The two tributaries below the kappa works and their common gorge. One immutable view per level. */
final class GenbuRavine {
    private final Column[] rock = new Column[SIZE];
    private final BlockState[] bed = new BlockState[SIZE];
    private final GensokyoMapData terrain;

    GenbuRavine(GensokyoMapData source) {
        if (!source.contains(WEST, NORTH) || !source.contains(EAST, SOUTH)) {
            terrain = source;
            return;
        }

        var palette = source.surfacePalette();
        var cells = source.columns();
        boolean[] water = new boolean[SIZE];
        for (int z = NORTH; z <= SOUTH; z++) {
            for (int x = WEST; x <= EAST; x++) {
                water[index(x, z)] = source.surfaceState(cells.at(x, z).surface()).is(Blocks.WATER);
            }
        }

        var relief = new GenbuRavineRelief(water);
        for (int z = NORTH; z <= SOUTH; z++) {
            for (int x = WEST; x <= EAST; x++) {
                double strength = strength(x, z);
                double shore = relief.distance(x, z);
                if (strength == 0 || shore >= 54 || source.roads().pavementY(x, z) != Short.MIN_VALUE) continue;
                int i = index(x, z);
                Joint joint = Joint.at(x, z);
                if (water[i]) {
                    // The joints continue under water. Keep every source and the normal graded depth.
                    if (strength > 0.34 + 0.21 * joint.tone()) bed[i] = pavement(joint);
                    continue;
                }
                var cell = cells.at(x, z);
                var surface = source.surfaceState(cell.surface());
                // Single red sand deposits also occur below the ridges. Leaving them at
                // the old grade would punch narrow shafts through the new rock and vaults.
                if (!(surface.is(Blocks.GRASS_BLOCK) || surface.is(Blocks.DIRT) || surface.is(Blocks.RED_SAND)
                        || surface.is(Blocks.STONE) || surface.is(Blocks.GRAVEL))) continue;
                int rise = relief.rise(x, z, shore, strength, joint);
                if (rise == 0 && (shore > 9 || strength < 0.34 + 0.21 * joint.tone())) continue;
                rock[i] = bank(palette, x, z, cell.height(), rise, shore, joint);
            }
        }

        var heights = source.heightLayer().overlaid((u, v, y) -> {
            var c = column(u + source.originX(), v + source.originZ());
            return c == null ? y : c.top();
        });
        var covers = source.surfaceLayer().overlaid((u, v, state) -> {
            var c = column(u + source.originX(), v + source.originZ());
            return c == null ? state : c.surface;
        });
        terrain = new GensokyoMapData(source.formatVersion(), source.mapVersion(), source.id(),
                source.width(), source.depth(), source.originX(), source.originZ(), source.minY(),
                source.worldHeight(), source.seaLevel(), source.dirtDepth(), source.biomeTransition(),
                source.spawn(), source.biomePalette(), palette, heights, source.biomeLayer(),
                covers, source.anchors(), source.underground(), source.roads());
    }

    GensokyoMapData terrain() {
        return terrain;
    }

    @Nullable Column column(int x, int z) {
        return contains(x, z) ? rock[index(x, z)] : null;
    }

    @Nullable BlockState bedAt(int x, int z) {
        return contains(x, z) ? bed[index(x, z)] : null;
    }

    private static BlockState pavement(Joint joint) {
        if (joint.seam()) return Blocks.BLACKSTONE.defaultBlockState();
        return (joint.tone() < -0.45 ? Blocks.SMOOTH_BASALT : Blocks.BASALT).defaultBlockState();
    }

    private static Column bank(List<BlockState> palette, int x, int z, int original,
                               int rise, double shore, Joint joint) {
        var cave = GenbuRavineCaves.section(x, z, shore, original);
        int top = original + rise;
        if (cave != null) top = cave.roof(top);
        // The eastern recess cuts nine blocks below the uphill surface. Continue the
        // shafts through its side walls as well as the columns carved out of the hill.
        int bottom = original - 10;
        if (cave != null) bottom = Math.min(bottom, cave.floor() - 3);
        var blocks = new BlockState[top - bottom + 1];
        var shaft = joint.tone() < -0.53 ? Blocks.SMOOTH_BASALT : Blocks.BASALT;
        if (joint.seam() && joint.tone() < 0.3) shaft = Blocks.DEEPSLATE;
        Arrays.fill(blocks, shaft.defaultBlockState());

        // Moss drapes the shortest prisms, with soil only on the forested backs of the ridges.
        double green = noise(x, z, 7, 3301);
        int last = blocks.length - 1;
        if (shore > 16 + 4 * green) {
            blocks[last] = Blocks.GRASS_BLOCK.defaultBlockState();
            blocks[last - 1] = Blocks.DIRT.defaultBlockState();
            if (shore > 22) blocks[last - 2] = Blocks.DIRT.defaultBlockState();
        } else if (green > 0.37 && shore > 2) {
            blocks[last] = Blocks.MOSS_BLOCK.defaultBlockState();
            blocks[last - 1] = Blocks.TUFF.defaultBlockState();
        } else {
            blocks[last] = pavement(joint);
        }
        if (cave != null) cave.carve(blocks, bottom, x, z);
        return new Column(bottom, coverIndex(palette, blocks[last]), blocks);
    }

    // Like riverbed gravel, local facies are block-level detail. The authored surface
    // catalogue is also part of the farmland survey and must stay identical across regions.
    private static int coverIndex(List<BlockState> palette, BlockState top) {
        var cover = top;
        if (top.is(Blocks.BLACKSTONE) || top.is(Blocks.SMOOTH_BASALT)) cover = Blocks.BASALT.defaultBlockState();
        if (top.is(Blocks.MOSS_BLOCK)) cover = Blocks.GRASS_BLOCK.defaultBlockState();
        if (top.is(Blocks.TUFF)) cover = Blocks.STONE.defaultBlockState();
        int index = palette.indexOf(cover);
        if (index < 0) throw new IllegalStateException("Missing Genbu terrain cover " + cover);
        return index;
    }

    /** Only the shallow interval differs from the generator's regular stone column. */
    static final class Column {
        private final int bottom, surface;
        private final BlockState[] blocks;

        private Column(int bottom, int surface, BlockState[] blocks) {
            this.bottom = bottom;
            this.surface = surface;
            this.blocks = blocks;
        }

        int bottom() { return bottom; }
        int top() { return bottom + blocks.length - 1; }
        BlockState state(int y) { return blocks[y - bottom]; }

        void emit(GensokyoChunkGenerator.ColumnSpanSink sink) {
            int start = 0;
            for (int i = 1; i < blocks.length; i++) {
                if (blocks[i] != blocks[start]) {
                    sink.span(bottom + start, bottom + i, blocks[start]);
                    start = i;
                }
            }
            sink.span(bottom + start, top() + 1, blocks[start]);
        }
    }
}

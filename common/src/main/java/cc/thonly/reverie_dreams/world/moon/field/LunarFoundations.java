package cc.thonly.reverie_dreams.world.moon.field;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;

/** Prepare the current chunk only, after carving but before vanilla places the saved pool elements. */
public final class LunarFoundations {
    private LunarFoundations() {}

    static int grade(int floor, int top, int distance) {
        int rise = Math.max(0, distance - 3);
        return floor + Math.clamp(top - floor, -rise, rise);
    }

    public static void prepare(ChunkAccess chunk, StructureManager manager) {
        var cp = chunk.getPos();
        var stone = RDBlocks.MOON_STONE.block().asBlock().defaultBlockState();
        var pos = new BlockPos.MutableBlockPos();
        for (var start : manager.startsForStructure(cp, s -> s instanceof LunarFieldStructure)) {
            var site = ((LunarFieldStructure) start.getStructure()).site();
            int apron = site.spread.apron();
            for (var part : start.getPieces()) {
                // Pre-upgrade vanilla single-pool starts used delta 1 and their original terrain.
                if (!(part instanceof PoolElementStructurePiece piece) || piece.getGroundLevelDelta() == 1) continue;
                var box = piece.getBoundingBox();
                int floor = box.minY() + piece.getGroundLevelDelta();
                for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) {
                    for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                        int radius = Math.max(Math.max(box.minX() - x, x - box.maxX()), Math.max(box.minZ() - z, z - box.maxZ()));
                        if (radius >= apron) continue;
                        int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
                        int water = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
                        var skin = chunk.getBlockState(pos.set(x, top, z));
                        int grade = grade(floor, top, radius);
                        if (top == grade && radius > 0) continue;
                        for (int y = top; y > grade; y--) {
                            chunk.setBlockState(pos.set(x, y, z), water > top ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_NONE);
                        }
                        // Seal the excavated floor even above a ravine. Underground rooms replace this fill.
                        int base = radius <= 0 ? Math.min(box.minY() - 2, top) : Math.min(top, grade - 1);
                        for (int y = Math.max(chunk.getMinY() + 1, base); y <= grade; y++)
                            chunk.setBlockState(pos.set(x, y, z), y == grade && !skin.isAir() ? skin : stone, Block.UPDATE_NONE);
                    }
                }
            }
        }
    }
}

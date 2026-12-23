package cc.thonly.reverie_dreams.fabric.datagen;

import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import net.minecraft.nbt.CompoundTag;

import java.util.BitSet;

/** World-oriented template occupancy. Absent blocks are open, including the space around sparse templates. */
final class BuildingInteriors {
    private final int width, depth, layer, size;
    private final BitSet solid = new BitSet();

    BuildingInteriors(int width, int height, int depth) {
        this.width = width;
        this.depth = depth;
        layer = Math.multiplyExact(width, depth);
        size = Math.multiplyExact(layer, height);
    }

    static boolean structural(CompoundTag state) {
        String name = state.getStringOr("Name", "");
        if (name.isEmpty()) throw new IllegalArgumentException("Missing template block name");
        // Treat entrances as openings so a closed door never seals an adventure room.
        return !name.equals("minecraft:air") && !name.endsWith("_air") && !name.equals("minecraft:structure_void")
                && !name.endsWith("_door") && !name.endsWith("_trapdoor") && !name.endsWith("_fence_gate")
                && !name.endsWith("_leaves") && !name.endsWith("_torch") && !name.endsWith(":torch")
                && !name.endsWith("_lantern") && !name.endsWith(":lantern") && !name.endsWith(":light");
    }

    void occupy(int x, int y, int z) {
        if (x < 0 || x >= width || z < 0 || z >= depth || y < 0 || y >= size / layer)
            throw new IllegalArgumentException("Block outside spawn volume");
        solid.set(y * layer + z * width + x);
    }

    /** Public buildings protect the space between a floor and overhead structure, leaving open yards alone. */
    BitSet roofed() {
        var result = new BitSet();
        for (int column = 0; column < layer; column++) {
            int bottom = column, top = size - layer + column;
            while (bottom < top && !solid.get(bottom)) bottom += layer;
            while (top > bottom && !solid.get(top)) top -= layer;
            for (int i = bottom + layer; i < top; i += layer) result.set(i);
        }
        return result;
    }

    /** Only compact, fully enclosed voids qualify. The exterior, passages and large halls stay playable. */
    BitSet sealedPockets() {
        var result = new BitSet();
        var visited = (BitSet) solid.clone();
        var queue = new IntArrayFIFOQueue();
        int[] pocket = new int[2048];
        for (int start = visited.nextClearBit(0); start < size; start = visited.nextClearBit(start + 1)) {
            boolean enclosed = true;
            int count = 0;
            visit(start, visited, queue);
            while (!queue.isEmpty()) {
                int i = queue.dequeueInt();
                int x = i % width, z = i % layer / width;
                if (count < pocket.length) pocket[count] = i;
                count++;
                if (x == 0 || x == width - 1 || z == 0 || z == depth - 1 || i < layer || i >= size - layer)
                    enclosed = false;
                if (x > 0) visit(i - 1, visited, queue);
                if (x + 1 < width) visit(i + 1, visited, queue);
                if (z > 0) visit(i - width, visited, queue);
                if (z + 1 < depth) visit(i + width, visited, queue);
                if (i >= layer) visit(i - layer, visited, queue);
                if (i < size - layer) visit(i + layer, visited, queue);
            }
            if (enclosed && count <= pocket.length) {
                for (int k = 0; k < count; k++) {
                    int cell = pocket[k];
                    if (solid.get(cell - layer) && !solid.get(cell + layer)) result.set(cell);
                }
            }
        }
        return result;
    }

    private static void visit(int i, BitSet visited, IntArrayFIFOQueue queue) {
        if (!visited.get(i)) {
            visited.set(i);
            queue.enqueue(i);
        }
    }
}

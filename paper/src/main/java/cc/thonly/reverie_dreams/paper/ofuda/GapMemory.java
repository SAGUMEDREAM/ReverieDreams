package cc.thonly.reverie_dreams.paper.ofuda;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The five indexed slots travel with the ball. Deleting disables the record, as in GapDialog. */
record GapMemory(List<Point> points, int selected) {
    static final int SIZE = 5;
    private static final Point EMPTY = new Point("", "minecraft:overworld", 0, 0, 0, false);

    record Point(String name, String world, int x, int y, int z, boolean enabled) {
        Point {
            if (name == null || name.length() > 256 || world == null || world.isBlank() || world.length() > 512
                    || x < -30_000_000 || x > 30_000_000 || z < -30_000_000 || z > 30_000_000)
                throw new IllegalArgumentException("Invalid gap destination");
        }

        Point disabled() { return new Point(name, world, x, y, z, false); }
        String position() { return x + " " + y + " " + z; }
    }

    GapMemory {
        points = List.copyOf(points);
        if (points.size() != SIZE) throw new IllegalArgumentException("Expected five gap destinations");
        if (!valid(selected) || !points.get(selected).enabled) {
            selected = 0;
            for (int i = 0; i < SIZE; i++) if (points.get(i).enabled) {
                selected = i;
                break;
            }
        }
    }

    static GapMemory empty() { return new GapMemory(Collections.nCopies(SIZE, EMPTY), 0); }
    static boolean valid(int slot) { return slot >= 0 && slot < SIZE; }
    Point target() { return points.get(selected).enabled ? points.get(selected) : null; }

    GapMemory choose(int slot) {
        if (!valid(slot) || !points.get(slot).enabled) return this;
        return new GapMemory(points, slot);
    }

    GapMemory save(int slot, String world, int x, int y, int z) {
        if (!valid(slot)) return this;
        var copy = new ArrayList<>(points);
        copy.set(slot, new Point("位置 " + slot, world, x, y, z, true));
        return new GapMemory(copy, target() == null ? slot : selected);
    }

    GapMemory delete(int slot) {
        if (!valid(slot) || !points.get(slot).enabled) return this;
        var copy = new ArrayList<>(points);
        copy.set(slot, points.get(slot).disabled());
        return new GapMemory(copy, selected);
    }
}

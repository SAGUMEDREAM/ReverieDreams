package cc.thonly.reverie_dreams.paper.ofuda;

import com.google.gson.JsonParser;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/** Foot centre of a real, intact torii. The shrine normal points into the courtyard. */
record Torii(Block center, BlockFace normal, boolean shrine) {
    private static final List<BlockFace> CLOCKWISE = List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);
    private static final Anchor HAKUREI = anchor();

    record Anchor(int x, int y, int z, BlockFace normal) {}

    static Anchor transform(int x, int y, int z, String rotation, String mirror) {
        int dx = 2, dz = 26;
        int direction = 1;
        switch (mirror) {
            case "LEFT_RIGHT" -> dz = -dz;
            case "FRONT_BACK" -> { dx = -dx; direction = 3; }
            case "NONE" -> { }
            default -> throw new IllegalArgumentException("Unknown mirror " + mirror);
        }
        int turns = switch (rotation) {
            case "NONE" -> 0;
            case "CLOCKWISE_90" -> 1;
            case "CLOCKWISE_180" -> 2;
            case "COUNTERCLOCKWISE_90" -> 3;
            default -> throw new IllegalArgumentException("Unknown rotation " + rotation);
        };
        for (int i = 0; i < turns; i++) {
            int old = dx;
            dx = -dz;
            dz = old;
        }
        return new Anchor(x + dx, y + 1, z + dz, CLOCKWISE.get((direction + turns) % 4));
    }

    private static Anchor anchor() {
        var stream = Torii.class.getResourceAsStream("/migration/ofuda-shared-assets.json");
        try (var input = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            var anchor = JsonParser.parseReader(input).getAsJsonObject().getAsJsonObject("shrine");
            var pos = anchor.getAsJsonArray("pos");
            return transform(pos.get(0).getAsInt(), pos.get(1).getAsInt(), pos.get(2).getAsInt(),
                    anchor.get("rotation").getAsString(), anchor.get("mirror").getAsString());
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    static Torii hakurei(World land) {
        if (land == null || HAKUREI.y < land.getMinHeight() || HAKUREI.y + 5 >= land.getMaxHeight()) return null;
        var center = land.getBlockAt(HAKUREI.x, HAKUREI.y, HAKUREI.z);
        return land.getWorldBorder().isInside(center.getLocation()) ? new Torii(center, HAKUREI.normal, true) : null;
    }

    static Torii near(Block statue) {
        Torii best = null;
        int distance = Integer.MAX_VALUE;
        for (var normal : List.of(BlockFace.NORTH, BlockFace.EAST)) {
            for (int side = -4; side <= 4; side++) for (int depth = -2; depth <= 2; depth++) {
                int squared = side * side + depth * depth;
                if (squared >= distance) continue;
                var gate = new Torii(statue.getRelative(normal, depth).getRelative(clockwise(normal), side), normal, false);
                if (gate.loaded() && gate.intact()) {
                    best = gate;
                    distance = squared;
                }
            }
        }
        return best;
    }

    private static BlockFace clockwise(BlockFace face) {
        return CLOCKWISE.get((CLOCKWISE.indexOf(face) + 1) % 4);
    }

    BlockFace right() { return clockwise(normal); }
    Block across(int step) { return center.getRelative(right(), step); }
    Block statue() { return across(-4).getRelative(normal); }
    Block entrance() { return center.getRelative(normal, 2); }

    boolean loaded() {
        return across(-3).getLocation().isChunkLoaded() && across(3).getLocation().isChunkLoaded();
    }

    boolean pillar(Block clicked) {
        int y = clicked.getY() - center.getY();
        if (y < 1 || y > 5 || clicked.getType() != Material.STRIPPED_MANGROVE_LOG) return false;
        var foot = clicked.getRelative(0, -y, 0);
        return foot.equals(across(-3)) || foot.equals(across(3));
    }

    boolean intact() {
        int width = shrine ? 3 : 2;
        for (int i = -width; i <= width; i++) {
            var base = across(i);
            if (Math.abs(i) == width) {
                if (shrine && base.getType() != Material.POLISHED_ANDESITE) return false;
                for (int y = shrine ? 1 : 0; y <= 5; y++)
                    if (base.getRelative(0, y, 0).getType() != Material.STRIPPED_MANGROVE_LOG) return false;
            } else {
                var beam = base.getRelative(0, 5, 0).getType();
                if (shrine ? beam != Material.MANGROVE_SLAB && beam != Material.MANGROVE_STAIRS
                        : beam != Material.STRIPPED_MANGROVE_LOG) return false;
                for (int y = 0; y < 3; y++) {
                    var block = base.getRelative(0, y, 0);
                    if (!block.isPassable() || Landing.wet(block)) return false;
                }
            }
        }
        return true;
    }

    Location foot() { return center.getLocation().add(.5, 0, .5); }

    double distance(Vector point) {
        return (point.getX() - center.getX() - .5) * normal.getModX()
                + (point.getZ() - center.getZ() - .5) * normal.getModZ();
    }

    boolean crossed(Vector from, Vector to) {
        if (from == null || from.distanceSquared(to) > 16) return false;
        double start = distance(from), end = distance(to);
        if ((start < 0) == (end < 0)) return false;
        var hit = from.clone().add(to.clone().subtract(from).multiply(start / (start - end))).subtract(foot().toVector());
        double side = normal.getModX() == 0 ? hit.getX() : hit.getZ();
        return Math.abs(side) < (shrine ? 2.5 : 1.5) && hit.getY() >= -.125 && hit.getY() < 3;
    }
}

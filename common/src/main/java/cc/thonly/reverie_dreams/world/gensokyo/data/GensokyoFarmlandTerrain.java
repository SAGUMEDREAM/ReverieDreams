package cc.thonly.reverie_dreams.world.gensokyo.data;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;

/** A farm survey survives a uniform Y translation, but not changes to its terrain or roads. */
public final class GensokyoFarmlandTerrain {
    private GensokyoFarmlandTerrain() {}

    public static String fingerprint(GensokyoMapData map, int x0, int z0, int width, int depth) throws IOException {
        if (width <= 0 || depth <= 0 || (long) width * depth > 16_000_000
                || !map.contains(x0, z0) || !map.contains(Math.addExact(x0, width - 1), Math.addExact(z0, depth - 1)))
            throw new IOException("Farmland survey outside map");
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            try (var out = new DataOutputStream(new BufferedOutputStream(
                    new DigestOutputStream(OutputStream.nullOutputStream(), digest), 65536))) {
                out.writeInt(x0); out.writeInt(z0); out.writeInt(width); out.writeInt(depth);
                out.writeInt(map.dirtDepth());
                out.writeInt(map.surfacePalette().size());
                for (var surface : map.surfacePalette())
                    out.writeUTF(surfaceKey(surface));
                for (int z = z0; z < z0 + depth; z++) for (int x = x0; x < x0 + width; x++) {
                    out.writeInt(relativeY(map.heightAt(x, z), map.seaLevel()));
                    out.writeShort(map.surfaceIndexAt(x, z));
                    out.writeInt(relativeY(map.roads().pavementY(x, z), map.seaLevel()));
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static int relativeY(int y, int seaLevel) {
        return y == GensokyoMapData.NO_SURFACE ? Integer.MIN_VALUE : y - seaLevel;
    }

    private static String surfaceKey(BlockState state) {
        var key = new StringBuilder(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        state.getProperties().stream().sorted(Comparator.comparing(Property::getName))
                .forEach(property -> key.append(';').append(property.getName()).append('=').append(value(state, property)));
        return key.toString();
    }

    private static <T extends Comparable<T>> String value(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }
}

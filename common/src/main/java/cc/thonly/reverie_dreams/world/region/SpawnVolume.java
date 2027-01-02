package cc.thonly.reverie_dreams.world.region;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.BitSet;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Sparse interior inside a region. Y is relative to min_y so sea-level migration needs no voxel rewrite. */
public final class SpawnVolume {
    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final Codec<BitSet> BITS = Codec.STRING.comapFlatMap(SpawnVolume::decode, SpawnVolume::encode);
    public static final Codec<SpawnVolume> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("x").forGetter(v -> v.x),
            Codec.INT.fieldOf("z").forGetter(v -> v.z),
            Codec.intRange(1, 4096).fieldOf("width").forGetter(v -> v.width),
            Codec.intRange(1, 4096).fieldOf("depth").forGetter(v -> v.depth),
            BITS.fieldOf("gzip_bits").forGetter(v -> v.bits)
    ).apply(i, SpawnVolume::new));

    private final int x, z, width, depth;
    private final BitSet bits;

    public SpawnVolume(int x, int z, int width, int depth, BitSet bits) {
        this.x = x;
        this.z = z;
        this.width = width;
        this.depth = depth;
        this.bits = (BitSet) bits.clone();
    }

    public boolean contains(BlockPos pos, int minY) {
        long dx = (long) pos.getX() - x, dz = (long) pos.getZ() - z;
        if (dx < 0 || dx >= width || dz < 0 || dz >= depth) return false;
        long index = (((long) pos.getY() - minY) * depth + dz) * width + dx;
        return index >= 0 && index < bits.length() && bits.get((int) index);
    }

    private static DataResult<BitSet> decode(String value) {
        try (var in = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(value)))) {
            byte[] bytes = in.readNBytes(MAX_BYTES + 1);
            if (bytes.length > MAX_BYTES) return DataResult.error(() -> "Spawn volume too large");
            return DataResult.success(BitSet.valueOf(bytes));
        } catch (IOException | IllegalArgumentException e) {
            return DataResult.error(() -> "Invalid spawn volume: " + e.getMessage());
        }
    }

    private static String encode(BitSet bits) {
        if (bits.length() > MAX_BYTES * 8) throw new IllegalArgumentException("Spawn volume too large");
        var bytes = new ByteArrayOutputStream();
        try (var out = new GZIPOutputStream(bytes)) {
            out.write(bits.toByteArray());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return Base64.getEncoder().encodeToString(bytes.toByteArray());
    }
}

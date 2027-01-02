package cc.thonly.reverie_dreams.world.gensokyo.data;

import com.github.luben.zstd.Zstd;
import java.io.ByteArrayOutputStream;
import java.io.DataInput;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.zip.CRC32C;

/** Independent 256-square pages. Heights use a median edge predictor, indices
 * use either raw bytes or a local palette. The packer compares compressed sizes. */
final class GensokyoPageCodec {
    static final int SIDE = 256, CELLS = SIDE * SIDE;
    static final int MAGIC = 0x52445031; // RDP1
    static final int MAX_FRAME = CELLS * 6;

    record Page(short[] height, byte[] biome, short[] surface) {
        Page() { this(new short[CELLS], new byte[CELLS], new short[CELLS]); }

        int get(int layer, int index) {
            return switch (layer) {
                case 0 -> height[index];
                case 1 -> biome[index] & 255;
                case 2 -> surface[index] & 65535;
                default -> throw new IllegalArgumentException("Invalid layer");
            };
        }
    }

    private static int predict(short[] height, int i) {
        int left = (i & 255) == 0 ? 0 : height[i - 1];
        int up = i < SIDE ? 0 : height[i - SIDE];
        int corner = (i & 255) == 0 || i < SIDE ? 0 : height[i - SIDE - 1];
        return Math.clamp(left + up - corner, Math.min(left, up), Math.max(left, up));
    }

    static byte[] encode(Page page) throws IOException {
        byte[] delta = new byte[CELLS * 2];
        for (int i = 0; i < CELLS; i++) {
            // Short wrapping is reversible even at a NO_SURFACE boundary.
            int d = (short) (page.height[i] - predict(page.height, i));
            int v = (d << 1) ^ (d >> 31);
            delta[i] = (byte) v;
            delta[i + CELLS] = (byte) (v >>> 8);
        }
        var buffer = new ByteArrayOutputStream();
        var out = new DataOutputStream(buffer);
        frame(out, Zstd.compress(delta, 9));
        for (int layer = 1; layer <= 2; layer++) {
            byte[] raw = new byte[CELLS * layer];
            int[] ids = new int[layer == 1 ? 256 : 65536];
            Arrays.fill(ids, -1);
            int[] palette = new int[256];
            int count = 0, max = 0;
            for (int i = 0; i < CELLS; i++) {
                int v = page.get(layer, i);
                max = Math.max(max, v);
                raw[i] = (byte) v;
                if (layer == 2) raw[i + CELLS] = (byte) (v >>> 8);
                if (ids[v] < 0 && count < 256) {
                    ids[v] = count;
                    palette[count++] = v;
                }
            }
            int width = max > 255 ? 2 : 1;
            byte[] best = Zstd.compress(Arrays.copyOf(raw, width * CELLS), 9);
            if (count < 256) {
                int bits = 32 - Integer.numberOfLeadingZeros(count - 1);
                int start = 1 + count * 2;
                byte[] packed = new byte[start + CELLS * bits / 8];
                packed[0] = (byte) count;
                for (int i = 0; i < count; i++) {
                    packed[1 + i * 2] = (byte) palette[i];
                    packed[2 + i * 2] = (byte) (palette[i] >>> 8);
                }
                for (int i = 0; i < CELLS; i++) {
                    int v = ids[page.get(layer, i)], shift = (i * bits) & 7;
                    int pos = start + (i * bits >> 3);
                    if (bits == 0) break;
                    packed[pos] |= (byte) (v << shift);
                    if (shift + bits > 8) packed[pos + 1] = (byte) (v >>> (8 - shift));
                }
                byte[] candidate = Zstd.compress(packed, 9);
                if (candidate.length < best.length) {
                    width = 0;
                    best = candidate;
                }
            }
            out.writeByte(width);
            frame(out, best);
        }
        return buffer.toByteArray();
    }

    // Only decoder workers retain scratch space. Published pages never alias it.
    private static final ThreadLocal<byte[]> SCRATCH = ThreadLocal.withInitial(() -> new byte[CELLS * 2]);

    private static final ThreadLocal<int[]> PALETTE = ThreadLocal.withInitial(() -> new int[256]);
    private static final VarHandle LITTLE_ENDIAN_LONG =
            MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN);

    static Page decode(byte[] encoded) throws IOException {
        var in = ByteBuffer.wrap(encoded);
        var page = new Page();
        byte[] src = SCRATCH.get();
        if (inflate(in, src) != CELLS * 2) throw new IOException("Invalid height payload");
        short[] height = page.height();
        for (int row = 0; row < CELLS; row += SIDE) {
            int left = 0, corner = 0;
            for (int i = row; i < row + SIDE; i++) {
                int up = row == 0 ? 0 : height[i - SIDE];
                int predicted = left + up - Math.clamp(corner, Math.min(left, up), Math.max(left, up));
                int v = (src[i] & 255) | ((src[i + CELLS] & 255) << 8);
                left = height[i] = (short) (predicted + ((v >>> 1) ^ -(v & 1)));
                corner = up;
            }
        }
        for (int layer = 1; layer <= 2; layer++) {
            if (!in.hasRemaining()) throw new EOFException();
            int width = in.get() & 255;
            if (width > layer) throw new IOException("Invalid index width");
            if (width != 0) {
                int length = inflate(in, layer == 1 ? page.biome() : src);
                if (length != width * CELLS) throw new IOException("Invalid index length");
                if (layer == 1) continue;
                if (width == 1) {
                    for (int i = 0; i < CELLS; i++) page.surface[i] = (short) (src[i] & 255);
                } else {
                    for (int i = 0; i < CELLS; i++)
                        page.surface[i] = (short) ((src[i] & 255) | (src[i + CELLS] << 8));
                }
                continue;
            }
            int length = inflate(in, src);
            int count = src[0] & 255;
            int bits = 32 - Integer.numberOfLeadingZeros(count - 1);
            int start = 1 + count * 2;
            if (count == 0 || length != start + CELLS * bits / 8)
                throw new IOException("Invalid palette size");
            int[] palette = PALETTE.get();
            for (int i = 0; i < count; i++) {
                int value = (src[1 + 2 * i] & 255) | ((src[2 + 2 * i] & 255) << 8);
                if (layer == 1 && value > 255) throw new IOException("Invalid biome");
                palette[i] = value;
            }
            if (bits == 0) {
                if (layer == 1) Arrays.fill(page.biome, (byte) palette[0]);
                else Arrays.fill(page.surface, (short) palette[0]);
                continue;
            }
            // Eight indices occupy exactly 'bits' bytes. The fixed 128 KiB
            // scratch array has padding for the last unaligned 8-byte load.
            int mask = (1 << bits) - 1;
            Arrays.fill(palette, count, mask + 1, -1);
            int invalid = 0;
            for (int i = 0, pos = start; i < CELLS; i += 8, pos += bits) {
                long group = (long) LITTLE_ENDIAN_LONG.get(src, pos);
                for (int j = 0; j < 8; j++) {
                    int v = palette[(int) group & mask];
                    invalid |= v;
                    if (layer == 1) page.biome[i + j] = (byte) v;
                    else page.surface[i + j] = (short) v;
                    group >>>= bits;
                }
            }
            if (invalid < 0) throw new IOException("Invalid palette index");
        }
        if (in.hasRemaining()) throw new IOException("Trailing page data");
        return page;
    }

    private static void frame(DataOutput out, byte[] data) throws IOException {
        out.writeInt(data.length);
        out.write(data);
    }

    private static int inflate(ByteBuffer in, byte[] target) throws IOException {
        if (in.remaining() < 4) throw new EOFException();
        int len = in.getInt();
        if (len <= 0 || len > in.remaining()) throw new IOException("Invalid Zstd frame");
        int offset = in.position();
        long written = Zstd.decompressByteArray(target, 0, target.length, in.array(), offset, len);
        if (written <= 0 || written > target.length) throw new IOException("Invalid decoded length");
        in.position(offset + len);
        return (int) written;
    }

    static int checksum(byte[] bytes) {
        var crc = new CRC32C();
        crc.update(bytes);
        return (int) crc.getValue();
    }

    static void writeChecked(DataOutput out, byte[] bytes) throws IOException {
        out.writeInt(checksum(bytes));
        frame(out, bytes);
    }

    static byte[] readChecked(DataInput in, int max) throws IOException {
        int crc = in.readInt(), length = in.readInt();
        if (length < 1 || length > max) throw new IOException("Invalid map frame size " + length);
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        if (checksum(bytes) != crc) throw new IOException("Map frame checksum mismatch");
        return bytes;
    }

    private GensokyoPageCodec() {}
}

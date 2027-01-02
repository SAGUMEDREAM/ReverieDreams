package cc.thonly.reverie_dreams.world.gensokyo.data;

import com.github.luben.zstd.Zstd;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.AbstractList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.RandomAccess;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData.UndergroundBlock;

/** Keep only four bytes per override plus one shared state palette. */
final class GensokyoUnderground extends AbstractList<UndergroundBlock> implements RandomAccess {
    private final int x, z, minY;
    private final int[] values;
    private final BlockState[] palette;

    private GensokyoUnderground(long key, int minY, int[] values, BlockState[] palette) {
        var chunk = ChunkPos.unpack(key);
        this.x = chunk.getMinBlockX();
        this.z = chunk.getMinBlockZ();
        this.minY = minY;
        this.values = values;
        this.palette = palette;
    }

    @Override public int size() { return values.length; }

    @Override public UndergroundBlock get(int index) {
        int v = values[index];
        return new UndergroundBlock(x + (v & 15), minY + ((v >>> 8) & 4095),
                z + ((v >>> 4) & 15), palette[v >>> 20]);
    }

    static Map<Long, List<UndergroundBlock>> read(byte[] bytes, int minY) throws IOException {
        long length = Zstd.getFrameContentSize(bytes);
        if (length < 8 || length > (64 << 20)) throw new IOException("Invalid underground size");
        var in = new DataInputStream(new ByteArrayInputStream(Zstd.decompress(bytes, (int) length)));
        int states = in.readInt();
        if (states < 0 || states > 4096) throw new IOException("Invalid underground palette");
        var palette = new BlockState[states];
        for (int i = 0; i < states; i++) palette[i] = GensokyoBlockStates.parse(in.readUTF());
        int count = in.readInt();
        if (count < 0 || count > in.available() / 16) throw new IOException("Invalid underground chunk count");
        Map<Long, List<UndergroundBlock>> chunks = new HashMap<>();
        for (int i = 0; i < count; i++) {
            long key = in.readLong();
            int size = in.readInt();
            if (size < 1 || size > in.available() / 4) throw new IOException("Invalid underground chunk length");
            int[] values = new int[size];
            for (int j = 0; j < size; j++) {
                values[j] = in.readInt();
                if ((values[j] >>> 20) >= states) throw new IOException("Invalid underground state");
            }
            if (chunks.put(key, new GensokyoUnderground(key, minY, values, palette)) != null)
                throw new IOException("Duplicate underground chunk");
        }
        if (in.read() != -1) throw new IOException("Trailing underground data");
        return Map.copyOf(chunks);
    }
}

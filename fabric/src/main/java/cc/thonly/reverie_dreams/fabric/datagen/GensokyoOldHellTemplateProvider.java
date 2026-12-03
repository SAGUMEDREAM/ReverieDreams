package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.data.gensokyo.GensokyoStructureMetadata;
import cc.thonly.reverie_dreams.world.gensokyo.gen.ReactorAxis;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import com.google.common.hash.Hashing;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.nbt.*;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Only datagen reads the human-authored Litematics; runtime uses ordinary structure NBT. */
public final class GensokyoOldHellTemplateProvider implements DataProvider {
    private final Path output;

    public GensokyoOldHellTemplateProvider(FabricPackOutput output) { this.output = output.getOutputFolder(); }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.runAsync(() -> {
            for (String id : List.of("chireiden", "nuclear_fusion_furnace")) try {
                CompoundTag template = original(id);
                if (id.equals("chireiden")) ChireidenHallTemplate.refit(template);
                else installEmitters(template);
                String hash = GensokyoStructureTemplateProvider.fingerprint(template);
                var meta = template.getCompoundOrEmpty("reverie_structure_metadata");
                meta.putString("content_sha256", hash); meta.putString("template_sha256", hash);
                var metadata = GensokyoStructureMetadata.CODEC.parse(NbtOps.INSTANCE, meta).getOrThrow();
                var bytes = new ByteArrayOutputStream(); NbtIo.writeCompressed(template, bytes);
                byte[] content = bytes.toByteArray();
                cache.writeIfNeeded(output.resolve("data/reverie_dreams/structure/gensokyo/" + id + ".nbt"),
                        content, Hashing.sha1().hashBytes(content));
                DataProviderHelper.outputFile(cache, Map.of(Identifier.parse("reverie_dreams:gensokyo/" + id), metadata),
                        GensokyoStructureMetadata.CODEC, "gensokyo_structure_metadata");
            } catch (IOException e) { throw new IllegalStateException("Cannot import original " + id, e); }
        });
    }

    /** Shared source reader for derived external access; never depends on an earlier generated NBT. */
    static CompoundTag original(String id)throws IOException {
        byte[] source;
        try(var in=GensokyoOldHellTemplateProvider.class.getResourceAsStream("/datagen/old_hell/"+id+".litematic")) {
            if(in==null)throw new IOException("Missing original "+id);
            source=in.readAllBytes();
        }
        var nbt=NbtIo.readCompressed(new ByteArrayInputStream(source),NbtAccounter.unlimitedHeap());
        return convert(nbt,id,Hashing.sha256().hashBytes(source).toString());
    }

    private record Region(CompoundTag data, int px, int py, int pz, int x, int y, int z, int w, int h, int d) {}

    private static void installEmitters(CompoundTag template) {
        var center = ReactorAxis.EMITTER;
        var pending = new HashSet<ListTag>();
        for (var pos : List.of(center, center.north(), center.south(), center.east(), center.west()))
            pending.add(ints(pos.getX(), pos.getY(), pos.getZ()));

        var palette = template.getListOrEmpty("palette");
        var state = new CompoundTag();
        state.putString("Name", "reverie_dreams:reactor_beacon");
        int emitterState = palette.size();
        palette.add(state);
        for (var raw : template.getListOrEmpty("blocks")) {
            var block = (CompoundTag) raw;
            if (!pending.remove(block.get("pos"))) continue;
            if (!palette.getCompoundOrEmpty(block.getIntOr("state", -1)).getStringOr("Name", "").equals("minecraft:beacon"))
                throw new IllegalStateException("Expected an authored furnace beacon at " + block.get("pos"));
            block.putInt("state", emitterState);
            var tile = new CompoundTag();
            tile.putString("id", "reverie_dreams:reactor_beacon");
            block.put("nbt", tile);
            if (pending.isEmpty()) break;
        }
        if (!pending.isEmpty()) throw new IllegalStateException("Missing furnace emitters at " + pending);
        template.getCompoundOrEmpty("reverie_structure_metadata").putInt("content_version", 3);
    }

    static CompoundTag convert(CompoundTag original, String id, String sourceHash) throws IOException {
        var regions = new ArrayList<Region>();
        CompoundTag sourceRegions = original.getCompoundOrEmpty("Regions");
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (String key : sourceRegions.keySet()) {
            var r = sourceRegions.getCompoundOrEmpty(key);
            var position = r.getCompoundOrEmpty("Position"); var size = r.getCompoundOrEmpty("Size");
            int px = position.getIntOr("x", 0), py = position.getIntOr("y", 0), pz = position.getIntOr("z", 0);
            int sx = size.getIntOr("x", 0), sy = size.getIntOr("y", 0), sz = size.getIntOr("z", 0);
            if (sx == 0 || sy == 0 || sz == 0) throw new IOException("Empty Litematic region " + key);
            int x = px + Math.min(sx + 1, 0), y = py + Math.min(sy + 1, 0), z = pz + Math.min(sz + 1, 0);
            int w = Math.abs(sx), h = Math.abs(sy), d = Math.abs(sz);
            regions.add(new Region(r, px, py, pz, x, y, z, w, h, d));
            minX = Math.min(minX, x); minY = Math.min(minY, y); minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x + w); maxY = Math.max(maxY, y + h); maxZ = Math.max(maxZ, z + d);
        }
        if (regions.isEmpty()) throw new IOException("No authored regions");
        int w = maxX - minX, h = maxY - minY, d = maxZ - minZ;
        long volume = (long) w * h * d;
        if (volume <= 0 || volume > 8_000_000) throw new IOException("Unsupported original volume " + volume);
        int[] states = new int[(int) volume]; boolean[] selected = new boolean[states.length];
        var palette = new ListTag(); var indices = new LinkedHashMap<CompoundTag, Integer>();
        var air = new CompoundTag(); air.putString("Name", "minecraft:air"); palette.add(air); indices.put(air, 0);
        var tiles = new HashMap<Integer, CompoundTag>(); var entities = new ListTag();
        int actor = 0;
        for (Region r : regions) {
            var localPalette = r.data.getListOrEmpty("BlockStatePalette");
            if (localPalette.isEmpty()) throw new IOException("Missing original palette");
            int[] mapping = new int[localPalette.size()];
            for (int i = 0; i < mapping.length; i++) {
                var state = localPalette.getCompoundOrEmpty(i);
                Integer found = indices.get(state);
                if (found == null) { found = palette.size(); indices.put(state, found); palette.add(state.copy()); }
                mapping[i] = found;
            }
            int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(mapping.length - 1));
            long[] words = r.data.getLongArray("BlockStates").orElseThrow(() -> new IOException("Missing packed states"));
            if (words.length < ((long) r.w * r.h * r.d * bits + 63) / 64) throw new IOException("Truncated packed states");
            for (int y = 0; y < r.h; y++) for (int z = 0; z < r.d; z++) for (int x = 0; x < r.w; x++) {
                long bit = ((long) y * r.d * r.w + z * r.w + x) * bits;
                int word = (int)(bit >>> 6), shift = (int)(bit & 63);
                long value = words[word] >>> shift;
                if (shift + bits > 64) value |= words[word + 1] << (64 - shift);
                int state = (int)(value & ((1L << bits) - 1));
                if (state >= mapping.length) throw new IOException("Invalid packed palette index");
                int index = ((r.y - minY + y) * d + r.z - minZ + z) * w + r.x - minX + x;
                states[index] = mapping[state]; selected[index] = true; tiles.remove(index);
            }
            for (Tag tag : r.data.getListOrEmpty("TileEntities")) {
                var tile = ((CompoundTag) tag).copy();
                int x = tile.getIntOr("x", 0) + r.x - minX;
                int y = tile.getIntOr("y", 0) + r.y - minY;
                int z = tile.getIntOr("z", 0) + r.z - minZ;
                if (x < 0 || x >= w || y < 0 || y >= h || z < 0 || z >= d) throw new IOException("Tile outside original");
                tile.putInt("x", x); tile.putInt("y", y); tile.putInt("z", z);
                tiles.put((y * d + z) * w + x, tile);
            }
            for (Tag tag : r.data.getListOrEmpty("Entities")) {
                var entity = ((CompoundTag) tag).copy();
                var pos = entity.getListOrEmpty("Pos");
                if (pos.size() != 3) throw new IOException("Invalid original entity position");
                double x = pos.getDoubleOr(0, 0) + r.px - minX;
                double y = pos.getDoubleOr(1, 0) + r.py - minY;
                double z = pos.getDoubleOr(2, 0) + r.pz - minZ;
                int[] block = entity.getIntArray("block_pos").orElse(new int[]{(int)Math.floor(pos.getDoubleOr(0, 0)),(int)Math.floor(pos.getDoubleOr(1, 0)),(int)Math.floor(pos.getDoubleOr(2, 0))});
                block = new int[]{block[0]+r.px-minX,block[1]+r.py-minY,block[2]+r.pz-minZ};
                entity.put("Pos", doubles(x, y, z)); entity.putIntArray("block_pos", block);
                for (int axis = 0; axis < 3; axis++) {
                    String key = new String[]{"TileX","TileY","TileZ"}[axis];
                    int offset = new int[]{r.px-minX,r.py-minY,r.pz-minZ}[axis];
                    if (entity.contains(key)) entity.putInt(key, entity.getIntOr(key, 0) + offset);
                }
                entity.remove("UUID");
                entity.putString("reverie_structure_id", id + ":original:" + actor++);
                entity.putString("reverie_structure_kind", "decoration");
                var entry = new CompoundTag(); entry.put("pos", doubles(x, y, z));
                entry.put("blockPos", ints(block)); entry.put("nbt", entity); entities.add(entry);
            }
        }
        var blocks = new ListTag();
        for (int y = 0; y < h; y++) for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
            int i = (y * d + z) * w + x; if (!selected[i]) continue;
            var block = new CompoundTag(); block.put("pos", ints(x, y, z)); block.putInt("state", states[i]);
            if (tiles.containsKey(i)) block.put("nbt", tiles.get(i)); blocks.add(block);
        }
        var template = new CompoundTag(); template.putInt("DataVersion", original.getIntOr("MinecraftDataVersion", 0));
        template.put("size", ints(w, h, d)); template.put("palette", palette); template.put("blocks", blocks); template.put("entities", entities);
        var metadata = new CompoundTag(); metadata.putInt("version", 1); metadata.putInt("content_version", 1); metadata.putInt("actors_version", 1);
        metadata.putString("source_sha256", sourceHash); metadata.putString("content_sha256", sourceHash);
        metadata.putIntArray("size", new int[]{w,h,d}); template.put("reverie_structure_metadata", metadata);
        return template;
    }

    private static ListTag ints(int... values) { var list = new ListTag(); for (int v : values) list.add(IntTag.valueOf(v)); return list; }
    private static ListTag doubles(double... values) { var list = new ListTag(); for (double v : values) list.add(DoubleTag.valueOf(v)); return list; }
    @Override public String getName() { return "Original Old Hell building templates"; }
}

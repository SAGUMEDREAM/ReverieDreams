package cc.thonly.reverie_dreams.fabric.datagen;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;

/** Repeat or remove complete timber bays, preserving the front connector and roof end caps. */
final class HumanVillageVariantTemplates {
    private HumanVillageVariantTemplates() {}

    static Map<String, CompoundTag> create(Path directory) throws IOException {
        Map<String, CompoundTag> result = new LinkedHashMap<>();
        var home = read(directory, "house_b");
        var workshop = read(directory, "house_d");
        result.put("b_narrow_9", resize(home, remove(13, 2, 4)));
        result.put("b_narrow_11", resize(home, remove(13, 2, 2)));
        result.put("b_wide_15", resize(home, insert(13, 10, 2)));
        result.put("b_wide_17", resize(home, insert(13, 10, 4)));
        result.put("d_short_16", resize(workshop, remove(20, 7, 4)));
        result.put("d_short_18", resize(workshop, remove(20, 7, 2)));
        result.put("b_row_2", resize(read(directory, "b_row_3"), remove(33, 20, 10)));
        result.putAll(HumanVillageCourtyardTemplates.create(home));
        result.putAll(HumanFarmTemplates.create(directory));
        var socket = read(directory, "socket_small_homes");
        ((CompoundTag) socket.getListOrEmpty("blocks").getFirst()).getCompoundOrEmpty("nbt")
                .putString("pool", "reverie_dreams:gensokyo/human_village/courtyard_homes/buildings");
        result.put("socket_courtyard_homes", socket);
        return result;
    }

    private static CompoundTag read(Path directory, String name) throws IOException {
        return NbtIo.readCompressed(directory.resolve("human_village_" + name + ".nbt"), NbtAccounter.unlimitedHeap());
    }

    private static int[] remove(int size, int start, int count) {
        return IntStream.range(0, size).filter(x -> x < start || x >= start + count).toArray();
    }

    private static int[] insert(int size, int start, int count) {
        return IntStream.range(0, size + count).map(x -> x < start ? x : x < start + count ? 4 + (x-start)%2 : x-count).toArray();
    }

    private static ListTag position(int x, int y, int z) {
        ListTag pos = new ListTag();
        pos.add(IntTag.valueOf(x)); pos.add(IntTag.valueOf(y)); pos.add(IntTag.valueOf(z));
        return pos;
    }

    private static CompoundTag resize(CompoundTag source, int[] columns) {
        var result = source.copy();
        var size = source.getListOrEmpty("size");
        int oldWidth = size.getIntOr(0, 0), height = size.getIntOr(1, 0), depth = size.getIntOr(2, 0);
        if (!source.getListOrEmpty("entities").isEmpty()) throw new IllegalArgumentException("House derivatives require entity-free sources");
        var metadata = result.getCompoundOrEmpty("reverie_structure_metadata");
        if (!metadata.getListOrEmpty("function_points").isEmpty() || !metadata.getListOrEmpty("cherry_roots").isEmpty())
            throw new IllegalArgumentException("House derivative has authored semantic points");
        ListTag blocks = new ListTag();
        for (var entry : source.getListOrEmpty("blocks")) {
            var block = (CompoundTag) entry;
            var pos = block.getListOrEmpty("pos");
            int x = pos.getIntOr(0, 0), y = pos.getIntOr(1, 0), z = pos.getIntOr(2, 0);
            for (int target = 0; target < columns.length; target++) {
                if (columns[target] != x) continue;
                var copy = block.copy();
                copy.put("pos", position(target, y, z));
                if (copy.contains("nbt")) {
                    var data = copy.getCompoundOrEmpty("nbt");
                    if (data.contains("x")) { data.putInt("x", target); data.putInt("y", y); data.putInt("z", z); }
                }
                blocks.add(copy);
            }
        }
        retainSleepingSpace(source, blocks, columns.length);
        result.put("blocks", blocks);
        result.put("size", position(columns.length, height, depth));
        metadata.put("size", position(columns.length, height, depth));
        var oldGround = metadata.getListOrEmpty("exterior_ground_columns");
        var ground = new ListTag();
        for (var entry : oldGround) {
            int column = ((IntTag) entry).intValue();
            int x = column % oldWidth, z = column / oldWidth;
            for (int target = 0; target < columns.length; target++) if (columns[target] == x)
                ground.add(IntTag.valueOf(z * columns.length + target));
        }
        if (!oldGround.isEmpty()) metadata.put("exterior_ground_columns", ground);
        metadata.remove("template_sha256");
        return result;
    }

    /** Narrow bays can remove the original beds; retain a complete bed in a clear interior column. */
    private static void retainSleepingSpace(CompoundTag source, ListTag blocks, int width) {
        var palette = source.getListOrEmpty("palette");
        Function<CompoundTag, String> name = block -> palette.getCompoundOrEmpty(block.getIntOr("state", 0)).getStringOr("Name", "");
        if (blocks.stream().map(b -> (CompoundTag)b).anyMatch(b -> name.apply(b).endsWith("_bed"))) return;
        var beds = source.getListOrEmpty("blocks").stream().map(b -> (CompoundTag)b).filter(b -> name.apply(b).endsWith("_bed")).toList();
        if (beds.isEmpty()) return;
        var part = beds.getFirst();
        var pos = part.getListOrEmpty("pos");
        int oldX = pos.getIntOr(0, 0);
        var pair = beds.stream().filter(b -> b.getListOrEmpty("pos").getIntOr(0, -1)==oldX).toList();
        if (pair.size()!=2) throw new IllegalArgumentException("Expected a complete bed along the house depth");
        for (int dz=0; dz>=-2; dz--) for (int x=2; x<width-2; x++) {
            final int targetX=x;
            final int shiftZ=dz;
            var destinations = pair.stream().map(b -> {
                var p=b.getListOrEmpty("pos");
                return blocks.stream().map(raw -> (CompoundTag)raw).filter(candidate -> {
                    var q=candidate.getListOrEmpty("pos");
                    return q.getIntOr(0,-1)==targetX && q.getIntOr(1,-1)==p.getIntOr(1,0) && q.getIntOr(2,-1)==p.getIntOr(2,0)+shiftZ;
                }).findFirst().orElseThrow();
            }).toList();
            if (destinations.stream().anyMatch(b -> !name.apply(b).equals("minecraft:air"))) continue;
            for (int i=0; i<2; i++) destinations.get(i).putInt("state", pair.get(i).getIntOr("state", 0));
            return;
        }
        throw new IllegalArgumentException("No sleeping space in a narrow house derivative");
    }
}

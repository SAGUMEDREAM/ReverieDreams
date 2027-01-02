package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** IDs 0 and 1 belong to Moriya. An old passenger record must never point to a recycled lane. */
final class RopewayNetwork extends SavedData {
    static final int LIMIT = 64;

    // Only paid stock can be recovered, even if the owner switches game modes.
    record Installation(RopewayLine line, int paidChains, boolean paidCar, boolean atEnd) {
        static final Codec<Installation> CODEC = RecordCodecBuilder.<Installation>create(i -> i.group(
                RopewayLine.CODEC.fieldOf("line").forGetter(Installation::line),
                Codec.intRange(0, 64).fieldOf("chains").forGetter(Installation::paidChains),
                Codec.BOOL.fieldOf("car").forGetter(Installation::paidCar),
                Codec.BOOL.fieldOf("at_end").forGetter(Installation::atEnd)
        ).apply(i, Installation::new)).validate(item -> item.validStock() ? DataResult.success(item)
                : DataResult.error(() -> "Invalid paid stock for ropeway " + item.line().id()));

        private boolean validStock() {
            return paidChains >= 0 && paidChains <= RopewayMaterials.chains(line);
        }
    }

    // Validate the ordered list before constructing a map, so duplicate IDs cannot overwrite a line.
    private record Snapshot(int next, List<Installation> lines) {
        private String error() {
            if (next < 2 || lines.size() > LIMIT) return "Invalid ropeway count or next id " + next;
            var ids = new HashSet<Integer>();
            var anchors = new HashSet<BlockPos>();
            for (var item : lines) {
                var line = item.line();
                if (line.id() < 2 || line.id() >= next || !ids.add(line.id()))
                    return "Invalid or duplicate ropeway id " + line.id() + " (next " + next + ")";
                String error = line.anchorError();
                if (error != null) return error;
                for (var pos : line.checkpoints()) {
                    if (!anchors.add(pos)) return "Duplicate anchor " + pos + " for ropeway " + line.id();
                }
                if (!item.validStock()) return "Invalid paid stock for ropeway " + line.id();
            }
            return null;
        }
    }

    static final Codec<RopewayNetwork> CODEC = RecordCodecBuilder.<Snapshot>create(i -> i.group(
            Codec.intRange(2, Integer.MAX_VALUE).fieldOf("next").forGetter(Snapshot::next),
            Installation.CODEC.listOf(0, LIMIT).fieldOf("lines").forGetter(Snapshot::lines)
    ).apply(i, Snapshot::new)).validate(snapshot -> {
        String error = snapshot.error();
        return error == null ? DataResult.success(snapshot) : DataResult.error(() -> error);
    }).xmap(snapshot -> new RopewayNetwork(snapshot.next(), snapshot.lines()),
            data -> new Snapshot(data.next, List.copyOf(data.entries.values())));
    private static final SavedDataType<RopewayNetwork> TYPE = new SavedDataType<>(ReverieDreams.id("ropeway_network"),
            () -> new RopewayNetwork(2, List.of()), CODEC, DataFixTypes.LEVEL);

    private final Map<Integer, Installation> entries = new LinkedHashMap<>();
    private int next;

    RopewayNetwork(int next, List<Installation> initial) {
        String error = new Snapshot(next, initial).error();
        if (error != null) throw new IllegalArgumentException(error);
        this.next = next;
        for (var item : initial) entries.put(item.line().id(), item);
    }

    static RopewayNetwork of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    int next() { return next; }
    Collection<Installation> all() { return Collections.unmodifiableCollection(entries.values()); }
    Installation get(int id) { return entries.get(id); }

    void install(Installation item) {
        var line = item.line();
        int id = line.id();
        var old = entries.get(id);
        if (id == next) {
            if (next == Integer.MAX_VALUE || entries.size() >= LIMIT) throw new IllegalStateException("Ropeway limit reached");
        } else if (old == null || !line.owner().equals(old.line().owner())) {
            throw new IllegalStateException("Unknown ropeway or different owner for " + id);
        }
        if (!item.validStock()) throw new IllegalArgumentException("Invalid paid stock for ropeway " + id);
        if (old == null || !line.equals(old.line())) {
            String error = line.anchorError();
            if (error != null) throw new IllegalArgumentException(error);
            var anchors = line.checkpoints();
            for (var entry : entries.values()) {
                if (entry != old && !Collections.disjoint(anchors, entry.line().checkpoints()))
                    throw new IllegalArgumentException("Ropeway " + id + " shares an anchor with " + entry.line().id());
            }
        }
        if (id == next) next++;
        entries.put(id, item);
        setDirty();
    }

    void dock(int id, boolean atEnd) {
        var item = get(id);
        if (item != null && item.atEnd() != atEnd) {
            install(new Installation(item.line(), item.paidChains(), item.paidCar(), atEnd));
        }
    }

    void remove(int id) {
        if (entries.remove(id) != null) setDirty();
    }
}

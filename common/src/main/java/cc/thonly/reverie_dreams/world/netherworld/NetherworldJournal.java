package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;

/** A visitor keeps their own lanterns, discoveries and personal best, even through death or a world restart. */
final class NetherworldJournal extends SavedData {
    record Visit(int lamps, int spring, boolean served, boolean blessed, boolean explored, int best) {
        static final Visit EMPTY = new Visit(0, 0, false, false, false, 0);
        static final Codec<Visit> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, 7).optionalFieldOf("lamps", 0).forGetter(Visit::lamps),
                Codec.intRange(0, 255).optionalFieldOf("spring", 0).forGetter(Visit::spring),
                Codec.BOOL.optionalFieldOf("served", false).forGetter(Visit::served),
                Codec.BOOL.optionalFieldOf("blessed", false).forGetter(Visit::blessed),
                Codec.BOOL.optionalFieldOf("explored", false).forGetter(Visit::explored),
                Codec.intRange(0, 600).optionalFieldOf("best", 0).forGetter(Visit::best)
        ).apply(i, Visit::new));

        Visit guide(int index) {
            return new Visit(lamps | (1 << index), spring, served, blessed, explored, best);
        }

        Visit discover(int flag) {
            return new Visit(lamps, spring | flag, served, blessed, explored, best);
        }

        Visit serve() {
            return new Visit(lamps, spring, true, blessed, explored, best);
        }

        Visit bless() {
            return new Visit(lamps, spring, served, true, explored, best);
        }

        Visit explore() {
            return new Visit(lamps, spring, served, blessed, true, best);
        }

        Visit finish(int time) {
            return new Visit(lamps, spring, served, blessed, explored, best == 0 ? time : Math.min(time, best));
        }
    }

    private static final SavedDataType<NetherworldJournal> TYPE = new SavedDataType<>(
            ReverieDreams.id("netherworld_journal"), () -> new NetherworldJournal(Map.of()),
            Codec.unboundedMap(Codec.STRING, Visit.CODEC).xmap(NetherworldJournal::new, data -> Map.copyOf(data.visits)),
            DataFixTypes.LEVEL);
    private final Map<String, Visit> visits;

    private NetherworldJournal(Map<String, Visit> visits) {
        this.visits = new HashMap<>(visits);
    }

    static NetherworldJournal get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    Visit read(ServerPlayer player) {
        return visits.getOrDefault(player.getStringUUID(), Visit.EMPTY);
    }

    void put(ServerPlayer player, Visit visit) {
        if (!visit.equals(visits.put(player.getStringUUID(), visit))) setDirty();
    }
}

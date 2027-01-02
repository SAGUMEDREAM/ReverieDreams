package cc.thonly.reverie_dreams.advancement;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.serialization.Codec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Per-world history for goals that span inventory changes, deaths and dimensions. */
public final class JourneyLog extends SavedData {
    private static final Codec<Map<String, Long>> COUNTS = Codec.unboundedMap(Codec.STRING, Codec.LONG);
    private static final Codec<JourneyLog> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, COUNTS)
            .xmap(JourneyLog::new, log -> log.players).fieldOf("players").codec();
    private static final SavedDataType<JourneyLog> TYPE = new SavedDataType<>(
            ReverieDreams.id("journey_log"), () -> new JourneyLog(Map.of()), CODEC, DataFixTypes.LEVEL);
    private final Map<UUID, Map<String, Long>> players = new HashMap<>();

    private JourneyLog(Map<UUID, Map<String, Long>> saved) {
        saved.forEach((id, entries) -> players.put(id, new HashMap<>(entries)));
    }

    public static History of(ServerPlayer player) {
        var log = player.level().getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
        return log.new History(log.players.computeIfAbsent(player.getUUID(), id -> new HashMap<>()));
    }

    public final class History {
        private final Map<String, Long> entries;

        private History(Map<String, Long> entries) { this.entries = entries; }

        public long get(String key) { return entries.getOrDefault(key, 0L); }

        public void put(String key, long value) {
            if (get(key) == value) return;
            if (value == 0) entries.remove(key);
            else entries.put(key, value);
            setDirty();
        }

        public long add(String key, long delta) {
            long value = get(key) + delta;
            put(key, value);
            return value;
        }

        public boolean has(String group, Object id) { return get(group + "/" + id) != 0; }

        public long collect(String group, Object id) {
            if (has(group, id)) return get(group);
            put(group + "/" + id, 1);
            return add(group, 1);
        }
    }
}

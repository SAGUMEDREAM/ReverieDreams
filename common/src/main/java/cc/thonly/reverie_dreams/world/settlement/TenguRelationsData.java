package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Local tengu-settlement standing, not an alias for the global yokai faction. */
public final class TenguRelationsData extends SavedData {
    public static final int REFUSE_AT = -20;
    public static final long ALERT_TICKS = 600;
    public record Standing(int value, long lastHurt, long rewardedDay, int rewards) {
        public static final Codec<Standing> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(-100, 100).fieldOf("value").forGetter(Standing::value),
                Codec.LONG.fieldOf("last_hurt").forGetter(Standing::lastHurt),
                Codec.LONG.fieldOf("rewarded_day").forGetter(Standing::rewardedDay),
                Codec.intRange(0, 5).fieldOf("rewards").forGetter(Standing::rewards)
        ).apply(i, Standing::new));
    }
    public record Alert(BlockPos origin, long until) {
        public static final Codec<Alert> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("origin").forGetter(Alert::origin),
                Codec.LONG.fieldOf("until").forGetter(Alert::until)
        ).apply(i, Alert::new));
        public Alert { origin = origin.immutable(); }
    }
    public static final Codec<TenguRelationsData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Standing.CODEC).optionalFieldOf("standing", Map.of()).forGetter(s -> s.standing),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Alert.CODEC).optionalFieldOf("alerts", Map.of()).forGetter(s -> s.alerts)
    ).apply(i, TenguRelationsData::new));
    public static final SavedDataType<TenguRelationsData> TYPE = new SavedDataType<>(
            Identifier.parse("reverie_dreams:tengu_relations"), TenguRelationsData::new, CODEC, DataFixTypes.LEVEL);
    private final Map<UUID, Standing> standing = new LinkedHashMap<>();
    private final Map<UUID, Alert> alerts = new LinkedHashMap<>();
    public TenguRelationsData() {}
    private TenguRelationsData(Map<UUID, Standing> standing, Map<UUID, Alert> alerts) {
        this.standing.putAll(standing); this.alerts.putAll(alerts);
    }
    public Standing standing(UUID player) { return standing.getOrDefault(player, new Standing(0, Long.MIN_VALUE, Long.MIN_VALUE, 0)); }
    public boolean refuses(UUID player) { return standing(player).value() <= REFUSE_AT; }
    public Map<UUID, Alert> alerts() { return Map.copyOf(alerts); }
    public boolean active(UUID attacker, long now) {
        var alert = alerts.get(attacker); return alert != null && now < alert.until();
    }
    public void report(UUID attacker, BlockPos origin, long now) {
        expire(now);
        if (!alerts.containsKey(attacker) && alerts.size() >= 64) alerts.remove(alerts.keySet().iterator().next());
        alerts.put(attacker, new Alert(origin, now + ALERT_TICKS)); setDirty();
    }
    public void clear(UUID attacker) { if (alerts.remove(attacker) != null) setDirty(); }
    public void expire(long now) { if (alerts.values().removeIf(a -> a.until() <= now)) setDirty(); }
    public boolean hurt(UUID player, long now, boolean killed) {
        var old = standing(player);
        // A lethal blow is charged even when the preceding hit was inside the cooldown.
        if (!killed && old.lastHurt() != Long.MIN_VALUE && now - old.lastHurt() < 20) return false;
        standing.put(player, new Standing(Math.max(-100, old.value() - (killed ? 25 : 5)),
                now, old.rewardedDay(), old.rewards()));
        setDirty(); return true;
    }
    /** At most five points per forward-moving day, shared by trade and genuine defence rewards. */
    public boolean helped(UUID player, long day) {
        var old = standing(player);
        int used = day > old.rewardedDay() ? 0 : old.rewards();
        if (used >= 5 || old.value() >= 100) return false;
        standing.put(player, new Standing(old.value() + 1, old.lastHurt(), Math.max(day, old.rewardedDay()), used + 1));
        setDirty(); return true;
    }
}

package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Bed reservations include unloaded residents, so a chunk boundary never permits double booking. */
public final class TenguLifeData extends SavedData {
    public static final Codec<TenguLifeData> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, BlockPos.CODEC)
            .xmap(TenguLifeData::new, s -> s.beds);
    public static final SavedDataType<TenguLifeData> TYPE = new SavedDataType<>(
            Identifier.parse("reverie_dreams:tengu_life"), TenguLifeData::new, CODEC, DataFixTypes.LEVEL);
    private final Map<UUID, BlockPos> beds = new LinkedHashMap<>();
    private final Map<UUID, Long> nextSurvey = new LinkedHashMap<>();
    private long surveyTick = Long.MIN_VALUE;
    public TenguLifeData() {}
    private TenguLifeData(Map<UUID, BlockPos> beds) {
        for (var entry : beds.entrySet())
            if (!claim(entry.getKey(), entry.getValue())) throw new IllegalArgumentException("Duplicate tengu bed: " + entry.getValue());
    }
    public BlockPos bed(UUID resident) { return beds.get(resident); }
    public boolean claim(UUID resident, BlockPos bed) {
        if (beds.entrySet().stream().anyMatch(e -> !e.getKey().equals(resident) && e.getValue().equals(bed))) return false;
        if (!bed.equals(beds.put(resident, bed.immutable()))) setDirty();
        return true;
    }
    public void release(UUID resident) { if (beds.remove(resident) != null) setDirty(); nextSurvey.remove(resident); }
    boolean survey(UUID resident, long now) {
        if (surveyTick == now || now < nextSurvey.getOrDefault(resident, Long.MIN_VALUE)) return false;
        surveyTick = now; nextSurvey.put(resident, now + 1200); return true;
    }
}

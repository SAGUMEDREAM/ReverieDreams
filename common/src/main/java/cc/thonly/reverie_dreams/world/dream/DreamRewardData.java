package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** One claim per traveler, independent of chest contents, respawns and player inventory. */
final class DreamRewardData extends SavedData {
    private static final Codec<DreamRewardData> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.listOf().fieldOf("steps").forGetter(data -> data.steps.stream().sorted().toList()),
            UUIDUtil.CODEC.listOf().fieldOf("seals").forGetter(data -> data.seals.stream().sorted().toList())
    ).apply(i, DreamRewardData::new));

    private static final SavedDataType<DreamRewardData> TYPE = new SavedDataType<>(
            ReverieDreams.id("dream_rewards"), () -> new DreamRewardData(List.of(), List.of()), CODEC, DataFixTypes.LEVEL);
    private final Set<UUID> steps;
    private final Set<UUID> seals;

    private DreamRewardData(List<UUID> steps, List<UUID> seals) {
        this.steps = new HashSet<>(steps);
        this.seals = new HashSet<>(seals);
    }

    static DreamRewardData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    boolean hasStep(UUID player) {
        return steps.contains(player);
    }

    boolean claimStep(UUID player) {
        if (!steps.add(player)) return false;
        setDirty();
        return true;
    }

    boolean knowsSeal(UUID player) {
        return seals.contains(player);
    }

    boolean learnSeal(UUID player) {
        if (!seals.add(player)) return false;
        setDirty();
        return true;
    }
}

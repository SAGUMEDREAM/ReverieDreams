package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import java.util.List;
import java.util.UUID;

/** A bounded post-commit obtain notification, replayable across a server restart. */
record ResidentQuestNotice(UUID id, long day, List<ResidentQuest.Reward> gains, ResidentQuestCheck.Snapshot snapshot) {
    static final Codec<ResidentQuestNotice> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(ResidentQuestNotice::id), Codec.LONG.fieldOf("day").forGetter(ResidentQuestNotice::day),
            ResidentQuest.Reward.CODEC.listOf(0, 16).fieldOf("gains").forGetter(ResidentQuestNotice::gains),
            ResidentQuestCheck.Snapshot.CODEC.fieldOf("snapshot").forGetter(ResidentQuestNotice::snapshot)
    ).apply(i, ResidentQuestNotice::new));
    ResidentQuestNotice { gains = List.copyOf(gains); }
}

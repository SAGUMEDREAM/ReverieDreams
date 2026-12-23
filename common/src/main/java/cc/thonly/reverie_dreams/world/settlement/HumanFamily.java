package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import java.util.List;
import java.util.UUID;

/** A child's permanent home and actual resident guardians; never a chunk-loading request. */
public record HumanFamily(UUID id, BlockPos home, List<UUID> guardians) {
    public static final Codec<HumanFamily> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(HumanFamily::id),
            BlockPos.CODEC.fieldOf("home").forGetter(HumanFamily::home),
            UUIDUtil.STRING_CODEC.listOf(1, 2).fieldOf("guardians").forGetter(HumanFamily::guardians)
    ).apply(i, HumanFamily::new));

    public HumanFamily {
        if (id == null || home == null || guardians == null || guardians.isEmpty() || guardians.size() > 2
                || guardians.stream().distinct().count() != guardians.size())
            throw new IllegalArgumentException("Invalid resident family");
        home = home.immutable();
        guardians = List.copyOf(guardians);
    }
}

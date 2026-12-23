package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoFarmField;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** One authored farmhouse, independent beds and a common field for its adult family. */
public record FarmHousehold(UUID id, BlockPos home, int member, int size, int parcel) {
    public static final Codec<FarmHousehold> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(FarmHousehold::id),
            BlockPos.CODEC.fieldOf("home").forGetter(FarmHousehold::home),
            Codec.intRange(0,127).fieldOf("member").forGetter(FarmHousehold::member),
            Codec.intRange(1,128).fieldOf("size").forGetter(FarmHousehold::size),
            Codec.intRange(0,Integer.MAX_VALUE).fieldOf("parcel").forGetter(FarmHousehold::parcel)
    ).apply(i,FarmHousehold::new));

    public FarmHousehold {
        if (id == null || home == null || size < 1 || size > 128 || member < 0 || member >= size || parcel < 0)
            throw new IllegalArgumentException("Invalid farm household member");
        home = home.immutable();
    }

    public enum Role { HOUSEHOLDER, PARTNER, ADULT_RELATIVE }
    public Role role() { return member == 0 ? Role.HOUSEHOLDER : member == 1 ? Role.PARTNER : Role.ADULT_RELATIVE; }

    public static UUID identity(long seed, Identifier dimension, Identifier anchor, BlockPos home) {
        return UUID.nameUUIDFromBytes((seed+"|"+dimension+"|farm_household|"+anchor+"|"+home.asLong())
                .getBytes(StandardCharsets.UTF_8));
    }

    public static GensokyoFarmField nearestField(List<GensokyoFarmField> fields, BlockPos home) {
        return fields.stream().min(Comparator.comparingDouble((GensokyoFarmField f) -> f.center().distSqr(home))
                .thenComparingInt(GensokyoFarmField::parcel)).orElse(null);
    }
}

package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Persisted coordinate system, independent of revisions to buildings or map resources. */
record GensokyoVerticalLayout(int minY,int height,int seaLevel) {
    // Historical pre-lowering layout. Never replace this with the current resource values.
    static final GensokyoVerticalLayout LEGACY = new GensokyoVerticalLayout(0,1536,1024);
    static final Codec<GensokyoVerticalLayout> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("min_y").forGetter(GensokyoVerticalLayout::minY),
            Codec.INT.fieldOf("height").forGetter(GensokyoVerticalLayout::height),
            Codec.INT.fieldOf("sea_level").forGetter(GensokyoVerticalLayout::seaLevel)
    ).apply(instance,GensokyoVerticalLayout::new));

    static GensokyoVerticalLayout of(GensokyoMapData map) {
        return new GensokyoVerticalLayout(map.minY(),map.worldHeight(),map.seaLevel());
    }

    void requireCompatible(GensokyoMapData map) {
        if(minY!=map.minY()||height!=map.worldHeight()||seaLevel!=map.seaLevel())throw new IllegalStateException("Gensokyo vertical layout mismatch for "+map.id()
                +": saved="+this+", resources="+of(map)
                +". Refusing mixed-height generation. Restore the matching map resources; existing chunks were not migrated.");
    }
}

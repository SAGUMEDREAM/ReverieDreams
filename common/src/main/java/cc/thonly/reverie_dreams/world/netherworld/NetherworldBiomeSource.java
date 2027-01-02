package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.Region;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Stream;

public final class NetherworldBiomeSource extends BiomeSource {
    public static final MapCodec<NetherworldBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.fieldOf("cherry").forGetter(s -> s.palette.get(Region.CHERRY)),
            Biome.CODEC.fieldOf("mist").forGetter(s -> s.palette.get(Region.MIST)),
            Biome.CODEC.fieldOf("meadow").forGetter(s -> s.palette.get(Region.MEADOW)),
            Biome.CODEC.fieldOf("maple").forGetter(s -> s.palette.get(Region.MAPLE)),
            Biome.CODEC.fieldOf("butterfly").forGetter(s -> s.palette.get(Region.BUTTERFLY)),
            Biome.CODEC.fieldOf("lake").forGetter(s -> s.palette.get(Region.LAKE)),
            Biome.CODEC.fieldOf("graves").forGetter(s -> s.palette.get(Region.GRAVES)),
            Biome.CODEC.fieldOf("bamboo").forGetter(s -> s.palette.get(Region.BAMBOO))
    ).apply(i, (cherry, mist, meadow, maple, butterfly, lake, graves, bamboo) -> new NetherworldBiomeSource(
            Map.of(Region.CHERRY, cherry, Region.MIST, mist, Region.MEADOW, meadow, Region.MAPLE, maple,
                    Region.BUTTERFLY, butterfly, Region.LAKE, lake, Region.GRAVES, graves, Region.BAMBOO, bamboo))));

    private final EnumMap<Region, Holder<Biome>> palette = new EnumMap<>(Region.class);
    private volatile long seed;

    public NetherworldBiomeSource(HolderGetter<Biome> lookup) {
        for (var region : Region.values()) palette.put(region, lookup.getOrThrow(NetherworldBiomes.key(region)));
    }

    private NetherworldBiomeSource(Map<Region, Holder<Biome>> biomes) {
        palette.putAll(biomes);
    }

    /** Instance generators share registry holders but never their mutable seed. */
    public NetherworldBiomeSource copy() {
        return new NetherworldBiomeSource(palette);
    }

    void bindSeed(long seed) {
        this.seed = seed;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return palette.values().stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return palette.get(NetherworldTerrain.sample(seed, x * 4, z * 4).region());
    }
}

package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.Region;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class HeavenBiomeSource extends BiomeSource {
    public static final MapCodec<HeavenBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.fieldOf("cloud_sea").forGetter(s -> s.palette.get(Region.CLOUD_SEA)),
            Biome.CODEC.fieldOf("flower_meadow").forGetter(s -> s.palette.get(Region.FLOWER_MEADOW)),
            Biome.CODEC.fieldOf("peach_grove").forGetter(s -> s.palette.get(Region.PEACH_GROVE)),
            Biome.CODEC.fieldOf("peaks").forGetter(s -> s.palette.get(Region.PEAKS)),
            Biome.CODEC.fieldOf("mirror_lake").forGetter(s -> s.palette.get(Region.MIRROR_LAKE)),
            Biome.CODEC.fieldOf("floating_rocks").forGetter(s -> s.palette.get(Region.FLOATING_ROCKS)),
            Biome.CODEC.optionalFieldOf("thunderhead").forGetter(s -> Optional.ofNullable(s.palette.get(Region.THUNDERHEAD)))
    ).apply(i, (cloud, flowers, peaches, peaks, lake, rocks, storm) -> new HeavenBiomeSource(Map.of(
            Region.CLOUD_SEA, cloud, Region.FLOWER_MEADOW, flowers, Region.PEACH_GROVE, peaches,
            Region.PEAKS, peaks, Region.MIRROR_LAKE, lake, Region.FLOATING_ROCKS, rocks), storm)));

    private final EnumMap<Region, Holder<Biome>> palette = new EnumMap<>(Region.class);
    private volatile long seed;

    public HeavenBiomeSource(HolderGetter<Biome> biomes) {
        for (Region region : Region.values()) palette.put(region, biomes.getOrThrow(HeavenBiomes.key(region)));
    }

    private HeavenBiomeSource(Map<Region, Holder<Biome>> biomes, Optional<Holder<Biome>> storm) {
        palette.putAll(biomes);
        storm.ifPresent(biome -> palette.put(Region.THUNDERHEAD, biome));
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
        return palette.values().stream().distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        var ground = HeavenTerrain.sample(seed, QuartPos.toBlock(x), QuartPos.toBlock(z));
        return palette.getOrDefault(HeavenTerrain.biomeAt(ground, QuartPos.toBlock(y)), palette.get(Region.FLOATING_ROCKS));
    }
}

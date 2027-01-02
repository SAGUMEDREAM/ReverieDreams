package cc.thonly.reverie_dreams.world.moon;

import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarCoast;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class MoonBiomeSource extends BiomeSource {
    public static final MapCodec<MoonBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.fieldOf("highlands").forGetter(s -> s.highlands),
            Biome.CODEC.fieldOf("basalt_mare").forGetter(s -> s.basalt),
            Biome.CODEC.fieldOf("ice_crater").forGetter(s -> s.ice),
            Biome.CODEC.fieldOf("sea_boundary").forGetter(s -> s.sea),
            Biome.CODEC.optionalFieldOf("lunar_ocean").forGetter(s -> s.ocean),
            RegistryOps.<Biome, MoonBiomeSource>retrieveGetter(Registries.BIOME)
    ).apply(i, (high, basalt, ice, sea, ocean, lookup) -> new MoonBiomeSource(high, basalt, ice, sea,
            ocean.or(() -> lookup.get(MoonBiomes.LUNAR_OCEAN).map(holder -> holder)))));
    private final Holder<Biome> highlands, basalt, ice, sea;
    private final Optional<Holder<Biome>> ocean;
    private volatile LunarCoast coast;
    private volatile long seed;

    // Vanilla fills 3-D biome sections. Lunar biome selection depends only on a
    // horizontal quart column. Keep a bounded scratch table per generation worker.
    private final ThreadLocal<BiomeColumns> columns = ThreadLocal.withInitial(BiomeColumns::new);
    private static final class BiomeColumns {
        long seed;
        LunarCoast coast;
        final long[] keys = new long[64];
        final List<Holder<Biome>> values = new ArrayList<>(Collections.nCopies(64, null));
    }

    public boolean coastalGeneration() { return ocean.isPresent(); }
    void bindCoast(LunarCoast coast) { this.coast = coast; }

    public MoonBiomeSource(Holder<Biome> highlands, Holder<Biome> basalt, Holder<Biome> ice, Holder<Biome> sea) {
        this(highlands, basalt, ice, sea, Optional.empty());
    }

    public MoonBiomeSource(Holder<Biome> highlands, Holder<Biome> basalt, Holder<Biome> ice, Holder<Biome> sea,
                           Optional<Holder<Biome>> ocean) {
        this.ocean = ocean;
        this.highlands = highlands;
        this.basalt = basalt;
        this.ice = ice;
        this.sea = sea;
    }

    public void bindSeed(long seed) {
        this.seed = seed;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(Stream.of(highlands, basalt, ice, sea), ocean.stream());
    }

    @Override
    public Pair<BlockPos, Holder<Biome>> findClosestBiome3d(
            BlockPos origin, int radius, int horizontalRes, int verticalRes,
            Predicate<Holder<Biome>> allowed, Climate.Sampler sampler,
            LevelReader level) {
        var site = coast;
        if (site == null || ocean.isEmpty() || !allowed.test(ocean.get())) {
            return super.findClosestBiome3d(origin, radius, horizontalRes, verticalRes, allowed, sampler, level);
        }
        if (Stream.of(highlands, basalt, ice, sea).anyMatch(allowed)) {
            var local = super.findClosestBiome3d(origin, radius, horizontalRes, verticalRes, allowed, sampler, level);
            if (local != null) return local;
        }
        // This basin occurs only once. Search its own footprint instead of expanding
        // an origin-centered spiral over tens of thousands of empty blocks.
        var zoomed = level.getBiomeManager().withDifferentSource((x, y, z) -> getNoiseBiome(x, y, z, sampler));
        var atSea = new BlockPos(origin.getX(), MoonTerrain.SEA_LEVEL, origin.getZ());
        var target = ocean.get();
        if (zoomed.getBiome(atSea).equals(target)) {
            return Pair.of(atSea, target);
        }
        BlockPos nearest = null;
        double best = Double.POSITIVE_INFINITY;
        int step = Math.clamp(horizontalRes, 4, 32);
        for (int u = -1600; u <= -160; u += step) {
            for (int v = -960; v <= 960; v += step) {
                var point = new BlockPos(site.worldX(u, v), MoonTerrain.SEA_LEVEL, site.worldZ(u, v));
                double distance = point.distSqr(atSea);
                if (distance < best && zoomed.getBiome(point).equals(target)) {
                    best = distance;
                    nearest = point;
                }
            }
        }
        return nearest == null ? null : Pair.of(nearest, target);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        var cache = columns.get();
        long worldSeed = seed;
        var site = coast;
        if (worldSeed != cache.seed || site != cache.coast) {
            Collections.fill(cache.values, null);
            cache.seed = worldSeed;
            cache.coast = site;
        }
        long key = ((long)x << 32) | Integer.toUnsignedLong(z);
        int slot = ((x & 7) << 3) | (z & 7);
        Holder<Biome> biome = cache.values.get(slot);
        if (biome == null || cache.keys[slot] != key) {
            var sample = MoonTerrain.sample(worldSeed, x * 4, z * 4);
            biome = site != null && site.ocean(x * 4, z * 4, sample) ? ocean.orElseThrow() : switch (sample.region()) {
                case HIGHLANDS -> highlands;
                case BASALT_MARE -> basalt;
                case SHADOW_ICE_CRATER -> ice;
                case SEA_BOUNDARY -> sea;
            };
            cache.keys[slot] = key;
            cache.values.set(slot, biome);
        }
        return biome;
    }
}

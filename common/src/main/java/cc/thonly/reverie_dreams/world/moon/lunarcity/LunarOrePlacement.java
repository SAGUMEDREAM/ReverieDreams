package cc.thonly.reverie_dreams.world.moon.lunarcity;

import static cc.thonly.reverie_dreams.world.gen.RDBuiltinPlacedFeatures.MOON_DIAMOND_ORE_KEY;
import static cc.thonly.reverie_dreams.world.gen.RDBuiltinPlacedFeatures.MOON_DIORITE_PLACED_KEY;
import static cc.thonly.reverie_dreams.world.gen.RDBuiltinPlacedFeatures.MOON_GOLD_ORE_KEY;
import static cc.thonly.reverie_dreams.world.gen.RDBuiltinPlacedFeatures.MOON_GRAVEL_PLACED_KEY;
import static cc.thonly.reverie_dreams.world.gen.RDBuiltinPlacedFeatures.MOON_IRON_ORE_KEY;
import static cc.thonly.reverie_dreams.world.gen.RDBuiltinPlacedFeatures.MOON_QUARTZ_ORE_KEY;

import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import cc.thonly.reverie_dreams.world.moon.MoonTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;

import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

/** Protect the lunar surface, replaying intersecting veins in source order near the capital. */
public final class LunarOrePlacement {
    private static final Set<ResourceKey<PlacedFeature>> DEPOSITS = Set.of(
            MOON_GRAVEL_PLACED_KEY, MOON_DIORITE_PLACED_KEY, MOON_IRON_ORE_KEY,
            MOON_QUARTZ_ORE_KEY, MOON_GOLD_ORE_KEY, MOON_DIAMOND_ORE_KEY);
    private record Clip(int centerX, int centerZ, int radius, ChunkPos target) {
        // No city reservation, but still a lunar deposit subject to the surface rule.
        static final Clip UNBOUNDED = new Clip(0, 0, -1, null);

        boolean contains(int x, int z) {
            return Math.abs(x - centerX) <= radius && Math.abs(z - centerZ) <= radius;
        }
    }
    private static final ThreadLocal<Clip> CLIP = new ThreadLocal<>();

    public static boolean replaying() {
        var clip = CLIP.get();
        return clip != null && clip.target != null;
    }

    public static boolean canWrite(WorldGenLevel level, BlockPos p) {
        var clip = CLIP.get();
        if (clip == null) return true;
        int x = p.getX() >> 4, z = p.getZ() >> 4;
        if (clip.target == null ? clip.contains(x, z) : clip.target.x() != x || clip.target.z() != z) return false;
        // Check every voxel, including the far end of a vein crossing a slope or chunk edge.
        // WorldGenLevel returns the first free Y. Cave walls below the cap stay mineralised.
        int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, p.getX(), p.getZ()) - 1;
        return p.getY() <= top - MoonTerrain.SURFACE_DEPTH;
    }

    public static boolean place(PlacedFeature feature, WorldGenLevel level, MoonChunkGenerator generator,
                                BlockPos origin, BooleanSupplier ordinary) {
        if (feature.feature().value().feature() != Feature.ORE) return ordinary.getAsBoolean();
        var registry = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        var key = registry.getResourceKey(feature).orElse(null);
        if (key == null || !DEPOSITS.contains(key)) return ordinary.getAsBoolean();
        var previous = CLIP.get();
        try {
            CLIP.set(Clip.UNBOUNDED);
            var coast = generator.lunarCoast();
            if (coast == null) return ordinary.getAsBoolean();
            int radius = coast.layoutVersion() >= 3 ? 25 : 19;
            int cx = coast.x() >> 4, cz = coast.z() >> 4;
            var target = ChunkPos.containing(origin);
            int distance = Math.max(Math.abs(target.x()-cx), Math.abs(target.z()-cz));
            var config = (OreConfiguration)feature.feature().value().config();
            int reach = (int)Math.ceil(config.size / 8.0) + (int)Math.ceil(config.size / 16.0 + 0.5);
            int halo = (reach + 15) / 16;
            if (distance > radius + halo) return ordinary.getAsBoolean();
            boolean placed = false;
            if (distance > radius - halo) {
                // A native vein on the perimeter still owns its portion outside the reservation.
                CLIP.set(new Clip(cx, cz, radius, null));
                placed = ordinary.getAsBoolean();
            }
            if (distance > radius) return placed;
            CLIP.set(new Clip(cx, cz, radius, target));
            var placement = new PlacementContext(level, generator, Optional.of(feature));
            var sampler = level.getLevel().getChunkSource().randomState().sampler();
            var biomes = level.getBiomeManager().withDifferentSource(
                    (x,y,z) -> generator.getBiomeSource().getNoiseBiome(x,y,z,sampler));
            var modifiers = feature.placement();
            // Native ore placements finish with a deterministic biome predicate.
            // A neighboring origin whose entire vein misses this chunk never needs it.
            boolean checkLastBiome = !modifiers.isEmpty() && modifiers.getLast() == BiomeFilter.biome();
            var originsModifiers = checkLastBiome ? modifiers.subList(0, modifiers.size()-1) : modifiers;
            long salt = coast.seed() ^ key.identifier().toString().hashCode();
            for (int sx = target.x()-halo; sx <= target.x()+halo; sx++) {
                for (int sz = target.z()-halo; sz <= target.z()+halo; sz++) {
                    // Multiplication here mixes both signed coordinates before seeding the RNG.
                    long seed = salt ^ sx * 341873128712L ^ sz * 132897987541L;
                    var random = RandomSource.create(seed);
                    Stream<BlockPos> origins = Stream.of(new BlockPos(sx*16, origin.getY(), sz*16));
                    for (var modifier : originsModifiers) {
                        if (modifier == BiomeFilter.biome())
                            origins = origins.filter(p -> generator.getBiomeGenerationSettings(biomes.getBiome(p)).hasFeature(feature));
                        else origins = origins.flatMap(p -> modifier.getPositions(placement, random, p));
                    }
                    for (var it = origins.iterator(); it.hasNext();) {
                        var p = it.next();
                        if (p.getX()+reach < target.getMinBlockX() || p.getX()-reach > target.getMaxBlockX()
                                || p.getZ()+reach < target.getMinBlockZ() || p.getZ()-reach > target.getMaxBlockZ()) continue;
                        if (checkLastBiome && !generator.getBiomeGenerationSettings(biomes.getBiome(p)).hasFeature(feature))
                            continue;
                        // Sampling a vein must never advance the RNG that chooses the next origin.
                        placed |= feature.feature().value().place(level,generator,RandomSource.create(seed ^ p.asLong()),p);
                    }
                }
            }
            return placed;
        } finally {
            if (previous == null) CLIP.remove(); else CLIP.set(previous);
        }
    }
    private LunarOrePlacement() {}
}

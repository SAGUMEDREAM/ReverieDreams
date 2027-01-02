package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.Region;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.attribute.AmbientParticle;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;

import java.util.Locale;

public final class HeavenBiomes {
    private HeavenBiomes() {}

    public static ResourceKey<Biome> key(Region region) {
        return ResourceKey.create(Registries.BIOME, ReverieDreams.id("heaven/" + region.name().toLowerCase(Locale.ROOT)));
    }

    public static void bootstrap(BootstrapContext<Biome> context) {
        for (var region : Region.values()) {
            var colors = switch (region) {
                case THUNDERHEAD -> new Colors(0x70899A, 0x557C89, 0x405887, 0x72789E, 0x3D466F);
                case CLOUD_SEA -> new Colors(0x799886, 0x52867D, 0x508EAC, 0xA6BCCD, 0x89A9C9);
                case FLOWER_MEADOW -> new Colors(0x9DCA68, 0x78AC58, 0x4BAFB6, 0xE8F3F8, 0x80BAEF);
                case PEACH_GROVE -> new Colors(0xA7C66B, 0x82A958, 0x57AEB2, 0xF7E9EE, 0x94C3F1);
                case PEAKS -> new Colors(0x82B396, 0x649980, 0x538FB7, 0xD6E8FD, 0x71A6E4);
                case MIRROR_LAKE -> new Colors(0x8EC786, 0x66AA76, 0x46B4CB, 0xD3F2F3, 0x81BDF3);
                case FLOATING_ROCKS -> new Colors(0x91AF9C, 0x719790, 0x6487CC, 0xCEDEFA, 0x577ECD);
            };

            var mobs = new MobSpawnSettings.Builder();
            if (region == Region.FLOWER_MEADOW || region == Region.PEACH_GROVE) {
                mobs.addSpawn(MobCategory.CREATURE, 6, new MobSpawnSettings.SpawnerData(EntityType.RABBIT, 2, 3));
            } else if (region == Region.MIRROR_LAKE) {
                mobs.addSpawn(MobCategory.WATER_AMBIENT, 8, new MobSpawnSettings.SpawnerData(EntityType.SALMON, 2, 4));
            }
            var biome = new Biome.BiomeBuilder()
                    .hasPrecipitation(false).temperature(.65f).downfall(.4f)
                    .setAttribute(EnvironmentAttributes.WATER_FOG_COLOR, colors.water)
                    .setAttribute(EnvironmentAttributes.FOG_COLOR, colors.fog)
                    .setAttribute(EnvironmentAttributes.SKY_COLOR, colors.sky)
                    .specialEffects(new BiomeSpecialEffects.Builder().waterColor(colors.water)
                            .grassColorOverride(colors.grass).foliageColorOverride(colors.foliage).build())
                    .mobSpawnSettings(mobs.build())
                    .generationSettings(new BiomeGenerationSettings.Builder(context.lookup(Registries.PLACED_FEATURE),
                            context.lookup(Registries.CONFIGURED_CARVER)).build());
            // Fog clears across the biome boundary as the player climbs above the cloud deck.
            if (region == Region.THUNDERHEAD) {
                biome.setAttribute(EnvironmentAttributes.FOG_START_DISTANCE, 18f)
                        .setAttribute(EnvironmentAttributes.FOG_END_DISTANCE, 92f)
                        .setAttribute(EnvironmentAttributes.AMBIENT_PARTICLES,
                                AmbientParticle.of(ParticleTypes.ELECTRIC_SPARK, .00045f));
            } else if (region == Region.CLOUD_SEA) {
                biome.setAttribute(EnvironmentAttributes.FOG_START_DISTANCE, 6f)
                        .setAttribute(EnvironmentAttributes.FOG_END_DISTANCE, 54f)
                        .setAttribute(EnvironmentAttributes.AMBIENT_PARTICLES,
                                AmbientParticle.of(ParticleTypes.CLOUD, .001f));
            } else if (region == Region.PEACH_GROVE) {
                biome.setAttribute(EnvironmentAttributes.AMBIENT_PARTICLES,
                        AmbientParticle.of(ParticleTypes.CHERRY_LEAVES, .002f));
            } else if (region == Region.MIRROR_LAKE) {
                biome.setAttribute(EnvironmentAttributes.AMBIENT_PARTICLES,
                        AmbientParticle.of(ParticleTypes.FIREFLY, .001f));
            }
            context.register(key(region), biome.build());
        }
    }

    private record Colors(int grass, int foliage, int water, int fog, int sky) {}
}

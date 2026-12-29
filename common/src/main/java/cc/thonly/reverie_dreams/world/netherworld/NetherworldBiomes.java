package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.Region;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.attribute.AmbientParticle;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;

import java.util.Locale;

public final class NetherworldBiomes {
    private NetherworldBiomes() {}

    public static ResourceKey<Biome> key(Region region) {
        return ResourceKey.create(Registries.BIOME,
                ReverieDreams.id("netherworld/" + region.name().toLowerCase(Locale.ROOT)));
    }

    public static void bootstrap(BootstrapContext<Biome> context) {
        for (Region region : Region.values()) {
            var palette = switch (region) {
                case CHERRY -> new Palette(0x899D70, 0x78936C, 0x599FA5, 0xEDDCED, 0xADBCDF);
                case MIST -> new Palette(0x718D81, 0x548073, 0x508398, 0xD3D8E6, 0x9DABCE);
                case MEADOW -> new Palette(0xA0B375, 0x819961, 0x66A8A2, 0xE1E1E8, 0xA8C5DF);
                case MAPLE -> new Palette(0xA09F6A, 0xA29965, 0x618F89, 0xE9D9CF, 0xBEBCD7);
                case BUTTERFLY -> new Palette(0x799A85, 0x669679, 0x6688AB, 0xDDD3EF, 0xA89ECE);
                case LAKE -> new Palette(0x85A988, 0x6A9179, 0x4E9CAB, 0xC6E1E9, 0x9BBBD3);
                case GRAVES -> new Palette(0x808B72, 0x567567, 0x587E90, 0xCCC8DA, 0x969AB9);
                case BAMBOO -> new Palette(0x84A171, 0x73905A, 0x538B90, 0xC9E1DB, 0x9DBCCE);
            };
            var particle = switch (region) {
                case CHERRY -> ParticleTypes.CHERRY_LEAVES;
                case MAPLE -> ParticleTypes.PALE_OAK_LEAVES;
                case BUTTERFLY, LAKE -> ParticleTypes.FIREFLY;
                default -> ParticleTypes.WHITE_ASH;
            };
            context.register(key(region), new Biome.BiomeBuilder()
                    .hasPrecipitation(true).temperature(region == Region.MIST ? .24f : .62f).downfall(.55f)
                    .setAttribute(EnvironmentAttributes.WATER_FOG_COLOR, palette.water)
                    .setAttribute(EnvironmentAttributes.FOG_COLOR, palette.fog)
                    .setAttribute(EnvironmentAttributes.SKY_COLOR, palette.sky)
                    .setAttribute(EnvironmentAttributes.AMBIENT_PARTICLES, AmbientParticle.of(particle,
                            region == Region.BUTTERFLY ? .003f : .0007f))
                    .specialEffects(new BiomeSpecialEffects.Builder().waterColor(palette.water)
                            .grassColorOverride(palette.grass).foliageColorOverride(palette.foliage).build())
                    .mobSpawnSettings(new MobSpawnSettings.Builder().build())
                    .generationSettings(new BiomeGenerationSettings.Builder(context.lookup(Registries.PLACED_FEATURE),
                            context.lookup(Registries.CONFIGURED_CARVER)).build()).build());
        }
    }

    private record Palette(int grass, int foliage, int water, int fog, int sky) {}
}

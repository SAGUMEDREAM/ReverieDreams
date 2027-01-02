package cc.thonly.reverie_dreams.world.dimension;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapLoader;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.heaven.HeavenTerrain;
import cc.thonly.reverie_dreams.world.moon.MoonTerrain;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.biome.OverworldBiomes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.Musics;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TimelineTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.attribute.AmbientSounds;
import net.minecraft.world.attribute.BackgroundMusic;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.timeline.Timelines;

import java.util.Optional;

public class RDBuiltInDimensionTypes {
    public static final ResourceKey<DimensionType> DREAM_WORLD = getOrCreateRegistryKey("dream_world");
    public static final ResourceKey<DimensionType> THE_MOON = getOrCreateRegistryKey("the_moon");
    public static final ResourceKey<DimensionType> NETHERWORLD = getOrCreateRegistryKey("netherworld");
    public static final ResourceKey<DimensionType> HEAVEN = getOrCreateRegistryKey("heaven");
    public static final ResourceKey<DimensionType> GENSOKYO = getOrCreateRegistryKey("gensokyo");
    public static final ResourceKey<DimensionType> GENSOKYO_OVERWORLD = getOrCreateRegistryKey("gensokyo_overworld");

    public static void bootstrap(BootstrapContext<DimensionType> context) {
        HolderGetter<Timeline> timeLines = context.lookup(Registries.TIMELINE);
        HolderGetter<WorldClock> clocks = context.lookup(Registries.WORLD_CLOCK);
        context.register(DREAM_WORLD, new DimensionType(
                true,                       // hasFixedTime
                true,                                   // hasSkyLight
                false,                                  // hasCeiling
                false,                                  // hasEnderDragonFight
                1.0,                                    // coordinateScale
                0,                                      // minY
                256,                                    // height
                256,                                    // logicalHeight
                TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("minecraft", "infiniburn_overworld")), // infiniburn
                0.0f,                                   // ambientLight
                new DimensionType.MonsterSettings(      // monsterSettings
                        UniformInt.of(0, 7),        // monsterSpawnLightLevel (UniformIntProvider)
                        0                               // monsterSpawnBlockLightLimit
                ),
                DimensionType.Skybox.NONE,
                CardinalLighting.Type.DEFAULT,
                EnvironmentAttributeMap.builder()
                        .set(EnvironmentAttributes.FOG_COLOR, -4138753)
                        .set(EnvironmentAttributes.SKY_COLOR, OverworldBiomes.calculateSkyColor(0.8F))
                        .set(EnvironmentAttributes.CLOUD_COLOR, ARGB.white(0.8F))
                        .set(EnvironmentAttributes.CLOUD_HEIGHT, 192.33F)
                        .set(EnvironmentAttributes.BACKGROUND_MUSIC, BackgroundMusic.OVERWORLD)
                        .set(EnvironmentAttributes.AMBIENT_SOUNDS, AmbientSounds.LEGACY_CAVE_SETTINGS)
                        .set(EnvironmentAttributes.PIGLINS_ZOMBIFY, false)
                        .set(EnvironmentAttributes.CAN_START_RAID, true)
                        .set(EnvironmentAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, false)
                        .set(EnvironmentAttributes.BED_RULE, new BedRule(BedRule.Rule.ALWAYS, BedRule.Rule.NEVER, false, Optional.empty()))
                        .set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, true)
                        .build(),    // hasRaids,
                timeLines.getOrThrow(TimelineTags.IN_OVERWORLD),
                Optional.of(clocks.getOrThrow(WorldClocks.OVERWORLD))
        ));
        context.register(GENSOKYO, gensokyo(context,
                new BedRule(BedRule.Rule.ALWAYS, BedRule.Rule.NEVER, false, Optional.empty())));
        context.register(GENSOKYO_OVERWORLD, gensokyo(context, BedRule.CAN_SLEEP_WHEN_DARK));
        bootstrapMoon(context);
        context.register(HEAVEN, new DimensionType(
                false, true, false, false, 1.0, HeavenTerrain.MIN_Y, HeavenTerrain.HEIGHT, HeavenTerrain.HEIGHT,
                TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("infiniburn_overworld")),
                .14f, new DimensionType.MonsterSettings(UniformInt.of(0, 7), 0),
                DimensionType.Skybox.OVERWORLD, CardinalLighting.Type.DEFAULT,
                EnvironmentAttributeMap.builder()
                        .set(EnvironmentAttributes.SKY_COLOR, 0x83BFF2)
                        .set(EnvironmentAttributes.FOG_COLOR, 0xE1EEF8)
                        .set(EnvironmentAttributes.FOG_START_DISTANCE, 42f)
                        .set(EnvironmentAttributes.FOG_END_DISTANCE, 240f)
                        // Fancy clouds extend four blocks above this base. Keep them below the ascent.
                        .set(EnvironmentAttributes.CLOUD_HEIGHT, HeavenTerrain.LANDING - 6f)
                        .set(EnvironmentAttributes.CLOUD_COLOR, ARGB.white(.92f))
                        .set(EnvironmentAttributes.CAN_START_RAID, false)
                        .set(EnvironmentAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, false)
                        .set(EnvironmentAttributes.BED_RULE, new BedRule(BedRule.Rule.ALWAYS,
                                BedRule.Rule.NEVER, false, Optional.empty()))
                        .set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, false)
                        .build(),
                timeLines.getOrThrow(TimelineTags.IN_OVERWORLD),
                Optional.of(clocks.getOrThrow(WorldClocks.OVERWORLD))));
        context.register(NETHERWORLD, new DimensionType(
                false, true, false, false, 1.0, NetherworldTerrain.MIN_Y,
                NetherworldTerrain.HEIGHT, NetherworldTerrain.HEIGHT,
                TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("infiniburn_overworld")),
                .105f, new DimensionType.MonsterSettings(UniformInt.of(0, 7), 0),
                DimensionType.Skybox.OVERWORLD, CardinalLighting.Type.DEFAULT,
                EnvironmentAttributeMap.builder()
                        .set(EnvironmentAttributes.SKY_COLOR, 0xADBCDF)
                        .set(EnvironmentAttributes.FOG_COLOR, 0xEDDCED)
                        .set(EnvironmentAttributes.FOG_START_DISTANCE, 28f)
                        .set(EnvironmentAttributes.FOG_END_DISTANCE, 206f)
                        .set(EnvironmentAttributes.CLOUD_HEIGHT, 63f)
                        .set(EnvironmentAttributes.CLOUD_COLOR, ARGB.white(.72f))
                        .set(EnvironmentAttributes.CAN_START_RAID, false)
                        .set(EnvironmentAttributes.PIGLINS_ZOMBIFY, false)
                        .set(EnvironmentAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, false)
                        .set(EnvironmentAttributes.BED_RULE, new BedRule(BedRule.Rule.ALWAYS,
                                BedRule.Rule.NEVER, false, Optional.empty()))
                        .set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, false)
                        .build(),
                timeLines.getOrThrow(TimelineTags.IN_OVERWORLD),
                Optional.of(clocks.getOrThrow(WorldClocks.OVERWORLD))));
    }

    /** Moon definitions do not require the unrelated fixed-map terrain to be loaded. */
    public static void bootstrapMoon(BootstrapContext<DimensionType> context) {
        var timeLines = context.lookup(Registries.TIMELINE);
        var clocks = context.lookup(Registries.WORLD_CLOCK);
        context.register(THE_MOON, new DimensionType(
                true,     // hasFixedTime
                true,                 // hasSkyLight
                false,                // hasCeiling
                false,                // hasEnderDragonFight
                1.0,                  // coordinateScale
                MoonTerrain.MIN_Y,       // Extend only downwards; retain the old exclusive top of 224.
                MoonTerrain.HEIGHT,
                MoonTerrain.HEIGHT,
                TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("minecraft", "infiniburn_overworld")), // infiniburn
                0.25f,                 // ambientLight
                new DimensionType.MonsterSettings(
                        UniformInt.of(0, 10),        // monsterSpawnLightLevel
                        0                           // monsterSpawnBlockLightLimit
                ),
                DimensionType.Skybox.OVERWORLD,
                CardinalLighting.Type.DEFAULT,
                EnvironmentAttributeMap.builder()
                        .set(EnvironmentAttributes.FOG_COLOR, 0x181818)
                        .set(EnvironmentAttributes.SKY_LIGHT_COLOR, 0xFFFFFF)
                        .set(EnvironmentAttributes.SKY_COLOR, -16777216)
                        .set(EnvironmentAttributes.SKY_LIGHT_FACTOR, 0.5F)
                        .set(EnvironmentAttributes.WATER_FOG_COLOR, 0x66BFE8)
                        .set(EnvironmentAttributes.BACKGROUND_MUSIC, new BackgroundMusic(Musics.END))
                        .set(EnvironmentAttributes.AMBIENT_SOUNDS, AmbientSounds.LEGACY_CAVE_SETTINGS)
                        .set(EnvironmentAttributes.PIGLINS_ZOMBIFY, false)
                        .set(EnvironmentAttributes.CAN_START_RAID, true)
                        .set(EnvironmentAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, true)
                        .set(EnvironmentAttributes.BED_RULE, BedRule.CAN_SLEEP_WHEN_DARK)
                        .set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, true)
                        .set(EnvironmentAttributes.SKY_LIGHT_LEVEL, 15f)
                        .build(),
                // The overworld day track multiplies sky light by blue at night.
                // Keep lunar phases and schedules, but use the Moon's fixed neutral illumination.
                HolderSet.direct(timeLines.getOrThrow(Timelines.MOON),
                        timeLines.getOrThrow(Timelines.VILLAGER_SCHEDULE), timeLines.getOrThrow(Timelines.EARLY_GAME)),
                Optional.of(clocks.getOrThrow(WorldClocks.OVERWORLD))
        ));
    }

    private static DimensionType gensokyo(BootstrapContext<DimensionType> context, BedRule bedRule) {
        var gensokyoMap = GensokyoMapLoader.get(GensokyoChunkGenerator.DEFAULT_MAP);
        return new DimensionType(
                false,                                  // hasFixedTime: 保留昼夜
                true,                                   // hasSkyLight
                false,                                  // hasCeiling
                false,                                  // hasEnderDragonFight
                1.0,                                    // coordinateScale
                gensokyoMap.minY(),                      // minY
                gensokyoMap.worldHeight(),               // height
                gensokyoMap.worldHeight(),               // logicalHeight
                TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("minecraft", "infiniburn_overworld")),
                0.0f,                                   // ambientLight
                new DimensionType.MonsterSettings(
                        UniformInt.of(0, 7),
                        0
                ),
                DimensionType.Skybox.OVERWORLD,
                CardinalLighting.Type.DEFAULT,
                EnvironmentAttributeMap.builder()
                        .set(EnvironmentAttributes.FOG_COLOR, 0xC0D8FF)
                        .set(EnvironmentAttributes.SKY_COLOR, OverworldBiomes.calculateSkyColor(0.8F))
                        .set(EnvironmentAttributes.CLOUD_COLOR, ARGB.white(0.8F))
                        .set(EnvironmentAttributes.CLOUD_HEIGHT, gensokyoMap.seaLevel() + 476F)
                        .set(EnvironmentAttributes.BACKGROUND_MUSIC, BackgroundMusic.OVERWORLD)
                        .set(EnvironmentAttributes.AMBIENT_SOUNDS, AmbientSounds.LEGACY_CAVE_SETTINGS)
                        .set(EnvironmentAttributes.PIGLINS_ZOMBIFY, false)
                        .set(EnvironmentAttributes.CAN_START_RAID, false)
                        .set(EnvironmentAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, false)
                        .set(EnvironmentAttributes.BED_RULE, bedRule)
                        .set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, false)
                        .build(),
                context.lookup(Registries.TIMELINE).getOrThrow(TimelineTags.IN_OVERWORLD),
                Optional.of(context.lookup(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD))
        );
    }

    public static void init() {

    }

    public static ResourceKey<DimensionType> getOrCreateRegistryKey(String name) {
        return ResourceKey.create(Registries.DIMENSION_TYPE, Identifier.fromNamespaceAndPath(ReverieDreams.MOD_ID, name));
    }

}

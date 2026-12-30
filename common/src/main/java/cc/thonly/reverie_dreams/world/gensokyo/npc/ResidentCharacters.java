package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarCapital;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldChunkGenerator;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.TreeMap;

public final class ResidentCharacters {
    public static final Identifier CATALOG = ReverieDreams.id("gensokyo_characters/default.json");
    public static final Codec<Map<Identifier, ResidentCharacter>> CODEC = Codec.unboundedMap(Identifier.CODEC, ResidentCharacter.CODEC);
    private static Map<Identifier, ResidentCharacter> characters = Map.of();

    private ResidentCharacters() {}
    public static Map<Identifier, ResidentCharacter> all() { return characters; }
    public static ResidentCharacter get(Identifier id) { return id == null ? null : characters.get(id); }

    public static void reload(ResourceManager resources) {
        var replacement = new TreeMap<Identifier, ResidentCharacter>();
        var resource = resources.getResource(CATALOG);
        if (resource.isPresent()) try (var reader = resource.get().openAsReader()) {
            replacement.putAll(CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow());
        } catch (IOException | RuntimeException error) {
            throw new IllegalStateException("Invalid character stations " + CATALOG, error);
        }
        if (replacement.size() > 128) throw new IllegalArgumentException("Too many character stations");
        var roles = new HashSet<Identifier>();
        replacement.forEach((id, entry) -> {
            entry.role();
            if (ResidentDefinition.get(id) != null || !roles.add(entry.character().identifier()))
                throw new IllegalArgumentException("Duplicate resident identity " + id);
        });
        characters = java.util.Collections.unmodifiableMap(replacement);
    }

    static boolean belongsTo(ServerLevel level, ResidentCharacter character) {
        if (character.dimension().equals(RDBuiltinLevels.NETHERWORLD)) {
            return level.dimension().equals(RDBuiltinLevels.NETHERWORLD)
                    && level.getChunkSource().getGenerator() instanceof NetherworldChunkGenerator;
        }
        if (character.dimension().equals(RDBuiltinLevels.THE_MOON)) {
            return level.dimension().equals(RDBuiltinLevels.THE_MOON)
                    && level.getChunkSource().getGenerator() instanceof MoonChunkGenerator moon
                    && moon.lunarCoast() != null && moon.lunarCoast().layoutVersion() == 5;
        }
        return GensokyoWorlds.isGensokyo(level);
    }

    /** Each dimension uses template-local offsets. No lookup loads a distant building. */
    static void install(ServerLevel level) {
        var generator = level.getChunkSource().getGenerator();
        if (generator instanceof NetherworldChunkGenerator && level.dimension().equals(RDBuiltinLevels.NETHERWORLD)) {
            for (var entry : characters.entrySet()) {
                var value = entry.getValue();
                if (value.dimension().equals(RDBuiltinLevels.NETHERWORLD)
                        && value.anchor().equals(ReverieDreams.id("netherworld/hakugyokurou"))) {
                    install(level, entry.getKey(), value, NetherworldChunkGenerator.ESTATE_ORIGIN, Mirror.NONE, Rotation.NONE);
                }
            }
            return;
        }
        if (generator instanceof MoonChunkGenerator moon && level.dimension().equals(RDBuiltinLevels.THE_MOON)) {
            var coast = moon.lunarCoast();
            for (var entry : characters.entrySet()) {
                var value = entry.getValue();
                if (!value.dimension().equals(RDBuiltinLevels.THE_MOON)) continue;
                LunarCapital.landmark(coast, value.anchor()).ifPresent(site ->
                        install(level, entry.getKey(), value, site.origin(), Mirror.NONE, site.rotation()));
            }
            return;
        }
        if (!GensokyoWorlds.isGensokyo(level) || !(generator instanceof GensokyoChunkGenerator gensokyo)) return;
        var anchors = new HashMap<Identifier, GensokyoMapData.Anchor>();
        gensokyo.mapData().anchors().forEach(anchor -> anchors.put(anchor.id(), anchor));
        MuenzukaVisits.update(level, anchors);
        for (var entry : characters.entrySet()) {
            var value = entry.getValue();
            if (!value.dimension().equals(RDBuiltinLevels.GENSOKYO)) continue;
            if (ResidentStation.visiting(level, entry.getKey())) continue;
            var anchor = anchors.get(value.anchor());
            if (anchor == null || anchor.scale() != 1) continue;
            install(level, entry.getKey(), value, anchor.pos(), Mirror.valueOf(anchor.mirror()), Rotation.valueOf(anchor.rotation()));
        }
    }

    private static void install(ServerLevel level, Identifier id, ResidentCharacter value, BlockPos origin,
                                Mirror mirror, Rotation rotation) {
        if (ResidentStation.disabled(level, id)) return;
        BlockPos home = StructureTemplate.transform(value.offset(), mirror, rotation, BlockPos.ZERO).offset(origin);
        if (home.equals(ResidentStation.site(level, id)) || !loaded(level, home, value.walkRadius() + 1)) return;
        // Old saves may have bare terrain at a newly added landmark. Wait for its blocks
        // before moving a resident away from a working station.
        var anchor = value.anchor();
        if (anchor.getNamespace().equals(ReverieDreams.MOD_ID)
                && (anchor.getPath().startsWith("tengu_") || anchor.getPath().equals("lost_house"))
                && level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator) {
            var buildings = generator.prepareAuthoredStructures(level).getNow(null);
            if (buildings == null || !buildings.readyForAdventure(home, false)) return;
        }
        var extent = rotatedExtent(value, rotation);
        // Do not displace an existing character until her whole new walking area is usable.
        for (int x = -extent.getX(); x <= extent.getX(); x++)
            for (int z = -extent.getZ(); z <= extent.getZ(); z++)
                if (!safe(level, home.offset(x, 0, z))) return;
        ResidentStation.installCharacter(level, id, home);
    }

    /** Extents are authored in template axes and follow its mirror/rotation. */
    public static BlockPos extent(ServerLevel level, ResidentCharacter character) {
        var local = rotatedExtent(character, Rotation.NONE);
        if (local.getX() == local.getZ()) return local;
        var source = level.getChunkSource().getGenerator();
        if (source instanceof MoonChunkGenerator moon) {
            return LunarCapital.landmark(moon.lunarCoast(), character.anchor())
                    .map(site -> rotatedExtent(character, site.rotation())).orElse(local);
        }
        if (source instanceof GensokyoChunkGenerator generator) {
            for (var anchor : generator.mapData().anchors()) if (anchor.id().equals(character.anchor())) {
                return rotatedExtent(character, Rotation.valueOf(anchor.rotation()));
            }
        }
        return local;
    }

    static BlockPos rotatedExtent(ResidentCharacter character, Rotation rotation) {
        var local = character.walkExtents().orElseGet(() -> new BlockPos(character.walkRadius(), 0, character.walkRadius()));
        // Mirroring a symmetric rectangle never changes its half widths.
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> new BlockPos(local.getZ(), 0, local.getX());
            default -> local;
        };
    }

    public static boolean contains(ServerLevel level, ResidentCharacter character, BlockPos home, BlockPos position) {
        var extent = extent(level, character);
        return Math.abs((long)position.getX() - home.getX()) <= extent.getX()
                && Math.abs((long)position.getZ() - home.getZ()) <= extent.getZ()
                && Math.abs((long)position.getY() - home.getY()) <= 1;
    }

    static boolean loaded(ServerLevel level, BlockPos home, int radius) {
        for (int x = (home.getX() - radius) >> 4; x <= (home.getX() + radius) >> 4; x++)
            for (int z = (home.getZ() - radius) >> 4; z <= (home.getZ() + radius) >> 4; z++)
                if (level.getChunkSource().getChunkNow(x, z) == null || !level.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(x, z).pack())) return false;
        return true;
    }

    public static boolean safe(ServerLevel level, BlockPos feet) {
        if (level.isOutsideBuildHeight(feet) || level.isOutsideBuildHeight(feet.above(2)) || !level.getWorldBorder().isWithinBounds(feet)) return false;
        var floor = level.getBlockState(feet.below());
        if (!floor.isFaceSturdy(level, feet.below(), Direction.UP) || !floor.getFluidState().isEmpty()
                || floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CAMPFIRE) || floor.is(Blocks.SOUL_CAMPFIRE)) return false;
        for (int y = 0; y < 2; y++) {
            var state = level.getBlockState(feet.above(y));
            if (!state.getFluidState().isEmpty() || state.is(BlockTags.FIRE) || state.is(Blocks.CACTUS)
                    || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.WITHER_ROSE)) return false;
        }
        return level.noCollision(new AABB(feet.getX() + .19, feet.getY(), feet.getZ() + .19,
                feet.getX() + .81, feet.getY() + 1.96, feet.getZ() + .81));
    }
}

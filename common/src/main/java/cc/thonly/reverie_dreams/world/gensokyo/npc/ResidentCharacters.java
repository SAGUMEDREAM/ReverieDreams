package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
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

    /** Installs only near active players; never loads a distant building to populate it. */
    static void install(ServerLevel level) {
        if (!GensokyoWorlds.isGensokyo(level) || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)) return;
        var anchors = new java.util.HashMap<Identifier, cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData.Anchor>();
        generator.mapData().anchors().forEach(anchor -> anchors.put(anchor.id(), anchor));
        for (var entry : characters.entrySet()) {
            if (ResidentStation.disabled(level, entry.getKey())) continue;
            var value = entry.getValue();
            var anchor = anchors.get(value.anchor());
            if (anchor == null || anchor.scale() != 1) continue;
            var mirror = Mirror.valueOf(anchor.mirror());
            var rotation = Rotation.valueOf(anchor.rotation());
            BlockPos home = StructureTemplate.transform(value.offset(), mirror, rotation, BlockPos.ZERO).offset(anchor.pos());
            if (home.equals(ResidentStation.site(level, entry.getKey()))) continue;
            int radius = value.walkRadius();
            if (!loaded(level, home, radius + 1)) continue;
            var extent = extent(level, value);
            boolean safe = true;
            for (int x = -extent.getX(); x <= extent.getX() && safe; x++) for (int z = -extent.getZ(); z <= extent.getZ(); z++)
                if (!safe(level, home.offset(x, 0, z))) { safe = false; break; }
            // An obstructed/edited station stays absent; do not relocate it into an arbitrary room.
            if (safe) ResidentStation.installCharacter(level, entry.getKey(), home);
        }
    }

    /** Extents are authored in template axes and follow its mirror/rotation. */
    public static BlockPos extent(ServerLevel level, ResidentCharacter character) {
        var local = character.walkExtents().orElse(new BlockPos(character.walkRadius(), 0, character.walkRadius()));
        if (level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator) {
            for (var anchor : generator.mapData().anchors()) if (anchor.id().equals(character.anchor())) {
                var transformed = StructureTemplate.transform(local, Mirror.valueOf(anchor.mirror()), Rotation.valueOf(anchor.rotation()), BlockPos.ZERO);
                return new BlockPos(Math.abs(transformed.getX()), 0, Math.abs(transformed.getZ()));
            }
        }
        return local;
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

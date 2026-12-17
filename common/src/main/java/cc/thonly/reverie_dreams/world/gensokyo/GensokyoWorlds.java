package cc.thonly.reverie_dreams.world.gensokyo;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltInDimensionTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;

/** Resolves the same authored map in its standalone dimension or as the overworld. */
public final class GensokyoWorlds {
    private GensokyoWorlds() {}

    public static boolean isGensokyo(Level level) {
        return GensokyoFeature.isEnabled() && (level.dimension().equals(RDBuiltinLevels.GENSOKYO)
                || level.dimension().equals(Level.OVERWORLD)
                && level.dimensionTypeRegistration().is(RDBuiltInDimensionTypes.GENSOKYO_OVERWORLD));
    }

    public static boolean isOverworld(MinecraftServer server) {
        var stem = server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM).getValue(LevelStem.OVERWORLD);
        return stem != null && stem.generator() instanceof GensokyoChunkGenerator generator
                && generator.mapId().equals(GensokyoChunkGenerator.DEFAULT_MAP);
    }

    public static ResourceKey<Level> levelKey(MinecraftServer server) {
        return isOverworld(server) ? Level.OVERWORLD : RDBuiltinLevels.GENSOKYO;
    }

    public static ServerLevel getLevel(MinecraftServer server) {
        return server.getLevel(levelKey(server));
    }

    public static ServerLevel getLevel(MinecraftServer server, ResourceKey<Level> configured) {
        return configured.equals(RDBuiltinLevels.GENSOKYO) ? getLevel(server) : server.getLevel(configured);
    }

    /** Existing authored region/task IDs continue to name the map, regardless of its storage dimension. */
    public static boolean matchesDimension(MinecraftServer server, Identifier configured, Identifier actual) {
        return configured.equals(actual) || server != null && configured.equals(RDBuiltinLevels.GENSOKYO.identifier())
                && actual.equals(levelKey(server).identifier());
    }
}

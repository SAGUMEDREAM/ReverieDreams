package cc.thonly.reverie_dreams.world.gensokyo.tree;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeShape.Settings;
import cc.thonly.reverie_dreams.world.gensokyo.understory.GensokyoUnderstoryDistribution;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.util.Random;
import java.util.function.Predicate;

/** Local growth conditions for natural stands. The configured pool still selects the species. */
final class GensokyoForestGrowth {
    private static final Identifier FOREST = GensokyoForestType.FOREST.biomeId();
    private static final Identifier MAGIC = GensokyoForestType.MAGIC_FOREST.biomeId();
    private static final Identifier MAPLE = GensokyoForestType.MAPLE_FOREST.biomeId();

    static Settings select(GensokyoMapData map, BlockPos origin, Settings base, long worldSeed, long treeSeed) {
        int x = origin.getX(), z = origin.getZ();
        if (!map.contains(x, z) || map.heightAt(x, z) != origin.getY() - 1)
            return base;
        int biome = map.biomeIndexAt(x, z);
        Identifier id = map.biomePalette().get(biome);
        if (!FOREST.equals(id) && !MAGIC.equals(id) && !MAPLE.equals(id))
            return base;

        // Keep the existing skyline by paths, open water, cliffs and the edge of each forest.
        // Read the immutable map, never a neighbouring chunk's partially generated canopy.
        for (int dx = -8; dx <= 8; dx += 4) {
            for (int dz = -8; dz <= 8; dz += 4) {
                int px = x + dx, pz = z + dz;
                if (map.biomeIndexAt(px, pz) != biome || map.roads().pavementY(px, pz) != Short.MIN_VALUE
                        || !map.surfaceStateAt(px, pz).getFluidState().isEmpty()
                        || Math.abs(map.heightAt(px, pz) - origin.getY() + 1) > 6)
                    return base;
            }
        }

        // Share the understory's 48/17-block patches, with individual variation inside each stand.
        double habitat = GensokyoUnderstoryDistribution.habitat(worldSeed, x, z);
        double roll = new Random(treeSeed ^ 0x54616c6cL).nextDouble();
        return grow(id, base, habitat, roll);
    }

    static boolean clearOfBuildings(BlockPos origin, Predicate<BlockPos> reserved) {
        // Screen the approach as well as the actual tree. Each voxel still goes through ensureCanWrite.
        for (int dx = -8; dx <= 8; dx += 8)
            for (int dz = -8; dz <= 8; dz += 8)
                if (reserved.test(origin.offset(dx, 0, dz)) || reserved.test(origin.offset(dx, 5, dz)))
                    return false;
        return true;
    }

    static Settings grow(Identifier biome, Settings base, double habitat, double roll) {
        double vigor = Math.clamp(2 * habitat - 0.5, 0, 1);
        if (FOREST.equals(biome)) {
            if (base.equals(GensokyoTreeProfile.UNDERSTORY_OAK.settings()))
                return resize(base, 8, 12, 1, 2);
            if (base.equals(GensokyoTreeProfile.FOREST_BIRCH.settings()))
                return roll < 0.5 * vigor ? resize(base, 22, 25, 1, 3) : resize(base, 16, 21, 1, 3);
            if (base.equals(GensokyoTreeProfile.FOREST_OAK.settings())) {
                // Out of all candidates, about 5% ancient and 25% tall (including birches).
                if (roll < 0.154 * vigor)
                    return resize(base, 28, 32, 2, 5);
                if (roll < 0.16 + 0.61 * vigor)
                    return resize(base, 22, 27, 1, 4);
                return resize(base, 15, 21, 1, 3);
            }
        } else if (MAGIC.equals(biome)) {
            if (base.equals(GensokyoTreeProfile.MAGIC_DARK_OAK.settings()))
                return roll < 0.65 * vigor ? resize(base, 34, 40, 2, 6) : resize(base, 26, 32, 2, 5);
            if (base.equals(GensokyoTreeProfile.MAGIC_OAK.settings()))
                return roll < vigor ? resize(base, 25, 32, 2, 5) : resize(base, 22, 27, 2, 4);
        } else if (MAPLE.equals(biome) && base.species().isMaple() && base.minHeight() >= 12
                && GensokyoForestType.MAPLE_FOREST.mix().stream().anyMatch(m -> m.profile().settings().equals(base))) {
            // Keep both original and autumn silhouettes, including the smaller maples below them.
            if (base.trunkWidth() == 2)
                return base.minHeight() >= 26 ? resize(base, 30, 36, 2, 6) : resize(base, 21, 28, 2, 5);
            return roll < vigor ? resize(base, 20, 27, 1, base.crownRadius())
                    : resize(base, 16, 22, 1, base.crownRadius());
        }
        return base;
    }

    private static Settings resize(Settings base, int min, int max, int width, int radius) {
        return new Settings(base.species(), min, max, width, radius, base.crownStyle());
    }

    private GensokyoForestGrowth() {}
}

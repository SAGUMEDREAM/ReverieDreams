package cc.thonly.reverie_dreams.world.moon.field;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

/** Earlier groups reserve their potential footprints first. Never request neighbouring chunks in worldgen. */
public enum LunarSpread {
    // This is also the historical survey grid used to reserve the capital. Keep it stable.
    STATIONS("moon_structures", 50, 40, 123456789, 24),
    COMPLEXES("lunar_complexes", 76, 40, 34192770, 32),
    SANCTUARIES("lunar_sanctuaries", 104, 60, 34192771, 24),
    BASINS("lunar_basins", 16, 9, 34192772, 24),
    WAYPOINTS("lunar_waypoints", 26, 12, 34192773, 16),
    REMNANTS("lunar_remnants", 13, 5, 34192774, 9);

    public int apron() { return this == BASINS ? 25 : 12; }
    public final ResourceKey<StructureSet> key;
    public final RandomSpreadStructurePlacement placement;
    private final int radius;

    LunarSpread(String path, int spacing, int separation, int salt, int radius) {
        this.key = ResourceKey.create(Registries.STRUCTURE_SET, ReverieDreams.id(path));
        this.placement = new RandomSpreadStructurePlacement(spacing, separation, RandomSpreadType.LINEAR, salt);
        this.radius = radius;
    }

    public boolean reserved(RegistryAccess access, long seed, ChunkPos pos) {
        var sets = access.lookupOrThrow(Registries.STRUCTURE_SET);
        for (var group : values()) {
            if (group == this) break;
            var other = sets.get(group.key);
            if (other.isEmpty() || !(other.get().value().placement() instanceof RandomSpreadStructurePlacement grid)) continue;
            int reach = (radius + group.radius + apron() + group.apron()) / 16;
            if (overlaps(grid, seed, pos, reach)) return true;
        }
        return false;
    }

    static boolean overlaps(RandomSpreadStructurePlacement grid, long seed, ChunkPos pos, int reach) {
        int step = grid.spacing();
        for (int x = Math.floorDiv(pos.x() - reach, step); x <= Math.floorDiv(pos.x() + reach, step); x++)
            for (int z = Math.floorDiv(pos.z() - reach, step); z <= Math.floorDiv(pos.z() + reach, step); z++) {
                ChunkPos candidate = grid.getPotentialStructureChunk(seed, x * step, z * step);
                if (Math.abs(candidate.x() - pos.x()) <= reach && Math.abs(candidate.z() - pos.z()) <= reach) return true;
            }
        return false;
    }
}

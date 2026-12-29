package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.world.dream.DreamArchipelagoLayout.Module;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;

import java.util.Comparator;
import java.util.Optional;

/** Resolve the same seeded and rotated modules used by terrain generation, without loading chunks. */
public final class DreamLandmarks {
    private static final int SPACING = DreamArchipelagoLayout.CLUSTER_SPACING;

    private DreamLandmarks() {}

    static int cell(int coordinate) {
        return Math.floorDiv(coordinate + SPACING / 2, SPACING);
    }

    public static Optional<Module> at(long seed, BlockPos pos) {
        return DreamArchipelagoLayout.modules(seed, cell(pos.getX()), cell(pos.getZ())).stream()
                .filter(m -> Math.abs(m.origin().getY() - pos.getY()) <= 16
                        && Math.abs(m.origin().getX() - pos.getX()) <= 32
                        && Math.abs(m.origin().getZ() - pos.getZ()) <= 32)
                .min(Comparator.comparingDouble(m -> m.origin().distSqr(pos)));
    }

    /** The station and its first sanctuary share a consistent destination.
     *  The first sanctuary can occupy the reef slot. A normal non-starter cell always
     *  contains a reef in its first three slots. Limit a lookup to two full layouts. */
    public static BlockPos reef(long seed, BlockPos from) {
        int x = cell(from.getX()), z = cell(from.getZ());
        if (!DreamNightmareRegions.cell(seed, x, z)) {
            var local = reefIn(seed, x, z);
            if (local.isPresent()) return local.get();
        }
        for (int offset : new int[]{-1, 1, -2, 2}) {
            int next = z + offset;
            if (x == 0 && next == 0 || DreamNightmareRegions.cell(seed, x, next)) continue;
            return reefIn(seed, x, next).orElseThrow();
        }
        throw new IllegalStateException("No ordinary dream reef near " + from);
    }

    private static Optional<BlockPos> reefIn(long seed, int x, int z) {
        return DreamArchipelagoLayout.modules(seed, x, z).stream()
                .filter(m -> m.scene().id().equals("crystal_reef_memory"))
                .map(Module::landing)
                .min(Comparator.comparingDouble(p -> p.distSqr(new BlockPos(x * SPACING, 128, z * SPACING))));
    }

    /** Scene offsets are expressed before rotation, including for the fixed islands. */
    public static Rotation rotation(Module module) {
        Direction entrance = switch (module.scene().id()) {
            case "bamboo_memory" -> Direction.EAST;
            case "tea_garden_memory" -> Direction.NORTH;
            case "huaian_station" -> null;
            default -> Direction.WEST;
        };
        if (entrance != null) {
            for (Rotation r : Rotation.values()) {
                if (module.scene().exits().containsKey(r.rotate(entrance))) return r;
            }
        }
        return Rotation.NONE;
    }
}

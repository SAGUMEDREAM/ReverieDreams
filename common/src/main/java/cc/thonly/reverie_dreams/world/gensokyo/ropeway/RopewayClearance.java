package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.RopewayWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.phys.Vec3;

/** Keep whole trees clear of moving cabins. Do not remove the canopy in the valley below. */
public final class RopewayClearance {
    private RopewayClearance() {}

    public static boolean reserves(WorldGenLevel level, BlockPos pos) {
        if (pos.getX() < 5567 || pos.getX() > 6790 || pos.getZ() < 4800 || pos.getZ() > 5170
                || pos.getY() < 650 || pos.getY() > 860) return false;
        return level instanceof WorldGenRegion region
                && region.getLevel().getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator
                && GensokyoChunkGenerator.DEFAULT_MAP.equals(generator.mapId())
                && (RopewayWorks.reserves(pos) || corridor(pos));
    }

    static boolean corridor(BlockPos pos) {
        int x = pos.getX() - Envelope.X;
        int z = pos.getZ() - Envelope.Z;
        if (x < 0 || x >= Envelope.WIDTH || z < 0 || z >= Envelope.DEPTH) return false;
        int index = x * Envelope.DEPTH + z;
        return Envelope.top[index] != 0 && pos.getY() >= Envelope.bottom[index] && pos.getY() <= Envelope.top[index];
    }

    // Lazy immutable height bands. No curve sampling, chunk access or object churn per tree voxel.
    private static final class Envelope {
        static final int X = 5606, Z = 4840, WIDTH = 804, DEPTH = 270;
        static final short[] bottom = new short[WIDTH * DEPTH];
        static final short[] top = new short[WIDTH * DEPTH];

        static {
            for (int lane = 0; lane < 2; lane++) {
                RopewayPath path = RopewayPath.of(lane);
                int steps = (int) Math.ceil(path.length() * 2);
                for (int i = 0; i <= steps; i++) reserve(path.floor(path.length() * i / steps));
            }
        }

        private static void reserve(Vec3 floor) {
            int x = (int) floor.x - X, z = (int) floor.z - Z;
            for (int column = x - 3; column <= x + 3; column++) {
                for (int row = z - 3; row <= z + 3; row++) {
                    int index = column * DEPTH + row;
                    int low = (int) floor.y - 1;
                    if (bottom[index] == 0 || bottom[index] > low) bottom[index] = (short) low;
                    top[index] = (short) Math.max(top[index], (int) floor.y + 6);
                }
            }
        }
    }
}

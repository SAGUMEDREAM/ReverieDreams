package cc.thonly.reverie_dreams.client.renderer;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoBoundaryCollision.Bounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Local effects only. All distances use the same four planes as entity collision. */
final class BoundaryVeil {
    static final int RANGE = 48;
    static final int PULSE_TICKS = 48;
    private boolean touching;
    private long started;
    private Vec3 origin;

    static double clearance(Bounds b, AABB box) {
        return Math.min(Math.min(box.minX - b.x(), b.x() + b.width() - box.maxX),
                Math.min(box.minZ - b.z(), b.z() + b.depth() - box.maxZ));
    }

    // The sign points outwards, the magnitude is the distance to the nearer plane.
    static double edge(double coordinate, double min, double size) {
        return coordinate < min + size * .5 ? min - coordinate : min + size - coordinate;
    }

    boolean update(double clearance, Vec3 eye, long tick) {
        if (origin != null && (tick < started || eye.distanceToSqr(origin) > 144)) reset();
        if (clearance > .5) touching = false;
        if (touching || clearance > .025) return false;
        touching = true;
        if (origin != null && tick - started < 12) return false;
        started = tick;
        origin = eye;
        return true;
    }

    Vec3 center(Vec3 eye, long tick) {
        return origin != null && tick - started < PULSE_TICKS ? origin : eye;
    }

    float age(long tick, float partial) {
        return origin == null || tick - started >= PULSE_TICKS ? -1 : (tick - started + partial) / 20f;
    }

    void reset() {
        touching = false;
        origin = null;
    }

    enum Region {
        HIGAN(0xff968b, ParticleTypes.CHERRY_LEAVES),
        RIVER(0x95eae5, ParticleTypes.END_ROD),
        GRAVEL(0xd5d9ff, ParticleTypes.SOUL_FIRE_FLAME),
        MAGIC(0xd8a0ff, ParticleTypes.WITCH),
        MEADOW(0xffdb84, ParticleTypes.WAX_ON),
        FROST(0xbdeaff, ParticleTypes.SNOWFLAKE),
        FOREST(0x9ce2be, ParticleTypes.SPORE_BLOSSOM_AIR),
        SHRINE(0xffabb5, ParticleTypes.CHERRY_LEAVES);

        final int tint;
        final SimpleParticleType particle;

        Region(int tint, SimpleParticleType particle) {
            this.tint = tint;
            this.particle = particle;
        }

        // Map61's named shores share vanilla biome IDs. Use their authored edge spans first.
        static Region at(double x, double z, String biome) {
            if (x < 2473 && z < 6326) return HIGAN;
            if (z < RANGE && x >= 3263 && x <= 4503) return GRAVEL;
            if ((z < RANGE && x < 3263) || (x < RANGE && z < 7285) || biome.contains("river")) return RIVER;
            if (biome.contains("magic_forest")) return MAGIC;
            if (biome.contains("meadow") || (x > 9480 && z > 9240)) return MEADOW;
            if (biome.contains("snow") || biome.contains("taiga") || biome.contains("frozen") || biome.equals("grove"))
                return FROST;
            if (biome.contains("forest") || biome.contains("bamboo") || biome.contains("jungle")) return FOREST;
            return SHRINE;
        }
    }
}

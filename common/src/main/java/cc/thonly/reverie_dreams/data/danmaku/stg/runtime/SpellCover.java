package cc.thonly.reverie_dreams.data.danmaku.stg.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Terrain between a spell source and a remote muzzle or beam tip. Fluids are transparent. */
public final class SpellCover {
    private SpellCover() {}

    public static Vec3 muzzle(ServerLevel world, Vec3 origin, Vec3 desired) {
        if (origin.distanceToSqr(desired) < 1e-8) return origin;
        double distance = clearDistance(world, origin, desired);
        if (distance >= origin.distanceTo(desired)) return desired;
        return origin.add(desired.subtract(origin).normalize().scale(Math.max(0, distance - .2)));
    }

    public static double clearDistance(ServerLevel world, Vec3 origin, Vec3 end) {
        // A remote cast must never load a chunk to inspect cover.
        if (!world.hasChunksAt(BlockPos.containing(origin), BlockPos.containing(end))) return 0;
        var hit = world.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, CollisionContext.empty()));
        return origin.distanceTo(hit.getType() == HitResult.Type.MISS ? end : hit.getLocation());
    }
}

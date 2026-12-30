package cc.thonly.reverie_dreams.data.danmaku.stg;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuType;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotion;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.entity.misc.DanmakuLaserEntity;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/** Map Common's fire requests to the actual displays tracked by Paper's collision service. */
public final class DanmakuSpawner {
    private DanmakuSpawner() {}

    public static @Nullable BaseDanmakuEntity spawn(ServerLevel world, @Nullable Entity owner, Vec3 position,
                                                     float pitch, float yaw, DanmakuBulletSpec spec, float speedScale) {
        if (!world.isPositionEntityTicking(BlockPos.containing(position))) return null;
        var service = DanmakuModule.service();
        var type = service.spellType(spec.type());
        if (type == null) type = Objects.requireNonNull(service.spellType(ReverieDreams.id("amulet")));

        int color = spec.color();
        if (color < 0 && spec.randomColor()) {
            var random = ThreadLocalRandom.current();
            color = random.nextInt(128, 256) << 16 | random.nextInt(128, 256) << 8 | random.nextInt(128, 256);
        }
        float speed = (spec.speed() > 0 ? spec.speed() : type.actualSpeed()) * speedScale;
        var properties = type.properties(speed, spec.scale(), spec.damage());
        var motion = spec.motion().withVelocity(DanmakuMath.direction(pitch, yaw).scale(speed)).withOrigin(position);
        var shot = new BaseDanmakuEntity(world, owner, position, type, color, properties, motion);
        if (!world.addFreshEntity(shot) || shot.isRemoved()) return null;
        try {
            service.trackSpell(shot, spec.interceptable() && !type.unlisted(), spec.lifetime());
            return shot;
        } catch (RuntimeException e) {
            shot.discard();
            throw e;
        }
    }

    public static @Nullable BaseDanmakuEntity spawn(ServerLevel world, @Nullable Entity owner, Vec3 position,
                                                     float pitch, float yaw, @Nullable Identifier id, int color,
                                                     float scale, float speed, int lifetime) {
        var child = new DanmakuBulletSpec(id == null ? ReverieDreams.id("amulet") : id,
                color, false, speed, scale, 0, lifetime, DanmakuMotion.STRAIGHT, false);
        return spawn(world, owner, position, pitch, yaw, child, 1);
    }

    public static @Nullable DanmakuLaserEntity spawnBeam(ServerLevel world, @Nullable Entity owner, Vec3 start,
                                                        DanmakuLaser cue, DanmakuType type) {
        if (!world.isPositionEntityTicking(BlockPos.containing(start))) return null;
        var beam = new DanmakuLaserEntity(world, owner, start, cue, type);
        return world.addFreshEntity(beam) && !beam.isRemoved() ? beam : null;
    }

    public static @Nullable DanmakuLaserEntity spawnMovingBeam(ServerLevel world, @Nullable Entity owner, Vec3 start,
                                                              Vec3 direction, MovingLaserSpec spec) {
        if (!world.isPositionEntityTicking(BlockPos.containing(start))) return null;
        var beam = new DanmakuLaserEntity(world, owner, start, direction, spec);
        return world.addFreshEntity(beam) && !beam.isRemoved() ? beam : null;
    }
}

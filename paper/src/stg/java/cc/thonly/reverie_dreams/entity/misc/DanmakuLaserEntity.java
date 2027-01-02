package cc.thonly.reverie_dreams.entity.misc;

import cc.thonly.reverie_dreams.api.entity.type.FriendlyFaction;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuType;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuLaser;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuMath;
import cc.thonly.reverie_dreams.data.danmaku.stg.LaserVolume;
import cc.thonly.reverie_dreams.data.danmaku.stg.MovingLaserSpec;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotionState;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.SpellCover;
import cc.thonly.reverie_dreams.registry.content.RDDamageTypes;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.entity.ItemDisplay.ItemDisplayTransform;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative finite beams. The display is centred on the segment, the entity stays at its tail. */
public final class DanmakuLaserEntity extends SpellDisplay {
    private final @Nullable Entity owner;
    private final @Nullable MovingLaserSpec moving;
    private final DanmakuLaser cue;
    private final DanmakuType type;
    private final Map<UUID, Long> nextHit = new HashMap<>();
    private final Particle.DustOptions tint;
    private Vec3 castOffset = Vec3.ZERO;
    private Vec3 sweepAxis;
    private Vec3 sweepStart;
    private float pitch, yaw, length;
    private boolean active;

    public DanmakuLaserEntity(ServerLevel world, @Nullable Entity owner, Vec3 start, DanmakuLaser cue, DanmakuType type) {
        this(world, owner, start, cue, type, null);
    }

    public DanmakuLaserEntity(ServerLevel world, @Nullable Entity owner, Vec3 start, Vec3 direction, MovingLaserSpec spec) {
        this(world, owner, start, movingCue(direction, spec), DanmakuTypes.SHORT_LASER, spec);
    }

    private static DanmakuLaser movingCue(Vec3 direction, MovingLaserSpec spec) {
        var angles = DanmakuMath.pitchYaw(Vec3.ZERO, direction);
        return new DanmakuLaser(0, angles[0], angles[1], spec.initialLength(), spec.width(), 0, spec.duration(),
                0, spec.color());
    }

    private DanmakuLaserEntity(ServerLevel world, @Nullable Entity owner, Vec3 start,
                               DanmakuLaser cue, DanmakuType type, @Nullable MovingLaserSpec moving) {
        super(world, start);
        this.owner = owner;
        this.cue = cue;
        this.type = type;
        this.moving = moving;
        this.pitch = cue.pitch();
        this.yaw = cue.yaw();
        this.length = cue.length();
        this.active = moving != null;
        int color = cue.color() < 0 ? 0x7DDFFF : cue.color();
        tint = new Particle.DustOptions(Color.fromRGB(color), .65f);
        setItemStack(type.display(color));
        display().setItemDisplayTransform(ItemDisplayTransform.NONE);
        render();
    }

    @Override public void setSpellRuntime(DanmakuPatternRuntime runtime) {
        super.setSpellRuntime(runtime);
        if (runtime.usesSpellFormation()) {
            clip((ServerLevel) level());
            render();
        }
    }

    public void setCastOffset(Vec3 offset) { castOffset = offset; }
    public void setSpellSweepAxis(Vec3 axis) { sweepAxis = axis; sweepStart = beamDirection(); }
    public Vec3 beamDirection() { return DanmakuMath.direction(pitch, yaw); }
    public Vec3 beamEnd() { return position().add(beamDirection().scale(length)); }
    public float getBeamLength() { return length; }
    public boolean isActive() { return active; }
    public boolean isMoving() { return moving != null; }

    @Override public void tick() {
        super.tick();
        var world = (ServerLevel) level();
        var runtime = spellRuntime;
        boolean spell = runtime != null && runtime.usesSpellFormation();
        Entity caster = owner;
        if (runtime != null) {
            if (!runtime.refreshOrigin() || runtime.isDone()) {
                discard();
                return;
            }
            if (!spell && moving == null) {
                Vec3 at = runtime.getOrigin().add(castOffset);
                if (!world.isPositionEntityTicking(BlockPos.containing(at))) {
                    discard();
                    return;
                }
                setPos(at);
            }
            caster = runtime.getCaster();
        } else if ((moving == null && owner == null) || (owner != null && !owner.isAlive())) {
            discard();
            return;
        }

        if (tickCount < cue.warnTicks()) {
            if (spell) clip(world);
            render();
            if (tickCount % 4 == 0) {
                var end = beamEnd();
                world.sendParticles(ParticleTypes.END_ROD, end.x, end.y, end.z, 1, .1, .1, .1, .01);
            }
            return;
        }
        if (tickCount >= cue.warnTicks() + cue.activeTicks()) {
            discard();
            return;
        }
        if (active && cue.sweepPerTick() != 0) sweep();
        active = true;
        if (moving == null) {
            boolean open = !spell || clip(world);
            render();
            if (open) hit(world, caster, position(), length);
        } else {
            advance(world, caster, spell, moving);
        }
    }

    private void sweep() {
        float turn = DanmakuLaser.sweepOffset(cue.sweepPerTick(), cue.sweepHalfAngle(), tickCount - cue.warnTicks());
        if (sweepAxis == null) {
            yaw = cue.yaw() + turn;
        } else {
            var direction = DanmakuMotionState.rotate(sweepStart, sweepAxis, -turn);
            var angles = DanmakuMath.pitchYaw(Vec3.ZERO, direction);
            pitch = angles[0];
            yaw = angles[1];
        }
    }

    private boolean clip(ServerLevel world) {
        float clear = (float) SpellCover.clearDistance(world, position(), position().add(beamDirection().scale(cue.length())));
        length = Math.max(.1f, clear);
        return clear >= .1f;
    }

    private void advance(ServerLevel world, @Nullable Entity caster, boolean spell, MovingLaserSpec spec) {
        var start = position();
        var direction = beamDirection();
        float nextLength = spec.nextLength(length);
        float advance = spec.tailAdvance(length, nextLength);
        float swept = nextLength + advance;
        if (spell) {
            double clear = SpellCover.clearDistance(world, start, start.add(direction.scale(swept)));
            if (clear + 1e-5 < swept) {
                if (clear > .1) hit(world, caster, start, (float) clear);
                discard();
                return;
            }
        }
        var next = start.add(direction.scale(advance));
        if (!world.isPositionEntityTicking(BlockPos.containing(next))) {
            discard();
            return;
        }
        setPos(next);
        length = nextLength;
        render();
        hit(world, caster, start, swept);
    }

    private void hit(ServerLevel world, @Nullable Entity caster, Vec3 start, float distance) {
        var volume = new LaserVolume(start, pitch, yaw, distance, cue.width());
        long now = world.getGameTime();
        if (tickCount % 100 == 0) nextHit.values().removeIf(deadline -> deadline <= now);
        var source = RDDamageTypes.create(registryAccess(), RDDamageTypes.DANMAKU_GENERIC, this, caster);
        for (var target : world.getEntitiesOfClass(LivingEntity.class, volume.bounds())) {
            if (!target.isAlive() || target == caster || target.isSpectator()
                    || nextHit.getOrDefault(target.getUUID(), 0L) > now
                    || FriendlyFaction.isFriendLy(target, caster) && !FriendlyFaction.isDirectTarget(caster, target)
                    || !volume.intersects(DanmakuCombat.hitbox(target))) continue;
            nextHit.put(target.getUUID(), now + 10);
            target.hurtServer(world, source, type.type().damage());
        }
    }

    private void render() {
        var middle = beamDirection().scale(length * .5);
        var rotation = new Quaternionf().rotateY((float) Math.toRadians(-yaw)).rotateX((float) Math.toRadians(pitch));
        float width = active ? cue.width() : Math.min(.06f, cue.width());
        Vector3f scale;
        if (moving == null) {
            // The source Blockbench laser spans 6 pixels across and 16 along local Y.
            rotation.rotateX((float) Math.PI / 2);
            scale = new Vector3f(width * 16 / 6, length, width * 16 / 6);
        } else {
            // The travelling sprite spans local X. Its visible overlay fills 8 of 32 rows.
            rotation.rotateY(-(float) Math.PI / 2);
            scale = new Vector3f(length, 4 * width, 16 * width);
        }
        display().setTransformation(new Transformation(middle.toVector3f(), rotation, scale, new Quaternionf()));
        if (tickCount > 0 && moving == null && tickCount % 3 == 0) {
            var point = position().add(beamDirection().scale(length * ((tickCount / 3) % 8) / 8));
            display().getWorld().spawnParticle(Particle.DUST, point.x, point.y, point.z, 1, 0, 0, 0, 0, tint);
        }
    }
}

package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.stg.OrientedBoxVolume;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Telegraph and damage share coordinates. Never scan the world for potential victims. */
final class BossSkillField {
    private record Contact(UUID player, int pulse) {}
    private final Set<Contact> contacts = new HashSet<>();
    final ArenaOpponent boss;
    final BossFlight flight;
    final ServerLevel level;
    final BossPlan plan;
    final DustParticleOptions tint;
    final Vec3 origin, forward, right;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    BossSkillField(BossPlan plan, ArenaOpponent boss, BossFlight flight, Vec3 target) {
        this.boss = boss;
        this.flight = flight;
        this.level = (ServerLevel) boss.level();
        this.plan = plan;
        this.tint = new DustParticleOptions(plan.entry().color(), .85f);
        origin = boss.getBoundingBox().getCenter();
        Vec3 delta = target.subtract(origin).multiply(1, 0, 1);
        forward = delta.lengthSqr() < .001 ? flight.forward : delta.normalize();
        right = UP.cross(forward);
    }

    void dot(ParticleOptions particle, Vec3 point) {
        if (flight.contains(point)) level.sendParticles(particle, point.x, point.y, point.z, 1, 0, 0, 0, 0);
    }

    void line(Vec3 a, Vec3 b, ParticleOptions particle) {
        int count = Math.clamp((int) Math.ceil(a.distanceTo(b) * 1.6), 2, 22);
        for (int i = 0; i <= count; i++) dot(particle, a.lerp(b, (double) i / count));
    }

    void ring(Vec3 center, double radius, ParticleOptions particle) {
        int count = radius > 1 ? 16 : 8;
        for (int i = 0; i < count; i++)
            dot(particle, center.add(right.yRot((float) (i * 2 * Math.PI / count)).scale(radius)));
    }

    Vec3 clip(Vec3 from, Vec3 end) {
        var hit = level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation().lerp(from, .01);
    }

    boolean eligible(ServerPlayer p) {
        return p.level() == level && p.isAlive() && !p.isRemoved() && !p.isCreative()
                && !p.isSpectator() && !p.getAbilities().invulnerable && flight.contains(p.position());
    }

    boolean clear(Vec3 from, Vec3 to) {
        return clip(from, to).distanceToSqr(to) < 1e-6;
    }

    private boolean damage(ServerPlayer p, Vec3 from, int pulse, float base) {
        if (!eligible(p) || !clear(from, p.getBoundingBox().getCenter())
                || !contacts.add(new Contact(p.getUUID(), pulse))) return false;
        float amount = plan.stage() ? BossTuning.forTier(plan.difficulty()).damage(base)
                : base * (.7f + plan.difficulty().ordinal() * .13f);
        if (!p.hurtServer(level, boss.damageSources().mobAttack(boss), amount)) return false;
        DuelSound.CRACK.play(boss);
        return true;
    }

    void disk(List<ServerPlayer> fighters, Vec3 center, double radius, int pulse, float amount, boolean repel) {
        if (!flight.open(center)) return;
        for (var p : fighters) {
            var body = p.getBoundingBox();
            if (body.maxY < center.y - .55 || body.minY > center.y + .55) continue;
            double x = Math.clamp(center.x, body.minX, body.maxX) - center.x;
            double z = Math.clamp(center.z, body.minZ, body.maxZ) - center.z;
            if (x * x + z * z > radius * radius || !damage(p, center, pulse, amount)) continue;
            if (repel) {
                Vec3 push = p.position().subtract(center).multiply(1, 0, 1).normalize().scale(.32);
                p.push(push.x, .13, push.z);
                p.hurtMarked = true;
            }
        }
    }

    static OrientedBoxVolume volume(Vec3 a, Vec3 b, double width) {
        Vec3 axis = b.subtract(a).normalize();
        Vec3 across = Math.abs(axis.y) > .999 ? new Vec3(1, 0, 0) : UP.cross(axis).normalize();
        return new OrientedBoxVolume(a.lerp(b, .5), new Vec3(width, width, a.distanceTo(b) / 2 + .05),
                across, axis.cross(across), axis);
    }

    boolean strike(List<ServerPlayer> fighters, Vec3 a, Vec3 b, double width, int pulse, float amount) {
        if (!flight.open(a)) return false;
        Vec3 end = clip(a, b);
        if (a.distanceToSqr(end) < .0001) return false;
        var volume = volume(a, end, width);
        boolean hit = false;
        for (var p : fighters)
            if (volume.intersects(p.getBoundingBox())) hit |= damage(p, a, pulse, amount);
        return hit;
    }
}

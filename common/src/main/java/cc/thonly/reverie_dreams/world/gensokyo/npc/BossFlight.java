package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Local coordinates point from the opponent's spawn to the player's spawn, even on a rotated stage. */
final class BossFlight {
    private static final int WINDUP = 6, SETTLE = 6;
    private static final double MAX_STEP = .40;
    private final ArenaOpponent actor;
    private final AABB bounds;
    private record Glide(Vec3 from, Vec3 to, int duration, int color) {}
    private Glide glide;
    private Vec3 afterimage;

    Vec3 takeAfterimage() {
        Vec3 point = afterimage;
        afterimage = null;
        return point;
    }

    // One reflected path inside this lease, even for the large field arenas.
    Vec3 boundary(Vec3 from, Vec3 direction) {
        var inside = bounds.deflate(.4);
        return inside.clip(from.add(direction.scale(bounds.getXsize() + bounds.getZsize() + 2)), from)
                .orElse(from);
    }
    private int elapsed, rest;
    private boolean chasing;
    Vec3 home;
    final Vec3 forward, right;

    BossFlight(ArenaOpponent actor, AABB bounds, Vec3 playerSpawn) {
        this.actor = actor;
        this.bounds = bounds;
        this.home = actor.position();
        var axis = playerSpawn.subtract(home).multiply(1, 0, 1);
        forward = axis.lengthSqr() < .001 ? new Vec3(0, 0, 1) : axis.normalize();
        right = new Vec3(forward.z, 0, -forward.x);
    }

    // Carry the whole formation (including remote emitters) with a retreating challenger.
    // The dead zone keeps the authored motion intact and lets melee players close the gap.
    void follow(Vec3 player) {
        Vec3 offset = player.subtract(home);
        Vec3 shift = offset.multiply(1, 0, 1);
        double distance = shift.length();
        if (distance > 12) shift = shift.scale(Math.min(.55, distance - 12) / distance);
        else shift = Vec3.ZERO;
        // A hop should not pull the whole formation up and down.
        double rise = Math.clamp(offset.y - Math.clamp(offset.y, -1.25, 1.25), -.20, .20);
        home = new Vec3(Math.clamp(home.x + shift.x, bounds.minX + 5, bounds.maxX - 5),
                Math.clamp(home.y + rise, Math.ceil(bounds.minY), bounds.maxY - 5),
                Math.clamp(home.z + shift.z, bounds.minZ + 5, bounds.maxZ - 5));
    }

    Vec3 at(double lateral, double height, double depth) {
        return home.add(right.scale(lateral)).add(0, height, 0).add(forward.scale(depth));
    }

    void face(Vec3 target) {
        var facing = DanmakuCombat.Aim.towards(target.subtract(actor.getEyePosition()));
        actor.setXRot(facing.pitch());
        actor.setYRot(facing.yaw());
        actor.setYHeadRot(facing.yaw());
        actor.setYBodyRot(facing.yaw());
    }

    boolean open(Vec3 point) {
        var box = new AABB(point, point).inflate(.12);
        return bounds.contains(box.minX, box.minY, box.minZ) && bounds.contains(box.maxX, box.maxY, box.maxZ)
                && actor.level().noCollision(actor, box);
    }

    void seekSight(BossSkillField field, Vec3 target) {
        if (glide != null || rest > 0 || chasing) return;
        Vec3 from = actor.position();
        Vec3 side = target.subtract(from).cross(new Vec3(0, 1, 0)).normalize();
        Vec3 best = null;
        double cost = Double.MAX_VALUE;
        for (int lateral : new int[]{0, 2, -2, 4, -4}) {
            for (int rise : new int[]{0, 2, 4}) {
                Vec3 delta = side.scale(lateral).add(0, rise, 0);
                Vec3 point = from.add(delta);
                double distance = point.distanceTo(target);
                double rank = delta.length() + Math.abs(distance - 8) * .4;
                if (rank >= cost || distance < 3 || delta.lengthSqr() < 1
                        || !clear(actor.getBoundingBox().expandTowards(delta))
                        || !field.clear(actor.getEyePosition().add(delta), target)) continue;
                best = point;
                cost = rank;
            }
        }
        if (best != null) reposition(best, MAX_STEP, target, 3, 36, field.plan.entry().color());
    }

    void approach(Vec3 destination, double speed) {
        actor.setDeltaMovement(Vec3.ZERO);
        Vec3 delta = destination.subtract(actor.position());
        if (delta.lengthSqr() < .00001) return;
        if (delta.lengthSqr() > speed * speed) delta = delta.normalize().scale(speed);
        if (step(delta)) return;
        // Slide along architecture, then try the remaining axis. Never warp through it.
        if (step(delta.multiply(1, 0, 0)) || step(delta.multiply(0, 0, 1))) return;
        step(delta.multiply(0, 1, 0));
    }

    void stop() {
        glide = null;
        afterimage = null;
        rest = 0;
        chasing = false;
    }

    // Commit once. Later aim samples and overlapping formations cannot reverse a shown move.
    void reposition(Vec3 goal, double speed, Vec3 player, double gap, int window, int color) {
        int available = window - WINDUP - SETTLE;
        if (glide != null || rest > 0 || chasing || available < 4) return;
        Vec3 from = actor.position();
        Vec3 delta = goal.subtract(from);
        Vec3 towards = player.subtract(from).multiply(1, 0, 1);
        double distance = towards.length();
        // Keep lateral travel but do not cross through the player or repel a melee attacker.
        Vec3 axis = towards.normalize();
        double advance = Math.max(0, distance - gap);
        delta = delta.subtract(axis.scale(Math.max(0, delta.dot(axis) - advance)));
        double limit = Math.min(speed, distance < 3.5 ? .13 : MAX_STEP);
        // Smoothstep's peak slope is 1.5. Shorten a long route before announcing its endpoint.
        double range = Math.min(6, available * limit / 1.5);
        if (delta.lengthSqr() > range * range) delta = delta.normalize().scale(range);
        int slices = Math.max(1, (int) Math.ceil(delta.length() / MAX_STEP));
        Vec3 slice = delta.scale(1.0 / slices);
        var box = actor.getBoundingBox();
        for (int i = 0; i < slices; i++) {
            if (!clear(box.expandTowards(slice))) {
                delta = slice.scale(i);
                break;
            }
            box = box.move(slice);
        }
        if (delta.lengthSqr() < .25 * .25) return;
        int duration = Math.clamp((int) Math.ceil(1.5 * delta.length() / limit), 4, available);
        glide = new Glide(from, from.add(delta), duration, color);
        elapsed = 0;
    }

    void tick(Vec3 player, boolean field) {
        double distance = actor.position().distanceTo(player);
        // Allow the full lateral formation around a stationary player at the 12-block boundary.
        if (field && distance > (chasing ? 12 : 17)) {
            glide = null;
            chasing = true;
            approach(player, Math.clamp((distance - 12) * .09, .28, .55));
            rest = SETTLE;
            return;
        }
        chasing = false;
        if (rest > 0) rest--;
        if (glide == null) return;
        if (elapsed < WINDUP) {
            if (elapsed % 3 == 0) {
                var tint = new DustParticleOptions(glide.color, .72f);
                for (int i = 1; i <= 4; i++) {
                    var p = glide.from.lerp(glide.to, i / 4.0);
                    ((ServerLevel) actor.level()).sendParticles(tint, p.x, p.y + .25, p.z,
                            i == 4 ? 4 : 1, .04, .04, .04, 0);
                }
            }
            elapsed++;
            return;
        }
        elapsed++;
        double t = (elapsed - WINDUP) / (double) glide.duration;
        Vec3 next = glide.from.lerp(glide.to, t * t * (3 - 2 * t));
        Vec3 pos = actor.position();
        // A player can step into the lane after the cue. Stop short instead of snapping sideways.
        boolean closing = next.distanceToSqr(player) < Math.min(1.5 * 1.5, pos.distanceToSqr(player));
        if (closing || !step(next.subtract(pos)) || t >= 1) {
            if (t >= 1 && actor.position().distanceToSqr(glide.from) >= 1)
                afterimage = glide.from.add(0, 1, 0);
            glide = null;
            rest = SETTLE;
        }
    }

    // A telegraphed charge must not slide around a wall or correct its aim mid-swing.
    // Short sweeps stop at the obstruction even on a diagonal, including the actor's full height.
    boolean chargeTo(Vec3 point) {
        Vec3 delta = point.subtract(actor.position());
        int slices = Math.max(1, (int) Math.ceil(delta.length() / .22));
        Vec3 slice = delta.scale(1.0 / slices);
        actor.setDeltaMovement(Vec3.ZERO);
        for (int i = 0; i < slices; i++) if (!step(slice)) return false;
        return true;
    }

    boolean contains(Vec3 point) {
        return bounds.contains(point);
    }

    // Intersect both ends with the same arena, retaining the direction of oblique sweeps.
    Vec3 enter(Vec3 a, Vec3 b) {
        var inner = bounds.deflate(.14);
        if (inner.contains(a)) return a;
        return inner.clip(a, b).orElse(null);
    }

    private boolean step(Vec3 delta) {
        if (delta.lengthSqr() < .00001 || !clear(actor.getBoundingBox().expandTowards(delta))) return false;
        actor.setPos(actor.position().add(delta));
        return true;
    }

    private boolean clear(AABB swept) {
        return bounds.contains(swept.minX, swept.minY, swept.minZ)
                && bounds.contains(swept.maxX, swept.maxY, swept.maxZ) && actor.level().noCollision(actor, swept);
    }
}

package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuBulletSpec;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuEmitter;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuFamiliar;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuLaser;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuOp;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuPattern;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuSpawner;
import cc.thonly.reverie_dreams.data.danmaku.stg.MovingLaserSpec;
import cc.thonly.reverie_dreams.data.danmaku.stg.SpellTiming;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotion;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.MotionPayload;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.MotionSegment;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuDirector;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.data.danmaku.stg.shape.EmitShape;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.entity.misc.DanmakuFamiliarEntity;
import cc.thonly.reverie_dreams.entity.misc.DanmakuLaserEntity;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.spellcard.PatternLibrary;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.entity.Cow;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Probe the same server timeline with controlled geometry, apart from the catalogue's own play test. */
final class SpellFlightChecks {
    private final PlayerSmokeChecks tests;
    private final ServerPlayer actor;
    private final ServerLevel world;
    private final Runnable finish;
    private final Vec3 muzzle = new Vec3(6.5, 156.5, 3.5);
    private final AABB range = new AABB(0, 150, 0, 16, 170, 16);
    private DanmakuPatternRuntime runtime;
    private DanmakuLaserEntity beam;
    private DanmakuLaserEntity sweeping;
    private Cow near, far;
    private Vec3 anchor;

    SpellFlightChecks(PlayerSmokeChecks tests, ServerPlayer actor, Runnable finish) {
        this.tests = tests;
        this.actor = actor;
        this.world = actor.level();
        this.finish = finish;
    }

    void start() {
        var item = DanmakuBulletSpec.of(ReverieDreams.id("amulet"), .12f).withLifetime(35);
        var remote = muzzle.add(100000, 0, 100000);
        check(DanmakuSpawner.spawn(world, actor, remote, 0, 0, item, 1) == null
                && !world.getWorld().isChunkLoaded((int) remote.x >> 4, (int) remote.z >> 4), "unloaded muzzle rejected");

        var split = DanmakuMotion.of(Vec3.ZERO, 0, 20, List.of(
                MotionSegment.transform(0, MotionPayload.transform(ReverieDreams.id("icicle"), 0x1255FF, 2)),
                MotionSegment.split(1, MotionPayload.split(3, 25, .23f))));
        var toBeam = DanmakuMotion.of(Vec3.ZERO, 0, 0, List.of(
                MotionSegment.fireBeam(1, new MovingLaserSpec(.4f, .5f, 2, .35f, 20, 0x44AAFF, true))));
        var child = DanmakuPattern.of(DanmakuEmitter.of(EmitShape.aim(), item).withTiming(0, 0, 1));
        var pattern = DanmakuPattern.of()
                .withFamiliars(List.of(DanmakuFamiliar.of(new Vec3(1, 1, 0), child).withOrbit(1, 10, 0),
                        DanmakuFamiliar.of(new Vec3(-1, 1, 0), DanmakuPattern.of())))
                .withTiming(new SpellTiming(23, 0, 0))
                .withOps(List.of(DanmakuOp.stopAndWhiten(6), DanmakuOp.scatterAcceleration(10, .1f, 4)));
        runtime = DanmakuPatternRuntime.start(world, actor, muzzle, pattern);
        runtime.measure();
        var shot = Objects.requireNonNull(DanmakuSpawner.spawn(world, actor, muzzle, 0, 0, item.withMotion(split), 1));
        var converted = Objects.requireNonNull(DanmakuSpawner.spawn(world, actor, muzzle.add(3, 0, 0), 0, 0,
                item.withMotion(toBeam), 1));
        runtime.track(shot);
        runtime.track(converted);
        tests.next(5, () -> {
            var icicles = world.getEntitiesOfClass(BaseDanmakuEntity.class, range).stream()
                    .filter(b -> b.bulletType().id().equals(ReverieDreams.id("icicle"))).toList();
            check(icicles.size() == 4 && icicles.stream().allMatch(b -> b.getOwner() == actor
                    && b.getSpellRuntime() == runtime), "split inherits owner, type and budget count=" + icicles.size());
            check(shot.properties().damage() == 2.5f && shot.properties().hitboxScale() == 1.4f
                    && shot.getItemStack().get(DataComponents.DYED_COLOR).rgb() == 0x1255FF,
                    "transform changes damage, scaled hitbox and dye");
            var beams = world.getEntitiesOfClass(DanmakuLaserEntity.class, range);
            check(converted.isRemoved() && beams.size() == 1 && beams.getFirst().isMoving()
                    && beams.getFirst().getBeamLength() > .5f, "fire beam consumes source and grows");
            beam = beams.getFirst();
            // Common follows parent.feet(), independent of a phase's remote muzzle.
            var helpers = world.getEntitiesOfClass(DanmakuFamiliarEntity.class, actor.getBoundingBox().inflate(2));
            check(helpers.size() == 2 && runtime.measure().spawned() == 7,
                    "two familiars, one child shot, tally=" + runtime.measure().spawned() + " helpers=" + helpers.size());
            var helper = helpers.stream().filter(h -> h.position().x > actor.getX()).findFirst().orElseThrow();
            anchor = helper.position();
            tests.next(4, () -> {
                check(helper.position().distanceToSqr(anchor) > .05, "familiar orbit moves");
                check(shot.getItemStack().get(DataComponents.DYED_COLOR).rgb() == 0xFFFFFF
                        && shot.currentSpeed() == 0, "timeline stops and whitens tracked bullets");
                check(beam.getZ() > muzzle.z && beam.getBeamLength() == 2, "travelling beam advances from tail");
                tests.next(7, () -> {
                    check(shot.currentSpeed() > .3 && shot.currentSpeed() <= .401, "scatter acceleration resumes");
                    check(DanmakuModule.service().cancel(shot.getUUID()) && shot.isRemoved(), "ordinary cancellation removes spell shot");
                    tests.next(10, () -> {
                        check(runtime.isDone() && !beam.isAlive() && !helper.isAlive()
                                && DanmakuDirector.activeCount() == 0, "timed end clears child runtimes");
                        lasers();
                    });
                });
            });
        });
    }

    private Cow cow(double dz) {
        var at = new Location(world.getWorld(), muzzle.x, muzzle.y - .6, muzzle.z + dz);
        return world.getWorld().spawn(at, Cow.class, mob -> {
            mob.setAI(false);
            mob.setGravity(false);
            mob.setSilent(true);
        });
    }

    private void lasers() {
        near = cow(2);
        far = cow(6);
        var block = world.getWorld().getBlockAt(6, 156, 7);
        block.setType(Material.STONE, false);
        // A registered phase activates Common's formation, clipping and shared per-cast limits.
        var card = PatternLibrary.cards().stream().filter(id -> {
            var p = PatternLibrary.find(id).orElseThrow();
            return p.timing().duration() > 50 && p.emitters().stream().allMatch(e -> e.delay() > 25)
                    && p.familiars().stream().allMatch(f -> f.delay() > 25)
                    && p.lasers().stream().allMatch(l -> l.at() > 25);
        }).findFirst().orElseThrow();
        runtime = Objects.requireNonNull(DanmakuPatternRuntime.castPhase(world, actor, actor.position(),
                ((CraftEntity) far).getHandle(), card));
        check(runtime.availableShots() == 48 && runtime.canFireBeam(), "shared initial budget");
        beam = fire(muzzle, 0, 8);
        sweeping = fire(muzzle.add(4, 0, 0), 6, 3);
        sweeping.setSpellSweepAxis(new Vec3(0, 1, 0));
        check(Math.abs(beam.getBeamLength() - 3.5) < .01, "solid cover clips at " + beam.getBeamLength());
        var overflow = new ArrayList<DanmakuLaserEntity>();
        for (int i = 0; i < 14; i++) overflow.add(fire(muzzle.add(5, 0, 0), 0, 7));
        check(!runtime.canFireBeam(), "sixteen simultaneous beams exhaust beam allowance");
        overflow.forEach(DanmakuLaserEntity::discard);
        check(runtime.canFireBeam(), "removal releases beam allowance");
        var ammo = DanmakuBulletSpec.of(ReverieDreams.id("star"), .1f).withLifetime(8);
        for (int i = 0; i < 48; i++) runtime.track(DanmakuSpawner.spawn(world, actor, muzzle.add(6, 0, 0), 0, 0, ammo, 1));
        check(runtime.availableShots() == 0, "forty-eight new shots exhaust per-tick allowance");
        tests.next(5, () -> {
            check(!beam.isActive() && near.getHealth() == 10 && far.getHealth() == 10, "no damage during warning");
            check(runtime.availableShots() == 48, "following tick restores budget");
            check(sweeping.isActive() && Math.abs(sweeping.beamDirection().x) > .05, "sweep leaves initial heading");
            tests.next(6, () -> {
                check(beam.isActive() && near.getHealth() == 6 && far.getHealth() == 10,
                        "active beam hits once before wall " + near.getHealth() + "/" + far.getHealth());
                block.setType(Material.AIR, false);
                tests.next(4, () -> {
                    check(near.getHealth() == 6 && far.getHealth() == 6 && beam.getBeamLength() == 9,
                            "cover reopens, ten tick hit interval " + near.getHealth() + "/" + far.getHealth());
                    tests.next(5, () -> {
                        check(near.getHealth() == 2 && far.getHealth() == 6, "independent beam hit intervals");
                        runtime.stopAndClear();
                        near.remove();
                        far.remove();
                        tests.next(3, this::defeat);
                    });
                });
            });
        });
    }

    private DanmakuLaserEntity fire(Vec3 at, float rate, int warning) {
        var cue = new DanmakuLaser(0, 0, 0, 9, .4f, warning, 25, rate, 0xE020A0).withSweepLimit(25);
        var result = Objects.requireNonNull(DanmakuSpawner.spawnBeam(world, actor, at, cue, DanmakuTypes.LASER));
        runtime.track(result);
        return result;
    }

    private void defeat() {
        var mob = cow(2);
        var source = ((CraftEntity) mob).getHandle();
        var item = DanmakuBulletSpec.of(ReverieDreams.id("ball"), .08f);
        runtime = DanmakuPatternRuntime.start(world, source, DanmakuPattern.of(
                DanmakuEmitter.of(EmitShape.aim(), item)).withTiming(new SpellTiming(100, 0, 0)));
        runtime.measure();
        tests.next(3, () -> {
            check(runtime.measure().spawned() > 0, "non-player cast fired");
            mob.setHealth(0);
            tests.next(3, () -> {
                check(runtime.isDone(), "caster death stops emission and removes projectiles");
                mob.remove();
                finish.run();
            });
        });
    }

    private void check(boolean ok, String message) { tests.check(ok, "STG " + message); }
}

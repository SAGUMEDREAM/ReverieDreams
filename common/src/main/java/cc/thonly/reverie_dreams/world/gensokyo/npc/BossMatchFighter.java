package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuSpawner;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The roster brain chooses the next move from the other actor's actual position and recent actions. */
final class BossMatchFighter implements BossArtFrame.Cast {
    final ArenaOpponent actor;
    private final ArenaOpponent rival;
    private final ServerLevel level;
    private final List<ServerPlayer> audience;
    private final List<ArenaOpponent> targets;
    private final BossPlan plan;
    private final BossBrain brain;
    private final BossFlight flight;
    private final ServerBossEvent bar;
    private final List<DanmakuEntity> shots = new ArrayList<>();
    private final SpellScore score = new SpellScore();
    private BossArtFrame art;
    private BossBrain.Move move;
    private Vec3 previous, destination, snapshot;
    private Vec3 velocity = Vec3.ZERO;
    private int cooldown, volley, cycle, elapsed, hits;
    private int shownHealth = -1;
    private String shownMove = "";

    BossMatchFighter(ServerPlayer viewer, AABB bounds, ArenaOpponent actor, ArenaOpponent rival,
                     BossRoster.Entry entry, BossEvent.BossBarColor color) {
        this.actor = actor;
        this.rival = rival;
        level = viewer.level();
        audience = List.of(viewer);
        targets = List.of(rival);
        plan = BossPlan.build(entry, BossPlan.Difficulty.NORMAL);
        brain = entry.newBrain();
        actor.pairWith(rival, entry);
        flight = new BossFlight(actor, bounds, rival.position());
        previous = target();
        flight.face(previous);
        bar = new ServerBossEvent(UUID.randomUUID(), entry.name(), color, BossEvent.BossBarOverlay.PROGRESS);
    }

    boolean spawn() { return level.addFreshEntity(actor); }

    void start() {
        actor.openBar(plan.entry().skin(0), 32 + plan.signature().vitality() / 2);
        updateBar();
        bar.addPlayer(audience.getFirst());
    }

    Component name() { return plan.entry().name(); }
    float remaining() { return actor.broken() ? 0 : actor.barFraction(); }
    Component summary() { return Component.empty().append(name()).append(" " + Math.round(remaining() * 100) + "%"); }

    void updateBar() {
        bar.setProgress(remaining());
        int health = actor.broken() ? 0 : (int) Math.ceil(actor.barHealth());
        String label = art == null ? "" : "  " + art.status();
        if (health == shownHealth && label.equals(shownMove)) return;
        bar.setName(Component.empty().append(name()).append("  " + health + " / " + actor.barMaximum() + label));
        shownMove = label;
        shownHealth = health;
    }

    private Vec3 target() { return rival.getBoundingBox().getCenter(); }

    void perform() {
        BossEffects.declare(actor);
        var field = new BossSkillField(plan, actor, flight, target());
        art = new BossArtFrame(field, this, rival, velocity, score, 0, cycle++, null);
        actor.matchArt(art);
        elapsed = 0;
        hits = rival.damagingHits();
    }

    private void endArt() {
        art.close();
        actor.matchArt(null);
        art = null;
        cooldown = 0;
    }

    void tick() {
        shots.removeIf(Entity::isRemoved);
        Vec3 target = target();
        velocity = velocity.lerp(target.subtract(previous), .4);
        previous = target;
        if (art != null) {
            if (rival.damagingHits() > hits) art.recordHit(rival);
            hits = rival.damagingHits();
            art.tick(elapsed++, velocity, score, 0);
            if (art.countered() != null || elapsed >= art.duration()) endArt();
            return;
        }
        flight.face(target);
        if (cooldown-- <= 0) decide(target);
        flight.approach(destination, move.attack == BossRoster.Style.RUSH ? .24 : .135);
        attack(target, volley++);
    }

    private void decide(Vec3 target) {
        double distance = actor.distanceTo(rival);
        var offset = target.subtract(flight.home);
        move = brain.next(new BossBrain.Observation(0, false, remaining() < .5f, remaining(), distance,
                offset.dot(flight.right), velocity.dot(flight.right), velocity.dot(flight.forward),
                false, rival.swinging, rival.damagingHits(), 0, 0, 0), true);
        cooldown = Math.max(19, plan.entry().cadence() * 2 / 3 + move.delay);
        volley = 0;
        var old = snapshot;
        snapshot = target;
        double side = (brain.turn & 1) == 0 ? 1 : -1;
        var intercept = rival.position().subtract(flight.forward.scale(2.5));
        var home = flight.home;
        destination = switch (move.path) {
            case CHASE, DIVE -> intercept.add(flight.right.scale(side));
            case BREAK_AWAY -> flight.at(side * 2, .7, -1);
            case ANCHOR -> home;
            case MIRROR -> flight.at(Math.clamp(-offset.dot(flight.right), -3, 3), .3, 0);
            case SWEEP, CROSS, FLANK -> flight.at(side * 3.2, .45, .7);
            case WEAVE, DRIFT -> flight.at(side * 2.2, side > 0 ? 1.25 : .15, .35);
            case REWIND -> old == null ? home : old.subtract(flight.forward.scale(3)).add(0, -1, 0);
            case BASE -> move.attack == BossRoster.Style.RUSH ? intercept : flight.at(side * 1.6, .3, .45);
        };
        if (distance > 13) destination = intercept;
        else if (distance < 2.25) destination = actor.position().subtract(flight.forward.scale(2.5));
    }

    private void attack(Vec3 target, int beat) {
        Vec3 from = actor.getBoundingBox().getCenter();
        var sig = plan.signature();
        int lanes = sig.lanes() | 1;
        double spread = sig.angle();
        Vec3 aim = switch (move.aim) {
            case LEAD -> target.add(velocity.scale(Math.min(12, from.distanceTo(target) * 1.5)));
            case CUT_OFF -> target.add(velocity.scale(4));
            case ECHO -> snapshot;
            case CENTER, LOCK -> target;
        };
        switch (move.attack) {
            case RUSH -> {
                if (beat == 2) fan(from, aim, 3, spread, 0, .55f);
                if (beat == 13 && from.distanceToSqr(target) < 9 && actor.hasLineOfSight(rival)) {
                    actor.swing(InteractionHand.MAIN_HAND);
                    actor.fireSound(DuelSound.SLASH);
                    rival.hurtServer(level, actor.damageSources().mobAttack(actor), 4);
                }
            }
            case SNIPE -> {
                if (beat == 3 || beat == 15) fan(from, aim, 3, 4, 0, .82f);
            }
            case WHEEL -> {
                if (beat % 6 == 0 && beat <= 12) fan(from, aim, 12, 30, beat * 2.5, .47f);
            }
            case PINCER -> {
                if (beat == 1 || beat == 9) {
                    var point = from.add(flight.right.scale(beat == 1 ? -1.5 : 1.5));
                    fan(flight.open(point) ? point : from, aim, lanes, spread * .55, 0, .54f);
                }
            }
            case RIPOSTE -> {
                if (beat == 6 || beat == 16 && brain.hurt) fan(from, aim, lanes, spread * .6, 0, .68f);
            }
            case STEP -> {
                if (beat == 0 || beat == 14) fan(from, aim, 5, 9, 0, .53f);
            }
            case BEAT -> {
                if (beat == 1 || beat == 7 || beat == 13) fan(from, aim, 3, spread, (beat - 7) * .8, .60f);
            }
            case BLOOM -> {
                if (beat == 0) fan(from, aim, lanes, spread, 0, .42f);
                if (beat == 10) fan(from, aim, lanes, spread * .5, 0, .65f);
            }
        }
    }

    @Override public List<ArenaOpponent> fighters() { return targets; }
    @Override public List<ServerPlayer> viewers() { return audience; }

    @Override public void fan(Vec3 pos, Vec3 aim, int count, double spacing, double offset, float speed) {
        if (!flight.open(pos) || pos.distanceToSqr(aim) < .001 || !actor.fights(rival)) return;
        var direction = DanmakuCombat.Aim.towards(aim.subtract(pos));
        var entry = plan.entry();
        int before = shots.size();
        for (int i = 0; i < count && shots.size() < 72; i++) {
            float yaw = direction.yaw() + (float) (offset + (i - (count - 1) * .5) * spacing);
            var bullet = DanmakuSpawner.spawn(level, actor, pos, direction.pitch(), yaw,
                    entry.bullet(), entry.color(), .85f, speed, 65);
            if (bullet == null) continue;
            bullet.disableNoteRicochet();
            bullet.setTrajectoryInterceptable(false);
            bullet.setImpactFilter(e -> e == rival || e instanceof ArenaOpponent node && node.summonedBy(rival));
            bullet.setDanmakuProperties(bullet.getDanmakuProperties().withDamage(art == null ? 2.5f : 3.5f));
            shots.add(bullet);
        }
        if (shots.size() > before) {
            actor.swing(InteractionHand.MAIN_HAND);
            actor.fireSound(count >= 9 ? DuelSound.BURST : DuelSound.FAN);
        }
    }

    @Override public void clearShots() {
        shots.forEach(Entity::discard);
        shots.clear();
    }

    private void stop() {
        if (art != null) endArt();
        clearShots();
    }

    void finish(boolean winner) {
        stop();
        updateBar();
        if (winner) BossEffects.victory(audience.getFirst(), actor, plan.entry());
        if (actor.broken()) {
            BossEffects.release(audience.getFirst(), actor, false, false, false);
            actor.discard();
        }
    }

    void close() {
        stop();
        bar.removeAllPlayers();
        actor.discard();
    }
}

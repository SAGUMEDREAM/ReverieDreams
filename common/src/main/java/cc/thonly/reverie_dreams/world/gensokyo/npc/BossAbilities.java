package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.function.Consumer;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.ABSORB;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.ASSIST;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.BLADE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.ECHO;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.ESCAPE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.FURY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.MANA;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.PARRY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.RESONANCE;

/** Per non-spell only. The actor delegates damage here after ownership and invulnerability checks. */
final class BossAbilities {
    private final BossKit kit;
    private final BossTactics tactics;
    private final BossPlan plan;
    private final ArenaOpponent boss;
    private final BossFlight flight;
    private final BossAttacks attacks;
    private final ArrayDeque<Vec3> trail = new ArrayDeque<>();
    private Consumer<ServerPlayer> reward = ignored -> {};
    private BossSkillCast cast;
    private BossArtFrame performance;
    private int nextArt, cycle;
    private int now, started, recoverUntil, nextBlock, nextEscape, nextEcho, energy, element;
    private int lastHit = -1000, streak, lastMelee = -1000, lastRanged = -1000, resonance;
    private int priorHits = -1;
    private int infusion = -1;
    private float healing;
    private boolean escape;
    private String recovery = "";

    BossAbilities(BossPlan plan, ArenaOpponent boss, BossFlight flight, BossAttacks attacks, int index) {
        this.plan = plan;
        this.boss = boss;
        this.flight = flight;
        this.attacks = attacks;
        kit = BossKit.forRole(plan.entry().id());
        tactics = new BossTactics(kit);
        element = index / 2;
        cycle = index / 2;
    }

    void onInterrupt(Consumer<ServerPlayer> handler) { reward = handler; }
    boolean has(BossKit.Passive passive) { return kit.passives().contains(passive); }
    BossSkillCast cast() { return cast; }
    BossArtFrame performance() { return performance; }
    boolean stunned() { return tactics.staggered(now) || now < recoverUntil; }

    String status() {
        if (tactics.staggered(now)) return "  破防 +20%";
        if (now < recoverUntil) return "  " + recovery;
        String pose = tactics.protectedAt(now) ? "稳固" : "韧 " + tactics.poise();
        if (performance != null) return "  " + pose + " · " + performance.status();
        if (cast != null) return "  " + pose + " · " + cast.status(now - started);
        if (escape) return "  " + pose + " · 脱身";
        if (energy >= 3 || resonance >= 2) return "  " + pose + " · 蓄满";
        return "  " + pose;
    }

    boolean tick(int age, ServerPlayer player, Vec3 travel, int dashes, SpellScore score, boolean idle) {
        now = age;
        if (stunned()) return true;
        Vec3 target = player.getBoundingBox().getCenter();
        Vec3 toPlayer = player.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
        tactics.observe(now, boss.distanceTo(player), travel.horizontalDistance(),
                travel.dot(new Vec3(toPlayer.z, 0, -toPlayer.x)), player.isBlocking(), dashes);
        if (age % 6 == 0) {
            if (trail.size() == 4) trail.removeFirst();
            trail.addLast(target);
        }
        if (has(RESONANCE) && priorHits >= 0 && score.hits() > priorHits)
            resonance = Math.min(2, resonance + score.hits() - priorHits);
        priorHits = score.hits();
        if (performance != null) {
            int elapsed = now - started;
            if (elapsed < performance.duration()) {
                performance.tick(elapsed, travel, score, dashes);
                if (performance.countered() != null) recover(performance.countered(), 30);
                return true;
            }
            finishCast();
        }
        if (cast != null) {
            int t = now - started;
            if (t < cast.skill.duration()) {
                cast.tick(t, score);
                if (cast.disarmed()) recover("机关击破", 24);
                return true;
            }
            finishCast();
        }
        if (has(MANA) && age > 0 && age % 46 == 0) energy = Math.min(3, energy + 1);
        if ((has(ABSORB) && idle) || (has(BLADE) && !idle)) intercept(player);
        return false;
    }

    private void intercept(ServerPlayer focus) {
        if (now < nextBlock || now % 2 != 0) return;
        Vec3 center = boss.getBoundingBox().getCenter();
        for (var shot : focus.level().getEntitiesOfClass(DanmakuEntity.class, boss.getBoundingBox().inflate(1.45),
                bullet -> bullet.getSpellRuntime() == null && bullet.getOwner() instanceof ServerPlayer owner
                        && attacks.fighters().contains(owner))) {
            Vec3 incoming = shot.position().subtract(center);
            if (incoming.dot(shot.getDeltaMovement()) >= 0 || incoming.dot(boss.getLookAngle()) <= 0) continue;
            if (!boss.hasLineOfSight(shot)) continue;
            shot.discard();
            nextBlock = now + 58;
            if (has(ABSORB)) energy = Math.min(3, energy + 1);
            DuelSound.BLOCK.play(boss);
            focus.level().sendParticles(has(BLADE) ? ParticleTypes.SWEEP_ATTACK : ParticleTypes.ENCHANT,
                    shot.getX(), shot.getY(), shot.getZ(), 4, .14, .14, .14, 0);
            break;
        }
    }

    boolean tryArt(ServerPlayer player, Vec3 travel, SpellScore score, int dashes) {
        if (now < nextArt || cast != null || performance != null || stunned()) return false;
        started = now;
        nextArt = now + switch (plan.difficulty()) {
            case EASY -> 420;
            case NORMAL -> 360;
            case HARD -> 310;
            case LUNATIC -> 270;
        };
        var field = new BossSkillField(plan, boss, flight, player.getBoundingBox().getCenter());
        attacks.clearShots();
        performance = new BossArtFrame(field, attacks, player, travel, score, dashes, cycle++, reward);
        performance.tick(0, travel, score, dashes);
        return true;
    }

    boolean tryStart(ServerPlayer player, Vec3 travel, SpellScore score) {
        var skill = tactics.choose(now, boss.getRandom().nextFloat());
        if (skill == null) return false;
        boolean empowered = energy >= 3 || resonance >= 2 || boss.barFraction() <= (has(FURY) ? .42 : .25);
        if (energy >= 3) energy = 0;
        if (resonance >= 2) resonance = 0;
        boolean melee = lastMelee > lastRanged && now - lastMelee < 100;
        boolean ranged = lastRanged >= lastMelee && now - lastRanged < 100;
        int tone = skill == BossKit.Skill.ELEMENT ? element % 5 : 0;
        started = now;
        flight.stop();
        var field = new BossSkillField(plan, boss, flight, player.getBoundingBox().getCenter());
        cast = new BossSkillCast(skill, field, attacks, player, travel, trail, tone, empowered,
                has(ASSIST), melee, ranged, score.grazes(), this::drain);
        cast.tick(0, score);
        return true;
    }

    private void drain() {
        if (boss.broken()) return;
        float limit = boss.barMaximum() * .05f;
        float amount = Math.min(Math.min(limit - healing, limit * .4f), boss.getMaxHealth() - boss.getHealth());
        if (amount <= 0) return;
        healing += amount;
        boss.setHealth(boss.getHealth() + amount);
        ((ServerLevel) boss.level()).sendParticles(ParticleTypes.HEART,
                boss.getX(), boss.getEyeY(), boss.getZ(), 2, .15, .15, .15, 0);
    }

    // Carry a completed elemental cast into ordinary fire, excluding authored combo volleys.
    void infuse(DanmakuEntity shot, int lane) {
        if (infusion < 0 || cast != null || performance != null || !attacks.ordinaryFire()) return;
        var velocity = shot.getDanmakuMotion().velocity();
        switch (infusion) {
            case 0 -> shot.redirect(velocity.scale(1.06));
            case 1 -> shot.redirect(velocity.yRot(lane % 2 == 0 ? .07f : -.07f));
            case 2 -> { if (lane % 2 == 0) shot.freezeMotion(6); }
            case 3 -> shot.setDuration(82);
            case 4 -> shot.redirect(velocity.scale(.82));
        }
    }

    float incoming(DamageSource source, float amount) {
        if (tactics.staggered(now)) return amount * 1.2f;
        if (amount > 0 && performance != null && performance.absorbs()) return 0;
        if (cast == null || !cast.winding(now - started)) return amount;
        Vec3 point = source.getSourcePosition();
        if (point == null || point.subtract(boss.position()).multiply(1, 0, 1).dot(cast.field.forward) <= 0)
            return amount;
        if (cast.skill == BossKit.Skill.GUARD) return amount * .45f;
        return has(PARRY) ? amount * .72f : amount;
    }

    void damaged(ServerPlayer player, DamageSource source, float amount) {
        if (amount <= 0 || stunned()) return;
        if (performance != null) performance.recordHit(player);
        boolean melee = source.getDirectEntity() == player;
        if (melee) lastMelee = now;
        else lastRanged = now;
        streak = now - lastHit <= 24 ? streak + 1 : 1;
        lastHit = now;
        if (has(ESCAPE) && streak >= 3 && now >= nextEscape) {
            escape = true;
            nextEscape = now + 160;
            streak = 0;
        }
        boolean interrupted = performance != null ? performance.interrupt(amount)
                : cast != null && cast.winding(now - started) && cast.takeHit(player, melee, amount);
        if (interrupted) reward.accept(player);
        if (tactics.hit(now, amount, boss.barMaximum())) recover("破防", 40);
        else if (interrupted) recover("蓄力打断", 24);
    }

    void countered() {
        if (tactics.counter(now)) recover("破防", 40);
    }

    private void recover(String name, int duration) {
        finishCast();
        escape = false;
        recovery = name;
        recoverUntil = now + duration;
        attacks.stagger();
        DuelSound.CRACK.play(boss);
        for (var p : attacks.fighters()) p.sendOverlayMessage(Component.literal(name + " · 趁现在进攻"));
    }

    Vec3 destination(Vec3 fallback, ServerPlayer player) {
        if (!escape) return fallback;
        escape = false;
        Vec3 away = boss.position().subtract(player.position()).multiply(1, 0, 1).normalize();
        return boss.position().add(away.scale(3.6)).add(flight.right.scale(1.2));
    }

    void afterMove(Vec3 point, Vec3 target) {
        if (point == null || !has(ECHO) || now < nextEcho) return;
        nextEcho = now + 100;
        attacks.warn(point);
        attacks.fan(point, target, 3, 16, 0, .19f);
    }

    private void finishCast() {
        if (performance != null) performance.close();
        performance = null;
        if (cast != null && cast.skill == BossKit.Skill.ELEMENT && now - started >= cast.skill.windup) {
            infusion = element++ % 5;
        }
        if (cast != null) cast.close();
        cast = null;
    }

    void retarget() {
        finishCast();
        tactics.forgetTarget();
        trail.clear();
        priorHits = -1;
        lastHit = lastMelee = lastRanged = -1000;
        streak = resonance = 0;
        escape = false;
    }

    void close() {
        finishCast();
        boss.unbindAbilities(this);
    }
}

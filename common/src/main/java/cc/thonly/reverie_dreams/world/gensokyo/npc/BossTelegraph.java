package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Blow;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Strike;

/** The preview uses the same locked points as the subsequent attack. No client-side damage prediction. */
final class BossTelegraph {
    private final ArenaOpponent boss;
    private final ServerLevel level;
    private final BossCombo combo;
    private final DustParticleOptions tint;

    BossTelegraph(ArenaOpponent boss, BossCombo combo, int color) {
        this.boss = boss;
        this.level = (ServerLevel) boss.level();
        this.combo = combo;
        tint = new DustParticleOptions(color, .85f);
    }

    private void dot(ParticleOptions particle, Vec3 point) {
        level.sendParticles(particle, point.x, point.y, point.z, 1, 0, 0, 0, 0);
    }

    void begin(int step) {
        if (step == 0) combo.call().play(boss);
        else if (step == combo.steps().size() - 1) combo.finish().play(boss);
        var p = boss.getEyePosition();
        level.sendParticles(combo.trail(), p.x, p.y + .22, p.z, 5, .24, .15, .24, .02);
    }

    void warnStrike(BossMelee hit, Strike strike, int tick) {
        boolean last = tick == strike.windup() - 2;
        if (tick % 4 != 0 && !last) return;
        int samples = strike.blow() == Blow.STOMP ? 16 : strike.blow().travels() ? 10 : 7;
        for (int i = 0; i <= samples; i++) {
            dot(last ? ParticleTypes.END_ROD : tint, hit.warning(i / (double) samples));
        }
        dot(combo.trail(), hit.warning((tick + 1.0) / strike.windup()));
    }

    void warnShot(Vec3 source, Vec3 lock, double turn) {
        dot(combo.trail(), source);
        Vec3 axis = lock.subtract(source).normalize().yRot((float) Math.toRadians(-turn));
        for (int n = 1; n <= 3; n++) dot(tint, source.add(axis.scale(.34 * n)));
    }

    void cast(Vec3 point) {
        level.sendParticles(combo.trail(), point.x, point.y, point.z, 3, .1, .1, .1, .015);
    }

    void swing(BossMelee hit, Strike strike, int frame) {
        if (frame == 0) {
            strike.blow().sound().play(boss);
            boss.swing(InteractionHand.MAIN_HAND);
        }
        if (strike.blow().travels()) {
            cast(boss.getBoundingBox().getCenter());
            dot(tint, boss.position().add(0, .22, 0));
        } else if (strike.blow() == Blow.STOMP) {
            for (int i = 0; i < 16; i++) dot(combo.trail(), hit.warning(i / 16.0));
            dot(ParticleTypes.SMALL_GUST, boss.position().add(0, .3, 0));
        } else if (strike.blow() == Blow.SLASH) {
            for (int i = 0; i < 4; i++) dot(combo.trail(), hit.warning((frame + .25 * i) / strike.active()));
            if (frame == 1) dot(ParticleTypes.SWEEP_ATTACK, boss.getBoundingBox().getCenter().add(hit.blade(.5)));
        } else {
            for (int i = 1; i <= 5; i++) dot(combo.trail(), hit.warning(i * .2));
        }
    }

    void impact(Vec3 point, boolean sound) {
        if (sound) DuelSound.CRACK.play(boss);
        level.sendParticles(ParticleTypes.CRIT, point.x, point.y, point.z, 6, .2, .2, .2, .06);
        cast(point);
    }
}

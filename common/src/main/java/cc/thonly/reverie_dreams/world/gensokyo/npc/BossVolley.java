package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Volley;

/** Locked launchers for one ranged step. The same points drive the warning and the shots. */
final class BossVolley {
    private record Fan(Vec3 source, Vec3 aim, int lanes, double spacing, double turn) {}
    private final Volley volley;
    private final List<List<Fan>> waves = new ArrayList<>();
    private final List<DanmakuEntity> turning = new ArrayList<>();
    private final Vec3 lock;

    BossVolley(Volley volley, Vec3 origin, Vec3 lock, Vec3 previous, Vec3 velocity, Vec3 forward,
               int hand, int spread) {
        this.volley = volley;
        this.lock = lock;
        Vec3 side = new Vec3(forward.z, 0, -forward.x).scale(hand);
        Vec3 lead = velocity.scale(7);
        if (lead.lengthSqr() > 4) lead = lead.normalize().scale(2);
        int count = Math.max(1, volley.lanes() + spread);
        double angle = volley.spread();
        for (int i = 0; i < volley.waves(); i++) {
            var row = new ArrayList<Fan>();
            int sign = (i & 1) == 0 ? 1 : -1;
            double phase = (double) i / (volley.waves() - 1);
            double offset = (phase - .5) * 2;
            switch (volley.formation()) {
                case STREAM -> row.add(new Fan(origin, lock, count, angle, 0));
                case TRACE -> row.add(new Fan(origin, lock.add(lead.scale(.5 + phase)), count, angle, 0));
                case ECHO -> row.add(new Fan(origin, sign > 0 ? previous : lock, count, angle, offset * 7));
                case SPIRAL -> row.add(new Fan(origin, lock, count, angle, hand * offset * 31));
                case WAVE -> row.add(new Fan(origin, lock, count, angle, hand * Math.sin(i * 1.55 + .6) * 22));
                case RING -> row.add(new Fan(origin, lock, count, 360.0 / count,
                        hand * i * angle));
                case PETALS -> {
                    for (int wing : new int[]{-1, 1}) {
                        double bend = 7 + 24 * Math.sin(Math.PI * phase);
                        row.add(new Fan(origin.add(0, .35 * wing, 0), lock, count, angle, wing * bend));
                    }
                }
                case WINGS -> row.add(new Fan(origin.add(side.scale(sign * 3.15)).add(0, .35 * sign, 0),
                        lock, count, angle, 0));
                case ORBIT -> {
                    double theta = Math.PI * 2 * i / volley.waves();
                    Vec3 node = origin.add(side.scale(2.8 * Math.cos(theta))).add(0, 1.12 * Math.sin(theta), 0);
                    row.add(new Fan(node, lock, count, angle, 0));
                }
                case SCISSORS, GATE, CROSS -> {
                    for (int wing : new int[]{-1, 1}) {
                        double distance = switch (volley.formation()) {
                            case SCISSORS -> 3.7 - phase * 3;
                            case GATE -> 3.55;
                            default -> 2.7;
                        };
                        Vec3 node = origin.add(side.scale(wing * distance));
                        Vec3 aim = lock;
                        if (volley.formation() == Formation.GATE) {
                            node = node.add(forward.scale(phase * 2));
                            aim = lock.add(side.scale(wing * (1.8 - phase)));
                        } else if (volley.formation() == Formation.CROSS) {
                            node = node.add(0, wing * sign * .85, 0);
                            aim = lock.subtract(side.scale(wing * 1.2));
                        }
                        row.add(new Fan(node, aim, count, angle, 0));
                    }
                }
                case CHORD -> {
                    for (int key = -1; key <= 1; key++) {
                        Vec3 node = origin.add(side.scale(2.55 * key)).add(0, key == 0 ? .75 : -.25, 0);
                        row.add(new Fan(node, lock, count, angle, key * sign * 8));
                    }
                }
                case RAIN, COLUMN -> {
                    Vec3 foot = lock.add(side.scale(volley.formation() == Formation.RAIN ? offset * 2.7 : sign * .85));
                    Vec3 node = foot.add(0, 4.3, 0).subtract(forward.scale(2.7));
                    row.add(new Fan(node, volley.formation() == Formation.RAIN ? foot : lock, count, angle, 0));
                }
                case MINE -> {
                    Vec3 node = lock.add(side.scale(3.65 * sign)).subtract(forward.scale(1.8 - 2.6 * phase));
                    row.add(new Fan(node, lock, count, angle, 0));
                }
                case STASIS -> row.add(new Fan(origin.add(side.scale(offset * 2.45)), lock, count, angle, 0));
                case REVERSE -> row.add(new Fan(origin, lock, count, angle, sign * 34));
            }
            waves.add(row);
        }
    }

    void warn(BossTelegraph effects, int tick) {
        if (tick % 4 != 0) return;
        // A cluster sharing an emitter needs only one cue at that point.
        var shown = new ArrayList<Vec3>();
        for (var wave : waves) for (var fan : wave) {
            if (shown.stream().anyMatch(p -> p.distanceToSqr(fan.source) < .32)) continue;
            shown.add(fan.source);
            effects.warnShot(fan.source, fan.aim, fan.turn);
        }
    }

    void fire(BossAttacks attacks, BossTelegraph effects, int frame) {
        int wave = frame / volley.interval();
        if (frame % volley.interval() == 0 && wave < waves.size()) {
            for (var fan : waves.get(wave)) {
                int before = turning.size();
                attacks.markFan(turning, fan.source, fan.aim, fan.lanes, fan.spacing, fan.turn, volley.speed());
                if (turning.size() == before) continue;
                effects.cast(fan.source);
                if (volley.formation() == Formation.STASIS || volley.formation() == Formation.MINE) {
                    for (int i = before; i < turning.size(); i++) turning.get(i).freezeMotion(9);
                }
            }
        }
        if (volley.formation() == Formation.REVERSE && frame == volley.active() - 1) {
            for (var shot : turning) {
                if (shot.isRemoved()) continue;
                attacks.turn(shot, lock, volley.speed());
            }
        }
    }
}

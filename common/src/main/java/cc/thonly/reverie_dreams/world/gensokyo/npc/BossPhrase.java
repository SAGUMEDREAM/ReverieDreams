package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure;

/** A telegraph, a committed attack and a recovery. All shots belong to the parent bar. */
final class BossPhrase {
    private final BossAttacks attacks;
    private final BossFlight flight;
    private final ArenaOpponent boss;
    private final List<DanmakuEntity> volley = new ArrayList<>();
    private Vec3 lock, echo, source, lead;
    private int hand;
    private Figure figure;

    BossPhrase(BossAttacks attacks, BossFlight flight, ArenaOpponent boss) {
        this.attacks = attacks;
        this.flight = flight;
        this.boss = boss;
    }

    void reset() {
        volley.clear();
        lock = echo = null;
    }

    void play(Figure next, int tick, int direction, Vec3 target, Vec3 velocity, int spread) {
        if (tick == 0) {
            figure = next;
            hand = direction;
            echo = lock == null ? target : lock;
            lock = target;
            source = boss.getEyePosition();
            lead = lock.add(velocity.lengthSqr() > .09 ? velocity.normalize().scale(2.1) : velocity.scale(7));
            volley.clear();
            switch (figure) {
                case PINCER, MIRROR, CROSS, LATTICE, TWIN -> {
                    attacks.warn(wing(-1));
                    attacks.warn(wing(1));
                }
                case DIVE, CHASE -> attacks.warn(lead);
                case RAIN, AMBUSH -> attacks.warn(lock);
                case REWIND -> attacks.warn(echo);
                default -> attacks.warn(source);
            }
        }
        if (lock == null || tick < 8 || tick > 35) return;
        int step = tick - 8;
        int width = 5 + spread;
        switch (figure) {
            case SWEEP -> {
                if (step % 3 == 0) fire(source, lock, 3, 12, hand * (step - 12) * 3, .29f);
            }
            case WHEEL -> {
                if (step % 8 == 0) fire(source, lock, 12, 30, hand * step, .23f);
            }
            case PINCER -> {
                if (step % 12 == 0) for (int sign : new int[]{-1, 1})
                    fire(wing(sign), lock, width, 14, -sign * (12 - step), .24f);
            }
            case CROSS -> {
                if (step % 6 == 0) {
                    int sign = step % 12 == 0 ? hand : -hand;
                    fire(wing(sign), lock.add(flight.right.scale(-sign)), 3, 9, 0, .36f);
                }
            }
            case DIVE -> {
                if (step < 12) attacks.steer(source.lerp(lead, .52).add(0, -.9, 0), .42);
                if (step == 12 || step == 19) fire(boss.getEyePosition(), lead, width, 19, 0, .31f);
            }
            case RAIN -> {
                if (step % 4 == 0) {
                    Vec3 foot = lock.add(flight.right.scale(hand * (step / 4 - 3) * .93));
                    fire(foot.add(0, 3.4, 0).subtract(flight.forward), foot, 3, 27, 0, .24f);
                }
            }
            case HALT -> {
                if (step == 0) attacks.markFan(volley, source, lock, width + 4, 13, .27f);
                if (step == 6) for (var shot : volley) if (!shot.isRemoved()) shot.freezeMotion(12);
                if (step == 20) fire(source, lock, 3, 22, hand * 11, .33f);
            }
            case CHASE -> {
                if (step % 8 == 0) fire(boss.getEyePosition(), step == 0 ? lead : target, 3, 9, 0, .35f);
            }
            case BLOOM -> {
                if (step == 0 || step == 10 || step == 20)
                    fire(source, lock, width + 2, 16, hand * (step - 10), .17f + step * .008f);
            }
            case TWIN -> {
                if (step % 4 == 0) for (int sign : new int[]{-1, 1})
                    fire(wing(sign), lock, 2, 15, sign * 22 * Math.cos(step * .23), .26f);
            }
            case STREAM -> {
                if (step % 2 == 0) fire(source, lead, 1, 0, 0, .43f);
                if (step == 16) fire(source, lock, width, 18, 0, .21f);
            }
            case LATTICE -> {
                if (step % 10 == 0) for (int i = -3; i <= 3; i++) {
                    if (i == hand * (step / 10 - 1)) continue;
                    Vec3 delta = flight.right.scale(i * 1.1);
                    fire(source.add(delta), lock.add(delta), 1, 0, 0, .26f);
                }
            }
            case MIRROR -> {
                if (step == 0 || step == 16) fire(wing(hand), echo, width, 11, 0, .29f);
                if (step == 8 || step == 24) fire(wing(-hand), lock, width, 11, 0, .29f);
            }
            case ORBIT -> {
                double angle = hand * step * .24;
                if (step % 3 == 0) fire(flight.at(3 * Math.sin(angle), 1.6 + Math.cos(angle), .7),
                        lock, 3, 14, 0, .25f);
            }
            case GATE -> {
                if (step % 6 == 0) for (int sign : new int[]{-1, 1}) {
                    Vec3 offset = flight.right.scale(sign * (3.5 - step * .11));
                    fire(source.add(offset), lock.add(offset), 3, 9, sign * 9, .26f);
                }
            }
            case AMBUSH -> {
                if (step == 0 || step == 14) {
                    Vec3 flank = lock.add(flight.right.scale((step == 0 ? hand : -hand) * 3.7));
                    fire(flank, lock, width, 17, 0, .21f);
                }
            }
            case VORTEX -> {
                if (step % 3 == 0) fire(source, lock, 6, 60, hand * step * 4, .18f + step * .003f);
            }
            case REWIND -> {
                if (step == 0) attacks.markFan(volley, source, lock, width + 2, 18, .25f);
                if (step == 14) for (var shot : volley) if (!shot.isRemoved()) {
                    shot.redirect(source.subtract(shot.position()).normalize().scale(.24));
                }
                if (step == 22) fire(source, echo, 3, 9, 0, .34f);
            }
        }
    }

    private Vec3 wing(int sign) { return flight.at(sign * 3.25, 1.5, .8); }

    private void fire(Vec3 pos, Vec3 aim, int count, double angle, double offset, float speed) {
        attacks.fan(pos, aim, count, angle, offset, speed);
    }
}

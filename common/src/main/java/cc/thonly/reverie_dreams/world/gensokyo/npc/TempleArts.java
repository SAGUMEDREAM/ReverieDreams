package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.MountainArts.BRASS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.MountainArts.INK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.MountainArts.IVORY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.MountainArts.TEAL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.MountainArts.fraction;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.MountainArts.oval;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.MountainArts.radial;

/** The temple cast and their rivals. Breakable objects are owned by the frame that produced them. */
final class TempleArts {
    private TempleArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("nazrin", "地下有宝", "抢先敲开转动的锁扣", TempleArts::nazrin));
        add.accept(new BossArt("tatara_kogasa", "伞里下雨", "绕到逆雨伞后，吓她一下", TempleArts::kogasa));
        add.accept(new BossArt("ichirin_unzan", "云山合掌", "击中指节，或朝手腕撤", TempleArts::ichirin));
        add.accept(new BossArt("mizuhashi_murasa", "抛锚后的潮水", "留意回潮，穿过抬起的锚链", TempleArts::murasa));
        add.accept(new BossArt("toramaru_shou", "万华归灯", "敲第一折的莲印，或走莲瓣间", TempleArts::shou));
        add.accept(new BossArt("hijiri_byakuren", "经卷尚未落地", "看经卷投影，等白莲回身接卷", TempleArts::byakuren));
        add.accept(new BossArt("houjuu_nue", "尚未命名的访客", "提前照亮飞物，走背离的那列", TempleArts::nue));
        add.accept(new BossArt("miyako_yoshika", "额头的敕令", "截断命令符，避开其余符令", TempleArts::yoshika));
        add.accept(new BossArt("kaku_seiga", "墙上的另一面", "看簪尖找出口，别打墨影", TempleArts::seiga));
    }

    private static void nazrin(BossArtFrame f) {
        // Seven samples vote for their densest cluster. A repeated position wins over a long sprint.
        if (f.t <= 24 && f.t % 4 == 0) f.points[f.t / 4] = f.target;
        if (f.t == 24) {
            int best = 0;
            for (int i = 0; i < 7; i++) {
                int score = 0;
                for (int j = 0; j < 7; j++) if (f.points[i].distanceToSqr(f.points[j]) < 1.44) score++;
                if (score > best) {
                    f.points[7] = f.points[i];
                    best = score;
                }
            }
            f.node(0, f.points[7], "宝箱锁扣");
            f.cue(DuelSound.GLINT);
        }
        if (f.broken(0)) {
            f.counter("抢先开箱");
            return;
        }
        if (f.t == 53) f.removeNode(0);
        Vec3 treasure = f.t < 24 ? f.target : f.points[7];
        if (f.nodeAt(0) != null) treasure = f.nodeAt(0);
        if (f.t < 35) {
            double cross = .74 - 1.1 * fraction(f.t, 0, 24);
            for (int sign = -1; sign <= 1; sign += 2)
                f.line(f.at(treasure, sign * .67, -.89), f.at(treasure, sign * cross, .9), f.color);
        }
        if (f.t < 24) return;
        if (f.t < 54) f.move(f.at(treasure, 0, -1.38));
        for (int i = 0; i < (f.hard ? 2 : 1); i++) {
            Vec3 box = f.at(treasure, f.side * i * 3.4, 0);
            for (int sign = -1; sign <= 1; sign += 2) {
                Vec3 corner = f.at(box, .66 * sign, .45);
                f.line(corner, f.at(corner, -1.32 * sign, 0), BRASS);
                f.line(corner, f.at(corner, 0, -.9), BRASS);
                double spin = i == 0 ? Math.sin(f.t * .31) : 1;
                f.dot(f.at(box, spin * sign * .26, .48), IVORY);
            }
        }
        if (f.t < 30 || f.t > 66) return;
        for (int i = 0; i < 4; i++)
            f.beam(treasure, radial(f, treasure, Math.PI * .5 * i, 5.2), .4, 0, f.t >= 54);
        if (f.t == 54) f.cue(DuelSound.BURST);
    }

    private static void kogasa(BossArtFrame f) {
        if (f.t == 0) f.veil(true);
        int real = f.hard && f.t < 18 ? -f.side : f.side;
        for (int col = -1; col <= 1; col++) {
            Vec3 canopy = f.at(f.start, 2.85 * col, -2.25).add(0, .86, 0);
            double size = fraction(f.t, 0, 9);
            f.line(canopy, canopy.add(0, -1.23, 0), INK);
            for (int i = -3; i <= 3; i++)
                f.dot(f.at(canopy, size * .35 * i, 0).add(0, -.14 * Math.abs(i), 0), 0xBD96D2);
            for (int j = 0; j < 4; j++) {
                int dir = col == real ? -1 : 1;
                double drop = Math.floorMod(dir * (f.t + j * 6), 16) * .094;
                f.dot(f.at(canopy, j % 2 == 0 ? .95 : -.95, 0).add(0, -.44 - drop, 0), f.color);
            }
        }
        Vec3 behind = f.at(f.start, real * 2.85, -2.94);
        if (f.t < 42) f.move(behind);
        if (f.t >= 18 && f.t < 42 && f.near(behind, 1.3)) {
            f.veil(false);
            f.counter("反被吓到");
            return;
        }
        if (f.t == 42) {
            f.veil(false);
            f.cue(DuelSound.SHIMMER);
        }
        if (f.t <= 30) f.points[0] = f.target;
        if (f.t >= 30 && f.t <= 66) {
            f.beam(behind, f.points[0], .54, 0, f.t >= 52);
            if (f.t >= 52) f.move(f.points[0]);
        }
    }

    private static void ichirin(BossArtFrame f) {
        if (f.t == 13) f.node(0, f.at(f.start, f.side * 2.8, -.95), "发令指节");
        if (f.t == 39) f.removeNode(0);
        boolean fist = f.broken(0);
        for (int sign = -1; sign <= 1; sign += 2) {
            boolean folded = sign == f.side && (fist || f.hard && f.t < 12);
            double stop = fist ? 1.55 : .37;
            double x = sign * (3.45 - (3.45 - stop) * fraction(f.t, 40, 54));
            Vec3 palm = f.at(f.start, x, 0);
            if (f.t >= 13 && f.t <= 57) {
                f.beam(f.at(palm, 0, -1.4), f.at(palm, 0, folded ? .3 : 1.75), .47, 0, f.t >= 40);
            }
            for (int finger = -2; finger <= 2; finger++) {
                Vec3 base = palm.add(0, finger * .31, 0);
                f.line(base, f.at(base, 0, folded ? .3 : 1.6 - Math.abs(finger) * .24), f.color);
                f.spark(base, ParticleTypes.CLOUD);
            }
        }
        if (f.t >= 39 && f.t <= 68 && !fist) {
            f.beam(f.start, f.at(f.start, 0, 6.5), .57, 1, f.t >= 57);
            if (f.t == 57) f.cue(DuelSound.PULSE);
        }
        if (f.t == 58 && fist) f.counter("云掌落空");
    }

    private static void murasa(BossArtFrame f) {
        if (f.t <= 11) {
            f.points[0] = f.target;
            double range = f.target.subtract(f.origin).horizontalDistance();
            f.points[1] = f.at(f.target, 0, -Math.clamp(range, 3.8, 6.2));
        }
        Vec3 anchor = f.points[0];
        Vec3 pivot = f.points[1];
        if (f.t < 38) f.disk(anchor, 1.36, 0, f.t >= 31);
        if (f.t == 31) f.cue(DuelSound.IMPACT);
        if (f.t < 11) return;
        int back = f.hard ? 68 : 66;
        double angle = f.side * .95 * (fraction(f.t, 34, 49) - fraction(f.t, back, 79));
        double length = pivot.distanceTo(anchor);
        Vec3 tip = radial(f, pivot, angle, length);
        Vec3 start = pivot.lerp(tip, .1 + .55 * fraction(f.t, back, 79));
        boolean returning = f.t >= 50;
        f.beam(start, tip, .39, returning ? 2 : 1, returning ? f.t >= back : f.t >= 34);
        if (f.t >= 16 && f.t < 35)
            for (int j = 1; j <= 7; j++) f.dot(radial(f, pivot, .95 * f.side * j / 7, length), TEAL);
        for (int i = 0; i < 8; i++) {
            Vec3 link = pivot.lerp(tip, i * .125);
            double lift = 1.9 * fraction(f.t - i, back - 1, back + 5);
            if (f.hard && f.t > 50 && f.t < back) lift = -.52 * Math.sin(i * .38);
            f.dot(link.add(0, lift, 0), IVORY);
        }
        if (f.t == back) f.cue(DuelSound.SURGE);
    }

    private static void shou(BossArtFrame f) {
        // One continuous light path. Turning the second mirror moves only the far reflection.
        Vec3[] path = f.points;
        if (f.t == 0) {
            path[0] = f.origin;
            path[1] = f.at(f.start, 1.7 * f.side, -2.46);
            path[2] = f.at(f.start, -2.2 * f.side, 1.65);
            path[3] = f.at(f.start, -1.7 * f.side, -2.46);
            path[4] = f.at(f.start, 2.2 * f.side, 1.65);
            f.node(0, path[1], "返照莲印");
            if (f.nodeAt(0) != null) path[1] = f.nodeAt(0);
        }
        if (f.hard && f.t <= 29) {
            double swing = fraction(f.t, 16, 29);
            path[3] = f.at(f.start, (-1.7 + 1.1 * swing) * f.side, -2.46 - .95 * swing);
            path[4] = f.at(f.start, (2.2 + .8 * swing) * f.side, 1.65 - .4 * swing);
        }
        if (f.t == 49) f.removeNode(0);
        if (f.broken(0)) {
            int tick = f.flags[0]++;
            if (tick == 0) f.cue(DuelSound.BLOCK);
            Vec3 returnRay = path[1].lerp(path[0], fraction(tick, 0, 9));
            f.line(path[1], returnRay, IVORY);
            f.ring(returnRay, .43, BRASS);
            if (tick == 9) f.counter("万华返照");
            return;
        }
        for (int j = 1; j <= 4; j++) {
            if (f.t < (j - 1) * 4) continue;
            int fire = 51 + (j - 1) * 4;
            if (f.t >= fire + 9) continue;
            if (f.t < 29) f.line(path[j - 1], path[j], BRASS);
            else f.beam(path[j - 1], path[j], .32, 0, f.t >= fire);
            if (f.t == fire) f.cue(DuelSound.BEAM);
            if (j == 4) continue;
            double rx = j == 2 && f.hard ? .4 * Math.abs(Math.cos(Math.PI * fraction(f.t, 16, 29))) : .4;
            Vec3 mirror = path[j].add(0, .35, 0);
            if (j == 1 && f.t < 49 && f.nodeAt(0) != null) {
                Vec3 seal = path[1].add(0, .07, 0);
                for (int sign = -1; sign <= 1; sign += 2) {
                    Vec3 corner = f.at(seal, .31 * sign, 0);
                    f.line(corner, seal.add(0, -.39, 0), BRASS);
                    f.line(corner, seal.add(0, .39, 0), IVORY);
                }
            }
            oval(f, mirror, rx, .56, BRASS, 7);
            double fold = fraction(f.t, 29, fire);
            for (int petal = -1; petal <= 1; petal++) {
                double width = petal * (.88 - .61 * fold);
                Vec3 crown = f.at(mirror, width, 0).add(0, .68 + .43 * fold - .25 * Math.abs(width), 0);
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 lip = f.at(mirror.lerp(crown, .44), .23 * side, 0);
                    f.line(mirror, lip, 0xDE91AB);
                    f.line(lip, crown, 0xF0B9CB);
                }
            }
        }
        if (f.t == 29) f.cue(DuelSound.GLINT);
    }

    private static void byakuren(BossArtFrame f) {
        int t = f.t;
        if (t == 0) {
            f.points[0] = f.origin;
            f.points[1] = f.start;
            f.points[2] = f.at(f.start, 3.7 * f.side, -1.15);
            f.points[3] = f.origin;
        }
        if (f.hard && t <= 42) f.points[3] = f.at(f.origin, f.side * fraction(t, 13, 42) * 2.2, 0);
        Vec3 shadow = f.points[3];
        Vec3 roll = shadow.add(0, .35 + 2.4 * Math.sin(Math.PI * fraction(t, 0, 73)), 0);
        double width = .25 + 1.2 * Math.sin(Math.PI * fraction(t, 0, 73));
        f.line(f.at(roll, -width, 0), f.at(roll, width, 0), IVORY);
        f.ring(shadow.add(0, -.61, 0), .68, INK);
        for (int step = 0; step < 3; step++) {
            int age = t - (23 + step * 19);
            if (age < -18 || age > 12) continue;
            Vec3 from = f.points[step], to = f.points[step + 1];
            f.beam(from, to, .46, step, age >= 0);
            if (age == 0) f.cue(DuelSound.DASH);
            if (age >= 0) f.move(to);
        }
        if (t == 73) f.flags[0] = f.hits;
        if (t > 73 && !f.struck() && f.hits > f.flags[0]) f.counter("截住经卷");
    }

    private static void nue(BossArtFrame f) {
        for (int i = -1; i <= 1; i++) {
            int direction = i == f.side ? -1 : 1;
            Vec3 from = f.at(f.start, i * 2.36, -2.4);
            Vec3 to = f.at(f.start, -i * .65, 2.6);
            if (direction == -1) to = f.at(from, 0, -4);
            int scan = Math.max(f.hits > 0 ? 3 : 0, f.t / 10);
            Vec3 body = from.lerp(to, fraction(f.t, 50, 70));
            int shell = f.hard && f.t >= 57 ? -i : i;
            oval(f, body, .53, shell == 0 ? .44 : .21, scan > 0 ? f.color : INK, 7);
            if (scan >= 2) f.dot(f.at(body, 0, direction * .47), IVORY);
            if (scan >= 3) {
                f.line(body, f.at(body, 0, -direction * .83), TEAL);
                if (f.t < 70) f.beam(from, to, .39, 0, f.t >= 50);
            }
        }
        if (f.t < 31) {
            Vec3 sweep = f.at(f.start, 0, -3.45 + f.t % 10 * .23);
            f.line(f.at(sweep, -3.2, 0), f.at(sweep, 3.2, 0), TEAL);
            if (f.t % 10 == 0) f.cue(DuelSound.PIN);
        }
    }

    private static void yoshika(BossArtFrame f) {
        int orders = f.hard ? 2 : 1;
        for (int i = 0; i < orders; i++) {
            int age = f.t - 31 * i;
            if (age < 0 || age > 46) continue;
            boolean leap = (f.cycle + i) % 2 == 0;
            if (age == 0) {
                f.points[i] = f.body();
                f.points[2 + i] = f.target;
                f.node(i, f.at(f.body().lerp(f.target, .6), (i == 0 ? 1 : -1) * 1.36, 0), leap ? "蹦跳符" : "吞食符");
            }
            if (age == 26) f.removeNode(i);
            if (f.broken(i)) {
                if (age == 31) {
                    if (orders == 1 || i == 1 && f.broken(0)) {
                        f.counter("符令断绝");
                        return;
                    }
                    f.cue(DuelSound.EXPIRE);
                }
                continue;
            }
            Vec3 origin = f.points[i];
            Vec3 aim = f.points[2 + i];
            if (f.nodeAt(i) != null && age <= 31) {
                Vec3 seal = f.nodeAt(i).lerp(origin.add(0, .56, 0), fraction(age, 15, 31));
                f.line(seal, seal.add(0, .53, 0), IVORY);
                f.dot(seal.add(0, .3, 0), 0xC94652);
            }
            if (leap) {
                f.disk(aim, 1.63, i, age >= 38);
                if (age >= 27) f.move(aim.add(0, Math.sin(Math.PI * fraction(age, 27, 38)) * 1.3, 0));
            } else {
                f.beam(aim, origin, .45, i, age >= 31);
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 source = f.at(aim, side * 2.7, .84);
                    f.beam(source, origin, .36, i, age >= 31);
                    f.spark(source.lerp(origin, fraction(age, 31, 46)), ParticleTypes.SOUL_FIRE_FLAME);
                }
            }
        }
    }

    private static void seiga(BossArtFrame f) {
        if (f.t == 0) f.veil(true);
        Vec3 shade = f.at(f.start, -f.side * 3.6, -2.1);
        int wall = f.hard && f.t >= 25 ? 0 : f.side;
        Vec3 exit = f.at(f.start, wall * 3.6, -2.1);
        for (int i = -1; i <= 1; i++) {
            Vec3 base = f.at(f.start, i * 3.6, -2.1);
            for (int side = -1; side <= 1; side += 2) {
                Vec3 edge = f.at(base, side * 1.16, 0);
                f.line(edge.add(0, -.56, 0), edge.add(0, 1.32, 0), f.color);
            }
            f.line(f.at(base, -1.16, 0).add(0, 1.32, 0), f.at(base, 1.16, 0).add(0, 1.32, 0), IVORY);
        }
        if (f.hard && f.t >= 16 && f.t <= 25) f.line(f.at(f.start, f.side * 3.6, -2.1), f.at(f.start, 0, -2.1), INK);
        f.line(exit, f.at(exit, .4, .85).add(0, .66, 0), BRASS);
        if (f.t <= 46) f.move(exit);
        if (f.t == 44) f.veil(false);
        if (f.t <= 28) f.points[0] = f.target;
        if (f.t >= 28 && f.t <= 62) f.beam(exit, f.points[0], .48, 0, f.t >= 48);
        // The ink silhouette is a trap, never a rewarded breakable target.
        if (f.flags[0] == 0 && f.t < 44) {
            f.line(shade.add(0, -.66, 0), shade.add(0, .57, 0), INK);
            oval(f, shade.add(0, .78, 0), .35, .3, INK, 7);
            Vec3 delta = shade.subtract(f.target).multiply(1, 0, 1);
            if (f.t >= 10 && f.firing() && delta.lengthSqr() <= 36 && delta.normalize().dot(f.gaze()) > .98
                    && f.clip(f.target, shade).distanceToSqr(shade) < .001) {
                f.flags[0] = f.t;
                f.hint("墨影破裂 · 离开墨圈");
            }
        }
        if (f.flags[0] > 0 && f.t <= f.flags[0] + 24) {
            f.spark(shade, ParticleTypes.SQUID_INK);
            f.disk(shade, 1.75, 1, f.t >= f.flags[0] + 18);
        }
        if (f.t >= 48 && f.t < 59) f.move(f.points[0]);
    }
}

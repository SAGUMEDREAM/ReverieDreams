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

/** The shrine and canal encounters capture player inputs before committing their attacks. */
final class ShrineArts {
    private ShrineArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("soga_no_toziko", "雷走屋脊", "把雷钉带成回头弯", ShrineArts::tojiko));
        add.accept(new BossArt("mononobe_no_futo", "碎盘点灯", "击偏带鞋印的盘子", ShrineArts::futo));
        add.accept(new BossArt("toyosatomimi_no_miko", "听见十种愿望", "出手引直箭，冲刺引横波，停手留空", ShrineArts::miko));
        add.accept(new BossArt("hutatsuiwa_mamizou", "百狸借影", "找慢半拍的尾巴再开火", ShrineArts::mamizou));
        add.accept(new BossArt("wakasagihime", "鱼群逆流", "跟鱼尾游，翻鳞时切入", ShrineArts::wakasagihime));
        add.accept(new BossArt("sekibanki", "请看这边", "眨眼记位，锁定后换边", ShrineArts::sekibanki));
        add.accept(new BossArt("imaizumi_kagerou", "月光割开的林道", "引她踏入竹影，长爪向侧面躲", ShrineArts::kagerou));
    }

    private static void tojiko(BossArtFrame f) {
        int count = f.hard ? 6 : 5;
        if (f.t <= 36 && f.t % 9 == 0) {
            f.points[f.t / 9] = f.target;
            f.cue(DuelSound.PIN);
        }
        if (f.hard && f.t == 18) f.points[5] = f.at(f.start, f.side * 2.65, -1.15);
        for (int i = 0; i < count; i++) {
            Vec3 nail = f.points[i];
            if (nail == null) continue;
            f.line(nail.add(0, -.56, 0), nail.add(0, 1.08, 0), f.color);
            f.dot(nail.add(0, 1.08, 0), i == 5 ? BRASS : IVORY);
        }
        if (f.t < 36) return;
        // Lay out the whole route once. Revisiting the same point must not loop the chain.
        if (f.t == 36) {
            int used = 1;
            for (int i = 1; i < count; i++) {
                Vec3 last = f.points[f.flags[i - 1]];
                double best = Double.POSITIVE_INFINITY;
                for (int j = 1; j < count; j++) {
                    if ((used & (1 << j)) != 0) continue;
                    double distance = last.distanceToSqr(f.points[j]);
                    if (distance < best) {
                        f.flags[i] = j;
                        best = distance;
                    }
                }
                used |= 1 << f.flags[i];
            }
        }
        if (f.t < 59) f.disk(f.points[0], 1.25, 0, f.t >= 55);
        for (int i = 1; i < count; i++) {
            int fire = 55 + i * 4;
            if (f.t >= fire + 4) continue;
            Vec3 previous = f.points[f.flags[i - 1]];
            Vec3 next = f.points[f.flags[i]];
            if (previous.distanceToSqr(next) > .12) f.beam(previous, next, .4, 0, f.t >= fire);
            else f.disk(next, .86, 0, f.t >= fire);
            if (f.hard && f.t >= fire - 19 && f.t < fire - 15)
                f.spark(previous.lerp(next, fraction(f.t, fire - 19, fire - 15)), ParticleTypes.ELECTRIC_SPARK);
            if (f.t == fire) f.cue(DuelSound.CRACK);
        }
    }

    private static void futo(BossArtFrame f) {
        if (f.t == 0) {
            f.points[0] = f.at(f.start, 1.82 * f.side, -1.25);
            f.node(0, f.points[0], "足印盘");
            if (f.nodeAt(0) != null) f.points[0] = f.nodeAt(0);
        }
        if (f.t == 27) f.removeNode(0);
        Vec3 dish = f.points[0];
        Vec3 fire = f.broken(0) ? f.at(dish, f.side * 3.8, 1.6) : f.start;
        int plates = f.hard ? 2 : 1;
        for (int i = 0; i < plates; i++) {
            Vec3 plate = i == 0 ? dish : f.at(f.start, -f.side * 2, -.95);
            f.ring(plate, .79, IVORY);
            f.dot(radial(f, plate, f.t * .31, .66), BRASS);
            f.line(plate, i == 0 ? fire : f.at(plate, -f.side * 2, 1.4), BRASS);
            if (i == 0) {
                f.dot(plate.add(0, .25, 0), INK);
                f.dot(f.at(plate, 0, .3).add(0, .25, 0), INK);
            }
        }
        if (f.t >= 24 && f.t < 48) f.move(dish);
        if (f.t >= 27 && f.t <= 62) {
            f.disk(fire, 1.63, 0, f.t >= 47);
            if (!f.broken(0)) f.disk(dish, 1.16, 0, f.t >= 47);
        }
        if (f.t == 47) f.cue(DuelSound.IMPACT);
        if (f.t >= 47 && f.t < 60) {
            double radius = fraction(f.t, 47, 59) * 1.75;
            for (int i = 0; i < 8; i++) f.dot(radial(f, dish, Math.TAU * i / 8, radius), IVORY);
            f.spark(radial(f, fire, f.t, 1.6), ParticleTypes.FLAME);
        }
        if (f.t == 63 && f.broken(0)) f.counter("飞盘脱靶");
    }

    private static void miko(BossArtFrame f) {
        // Ten samples, including silent beats. The baton sweeps only once before the first reply.
        if (f.t <= 27 && f.t % 3 == 0) {
            int beat = f.t / 3;
            f.flags[beat] = f.dashes > f.flags[10] ? 2 : f.firing() ? 1 : 0;
            f.flags[10] = f.dashes;
            f.points[beat] = f.target;
        }
        if (f.t >= 10 && f.t < 34)
            f.beam(f.at(f.start, -2, 0), f.at(f.start, 2, 0), .29, 0, f.t >= 30);
        for (int i = 0; i <= Math.min(f.t / 3, 9); i++) {
            Vec3 halo = f.at(f.origin, (i - 4.5) * .82, 0).add(0, 1.83 - .032 * (i - 4.5) * (i - 4.5), 0);
            int type = f.flags[i];
            int color = type == 2 ? TEAL : type == 1 ? BRASS : IVORY;
            oval(f, halo, .28, .28, color, 4);
            if (type == 1) f.line(halo.add(0, -.21, 0), halo.add(0, .21, 0), color);
            if (type == 2) f.line(f.at(halo, -.21, 0), f.at(halo, .21, 0), color);
            if (f.hard && i >= 7 && f.t >= 49) f.dot(halo.add(0, .45, 0), IVORY);
        }
        int replies = f.hard ? 13 : 10;
        for (int i = 0; i < replies; i++) {
            int age = f.t - (38 + 3 * i);
            if (age < -16 || age > 1) continue;
            int beat = i > 9 ? i - 3 : i;
            Vec3 aim = f.points[beat];
            int pulse = 1 + i / 5;
            switch (f.flags[beat]) {
                case 1 -> f.beam(f.origin, f.at(aim, 0, 1.6), .3, pulse, age >= 0);
                case 2 -> f.beam(f.at(aim, -2.6, 0), f.at(aim, 2.6, 0), .3, pulse, age >= 0);
                default -> {
                    if (age == 0) f.ring(aim, .72, IVORY);
                }
            }
            if (age == 0 && f.flags[beat] != 0) f.cue(DuelSound.NEEDLE);
        }
    }

    private static void mamizou(BossArtFrame f) {
        if (f.t == 0) f.veil(true);
        if (f.t == 49) f.veil(false);
        int real = Math.floorMod(f.cycle + f.side, 4);
        int turn = f.hard ? 26 : 15;
        if (f.hard && f.t < 26) real = (real + 1) % 4;
        for (int i = 0; i < 4; i++) {
            Vec3 shape = f.at(f.start, (i - 1.5) * 2.28, -2.63);
            if (f.t < 53) {
                int motion = f.t - (i == real ? 7 : 0);
                double flip = fraction(motion, 15, 22) - (f.hard ? fraction(motion, 26, 33) : 0);
                Vec3 tail = f.at(shape, (.77 - 1.54 * flip) * f.side, -.31);
                oval(f, shape.add(0, .56, 0), .36, .31, BRASS, 5);
                f.line(shape.add(0, .22, 0), shape.add(0, -.58, 0), INK);
                f.line(shape.add(0, -.58, 0), tail, f.color);
                f.dot(tail.add(0, .24, 0), IVORY);
            }
            if (i == real) {
                if (f.t < 49) f.move(shape);
                if (f.t >= turn + 6 && f.t < 49 && f.firing() && f.near(shape, 8)) {
                    Vec3 toReal = shape.subtract(f.target).multiply(1, 0, 1).normalize();
                    if (toReal.dot(f.gaze()) > .989 && f.clip(f.target, shape).distanceToSqr(shape) < .001) {
                        f.counter("识破真身");
                        return;
                    }
                }
            }
            if (f.t >= 34 && f.t < 67) {
                Vec3 end = f.at(f.start, (1.5 - i) * 2.28, 2.63);
                f.beam(shape, end, .32, 0, f.t >= 54);
            }
        }
        if (f.t == 54) f.cue(DuelSound.FAN);
    }

    private static void wakasagihime(BossArtFrame f) {
        Vec3 center = f.at(f.start, 0, -3.14);
        for (int school = 0; school < 2; school++) {
            int flip = f.hard && school == 1 ? 57 : 51;
            double current = 1.25 * fraction(f.t, 12, flip) - 1.34 * fraction(f.t, flip, 76);
            double angle = school * Math.PI + (current - .75) * f.side;
            Vec3 tail = radial(f, center, angle - .88, 3.14);
            for (int j = 1; j <= 3; j++) {
                Vec3 head = radial(f, center, angle - .88 + j * .59, 3.14);
                if (f.t >= 8 && f.t < 76) f.beam(tail, head, .34, 0, f.t >= 33);
                Vec3 face = (f.t < flip) == (f.side > 0) ? head : tail;
                f.dot(face.add(0, .26, 0), Math.abs(f.t - flip) < 4 ? IVORY : f.color);
                f.spark(face, ParticleTypes.SPLASH);
                tail = head;
            }
            if (f.t == flip && (school == 0 || f.hard)) f.cue(DuelSound.SHIMMER);
        }
    }

    private static void sekibanki(BossArtFrame f) {
        for (int head = 0; head < 3; head++) {
            int lock = 8 + head * 13;
            if (head == 0 && f.hard && f.t > 36) lock = 44;
            if (f.t == lock) {
                f.points[head] = f.target;
                f.cue(DuelSound.PIN);
            }
            Vec3 source = f.at(f.start, (head - 1) * 3.4, head == 1 ? -4.8 : -1.9);
            Vec3 face = source.add(0, .38, 0);
            oval(f, face, .52, .51, f.color, 8);
            for (int side = -1; side <= 1; side += 2) {
                Vec3 eye = f.at(face, .19 * side, .04);
                if (f.t < lock && f.t > lock - 5)
                    f.line(f.at(eye, -.12, 0), f.at(eye, .12, 0), IVORY);
                else f.dot(eye, IVORY);
            }
            if (f.t >= lock && f.t < 71) {
                Vec3 aim = f.points[head];
                Vec3 end = aim.add(aim.subtract(source).normalize().scale(1.5));
                f.beam(source, end, .37, 0, f.t >= 62);
                if (f.t == 62) f.fan(source, end, 3, 7, .33);
            }
        }
    }

    private static void kagerou(BossArtFrame f) {
        int age = f.hard && f.t >= 40 ? f.t - 40 : f.t;
        int sign = age == f.t ? f.side : -f.side;
        int lock = f.hard ? 11 : 26;
        int fire = f.hard ? 29 : 49;
        if (age > fire + 13) return;
        if (age == 0) f.points[0] = f.body();
        Vec3 from = f.points[0];
        double offset = sign * (3.5 - 7.0 * fraction(age, 0, lock * 2));
        Vec3 moon = f.at(from, offset, 0);
        f.line(f.at(moon, 0, -1.55), f.at(moon, 0, 4.8), IVORY);
        for (int j = -2; j <= 2; j++) {
            Vec3 stem = f.at(from, j * 1.64, .64);
            f.line(stem.add(0, -.55, 0), stem.add(0, 1.64, 0), INK);
        }
        if (age <= lock) {
            Vec3 to = f.target.subtract(from);
            Vec3 paw = from.add(to.normalize().scale(Math.min(1.48, to.length())));
            f.points[1] = paw;
            boolean lit = Math.abs(paw.subtract(moon).dot(f.right)) < .84;
            f.points[2] = paw.add(to.normalize().scale(lit ? 6.45 : 2.2));
            f.flags[0] = lit ? 1 : 0;
        }
        Vec3 paw = f.points[1];
        Vec3 end = f.points[2];
        if (age < lock) f.move(paw);
        if (age == lock) f.hint(f.flags[0] == 1 ? "月下长扑 · 横移" : "竹影短跳 · 抢到侧面");
        if (age >= lock) {
            f.beam(paw, end, .5, sign == f.side ? 0 : 1, age >= fire);
            for (int i = -1; i <= 1; i++) {
                Vec3 claw = f.at(paw, i * .22, 0).add(0, -.5, 0);
                f.line(claw, claw.add(end.subtract(paw).scale(.43)), BRASS);
            }
        }
        if (age == fire) f.cue(DuelSound.DASH);
        if (age >= fire) f.move(end);
    }
}

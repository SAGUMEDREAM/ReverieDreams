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

/** Eight underground arts, including the return route of each solar flare. */
final class UnderworldArts {
    private UnderworldArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("kisume", "井绳荡秋千", "锁井绳后横穿，避开回摆", UnderworldArts::kisume));
        add.accept(new BossArt("kurodani_yamame", "蛛丝上的露珠", "击破蛛结，趁露珠未落穿网", UnderworldArts::yamame));
        add.accept(new BossArt("mizuhashi_parsee", "桥的另一边", "倒影照着你的瞄准方向开火", UnderworldArts::parsee));
        add.accept(new BossArt("hoshiguma_yugi", "一滴也别洒", "看酒面躲三拳，打支撑脚", UnderworldArts::yugi));
        add.accept(new BossArt("komeiji_satori", "你已经想好往哪躲了", "眼闭后反向走，打破预言", UnderworldArts::satori));
        add.accept(new BossArt("kaenbyou_rin", "猫车过弯", "急弯贴内侧，让过脱钩的车", UnderworldArts::rin));
        add.accept(new BossArt("reiuji_utsuh", "太阳坠落之前", "迎着最后一道回火穿日冕", UnderworldArts::utsuho));
        add.accept(new BossArt("komeiji_koishi", "谁站在花丛里", "看脚印，横穿最后一行", UnderworldArts::koishi));
    }

    private static void kisume(BossArtFrame f) {
        if (f.t <= 12) f.points[0] = f.target;
        Vec3 pit = f.points[0];
        Vec3 pivot = f.at(pit, -f.side * 1.7, -2.1);
        Vec3 end = pivot.add(pivot.subtract(pit));
        Vec3 rope = pivot.add(0, 3.5, 0);
        double arc = Math.sin(fraction(f.t, 36, 77) * Math.PI);
        Vec3 bucket = pit.lerp(end, arc).add(0, 2.7 * (1 - fraction(f.t, 15, 35)) + .7 * arc, 0);
        if (f.t < 39) f.disk(pit, 1.35, 0, f.t >= 35);
        if (f.t >= 20 && f.t <= 53) f.beam(pit, end, .46, 1, f.t >= 44);
        if (f.t >= 54) {
            f.beam(end, pit, .46, 2, f.t >= 71);
            if (f.hard) f.beam(end, f.at(pit, -2.5 * f.side, 0), .31, 2, f.t >= 71);
        }
        f.line(rope, bucket.add(0, .55, 0), BRASS);
        f.ring(bucket.add(0, .42, 0), .55, f.color);
        f.ring(bucket.add(0, -.36, 0), .42, INK);
        for (int sign = -1; sign <= 1; sign += 2) {
            f.line(f.at(bucket, sign * .55, 0).add(0, .42, 0), f.at(bucket, sign * .42, 0).add(0, -.36, 0), BRASS);
            if (f.t > 35) f.spark(f.at(bucket, sign * .3, 0).add(0, -.36, 0), ParticleTypes.SPLASH);
        }
        if (f.t == 35) f.cue(DuelSound.IMPACT);
    }

    private static void yamame(BossArtFrame f) {
        if (f.t == 3) f.node(0, f.at(f.start, -.9 * f.side, -1.85), "蛛结");
        Vec3 knot = f.nodeAt(0);
        if (knot == null) knot = f.at(f.start, -.9 * f.side, -1.85);
        if (f.t == 42) f.removeNode(0);
        if (f.broken(0)) {
            f.counter("蛛网松脱");
            return;
        }
        f.line(f.origin, knot, IVORY);
        double vibration = .24 * Math.sin(f.t * .73);
        f.dot(knot.add(0, .58 + vibration, 0), f.color);
        int rays = f.hard ? 5 : 3;
        for (int i = 0; i < rays; i++) {
            int fire = 43 + i * 6;
            if (f.t >= fire + 7) continue;
            double dx = (i - 1) * 2.8;
            Vec3 end = i < 3 ? f.at(f.start, dx, 3.4) : f.at(f.start, (i == 3 ? 1 : -1) * 4, -1.15);
            if (f.t < fire - 24) f.line(knot, end, IVORY);
            else f.beam(knot, end, .3, i / 3, f.t >= fire);
            for (int j = 1; j < 4; j++) {
                double shake = vibration * fraction(f.t, fire - 18, fire - 4);
                double fall = .13 * Math.max(0, f.t - fire);
                f.dot(knot.lerp(end, j * .25).add(0, .55 + shake - fall, 0), TEAL);
            }
            if (f.t == fire) f.cue(DuelSound.NEEDLE);
        }
    }

    private static void parsee(BossArtFrame f) {
        int lock = f.hard ? 37 : 26;
        if (f.t <= lock) {
            double x = f.target.subtract(f.start).dot(f.right);
            f.points[0] = f.at(f.target, -2 * x * (1 - fraction(f.t, 16, lock)), 0);
            if (f.t == 0 || f.firing() || f.hard && f.t == lock) f.points[1] = f.gaze();
            f.ring(f.points[0].add(0, -.6, 0), 2.7 * (1 - fraction(f.t, 0, lock)) + .25, TEAL);
        }
        Vec3 reflection = f.points[0];
        Vec3 hand = reflection.add(f.points[1].scale(.65));
        f.line(reflection.add(0, -.66, 0), reflection.add(0, .54, 0), f.color);
        f.line(reflection, hand, f.color);
        if (f.t == lock) f.cue(DuelSound.GLINT);
        if (f.t < lock || f.t >= lock + 34) return;
        for (int i = -1; i <= 1; i++) {
            Vec3 aim = reflection.add(f.points[1].yRot(i * .38f).scale(6));
            f.beam(reflection, aim, .36, 0, f.t >= lock + 21);
        }
        if (f.t == lock + 21) f.cue(DuelSound.FAN);
        if (f.t == lock + 33 && !f.struck() && f.target.subtract(reflection).dot(f.points[1]) < -1)
            f.counter("绕过倒影");
    }

    private static void yugi(BossArtFrame f) {
        int last = f.hard ? 60 : 54;
        for (int i = 0; i < 3; i++) {
            int fire = i == 2 ? last : 22 + 16 * i;
            int age = f.t - fire;
            if (age < -20 || age > 7) continue;
            int side = i == 1 ? -f.side : f.side;
            if (age == -20) {
                f.points[2 * i] = f.body();
                f.points[2 * i + 1] = f.at(f.target, side * .4, 0);
            }
            Vec3 from = f.points[2 * i];
            Vec3 foot = f.points[2 * i + 1];
            if (age < 5) f.beam(from, foot, .51, i, age >= 0);
            if (age >= -16) f.disk(foot, 1.22, i, age >= 2);
            if (age >= 0) f.move(foot);
            if (age == 0) f.cue(DuelSound.PULSE);
            Vec3 cup = f.at(f.body(), f.side, .25).add(0, .6, 0);
            f.line(f.at(cup, -.45, 0).add(0, .2 * side, 0), f.at(cup, .45, 0).add(0, -.2 * side, 0), BRASS);
            f.dot(f.at(cup, .45 * side, 0).add(0, -.15 - .8 * fraction(age, -7, 0), 0), IVORY);
        }
        if (f.t == last + 8 && !f.struck()) f.node(0, f.at(f.body(), -.75 * f.side, .7).add(0, -.33, 0), "支撑脚");
        if (f.broken(0)) f.counter("双手扶杯");
    }

    private static void satori(BossArtFrame f) {
        Vec3 eye = f.at(f.origin, -.55, .32).add(0, .97, 0);
        if (f.t <= 27) {
            Vec3 first = f.past(11).subtract(f.past(22)).multiply(1, 0, 1);
            Vec3 second = f.target.subtract(f.past(11)).multiply(1, 0, 1);
            Vec3 lead = second.scale(.75).add(first.scale(.42));
            if (lead.lengthSqr() > 7.84) lead = lead.normalize().scale(2.8);
            if (f.hard && second.lengthSqr() < .15) lead = Vec3.ZERO;
            f.points[0] = f.clip(f.target, f.target.add(lead));
            f.line(f.target, f.points[0], INK);
            f.line(f.points[0].add(0, -.5, 0), f.points[0].add(0, .6, 0), f.color);
        }
        double close = fraction(f.t, 18, 27);
        oval(f, eye, .67, .42 * (1 - close) + .035, f.color, 10);
        Vec3 prediction = f.points[0];
        if (f.t == 27) {
            f.cue(DuelSound.FOCUS);
            f.hint("眼已闭 · 离开预言落点");
        }
        if (f.t >= 27 && f.t < 56) {
            f.disk(prediction, 1.55, 0, f.t >= 48);
            f.beam(f.origin, prediction, .45, 0, f.t >= 48);
        }
        if (f.t == 48) f.cue(DuelSound.BEAM);
        if (f.t == 56 && !f.struck()) f.node(0, prediction, "预言之心");
        if (f.broken(0)) {
            f.counter("预言落空");
            return;
        }
        if (f.nodeAt(0) != null) f.spark(f.nodeAt(0), ParticleTypes.HEART);
    }

    private static void rin(BossArtFrame f) {
        if (f.t <= 26) {
            f.points[0] = f.target;
            Vec3 tangent = f.target.subtract(f.past(9)).multiply(1, 0, 1);
            if (tangent.lengthSqr() >= .25) f.points[1] = tangent.normalize();
        }
        Vec3 bend = f.points[0];
        Vec3 tangent = f.points[1] == null ? f.right.scale(f.side) : f.points[1];
        Vec3 exit = bend.add(tangent.scale(4));
        for (int car = 0; car < 4; car++) {
            int detach = 45 + car * 4 + (f.hard && car == 3 ? 8 : 0);
            if (f.t > detach + 7) continue;
            Vec3 rail = bend.add(tangent.yRot(car * .3f).scale(5.5));
            double run = fraction(f.t, detach - 33, detach);
            Vec3 soul = f.origin.lerp(bend, run).add(0, Math.sin(Math.PI * run) + .12 * car, 0);
            f.spark(soul, ParticleTypes.SOUL_FIRE_FLAME);
            if (f.hard && car == 3) oval(f, soul, .36, .31, BRASS, 6);
            if (f.t >= 26) f.beam(bend, rail, .33, car / 3, f.t >= detach);
        }
        if (f.t >= 26 && f.t <= 57) f.move(bend);
        if (f.t >= 48) {
            f.beam(exit, f.origin, .45, 2, f.t >= 69);
            if (f.t > 57) f.move(f.t <= 68 ? exit : f.origin);
        }
        if (f.t == 69) f.cue(DuelSound.DASH);
    }

    private static void utsuho(BossArtFrame f) {
        // Keep the gap accessible even if the boss started high in the air or directly on a player.
        if (f.t == 0) {
            double range = f.start.subtract(f.origin).horizontalDistance();
            f.points[0] = f.clip(f.start, f.at(f.start, 0, -Math.clamp(range, 4.5, 7.5)));
        }
        Vec3 core = f.points[0];
        Vec3 sun = core.add(0, .15 + 1.8 * fraction(f.t, 0, 15) - 1.8 * fraction(f.t, 24, 32), 0);
        if (f.t < 27) {
            double charge = fraction(f.t, 0, 26);
            oval(f, sun, .45 + charge, .45 + charge, f.color, 15);
            oval(f, sun, .2 + charge * .54, .2 + charge * .54, IVORY, 9);
            Vec3 previous = sun.add(0, .4 + charge * .64, 0);
            for (int i = 1; i <= 36; i++) {
                double a = Math.TAU * i / 36;
                Vec3 point = sun.add(f.right.scale(Math.sin(a) * (.4 + charge * .64)))
                        .add(0, Math.cos(a) * (.4 + charge * .64), 0);
                f.line(previous, point, 0xFF8B3B);
                if (i % 3 == 0) {
                    Vec3 flare = point.add(point.subtract(sun).scale(.46 + .11 * Math.sin(f.t * .4 + i)));
                    f.line(point, flare, BRASS);
                    f.line(flare, previous, 0xFF6931);
                }
                previous = point;
            }
            for (int i = 1; i <= 8; i++) {
                double angle = Math.TAU * i / 9;
                double rise = fraction(f.t, 0, 12);
                double fall = fraction(f.t, 10 + i, 18 + i);
                Vec3 fire = radial(f, core, angle, 5.6 * (rise - fall)).lerp(sun, fall);
                f.spark(fire, ParticleTypes.FLAME);
                f.dot(fire, BRASS);
            }
        }
        if (f.t == 15) f.cue(DuelSound.SURGE);
        if (f.t == 26) f.hint("循回火迎向日轮 · 炮管排热时还击");
        if (f.t == 32 || f.hard && f.t == 65) f.cue(DuelSound.IMPACT);
        // The first slit is deliberately off axis. The second one shifts by about one block at mid range.
        corona(f, core, sun, 32, .56 * f.side, 0);
        if (f.hard) corona(f, core, sun, 65, .35 * f.side, 1);
        if (f.t >= (f.hard ? 75 : 53)) {
            f.spark(f.at(f.body(), .6, .26), ParticleTypes.CLOUD);
            if (!f.struck() && f.near(core, 2.1)) f.counter("炉心冷却");
        }
    }

    private static void corona(BossArtFrame f, Vec3 core, Vec3 sun, int release, double angle, int pulse) {
        int age = f.t - release;
        if (age < -17 || age > 14) return;
        double gap = f.lunatic ? .43 : .52;
        Vec3 mark = radial(f, core, angle, 8.5);
        if (age < 0) {
            Vec3 fire = mark.lerp(sun, fraction(age, -17, -5));
            if (age <= -5) {
                f.dot(fire, IVORY);
                f.spark(fire, ParticleTypes.FLAME);
            }
            if (age >= -5) {
                for (int i = 0; i < 10; i++) {
                    double a = angle + gap + (Math.TAU - 2 * gap) * i / 10;
                    Vec3 tooth = radial(f, core, a, 1.6);
                    f.line(tooth, radial(f, core, a + .21, 1.7 + .55 * fraction(age, -5, 0)), BRASS);
                }
            }
            f.line(mark, core, TEAL);
            for (int i = -1; i <= 1; i += 2)
                f.line(radial(f, core, angle + gap * i, 2.4), radial(f, core, angle + gap * i, 6.5), BRASS);
        }
        // Every chord of a layer shares a hit key, including the corners.
        double radius = 1.6 + 8.4 * fraction(age, 0, 14);
        Vec3 previous = radial(f, core, angle + gap, radius);
        for (int j = 1; j <= 18; j++) {
            double arc = angle + gap + (Math.TAU - 2 * gap) * j / 18;
            Vec3 next = radial(f, core, arc, radius);
            f.beam(previous, next, .33, pulse, age >= 0);
            if (age >= 0 && (j & 1) == 1) {
                Vec3 flare = previous.lerp(next, .37).add(0, .39 + .27 * Math.sin(age * .53 + j), 0);
                f.line(previous, flare, 0xFF8233);
                f.line(flare, previous.lerp(next, .61), BRASS);
            }
            previous = next;
        }
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 tip = radial(f, core, angle + gap * sign, radius);
            f.line(tip, tip.add(0, .84, 0), TEAL);
            f.dot(tip.add(0, .84, 0), TEAL);
        }
    }

    private static void koishi(BossArtFrame f) {
        if (f.t == 0) f.veil(true);
        if (f.t == 43) f.veil(false);
        int facing = f.side;
        if (f.t <= 22) f.points[0] = f.target;
        Vec3 aim = f.points[0];
        Vec3 entry = f.at(aim, facing * 3.35, -1.2);
        if (f.t <= 45) f.move(entry);
        for (int i = 0; i < 3; i++) {
            int step = f.t - i * 10;
            if (step < 0 || step > 33) continue;
            Vec3 rose = f.at(entry, (2 - i) * .46 * facing, (i - 2) * 1.15);
            double lean = fraction(step, 0, 14) * .6;
            for (int sign = -1; sign <= 1; sign += 2) {
                Vec3 bud = f.at(rose, lean * (i < 2 ? facing : sign), .12 * sign);
                f.line(rose.add(0, -.67, 0), bud, f.color);
                f.dot(bud, 0xDE91AB);
                if (f.hard) f.dot(f.at(bud, -facing * 6.7, 0), 0xDE91AB);
            }
            f.dot(rose.add(0, -.67, 0), INK);
        }
        if (f.t < 23 || f.t > 65) return;
        Vec3 exit = aim.add(aim.subtract(entry).scale(.52));
        f.beam(entry, exit, .51, 0, f.t >= 48);
        for (int i = 0; i < 6; i++) {
            Vec3 print = f.at(entry.lerp(exit, i / 6.0), 0, (i % 2 == 0 ? .14 : -.14)).add(0, -.66, 0);
            f.dot(print, IVORY);
        }
        if (f.t == 48) f.cue(DuelSound.DASH);
        if (f.t >= 48) f.move(exit);
        if (f.t == 65 && !f.struck() && f.near(f.body(), 2.6)) f.counter("扑空回头");
    }
}

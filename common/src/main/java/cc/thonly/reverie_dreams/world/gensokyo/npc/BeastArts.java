package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.RainbowArts.BRASS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.RainbowArts.PEARL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.RainbowArts.progress;

/** Stone, river and animal-realm encounters. The props never alter the actual battlefield. */
final class BeastArts {
    private BeastArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("ebisu_eika", "再垒一层就好", "敲掉偏石改变倒向，绕到塔背", BeastArts::eika));
        add.accept(new BossArt("ushizaki_urumi", "怀中的石婴", "将水窝引到金环线上，松手后侧移", BeastArts::urumi));
        add.accept(new BossArt("niwatari_kutaka", "三声关隘", "跟着扬起的羽毛，依次过门", BeastArts::kutaka));
        add.accept(new BossArt("kitcho_yachie", "龙宫的请帖", "走顺鳞道，尽头别忘了让开龙尾", BeastArts::yachie));
        add.accept(new BossArt("joutougu_mayumi", "将军换阵", "避开盾缝，换阵时冲进两排之间", BeastArts::mayumi));
        add.accept(new BossArt("haniyasushin_keiki", "尚未完成的神像", "击破盾手或矛手，陶土变色后定型", BeastArts::keiki));
        add.accept(new BossArt("kurokoma_saki", "跑到风追不上", "引直马蹄光环，最后一环向内切", BeastArts::saki));
    }

    private static void eika(BossArtFrame f) {
        Vec3 tower = f.at(f.start, -1.9 * f.side, 0);
        Vec3 shortTower = f.at(f.start, 1.8 * f.side, 0);
        if (f.t == 0) f.node(0, f.at(tower, .48 * f.side, 0), "突出的小石");
        if (f.t == 29) {
            f.cue(DuelSound.PIN);
            f.removeNode(0);
            f.hint(f.broken(0) ? "重心已改，远离倾斜的一面" : "石塔倾倒，绕到塔背");
        }
        int side = f.broken(0) ? -f.side : f.side;
        int count = Math.min(5, 1 + f.t / 7);
        double tilt = progress(f.t - 49, 8) * Math.PI * .5;
        for (int i = 0; i < count; i++) {
            double offset = side * i * (.08 + .52 * Math.sin(tilt));
            Vec3 center = f.at(tower, offset, 0).add(0, .46 * i * Math.cos(tilt) - .46, 0);
            f.ring(center, .52 - i * .05, i + 1 == count ? BRASS : f.color);
        }
        if (f.t < 29 && f.nodeAt(0) != null) f.line(tower, f.nodeAt(0), BRASS);
        if (f.hard && (f.broken(0) || f.t < 59)) {
            for (int i = 0; i < 3; i++) f.ring(shortTower.add(0, i * .45 - .4, 0), .42, PEARL);
        }
        if (f.t == 50) f.cue(DuelSound.IMPACT);
        if (f.t >= 29 && f.t < 62) {
            for (int lane = -1; lane <= 1; lane++) {
                Vec3 end = f.at(tower, side * (2 + count * .58), lane * 1.52);
                f.beam(tower, end, .4, 0, f.t >= 50);
                f.spark(tower.lerp(end, progress(f.t - 50, 10)), ParticleTypes.CRIT);
            }
        }
        if (f.hard && !f.broken(0) && f.t >= 44 && f.t < 73) {
            f.disk(shortTower, 1.78, 1, f.t >= 65);
            if (f.t == 65) f.cue(DuelSound.BURST);
        }
        if (f.t == 63 && f.broken(0) && !f.struck()) f.counter("石塔改向");
    }

    private static void urumi(BossArtFrame f) {
        // The current travels parallel to the approach. The caster deliberately sidesteps
        // that axis, so the target must carry the heavy stone over to the marked lane.
        Vec3 bank = f.at(f.origin, f.side * 1.85, 0);
        if (f.t < 17) f.move(bank);
        Vec3 body = f.body();
        double span = Math.max(2, body.distanceTo(f.start));
        Vec3 guide = f.at(body, 0, span);
        f.ring(guide, .8, BRASS);
        f.line(body, guide, BRASS);
        for (int i = 0; i <= (f.hard ? 1 : 0); i++) {
            int lock = i == 0 ? 35 : 18;
            int age = f.t - lock;
            if (age > 34) continue;
            Vec3 pool = f.past(Math.max(0, age));
            if (i == 1) pool = f.at(pool, -f.side * 1.65, 0);
            Vec3 end = f.at(pool, 0, -span - 3);
            if (age == 0) f.cue(DuelSound.PIN);
            if (age == 19) f.cue(DuelSound.SURGE);
            double radius = (i == 0 ? .4 : .16) + .5 * progress(f.t, lock);
            Vec3 pebble = pool.lerp(end, progress(age - 19, 15));
            f.ring(pebble.add(0, -.5, 0), radius, f.color);
            f.ring(pebble.add(0, -.26, 0), radius * .7, PEARL);
            double width = i == 0 ? .54 : .32;
            if (age >= -10 && age < 19) f.beam(pool, end, width, i, false);
            if (age >= 19) {
                Vec3 next = pool.lerp(end, progress(age - 18, 15));
                f.beam(pebble, next, width, i, true);
            }
            if (i == 0 && age == 34 && !f.struck()) {
                Vec3 hit = f.clip(pool, end);
                double depth = pool.subtract(body).dot(f.forward);
                if (depth > 0 && depth <= pool.distanceTo(hit)
                        && f.at(pool, 0, -depth).distanceToSqr(body) < .96) {
                    f.counter("水窝反卷");
                    return;
                }
            }
        }
    }

    private static void kutaka(BossArtFrame f) {
        for (int i = 0; i < 3; i++) {
            Vec3 row = f.at(f.start, 0, -1.75 * i);
            int age = f.t - 15 - i * 18;
            double gate = f.hard && i == 1 ? 1.28 * f.side : 0;
            double lift = progress(age + 7, 7) * (1 - progress(age - 12, 8));
            if (age == 0) f.cue(DuelSound.GLINT);
            if (age == 20) f.cue(DuelSound.PIN);
            if (age < 0 && age >= -12) {
                Vec3 feather = f.at(row, gate, 0);
                f.line(feather, feather.add(0, .9 * lift, 0), BRASS);
                f.dot(feather.add(0, 1, 0), PEARL);
            }
            for (int side = -1; side <= 1; side += 2) {
                Vec3 end = f.at(row, side * 4.5, 0);
                Vec3 door = f.at(row, gate + side * (1.45 * lift + .03), 0);
                f.line(end.add(0, 1, 0), door.add(0, 1 + lift * .7, 0), f.color);
                if (age < 27) f.beam(end, door, .34, i, age >= 20 || (age >= 2 && age < 12));
            }
            if (age >= 0 && age < 18 && f.near(f.at(row, gate, 0), .96)) f.flags[i] = 1;
        }
        if (f.t == 75 && f.flags[0] + f.flags[1] + f.flags[2] == 3 && !f.struck()) {
            f.counter("三关皆过");
        }
    }

    private static void yachie(BossArtFrame f) {
        for (int i = 0; i < 6; i++) {
            double depth = 1.25 - i * .93;
            int danger = f.hard && i >= 3 ? -f.side : f.side;
            int age = f.t - 37 - 4 * i;
            if (age > 9) continue;
            for (int s = -1; s <= 1; s += 2) {
                Vec3 p = f.at(f.start, s * .84, depth);
                boolean bite = s == danger;
                Vec3 tip = f.at(p, 0, bite ? .45 : -.45);
                for (int wing = -1; wing <= 1; wing += 2)
                    f.line(f.at(p, .42 * wing, 0), tip, bite ? BRASS : f.color);
                if (f.hard && i == 2) f.line(p, p.add(0, .83, 0), PEARL);
                if (bite && age >= -22) {
                    f.beam(f.at(p, -.64, 0), f.at(p, .64, 0), .48, 0, age >= 0);
                    if (age == 0) f.spark(p, ParticleTypes.CRIT);
                }
            }
        }
        if (f.t == 37) f.cue(DuelSound.CRACK);
        if (f.t == 68) f.cue(DuelSound.SLASH);
        if (f.t >= 46) {
            Vec3 root = f.at(f.start, -2.65 * f.side, -3.4);
            Vec3 tail = f.at(f.start, 2.65 * f.side, -3.4);
            f.beam(root, tail, .57, 1, f.t >= 68);
            f.dot(root.lerp(tail, progress(f.t - 67, 9)), BRASS);
        }
    }

    private static void mayumi(BossArtFrame f) {
        for (int i = -2; i <= 2; i++) {
            boolean wing = Math.abs(i) == 2;
            int change = f.hard && wing ? 32 : 42;
            double turn = progress(f.t - change, 11);
            double x = i * 1.94;
            Vec3 archer = f.at(f.start, x + .97 * turn * f.side, -3.8 + 2.5 * turn);
            Vec3 shield = f.at(f.start, x + .97 * (1 - turn) * f.side, -1.3 - 2.5 * turn);
            f.line(shield.add(0, -.55, 0), shield.add(0, .75, 0), BRASS);
            f.line(f.at(shield, -.45, 0), f.at(shield, .45, 0), f.color);
            f.dot(archer, PEARL);
            if (f.t < 32) f.beam(archer, f.at(f.start, x, 3.2), .32, 0, f.t >= 24);
            int age = f.t - change;
            if (age >= 4 && age < 33) {
                Vec3 start = f.at(f.start, x + .97 * f.side, -1.3);
                f.beam(start, f.at(start, 0, 4.6), .31, 1, age >= 25);
            }
        }
        if (f.t == 24 || f.t == 67 || (f.hard && f.t == 57)) f.cue(DuelSound.NEEDLE);
        if (f.t == 32) {
            f.cue(DuelSound.BLOCK);
            f.hint("盾列后转，突入两排之间");
        }
        if (f.t == 55 && f.near(f.at(f.start, 0, -2.6), 1.15) && !f.struck()) {
            f.counter("迫使将军掩护");
        }
    }

    private static void keiki(BossArtFrame f) {
        Vec3 face = f.at(f.start, 0, -2.5);
        if (f.t == 1) {
            f.node(0, f.at(face, -1.68, .95), "陶土盾手");
            f.node(1, f.at(face, 1.68, .95), "陶土矛手");
        }
        for (int hand = 0; hand < 2; hand++) {
            int firing = f.hard && hand == (f.side > 0 ? 1 : 0) ? 29 : 44;
            Vec3 p = f.nodeAt(hand);
            if (p == null || f.broken(hand)) continue;
            if (f.t == firing) {
                f.removeNode(hand);
                if (hand == 0) f.shieldBoss();
                f.cue(DuelSound.BLOCK);
            }
            int glaze = f.t >= firing ? BRASS : f.color;
            f.line(face, p, glaze);
            if (hand == 0) {
                f.ring(p, .62, glaze);
                f.line(p.add(0, -.78, 0), p.add(0, .78, 0), PEARL);
            } else {
                f.line(p, p.add(0, 1.54, 0), glaze);
                for (int s = -1; s <= 1; s += 2)
                    f.line(f.at(p, .3 * s, 0).add(0, 1.1, 0), p.add(0, 1.54, 0), glaze);
                if (f.t >= 34 && f.t < 68) {
                    Vec3 aim = f.start.add(f.start.subtract(p).normalize().scale(3));
                    f.beam(p, aim, .54, 0, f.t >= 54);
                }
            }
        }
        if (f.broken(0) && f.broken(1)) {
            f.counter("神像失去双手");
            return;
        }
        for (int s = -1; s <= 1; s += 2) {
            Vec3 eye = f.at(face, .36 * s, 0);
            f.dot(eye.add(0, 1, 0), f.t >= 44 ? BRASS : f.color);
            if (f.t >= 44 && f.t < 74) f.beam(eye, f.at(f.start, 3.4 * s, 3.5), .36, 1, f.t >= 64);
        }
        if (f.t == 44) f.cue(DuelSound.GLINT);
    }

    private static void saki(BossArtFrame f) {
        Vec3 aim = f.past(Math.max(0, f.t - 20));
        Vec3 run = aim.subtract(f.origin);
        Vec3 axis = run.lengthSqr() < .01 ? f.forward : run.normalize();
        Vec3 finish = aim.add(axis.scale(2.35));
        Vec3 side = new Vec3(axis.z, 0, -axis.x).normalize().scale(f.side);
        if (f.t == 20) f.cue(DuelSound.PIN);
        for (int i = 1; i <= 3; i++) {
            Vec3 hoop = f.origin.lerp(finish, i * .25);
            for (int j = -3; j <= 3; j++) {
                double angle = j * .59;
                f.dot(hoop.add(side.scale(.65 * Math.sin(angle))).add(0, .9 * Math.cos(angle), 0), f.color);
            }
        }
        Vec3 turn = finish.add(side.scale(2.6)).subtract(axis.scale(.9));
        Vec3 exit = finish.add(side.scale(3.4)).subtract(axis.scale(3.7));
        if (f.t < 58) {
            if (f.t == 39) f.cue(DuelSound.DASH);
            double speed = progress(f.t - 39, 18);
            Vec3 from = f.body();
            f.move(f.origin.lerp(finish, speed * speed));
            if (f.t < 39) f.beam(f.origin, finish, .57, 0, false);
            else f.beam(from, f.body(), .57, 0, true);
            f.line(finish, turn, BRASS);
            f.line(turn, exit, BRASS);
        } else if (!f.hard || f.t < 71) {
            f.move(f.t < 66 ? turn : exit);
        }
        if (f.hard && f.t >= 51) {
            Vec3 last = f.origin.lerp(finish, .75);
            if (f.t < 71) f.beam(exit, last, .48, 1, false);
            if (f.t == 71) f.cue(DuelSound.DASH);
            if (f.t >= 71) {
                Vec3 from = f.body();
                f.move(last);
                f.beam(from, f.body(), .48, 1, true);
            }
        }
    }
}

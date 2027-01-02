package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.RainbowArts.BRASS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.RainbowArts.MINT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.RainbowArts.PEARL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.RainbowArts.arc;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.RainbowArts.polar;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.RainbowArts.progress;

/** The four seasons. Pollen, axe marks and doors remember world positions, not entity references. */
final class SeasonArts {
    private SeasonArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("eternity_larva", "盛夏破茧", "分开放茧，别让蝶翼合拢", SeasonArts::larva));
        add.accept(new BossArt("sakata_nemuno", "越过这根柴", "踏过界木诱出横斩，退一步", SeasonArts::nemuno));
        add.accept(new BossArt("komano_aunn", "阿与吽之间", "铃绳停摆时穿过中线，换道避回弹", SeasonArts::aunn));
        add.accept(new BossArt("yatadera_narumi", "笠下无雪", "敲散积雪，或走到空笠下", SeasonArts::narumi));
        add.accept(new BossArt("nishida_satono", "借一步春风", "舞印封口时折返，从背面接近", SeasonArts::satono));
        add.accept(new BossArt("teireida_mai", "竹节三折", "两拍外让，第三拍避开直刺", SeasonArts::mai));
        add.accept(new BossArt("matara_okina", "给四季留一扇门", "横移错开两扇门，避开回风", SeasonArts::okina));
    }

    private static void larva(BossArtFrame f) {
        for (int i = 0; i < 3; i++) {
            if (f.t == i * 12) {
                f.points[i] = f.target;
                f.cue(DuelSound.GLINT);
            }
            if (f.points[i] == null) break;
            if (f.t < 34) {
                f.ring(f.points[i], .4, f.color);
                f.spark(f.points[i].add(0, .5, 0), ParticleTypes.CHERRY_LEAVES);
            }
        }
        if (f.hard && f.t >= 24 && f.t < 34) {
            Vec3 midpoint = f.points[0].lerp(f.points[2], .5);
            for (int i = 0; i <= 2; i += 2) {
                f.points[i] = f.points[i].lerp(midpoint, .05);
                f.dot(f.points[i].lerp(midpoint, .4), MINT);
            }
        }
        if (f.t < 34) return;
        if (f.t == 34) {
            // Merge only one pair. A third cocoon always keeps its own narrow lane.
            double best = 1.85 * 1.85;
            for (int i = 0; i < 3; i++) {
                int j = (i + 1) % 3;
                double distance = f.points[i].distanceToSqr(f.points[j]);
                if (distance < best) {
                    f.flags[0] = i + 1;
                    best = distance;
                }
            }
            f.hint(f.flags[0] == 0 ? "茧已分开，穿过窄风之间的空隙" : "蝶翼合拢，避开两侧风刃");
        }
        int pair = f.flags[0] - 1;
        if (f.t == 54) f.cue(DuelSound.FAN);
        for (int i = 0; i < 3; i++) {
            if (pair >= 0 && i == (pair + 1) % 3) continue;
            Vec3 p = f.points[i];
            if (i == pair) {
                p = p.lerp(f.points[(pair + 1) % 3], .5);
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 wing = f.at(p, side * 3.5, -1.2);
                    f.line(p, wing.add(0, 1.4, 0), f.color);
                    f.line(wing.add(0, 1.4, 0), wing, BRASS);
                    if (f.t < 65) f.beam(p, wing, .55, 0, f.t >= 54);
                }
            }
            if (f.t < 65) f.beam(p, f.at(p, 0, 3.1), .31, 0, f.t >= 54);
        }
        if (f.t == 65 && pair < 0 && !f.struck()) f.counter("茧群分离");
    }

    private static void nemuno(BossArtFrame f) {
        Vec3 timber = f.at(f.start, 0, -.8);
        Vec3 offset = f.target.subtract(timber);
        double across = Math.clamp(offset.dot(f.right), -3.2, 3.2);
        f.line(f.at(timber, -4.2, 0).add(0, -.65, 0), f.at(timber, 4.2, 0).add(0, -.65, 0), BRASS);
        if (f.t <= 26 && f.flags[0] == 0) {
            f.points[0] = f.at(timber, across, 0);
            if (offset.dot(f.forward) <= 0 && Math.abs(offset.dot(f.right)) <= 4.2) {
                f.flags[0] = 1;
                f.cue(DuelSound.PIN);
                f.hint("斩口已定，退至刀背");
            }
        }
        Vec3 split = f.points[0];
        if (f.t < 28) {
            f.line(f.body(), split, f.color);
            return;
        }
        Vec3 grip = f.at(split, -f.side * 2.6, -.2);
        Vec3 tip = f.at(split, f.side * 1.95, .2);
        if (f.t < 50) f.beam(grip, tip, .56, 0, f.t >= 46);
        if (f.t == 46) f.cue(DuelSound.SLASH);
        f.move(f.at(split, -f.side * 1.4, -1.3));
        if (f.t >= 46) {
            f.spark(split, ParticleTypes.CRIT);
            f.line(f.body(), split, PEARL);
        }
        if (f.hard && f.t >= 46 && f.t <= 70) {
            for (int i = 0; i < 3; i++)
                f.beam(split, f.at(split, f.side * (1 + i), 3.2 - i), .28, 1, f.t >= 64);
        }
        if (f.t == (f.hard ? 71 : 51) && f.flags[0] == 1 && !f.struck()) f.counter("刀刃嵌入界木");
    }

    private static void aunn(BossArtFrame f) {
        int side = f.hard ? -f.side : f.side;
        boolean rest = f.t >= 40 && f.t < 58;
        for (int s = -1; s <= 1; s += 2) {
            Vec3 mouth = f.at(f.start, 4.3 * s, 0);
            double jaw = s == side ? .44 : .08;
            for (int sign = -1; sign <= 1; sign += 2) {
                f.line(mouth, f.at(mouth, -s * .65, 0).add(0, sign * jaw, 0), f.color);
            }
            Vec3 bell = mouth.add(0, 1, 0);
            f.line(bell, f.at(bell, rest ? 0 : .4 * Math.sin(f.t * .35), 0).add(0, -.55, 0), BRASS);
        }
        if (f.t == 23 || f.t == 58) f.cue(DuelSound.FAN);
        if (f.t == 40) {
            f.cue(DuelSound.GLINT);
            f.hint("铃绳停摆，回弹从空道来");
        }
        boolean returning = f.t >= 40;
        int age = f.t - (returning ? 58 : 23);
        if (age > 16) return;
        double x = side * (4.1 - 8.2 * progress(age, 16)) * (returning ? -1 : 1);
        int rows = returning ? 4 : 3;
        for (int i = 0; i < rows; i++) {
            Vec3 p = f.at(f.start, x, (i - (rows - 1) * .5) * 2.25);
            f.dot(f.at(p, -x, 0).add(0, -.55, 0), BRASS);
            f.beam(f.at(p, -.7, 0), f.at(p, .7, 0), .31, returning ? 1 : 0, age >= 0);
        }
    }

    private static void narumi(BossArtFrame f) {
        Vec3 shelter = f.at(f.start, 2.45 * f.side, 0);
        for (int i = 0; i < 3; i++) {
            Vec3 statue = f.at(f.start, (1 - i) * f.side * 2.45, i == 1 ? -1 : 0);
            if (i > 0 && f.t == 4) f.node(i - 1, statue, "斗笠积雪");
            if (i > 0 && f.nodeAt(i - 1) != null) statue = f.nodeAt(i - 1);
            Vec3 hat = statue.add(0, 1.28, 0);
            boolean empty = i == 0 || f.broken(i - 1);
            for (int s = -1; s <= 1; s += 2) {
                f.line(hat, f.at(hat, s * .9, 0).add(0, -.45, 0), empty ? MINT : f.color);
            }
            if (empty) continue;
            int thick = f.hard ? 2 : 1;
            int age = f.t - (i == thick ? 45 : 62);
            if (age < 0) {
                int amount = f.hard && f.t >= 24 ? i : 3 - i;
                for (int j = 0; j < amount; j++) f.spark(hat.add(0, j * .3, 0), ParticleTypes.SNOWFLAKE);
                if (i == 2 && f.hard && f.t >= 24) f.line(hat, f.at(hat, 1.5 * f.side, .25), PEARL);
            }
            if (age >= -19 && age < 16) {
                Vec3 toShelter = shelter.subtract(statue);
                double direction = Math.atan2(toShelter.dot(f.right), -toShelter.dot(f.forward));
                arc(f, statue, .6 + Math.max(0, age) * .27, direction, .76, 8, i, age >= 0);
            }
            if (age == 0) {
                f.removeNode(i - 1);
                f.cue(DuelSound.SHIMMER);
            }
        }
        if (f.broken(0) && f.broken(1)) {
            f.counter("斗笠卸雪");
            return;
        }
        if (f.t == 78 && f.near(shelter, .95) && !f.struck()) f.counter("笠下无雪");
    }

    private static void satono(BossArtFrame f) {
        if (f.t <= 21) {
            f.points[0] = f.target;
            Vec3 shift = f.target.subtract(f.start).multiply(1, 0, 1);
            f.points[1] = shift.lengthSqr() > .36 ? shift.normalize() : f.right.scale(f.side);
        }
        Vec3 stamp = f.points[0];
        Vec3 facing = f.points[1];
        if (f.t == 21) f.cue(DuelSound.PIN);
        if (f.t >= 23) f.move(f.at(stamp, 0, -.4));
        for (int i = 0; i <= (f.hard ? 1 : 0); i++) {
            int age = f.t - 43 - 25 * i;
            if (age < -22 || age > 7) continue;
            if (age == 0) f.cue(DuelSound.FAN);
            f.ring(stamp, .8 - .55 * progress(age + 22, 22), i == 0 ? f.color : MINT);
            if (i > 0) f.spark(stamp, ParticleTypes.CHERRY_LEAVES);
            for (int j = -2; j <= 2; j++) {
                Vec3 end = stamp.add(facing.yRot(j * .32f).scale(i == 0 ? 3.8 : 4.4));
                f.beam(stamp, end, .32, i, age >= 0);
            }
        }
        if (f.t < 21) f.ring(stamp, 1.1, f.color);
        if (f.t == 52 && !f.struck() && f.near(stamp, 2.4)
                && f.target.subtract(stamp).dot(facing) < -.9) f.counter("舞步落空");
    }

    private static void mai(BossArtFrame f) {
        Vec3 root = f.at(f.start, 0, -2.2);
        for (int i = 0; i < 2; i++) {
            int age = f.t - (28 + 16 * i);
            if (age < -22 || age > 9) continue;
            double radius = 2.1 + .62 * i;
            int side = i == 0 ? f.side : -f.side;
            Vec3 last = polar(f, root, Math.PI - side * 1.06, radius);
            for (int j = 1; j <= 5; j++) {
                Vec3 p = polar(f, root, Math.PI + side * (j * .42 - 1.06), radius);
                f.beam(last, p, .37, i, age >= 0);
                if (age >= 0 && j == 1 + age / 2) f.spark(p, ParticleTypes.SWEEP_ATTACK);
                last = p;
            }
            if (age == 0) f.cue(DuelSound.SLASH);
        }
        double flex = 1 - progress(f.t - 44, 16);
        Vec3 joint = f.at(root, f.side * flex, 1.05);
        f.line(root, joint, MINT);
        f.line(joint, f.at(root, 0, 2.15), MINT);
        if (f.t < 47 || f.t > 73) return;
        if (f.t == 67) f.cue(DuelSound.DASH);
        f.beam(root, f.at(root, 0, 7), .45, 2, f.t >= 67);
        if (f.hard) {
            for (int s = -1; s <= 1; s += 2) {
                f.beam(f.at(root, 0, 2.5), f.at(root, 3.4 * s, 5.6), .31, 2, f.t >= 67);
            }
        }
    }

    private static void okina(BossArtFrame f) {
        Vec3 door = f.start;
        Vec3 other = f.at(door, f.hard ? 1.45 * f.side * (1 - progress(f.t - 8, 18)) : 0, -3.7);
        double drift = Math.clamp(f.past(Math.max(0, f.t - 27)).subtract(door).dot(f.right), -3.5, 3.5);
        Vec3 destination = f.at(door, drift, -3.7);
        if (f.t == 27) {
            f.cue(DuelSound.BLOCK);
            f.hint(Math.abs(drift) > 1 ? "门已错开，避让第一道风" : "门已相通，小心折返");
        }
        for (int i = 0; i < 2; i++) {
            Vec3 p = i == 0 ? door : other;
            Vec3 left = f.at(p, -.96, 0);
            Vec3 right = f.at(p, .96, 0);
            f.line(left.add(0, -.68, 0), left.add(0, 1.28, 0), BRASS);
            f.line(right.add(0, -.68, 0), right.add(0, 1.28, 0), BRASS);
            f.line(left.add(0, 1.28, 0), right.add(0, 1.28, 0), f.color);
            if (f.t >= 27) f.line(left, right, PEARL);
        }
        if (f.t < 55) {
            f.beam(door, destination, .56, 0, f.t >= 47);
            f.spark(door.lerp(destination, progress(f.t - 44, 10)), ParticleTypes.CHERRY_LEAVES);
        }
        if (f.t == 47) f.cue(DuelSound.SURGE);
        if (f.t < 50) return;
        if (Math.abs(drift) > 1) {
            if (f.t == 55 && !f.struck()) f.counter("门扉错位");
            return;
        }
        if (f.t == 70) f.cue(DuelSound.DASH);
        f.beam(other, f.at(door, 0, 2.6), .59, 1, f.t >= 70);
        f.spark(other.lerp(door, progress(f.t - 65, 10)), ParticleTypes.SNOWFLAKE);
    }
}

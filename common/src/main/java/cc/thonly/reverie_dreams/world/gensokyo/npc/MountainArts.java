package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** Priced crossings, harvests and mountain weather. All coordinates belong to the current cast. */
final class MountainArts {
    static final int BRASS = 0xE6C16C;
    static final int IVORY = 0xFFF9E8;
    static final int TEAL = 0x74D6CD;
    static final int INK = 0x405FA5;

    private MountainArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("onozuka_komachi", "六文渡口", "穿过靠拢的两枚钱", MountainArts::komachi));
        add.accept(new BossArt("shikieiki_yamaxanadu", "黑白各执一词", "攻击与擦弹平衡，走向轻侧", MountainArts::eiki));
        add.accept(new BossArt("aki_shizuha", "把秋天翻到背面", "叶脉翻白后切向另一侧", MountainArts::shizuha));
        add.accept(new BossArt("aki_minoriko", "丰收之前", "击落青穗，顺着空垄走", MountainArts::minoriko));
        add.accept(new BossArt("kagiyama_hina", "厄运绕指", "沿弧走，急转会打结", MountainArts::hina));
        add.accept(new BossArt("kawasiro_nitori", "漏水的光学迷彩", "打破弯流水幕的水罐", MountainArts::nitori));
        add.accept(new BossArt("kochiuya_sanae", "风把湖分成两半", "沿干路迎风，穿过蛙印", MountainArts::sanae));
        add.accept(new BossArt("yasaka_kanako", "神绳落柱", "将柱影留在同一边", MountainArts::kanako));
        add.accept(new BossArt("moriya_suwako", "水上打漂", "看蛙眼预判落点", MountainArts::suwako));
        UnderworldArts.register(add);
        TempleArts.register(add);
        ShrineArts.register(add);
    }

    /** Radial work is measured in radians, with zero pointing along the duel lane. */
    static Vec3 radial(BossArtFrame f, Vec3 center, double angle, double radius) {
        return f.at(center, Math.sin(angle) * radius, Math.cos(angle) * radius);
    }

    static double fraction(int t, int from, int until) {
        return Math.clamp((double) (t - from) / (until - from), 0, 1);
    }

    /** A small upright outline in the plane facing the challenger, for floating coins, eyes and mirrors. */
    static void oval(BossArtFrame f, Vec3 center, double rx, double ry, int color, int points) {
        for (int i = 0; i < points; i++) {
            double angle = Math.TAU * i / points;
            f.dot(f.at(center, Math.cos(angle) * rx, 0).add(0, Math.sin(angle) * ry, 0), color);
        }
    }

    private static void komachi(BossArtFrame f) {
        int gap = 2 + f.side;
        if (f.hard && f.t >= 21) gap = 2;
        double pull = fraction(f.t, f.hard ? 21 : 0, 34);
        Vec3 last = null;
        for (int i = 0; i < 6; i++) {
            boolean gate = i == gap || i == gap + 1;
            double dx = gate ? (i == gap ? .38 : -.38) * pull : 0;
            double x = (i - 2.5) * 3.35 + dx;
            Vec3 coin = f.at(f.start, x, .025 * x * x - .3);
            if (f.t >= 18 && f.t < 70 && i > 0 && i != gap + 1) {
                f.beam(last, coin, .4, 0, f.t >= 51);
            }
            double spin = f.hard && f.t < 25 && gate ? .09 : .39;
            oval(f, coin, spin, .43, gate ? IVORY : BRASS, 6);
            if (gate) f.dot(coin.add(0, -.62, 0), TEAL);
            last = coin;
        }
        if (f.t == 34) f.cue(DuelSound.PIN);
        if (f.t == 51) f.cue(DuelSound.SLASH);
        if (f.t == 70 && !f.struck() && f.near(f.origin, 3)) f.counter("渡河成功");
    }

    private static void eiki(BossArtFrame f) {
        if (f.t == 0) f.flags[0] = f.hard && f.cycle > 0 ? f.side : 0;
        if (f.t < 18) f.line(f.origin, f.start, f.color);
        if (f.t == 18 && f.origin.distanceTo(f.target) > 3) f.fan(f.origin, f.start, 5, 9, .38);
        if (f.t <= 44) f.flags[1] = Integer.signum(f.flags[0] + f.hits - f.grazes);
        if (f.t == 44) {
            f.cue(DuelSound.BLOCK);
            f.hint(switch (f.flags[1]) {
                case 0 -> "天平归正 · 走中央";
                case 1 -> "进攻偏重 · 走青盘";
                default -> "擦弹偏重 · 走金盘";
            });
        }
        Vec3 axle = f.origin.add(0, .65, 0);
        for (int sign = -1; sign <= 1; sign += 2) {
            int tone = sign > 0 ? BRASS : TEAL;
            Vec3 pan = f.at(axle, sign * 2.1, 0).add(0, -.5 * f.flags[1] * sign, 0);
            f.line(axle, pan, IVORY);
            f.line(f.at(pan, -.64, 0), f.at(pan, .64, 0), tone);
            int weight = sign > 0 ? f.hits : f.grazes;
            if (sign == f.flags[0]) weight++;
            for (int j = 0; j < Math.min(weight, 4); j++) f.dot(pan.add(0, .25 + j * .23, 0), tone);
            if (f.t < 26 || f.t > 73 || sign == -f.flags[1]) continue;
            double inner = f.flags[1] == 0 ? 1.65 : -.25;
            for (int row = 0; row < 2; row++) {
                Vec3 a = f.at(f.start, inner * sign, row * 1.1);
                f.beam(a, f.at(f.start, 6 * sign, row * 1.1), .43, 0, f.t >= 62);
            }
        }
        if (f.t == 62) f.cue(DuelSound.PULSE);
        if (f.t == 74 && f.hits > 0 && f.grazes > 0 && f.flags[1] == 0) f.counter("判杓平衡");
    }

    private static void shizuha(BossArtFrame f) {
        if (f.t <= 24) {
            f.points[0] = f.target;
            double sweep = f.target.subtract(f.start).dot(f.right);
            f.flags[0] = Math.abs(sweep) > .3 ? (sweep > 0 ? 1 : -1) : f.side;
        }
        int side = f.flags[0];
        if (f.t == 24) f.cue(DuelSound.SHIMMER);
        for (int i = 0; i < 5; i++) {
            int flip = 24 + (f.hard ? i * 3 : 0);
            int fire = flip + 20;
            double d = fraction(f.t, 0, flip) - fraction(f.t, fire, fire + 16);
            Vec3 vein = f.at(f.points[0], (d - 1) * side * 3.3 + (i - 2) * .35, (i - 2) * 1.6);
            Vec3 tip = vein.add(0, 1.3 * (1 - d), 0);
            f.dot(tip, 0xD56A32);
            f.dot(f.at(tip, .22, .18), f.t < flip ? f.color : IVORY);
            f.dot(f.at(tip, -.22, .18), f.t < flip ? f.color : IVORY);
            if (f.t < flip || f.t >= fire + 16) continue;
            Vec3 lead = f.at(f.points[0], side * 1.7 + (i - 2) * .35, (i - 2) * 1.6);
            f.beam(lead, f.at(lead, -5.3 * side, 0), .32, 0, f.t >= fire);
        }
    }

    private static void minoriko(BossArtFrame f) {
        if (f.t == 3) f.node(0, f.at(f.start, 0, -2.2), "青穗");
        if (f.t == 40) f.removeNode(0);
        for (int i = -1; i <= 1; i++) {
            if (i == 0 && f.broken(0)) continue;
            int fire = f.hard && i != 0 ? 44 : 54 + i * 11;
            if (f.t > fire + 8) continue;
            Vec3 root = f.at(f.start, i * 2.45, -2.2);
            if (i == 0 && f.nodeAt(0) != null) root = f.nodeAt(0);
            double bend = fraction(f.t, 0, fire);
            Vec3 tip = f.at(root, .35 * i, .55 * bend).add(0, (i == 0 ? 1.55 : 1.1) * (1 - bend), 0);
            int grain = i == 0 ? 0xA2C85C : BRASS;
            f.line(root.add(0, -.65, 0), tip, grain);
            for (int j = 0; j < 4; j++)
                f.dot(f.at(tip, ((j & 1) * 2 - 1) * .15, j * .1).add(0, -.13 * j, 0), grain);
            if (f.t >= fire - 21) {
                f.beam(root, f.at(root, i * .8, 4 + (fire - 42) * .09), .5, i + 1, f.t >= fire);
            }
            if (f.t == fire) {
                f.cue(DuelSound.FAN);
                f.fan(root, f.at(root, i * .8, 4), 3, 7, .27);
            }
        }
    }

    private static void hina(BossArtFrame f) {
        if (f.t <= 27) {
            if (f.travel.horizontalDistanceSqr() > .0025) {
                Vec3 prev = f.points[0];
                if (prev != null && prev.dot(f.travel.normalize()) < -.1 && f.flags[0] < 2)
                    f.points[++f.flags[0]] = f.target;
                f.points[0] = f.travel.normalize();
            }
            f.points[3] = f.target;
        }
        double step = fraction(f.t, 0, 44);
        for (int j = 0; j < 14; j++) {
            double turn = (step * 5.4 - j * .22) * f.side;
            f.dot(radial(f, f.origin, turn, 1.1 + .07 * j).add(0, .5 - .07 * j, 0), f.color);
            f.dot(radial(f, f.origin, turn + Math.PI, 1.4 + .06 * j).add(0, .07 * j - .5, 0), IVORY);
        }
        if (f.t < 26) return;
        for (int sign = -1; sign <= 1 && f.t < 58; sign += 2) {
            Vec3 edge = f.at(f.points[3], 1.7 * sign, 2);
            f.beam(f.origin, edge, .33, 0, f.t >= 47);
        }
        for (int i = 1; i <= f.flags[0]; i++) {
            Vec3 knot = f.points[i];
            if (f.t < 56) f.disk(knot, 1.15, 1, f.t >= 49);
            if (f.hard && i == 1 && f.t >= 54)
                f.beam(knot, f.origin, .29, 2, f.t >= 72);
        }
    }

    private static void nitori(BossArtFrame f) {
        int bend = f.hard && f.t < 16 ? -f.side : f.side;
        if (f.t == 16) {
            f.node(0, f.at(f.start, 2.45 * bend, -2.4), "蓄水罐");
            f.cue(DuelSound.GLINT);
        }
        if (f.broken(0)) {
            f.counter("水罐破裂");
            return;
        }
        if (f.t == 50) f.removeNode(0);
        for (int i = -1; i <= 1; i++) {
            Vec3 jet = f.at(f.start, 2.45 * i, -2.4);
            if (i == bend && f.nodeAt(0) != null) jet = f.nodeAt(0);
            for (int n = 0; n < 8; n++) {
                double y = (n * 4 + (31 - f.t % 32)) % 32 * .09 - .7;
                double x = i == bend ? .67 * Math.max(0, 1 - Math.abs(y) * 1.6) : 0;
                f.dot(f.at(jet, x, 0).add(0, y, 0), i == bend ? TEAL : f.color);
            }
            if (f.hard && i == -f.side && f.t >= 14 && f.t < 23) f.spark(jet, ParticleTypes.SPLASH);
            if (f.t < 25 || f.t > 65) continue;
            f.beam(jet, f.at(f.start, -1.8 * i, 3.3), .37, 0, f.t >= 52);
        }
        if (f.t == 52) f.cue(DuelSound.BEAM);
    }

    private static void sanae(BossArtFrame f) {
        double open = fraction(f.t, 0, 19);
        for (int i = 0; i < 3; i++) {
            int fire = 38 + (2 - i) * 10;
            double close = fraction(f.t, fire, fire + 12);
            double z = 3 * (i - 1);
            double offset = f.hard ? f.side * (i == 1 ? 1.05 : -.45) : 0;
            for (int sign = -1; sign <= 1; sign += 2) {
                Vec3 a = f.at(f.start, offset + sign * (2.35 * open - 2.35 * close), z - 1.45);
                Vec3 b = f.at(a, 0, 2.9);
                if (i == 0 && sign == f.side) {
                    Vec3 frog = a.lerp(b, .5);
                    for (int eye = -1; eye <= 1; eye += 2)
                        f.dot(f.at(frog, eye * .22, 0).add(0, .24, 0), IVORY);
                    f.dot(frog, f.color);
                } else if (f.t <= fire + 14) {
                    f.beam(a, b, .35, 0, f.t >= fire);
                    f.spark(a.lerp(b, (f.t % 10) * .1), ParticleTypes.SPLASH);
                }
            }
        }
        if (f.t == 38) f.cue(DuelSound.SURGE);
    }

    private static void kanako(BossArtFrame f) {
        int poles = f.hard ? 3 : 2;
        for (int i = 0; i < poles; i++) {
            int lock = 8 + i * 16;
            if (f.t < lock - 8) continue;
            if (f.t <= lock) f.points[i] = f.target;
            Vec3 p = f.points[i];
            if (f.t == lock) f.cue(DuelSound.PIN);
            int fire = lock + 19;
            if (f.t < fire + 4) f.disk(p, 1.05, i, f.t >= fire);
            Vec3 crest = p.add(0, 2.9 - 1.05 * fraction(f.t, lock, fire), 0);
            f.line(crest, p, f.color);
            if (i == 0) continue;
            int mate = i == 2 && f.points[0].distanceToSqr(p) < f.points[1].distanceToSqr(p) ? 0 : i - 1;
            Vec3 q = f.points[mate];
            double drop = 1.45 * (1 - fraction(f.t, 48, 60));
            f.line(p.add(0, drop, 0), q.add(0, drop, 0), BRASS);
            if (f.t < 72 && p.distanceToSqr(q) > .25) f.beam(p, q, .42, 3, f.t >= 60);
        }
        if (f.t == 60) f.cue(DuelSound.IMPACT);
    }

    private static void suwako(BossArtFrame f) {
        int leaps = f.hard ? 4 : 3;
        for (int i = 0; i < leaps; i++) {
            int lock = i * 15;
            if (f.t < lock) continue;
            if (f.t == lock) f.points[i] = f.target;
            Vec3 p = f.points[i];
            int age = f.t - lock;
            if (age > 31) continue;
            boolean feint = f.hard && i == 2;
            if (age < 20) {
                double hop = fraction(age, 5, 20);
                Vec3 from = i == 0 ? f.origin : f.points[i - 1];
                Vec3 wheel = from.lerp(p, hop).add(0, Math.sin(hop * Math.PI) * 1.95, 0);
                oval(f, wheel, .51, .48, BRASS, 8);
                for (int sign = -1; sign <= 1; sign += 2)
                    f.dot(f.at(p, sign * .25, feint ? .55 : 0).add(0, .3, 0), IVORY);
            }
            if (feint) continue;
            if (age == 20) f.cue(DuelSound.ORB);
            if (age < 24) f.disk(p, 1.35, i, age >= 20);
            if (age >= 20) f.ring(p, .45 + (age - 20) * .29, TEAL);
        }
        if (f.t > (leaps - 1) * 15 + 20) f.move(f.points[leaps - 1]);
    }
}

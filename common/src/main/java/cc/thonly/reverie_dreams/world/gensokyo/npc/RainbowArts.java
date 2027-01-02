package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** Music, inverted shots and lunar encounters, followed by the seasonal and market duels. */
final class RainbowArts {
    private RainbowArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("tsukumo_benben", "一弹三叠", "避开拨弦的那一侧，第三叠最远", RainbowArts::benben));
        add.accept(new BossArt("tsukumo_yatsuhashi", "十三弦流水", "跟着琴码，从拱起的弦下通过", RainbowArts::yatsuhashi));
        add.accept(new BossArt("kijin_seijia", "把死角还给你", "实心箭会折返，换到空心箭道", RainbowArts::seija));
        add.accept(new BossArt("horikawa_raiko", "鼓皮上的雷雨", "记住前三槌，第四槌后穿过尾波", RainbowArts::raiko));
        add.accept(new BossArt("seiran", "枪口在别处", "看弹壳落点，锁线后横移", RainbowArts::seiran));
        add.accept(new BossArt("ringo", "最后一串团子", "击断竹签，或从弹环的空隙脱身", RainbowArts::ringo));
        add.accept(new BossArt("doremy_sweet", "醒来还在做梦", "绕短弧，梦泡破裂后避开旧路", RainbowArts::doremy));
        add.accept(new BossArt("kisin_sagume", "话音未落", "羽纹完全展开时，落矢反转", RainbowArts::sagume));
        add.accept(new BossArt("clownpiece", "自由落体的火炬", "引开火光，走回星弹落尽的地方", RainbowArts::clownpiece));
        add.accept(new BossArt("junko", "只剩下一道白", "向两点之间走一步", RainbowArts::junko));
        add.accept(new BossArt("hecatia_lapislazuli", "三颗星球，同一片影子", "观察实影，内收、外推或横移", RainbowArts::hecatia));
        SeasonArts.register(add);
        BeastArts.register(add);
        MarketArts.register(add);
    }

    // Warm brass points are movable joints. Cool white traces are stationary details.
    static final int BRASS = 0xFFF0B1;
    static final int PEARL = 0xE3EEF0;
    static final int MINT = 0xC7F5E4;

    static double progress(int tick, int span) {
        return Math.clamp((double) tick / span, 0, 1);
    }

    static Vec3 polar(BossArtFrame f, Vec3 center, double angle, double radius) {
        return f.at(center, radius * Math.sin(angle), -radius * Math.cos(angle));
    }

    /** Angle zero faces the caster. The two tips delimit the *actual* walkable opening. */
    static void arc(BossArtFrame f, Vec3 center, double radius, double angle, double opening,
                    int segments, int pulse, boolean active) {
        Vec3 p = polar(f, center, angle + opening, radius);
        if (opening > 0) f.dot(p.add(0, .25, 0), PEARL);
        double step = (Math.TAU - 2 * opening) / segments;
        for (int i = 1; i <= segments; i++) {
            Vec3 q = polar(f, center, angle + opening + i * step, radius);
            f.beam(p, q, .29, pulse, active);
            p = q;
        }
        if (opening > 0) f.dot(p.add(0, .25, 0), PEARL);
    }

    private static void benben(BossArtFrame f) {
        Vec3 head = f.at(f.start, 0, -3.2);
        Vec3 tail = f.at(f.start, 0, 3.2);
        int rest = f.hard ? 7 : 0;
        if (f.hard && f.t == 31) f.hint("掌压弦时安全，趁机换边");
        if (f.hard && f.t >= 40 && f.t < 47) {
            if (f.t == 40) f.cue(DuelSound.BLOCK);
            f.line(head, tail, MINT);
            return;
        }
        for (int i = 0; i < 3; i++) {
            int age = f.t - (28 + 16 * i + (i == 0 ? 0 : rest));
            if (age < -19 || age > 11) continue;
            int side = i == 1 ? -f.side : f.side;
            double reach = i == 2 ? 5.25 : 3.3;
            if (age == 0) f.cue(i == 2 ? DuelSound.BURST : DuelSound.NEEDLE);
            if (age < 0) {
                for (int j = 1; j <= 5; j++) f.dot(f.at(f.start, side * reach * j / 5, 0), BRASS);
            }
            Vec3 offset = f.right.scale(side * reach * progress(age, 11));
            f.beam(head.add(offset), tail.add(offset), .38, i, age >= 0);
        }
        Vec3 knot = f.at(f.start, .2 * Math.sin(f.t * .68), 0);
        f.line(head, knot, f.color);
        f.line(knot, tail, f.color);
    }

    private static void yatsuhashi(BossArtFrame f) {
        // Fronts travel together. Every string has the same bridge at a given tick so the
        // corridor never closes on somebody following it through adjacent strings.
        double gap = f.side * (progress(f.t - 22, 54) * 5 - 2.5);
        double second = f.hard ? -gap : gap;
        double left = Math.min(gap, second);
        double right = Math.max(gap, second);
        if (f.t == 22 || f.t == 49) f.cue(DuelSound.GLINT);
        for (int i = 0; i < 13; i++) {
            int age = f.t - 25 - i * 3;
            if (age > 14) continue;
            double z = -3.4 + .48 * Math.max(age, 0);
            if (i > 0 && age < 0) {
                f.dot(f.at(f.start, (i - 6) * .65, -3.4), f.color);
                continue;
            }
            Vec3 a = f.at(f.start, left - 1.3, z);
            Vec3 b = f.at(f.start, right + 1.3, z);
            f.beam(f.at(f.start, -5.5, z), a, .29, 0, age >= 0);
            f.beam(b, f.at(f.start, 5.5, z), .29, 0, age >= 0);
            if (right - left > 2.6) {
                f.beam(f.at(f.start, left + 1.3, z), f.at(f.start, right - 1.3, z), .29, 0, age >= 0);
            }
            Vec3 firstTop = f.at(f.start, left, z).add(0, 1.6, 0);
            Vec3 lastTop = f.at(f.start, right, z).add(0, 1.6, 0);
            f.dot(firstTop, BRASS);
            if (f.hard) f.dot(lastTop, BRASS);
            if (i % 3 == 0) {
                f.line(a, firstTop, f.color);
                f.line(b, lastTop, f.color);
            }
        }
    }

    private static void seija(BossArtFrame f) {
        if (f.t == 24 || f.t == 47 || (f.hard && f.t == 60)) f.cue(DuelSound.DASH);
        for (int i = -2; i <= 2; i++) {
            boolean filled = (i & 1) == 0;
            boolean charged = filled || (f.hard && f.t >= 43);
            int turn = filled ? 47 : 60;
            boolean back = charged && f.t >= turn;
            double out = progress(f.t - 24, 20);
            double z = -4 + 8 * (back ? 1 - progress(f.t - turn, 19) : out);
            if (!charged && f.t > 44) continue;
            Vec3 tip = f.at(f.start, i * 1.9, z);
            int sign = back ? 1 : -1;
            f.beam(tip, f.at(tip, 0, sign * .9), .32, back ? 1 : 0, f.t >= 24 && (f.t < 44 || back));
            f.line(tip, f.at(tip, -.42, sign * .5), f.color);
            f.line(tip, f.at(tip, .42, sign * .5), f.color);
            if (charged) {
                f.spark(f.at(tip, 0, sign * .8), ParticleTypes.END_ROD);
                f.dot(f.at(f.start, i * 1.9, 0), BRASS);
            }
        }
    }

    private static void raiko(BossArtFrame f) {
        int fourth = f.hard ? 46 : 40;
        for (int i = 0; i < 3; i++) {
            int beat = i * 11;
            if (f.t < beat) break;
            if (f.t == beat) {
                f.points[i] = f.target;
                f.cue(DuelSound.PULSE);
            }
            Vec3 drum = f.points[i];
            int age = f.t - fourth - i * 9;
            if (age >= 15) continue;
            if (age < 0) {
                double dip = .25 * Math.min(1, -age * .12);
                f.disk(drum, .65, i, false);
                f.ring(drum.add(0, dip, 0), .65 + .12 * i, f.color);
                for (int j = 0; j <= i; j++) f.dot(drum.add(0, .35 + j * .22, 0), BRASS);
            } else {
                if (age == 0) f.cue(i == 0 ? DuelSound.IMPACT : DuelSound.PULSE);
                arc(f, drum, .65 + age * .26, 0, .55, 8, i, true);
            }
        }
    }

    private static void seiran(BossArtFrame f) {
        int count = f.lunatic ? 3 : f.hard ? 2 : 1;
        for (int i = 0; i < count; i++) {
            int open = i * 20;
            int release = (f.lunatic ? 36 : 45) + open;
            if (f.t < open || f.t > release + 6) continue;
            int side = i == 1 ? -f.side : f.side;
            if (f.t == open) f.points[i] = f.at(f.target, side * 4.2, i == 2 ? 2.2 : -1.4);
            Vec3 port = f.points[i];
            Vec3 aim = f.past(Math.max(0, f.t - release + 20));
            double drop = progress(f.t - open, 17);
            f.ring(port, .45, f.color);
            f.dot(port.add(0, 1.4 - 2 * drop * drop, 0), BRASS);
            if (f.t == release - 20) f.cue(DuelSound.PIN);
            if (f.t == release) f.cue(DuelSound.NEEDLE);
            Vec3 end = aim.add(aim.subtract(port).normalize().scale(2.8));
            f.beam(port, end, .42, i, f.t >= release);
        }
    }

    private static void ringo(BossArtFrame f) {
        Vec3 center = f.at(f.start, 0, -2.3);
        Vec3 stick = f.at(center, 1.3 * f.side, .7);
        if (f.t == 0) f.node(0, stick, "竹签末端");
        if (f.nodeAt(0) != null) stick = f.nodeAt(0);
        if (!f.broken(0) && f.t < 40) {
            f.line(stick.add(0, -.5, 0), stick.add(0, .8, 0), BRASS);
            for (int i = 0; i < 3; i++) {
                if (f.t == i * 14) f.cue(DuelSound.ORB);
                if (f.t < (i + 1) * 14) f.dot(stick.add(0, .32 * i, 0), f.color);
            }
        }
        if (f.t == 40) {
            f.flags[0] = f.broken(0) ? 1 : 0;
            f.removeNode(0);
        }
        boolean cut = f.t < 40 ? f.broken(0) : f.flags[0] != 0;
        if (cut) {
            Vec3 roll = f.at(stick, -f.side * 2.4 * progress(f.t - 30, 23), 1.1).add(0, -.48, 0);
            f.ring(roll, .25, BRASS);
            if (f.hard && f.t >= 40 && f.t <= 58 && f.near(roll, .9)) {
                f.counter("抢到团子");
                return;
            }
        }
        // No ring closes completely, even if the skewer is left intact.
        for (int i = 0; i < 2; i++) {
            int age = f.t - 40 - i * 20;
            if (age < -20 || age > 19) continue;
            if (age == 0) f.cue(DuelSound.FAN);
            boolean extra = f.hard && i == 1;
            double gap = (cut && !extra) ? 1.58 : .56;
            double angle = Math.PI + f.side * (i == 0 ? .85 : -.85);
            arc(f, center, .9 + .21 * Math.max(age, 0), angle, gap, 8, i, age >= 0);
        }
    }

    private static void doremy(BossArtFrame f) {
        // Sample the feet once. Playback and the little figure in the orb use the same path.
        if (f.t <= 30 && f.t % 3 == 0) f.points[f.t / 3] = f.target;
        if (f.t == 31) f.cue(DuelSound.CRACK);
        int count = Math.min(10, f.t / 3);
        Vec3 bubble = f.origin.add(0, 1.45, 0);
        if (f.t <= 30) {
            f.ring(bubble, 1.1, f.color);
            Vec3 figure = bubble.add(f.target.subtract(f.start).scale(.12));
            f.line(figure, figure.add(0, .45, 0), PEARL);
            f.dot(figure.add(0, .65, 0), BRASS);
        }
        for (int i = 0; i <= count; i++) {
            Vec3 p = f.points[i];
            f.dot(p.add(0, -.53, 0), f.color);
            int age = f.t - 41 - i * 3;
            if (f.hard && i == 5) f.spark(p, ParticleTypes.END_ROD);
            if (age >= -16 && age <= 6) {
                if (age == 0) f.spark(p, ParticleTypes.REVERSE_PORTAL);
                f.disk(p, .7, 0, age >= 0);
            }
            if (f.hard && i <= 5 && age >= 7 && age <= 23) f.disk(p, .62, 1, age >= 20);
        }
    }

    private static void sagume(BossArtFrame f) {
        boolean flip = (f.cycle & 1) == 0;
        int speak = f.hard ? 36 : 28;
        double spread = flip ? progress(f.t - speak + 7, 7) : 0;
        if (f.hard && f.t < 28) spread = .6 * Math.sin(f.t * Math.PI / 28);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 lip = f.body().add(0, .65, 0);
            f.line(lip, f.at(lip, s * (spread * 1.5 + .2), 0).add(0, .6, 0), PEARL);
        }
        if (f.t == speak) {
            f.hint(flip ? "羽纹全开，落矢已反转" : "闭口，按箭头避让");
            f.cue(flip ? DuelSound.SHIMMER : DuelSound.BLOCK);
        }
        for (int i = -2; i <= 2; i++) {
            boolean down = ((i & 1) == 0) ^ (flip && f.t >= speak);
            Vec3 base = f.at(f.start, 1.9 * i, 0);
            Vec3 tip = base.add(0, 1.45 - (down ? 1.6 : -1) * progress(f.t - 49, 9), 0);
            double tail = down ? .4 : -.4;
            f.line(tip, f.at(tip, -.3, 0).add(0, tail, 0), f.color);
            f.line(tip, f.at(tip, .3, 0).add(0, tail, 0), f.color);
            if (down && f.t >= speak && f.t < 66) {
                f.beam(f.at(base, 0, -3), f.at(base, 0, 3), .48, 0, f.t >= 58);
            }
        }
        if (f.t == 58) f.cue(DuelSound.NEEDLE);
    }

    private static void clownpiece(BossArtFrame f) {
        for (int i = 0; i < 4; i++) {
            int age = f.t - 14 * i;
            if (age < 0 || age > 34) continue;
            if (age == 0) f.points[i] = f.target;
            Vec3 p = f.points[i];
            if (age < 12) f.line(f.body(), p.add(0, 1.6, 0), f.color);
            if (age == 20) f.cue(DuelSound.FAN);
            double fall = progress(age - 18, 9);
            f.spark(p.add(0, 1.65 * (1 - fall * fall), 0), ParticleTypes.FLAME);
            f.disk(p, 1.36, i, age >= 27);
            if (f.hard) {
                Vec3 small = f.at(p, (i % 2 == 0 ? f.side : -f.side) * 2, 0);
                f.dot(small.add(0, 1.2 * (1 - progress(age - 11, 9)), 0), BRASS);
                if (age < 27) f.disk(small, .65, i, age >= 20);
            }
        }
    }

    private static void junko(BossArtFrame f) {
        Vec3 center = f.at(f.start, 0, 1.28);
        // Both gates face the same half of the field. Their centres differ by one walking step.
        for (int i = 0; i <= (f.hard ? 1 : 0); i++) {
            int age = f.t - 32 - 19 * i;
            if (age < -30 || age > 28) continue;
            double radius = 5.2 - 4.1 * progress(age, 28);
            double angle = f.side * (i == 0 ? .24 : -.16);
            double opening = Math.min(1.17, 1.25 / radius);
            if (age == 0) f.cue(DuelSound.GLINT);
            arc(f, center, radius, angle, opening, 18, i, age >= 0);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 tip = polar(f, center, angle + s * opening, radius);
                Vec3 beacon = tip.add(0, .92, 0);
                f.line(tip, beacon, PEARL);
                f.dot(beacon, 0xFFFFFF);
                if (age % 5 == 0) f.spark(beacon, ParticleTypes.END_ROD);
            }
        }
    }

    private static void hecatia(BossArtFrame f) {
        int phase = Math.min(f.t / 26, 2);
        int age = f.t - phase * 26;
        int world = f.hard ? 2 - phase : phase;
        if (f.lunatic) world = (world + f.cycle) % 3;
        if (age == 0) f.hint(switch (world) {
            case 0 -> "红星，弹环内收";
            case 1 -> "蓝星，弹环外推";
            default -> "异界星，停住再横移";
        });
        for (int i = 0; i < 3; i++) {
            int color = switch (i) {
                case 0 -> 0xE77879;
                case 1 -> 0x6D8BC4;
                default -> BRASS;
            };
            Vec3 orb = f.at(f.start, (i - 1) * 1.8, -1.5).add(0, i == world ? 1.55 : 2.4, 0);
            f.ring(orb, .35, color);
            if (i == world) f.line(orb, f.start, color);
        }
        if (age == 16) f.cue(DuelSound.ORB);
        double path = progress(age - 16, 9);
        if (world == 2) {
            for (int i = -1; i <= 1; i++) {
                Vec3 p = f.at(f.start, i * 2.6 + f.side * (path - .5) * 2.25, 0);
                f.beam(f.at(p, 0, -2.6), f.at(p, 0, 2.6), .32, phase, age >= 16);
            }
        } else {
            double radius = .45 + 3.25 * (world == 1 ? path : 1 - path);
            arc(f, f.at(f.start, 0, -1.65), radius, Math.PI + .94 * f.side, .83, 8, phase, age >= 16);
        }
    }
}

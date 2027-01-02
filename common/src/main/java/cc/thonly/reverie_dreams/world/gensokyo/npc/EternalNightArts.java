package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** Night trail, the shrine visitors and the bamboo forest. */
final class EternalNightArts {
    private static final int PAPER = 0xF2F6F3;
    private static final int GOLD = 0xFFF0B1;
    private static final int INK = 0x293746;
    private static final int FIRE = 0xFF7044;
    private static final int GRASS_TIP = 0xB8D884;

    private EternalNightArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("wriggle_nightbug", "提灯游行", "诱出弧线，灯停时切进内侧", EternalNightArts::wriggle));
        add.accept(new BossArt("mystia_lorelei", "林间应答", "鸟影逆序飞出，先躲最后一只", EternalNightArts::mystia));
        add.accept(new BossArt("kamishirasawa_keine", "被吃掉的一行", "记住墨迹消失的空拍", EternalNightArts::keine));
        add.accept(new BossArt("reimu", "参道两侧，禁止通行", "看铃铛，走御札之间", EternalNightArts::reimu));
        add.accept(new BossArt("marisa", "彗星的急刹车", "引开炮口，避开被点亮的星屑", EternalNightArts::marisa));
        add.accept(new BossArt("inaba_tewi", "好一条近路", "跟着贴地的脚印走", EternalNightArts::tewi));
        add.accept(new BossArt("reisen", "两眼之间的月亮", "虚实交换后走空心瞳", EternalNightArts::reisen));
        add.accept(new BossArt("erin", "牵星缝月", "让前两箭靠近，再绕到弦后", EternalNightArts::erin));
        add.accept(new BossArt("houraisan_kaguya", "难题也有别解", "找缺口，抢打宝物的弱点", EternalNightArts::kaguya));
        add.accept(new BossArt("huziwara_no_mokou", "把黎明烧出来", "打灭翼根的余火，避开逆飞", EternalNightArts::mokou));
    }

    private static void wriggle(BossArtFrame f) {
        if (f.t == 34) f.cue(DuelSound.GLINT);
        for (int i = 0; i < 5; i++) {
            int fire = 53 + (f.hard ? 4 - i : i) * 5;
            if (f.t > fire + 4) continue;
            if (f.t <= 34) f.points[i] = f.past(8 * i);
            Vec3 lamp = f.points[i];
            double angle = f.t * .31 + i;
            Vec3 light = f.at(lamp, .34 * Math.cos(angle), .34 * Math.sin(angle)).add(0, .34 * Math.sin(angle), 0);
            f.dot(light, GOLD);
            f.dot(lamp, f.color);
            if (i > 0 && f.t < 53) f.line(lamp, f.points[i - 1], f.color);
            if (f.t >= 34) f.disk(lamp, f.lunatic && i == 0 ? 1.68 : 1.12, 0, f.t >= fire);
            if (f.t == fire) {
                f.cue(DuelSound.ORB);
                f.spark(lamp, ParticleTypes.END_ROD);
            }
        }
    }

    private static void mystia(BossArtFrame f) {
        for (int i = 0; i < 3; i++) {
            int perch = 8 * i;
            int sing = 35 + (2 - i) * 15;
            int hold = f.hard && i == 1 ? (f.lunatic ? 17 : 12) : 5;
            if (f.t < perch || f.t > sing + hold) continue;
            if (f.t == perch) {
                f.points[i] = f.target;
                f.cue(DuelSound.PIN);
            }
            Vec3 mark = f.points[i];
            Vec3 branch = f.at(mark, (i - 1) * 2.75 * f.side, -3.5).add(0, 1.25, 0);
            Vec3 end = f.at(mark, -(i - 1) * 1.5 * f.side, 2.1).add(0, -.42, 0);
            double spread = Math.clamp((f.t - sing + 14) / 14.0, .16, 1);
            if (f.t >= sing) spread *= 1 - (f.t - sing) / (double) hold;
            Vec3 bird = branch.lerp(end, Math.max(0, (f.t - sing) / (double) hold));
            for (int side = -1; side <= 1; side += 2)
                f.line(bird, f.at(bird, side * .74 * spread, -.2).add(0, .52 * spread, 0), f.color);
            if (f.t >= sing - 19) f.beam(branch, end, .37, i, f.t >= sing);
            if (f.t == sing) f.cue(DuelSound.FAN);
        }
    }

    private static void keine(BossArtFrame f) {
        int erased = Math.floorMod(f.cycle + (f.lunatic ? 2 : 1), 3);
        for (int page = 0; page < 3; page++) {
            Vec3 scroll = f.at(f.origin, (page - 1) * 1.65, .7).add(0, .92, 0);
            int fire = 34 + (f.hard ? 2 - page : page) * 16;
            if (f.t < 5 * page || f.t > fire + 6) continue;
            Vec3 low = scroll.add(0, -.63, 0), high = scroll.add(0, .63, 0);
            f.line(low, high, PAPER);
            if (page == erased && f.t >= 16) {
                if (f.t == 16) f.cue(DuelSound.SHIMMER);
                if (f.t == fire) {
                    f.hint("墨迹消失 · 此时抢攻");
                    f.flags[0] = f.hits;
                }
                if (f.t > fire && f.hits > f.flags[0]) {
                    f.counter("趁虚改写");
                    return;
                }
                continue;
            }
            if (page == 1) f.ring(scroll, .35, INK);
            else {
                Vec3 corner = f.at(scroll, .53, 0).add(0, page == 0 ? .44 : -.44, 0);
                f.line(corner, scroll.subtract(corner.subtract(scroll)), INK);
            }
            if (f.t == fire) f.cue(DuelSound.SLASH);
            if (f.t < fire - 18) continue;
            if (page == 1) f.disk(f.start, 1.44, page, f.t >= fire);
            else f.beam(f.at(f.start, -3, (page - 1) * 2.4), f.at(f.start, 3, (1 - page) * 2.4),
                    .4, page, f.t >= fire);
        }
    }

    private static void reimu(BossArtFrame f) {
        // Each bounce folds the approach at a different bell. The inside elbow is left unsealed.
        boolean second = f.hard && f.t >= 51;
        int sign = second ? -f.side : f.side;
        int fire = second ? 69 : 39;
        int delay = second ? 51 : 0;
        int age = f.t - delay;
        Vec3 bell = f.at(f.start, 1.48 * sign, 0);
        Vec3 entrance = f.at(f.start, 0, -5.4);
        Vec3 exit = f.at(f.start, f.lunatic && second ? -sign * 1.8 : 0, 4.4);
        Vec3 ball = age < 16 ? entrance.lerp(bell, age / 16.0) : bell.lerp(exit, Math.min(1, (age - 16) / 16.0));
        double arc = Math.max(0, 1.45 * Math.sin(age % 16 * Math.PI / 16));
        if (age <= 32) {
            f.ring(ball.add(0, arc, 0), .31, f.color);
            f.dot(ball.add(0, arc + .14, 0), PAPER);
        }
        f.ring(bell.add(0, .8, 0), .24, GOLD);
        if (age == 16) f.cue(DuelSound.GLINT);
        if (f.t == fire) f.cue(DuelSound.BURST);
        if (f.t > fire + 10) return;
        for (int side = -1; side <= 1; side += 2) {
            Vec3 a = f.at(entrance, side * 1.45, 0);
            Vec3 b = f.at(bell, side * 1.45, 0);
            Vec3 c = f.at(exit, side * 1.45, 0);
            Vec3 corner = sign == side ? b.lerp(a, .38) : b;
            f.beam(a, corner, .34, second ? 1 : 0, f.t >= fire);
            f.beam(b, c, .34, second ? 1 : 0, f.t >= fire);
            for (int i = 0; i <= 8; i++) {
                Vec3 slip = i <= 4 ? a.lerp(corner, i / 4.0) : b.lerp(c, (i - 4) / 4.0);
                f.line(slip.add(0, -.32, 0), slip.add(0, .38, 0), PAPER);
                f.dot(slip, f.color);
            }
        }
        if (f.t < 35) f.move(entrance.lerp(bell, .6 * f.t / 35));
        if (f.t == fire + 9 && f.near(f.body(), 2.3) && !f.struck()) f.counter("抢过折角");
    }

    private static void marisa(BossArtFrame f) {
        // Sample the actual broom route, so obstructions can shorten the trail but never move its warning.
        final int stop = 32;
        if (f.t <= stop) {
            double theta = f.t * Math.PI / stop;
            f.move(f.at(f.origin, f.side * 2.5 * (1 - Math.cos(theta)), 3.72 * Math.sin(theta)));
            if (f.t % 4 == 0) f.points[f.t / 4] = f.body();
            f.spark(f.body(), ParticleTypes.END_ROD);
            f.line(f.body(), f.target, f.color);
        }
        if (f.t == stop) {
            f.cue(DuelSound.FOCUS);
            Vec3 axis = f.target.subtract(f.body());
            if (axis.lengthSqr() < .25) axis = f.forward;
            f.points[9] = f.clip(f.body(), f.target.add(axis.normalize().scale(4)));
            for (int i = 0; i <= 6; i++) {
                Vec3 star = f.points[i];
                if (star.distanceToSqr(f.body()) > 3.24 && ScarletArts.distanceToLine(star, f.body(), f.points[9]) <= 1.44) {
                    f.flags[0] = i + 1;
                    break;
                }
            }
            f.hint(f.flags[0] == 0 ? "急刹 · 横移避炮" : "星屑点燃 · 远离十字星");
        }
        if (f.t >= stop && f.t <= 63) {
            Vec3 muzzle = f.points[8];
            f.beam(muzzle, f.points[9], .56, 0, f.t >= 51);
            if (f.t == 51) f.cue(DuelSound.BEAM);
            if (f.t >= 51) f.move(muzzle.add(muzzle.subtract(f.points[9]).normalize().scale(1.25)));
        }
        for (int i = 0; i <= Math.min(8, f.t / 4); i++) {
            Vec3 star = f.points[i];
            int hop = Math.abs(i - (f.flags[0] - 1));
            if (f.flags[0] == 0 || hop > (f.lunatic ? 3 : f.hard ? 2 : 1)) {
                if (f.t < 56) f.dot(star, GOLD);
                continue;
            }
            int fire = 53 + hop * (f.lunatic ? 7 : 8);
            if (f.t > fire + 5) continue;
            f.line(star.add(0, .38, 0), star.add(0, -.38, 0), GOLD);
            f.line(f.at(star, .34, 0), f.at(star, -.34, 0), GOLD);
            f.disk(star, .94, 1, f.t >= fire);
            if (f.t == fire) f.spark(star, ParticleTypes.CRIT);
        }
    }

    private static void tewi(BossArtFrame f) {
        int sign = f.side;
        Vec3 start = f.at(f.start, sign * 1.65, 2.25);
        Vec3 end = f.at(f.start, sign * (f.hard ? -1.65 : 1.65), -4.25);
        Vec3 decoy = f.at(f.start, -sign * 1.65, 2.25);
        Vec3 trap = f.at(f.start, -sign * (f.hard ? -1.65 : 1.65), -4.25);
        for (int j = 0; j <= Math.min(10, f.t / 2); j++) {
            Vec3 truePrint = start.lerp(end, j / 10.0).add(0, -.72, 0);
            Vec3 falsePrint = decoy.lerp(trap, j / 10.0).add(0, -.25, 0);
            f.dot(truePrint, GRASS_TIP);
            f.dot(falsePrint, f.color);
            f.dot(f.at(truePrint, .18, .12), PAPER);
            f.dot(f.at(falsePrint, .18, .12), PAPER);
        }
        if (f.t == 27) f.cue(DuelSound.GLINT);
        if (f.t >= 27 && f.t < 66) {
            if (f.hard) {
                f.beam(decoy, decoy.lerp(trap, .32), .48, 0, f.t >= 47);
                f.beam(trap, trap.lerp(decoy, .32), .48, 0, f.t >= 47);
            } else f.beam(decoy, trap, .48, 0, f.t >= 47);
            // The lure closes behind the player. Even on hard the crossing itself stays open.
            f.disk(f.at(f.start, 0, .56), .84, 0, f.t >= 47);
            if (f.lunatic) f.disk(decoy, 1.15, 0, f.t >= 51);
            if (f.t == 47) f.cue(DuelSound.CRACK);
        }
        if (f.t >= 42 && f.near(end, 1.05) && !f.struck()) f.counter("看穿兔径");
    }

    private static void reisen(BossArtFrame f) {
        boolean echo = f.hard && f.t >= 49;
        int step = echo ? f.t - 49 : f.t;
        int fire = echo ? 25 : 41;
        int sign = echo ? -f.side : f.side;
        int merge = echo ? 4 : 15;
        double split = Math.clamp((step - merge) / 5.0, -1, 1);
        if (step == merge) f.cue(DuelSound.PIN);
        for (int i = -1; i <= 1; i++) {
            double x = i * 3.28 + sign * .82 + (f.lunatic && echo ? 1.64 * sign : 0);
            Vec3 real = f.at(f.start, x - sign * split * .82, 0);
            Vec3 fake = f.at(f.start, x + sign * split * .82, 0);
            f.ring(fake, .35, f.color);
            f.line(real.add(0, -.4, 0), real.add(0, .44, 0), PAPER);
            if (step >= merge + 5 && step <= fire + 5)
                f.beam(f.at(real, 0, -3.2), f.at(real, 0, 3.2), .34, echo ? 1 : 0, step >= fire);
        }
        if (step == fire) f.cue(DuelSound.NEEDLE);
    }

    private static void erin(BossArtFrame f) {
        if (f.t == 7 || f.t == 27) {
            f.points[f.t == 7 ? 0 : 1] = f.target;
            f.cue(DuelSound.NEEDLE);
        }
        if (f.t < 7) return;
        Vec3 a = f.points[0];
        f.ring(a, .23, f.color);
        if (f.t < 27) {
            f.line(f.origin, f.target, f.color);
            return;
        }
        Vec3 b = f.points[1];
        f.ring(b, .23, f.color);
        Vec3 chord = b.subtract(a).multiply(1, 0, 1);
        double length = chord.length();
        Vec3 normal = length < .5 ? f.forward : chord.normalize().yRot((float) (Math.PI / 2));
        if (normal.dot(f.forward) < 0) normal = normal.scale(-1);
        double reach = Math.clamp(length * (f.lunatic ? .68 : .53), .52, 3.8);
        Vec3 travel = normal.scale(reach);
        if (f.t == 51 || f.hard && f.t == 66) f.cue(DuelSound.SURGE);
        if (length < .5) {
            if (f.t <= 56) f.disk(a, .94, 0, f.t >= 51);
            return;
        }
        double sweep = Math.clamp((f.t - 51) / 13.0, 0, 1);
        if (f.hard && f.t >= 66) sweep = Math.max(0, 1 - (f.t - 66) / 12.0);
        if (f.t <= 64 || f.hard) {
            f.line(a, a.add(travel), f.color);
            f.line(b, b.add(travel), f.color);
            f.line(a.add(travel), b.add(travel), PAPER);
            Vec3 shift = travel.scale(sweep);
            f.beam(a.add(shift), b.add(shift), .42, f.t < 66 ? 0 : 1, f.t >= 51);
        }
    }

    private static void kaguya(BossArtFrame f) {
        // Each treasure has a distinct opening. Solving it by movement leaves the weak point optional.
        int relic = f.lunatic ? f.cycle * 2 % 5 : f.cycle % 5;
        int side = f.hard && f.t >= 19 ? -f.side : f.side;
        Vec3 gap = f.at(f.start, side * 1.92, 0);
        if (f.t == 0) f.hint(switch (relic) {
            case 0 -> "火鼠裘 · 穿冷边，断系带";
            case 1 -> "龙颈玉 · 过玉珠间隙，断玉绳";
            case 2 -> "御石钵 · 留在钵心或击钵沿";
            case 3 -> "子安贝 · 跟燕尾，击贝壳";
            default -> "蓬莱玉枝 · 走树梢，折新芽";
        });
        if (f.t == 19) {
            String point = switch (relic) {
                case 0 -> "系带";
                case 1 -> "玉绳";
                case 2 -> "钵沿";
                case 3 -> "贝壳";
                default -> "新芽";
            };
            f.node(0, f.at(gap, 0, -1.95), point);
            f.cue(DuelSound.SHIMMER);
        }
        if (f.broken(0)) {
            f.counter("宝物解封");
            return;
        }
        f.ring(gap.add(0, -.58, 0), .48, PAPER);
        if (f.t < 24 || f.t > 72) return;
        boolean live = f.t >= 49;
        if (f.t == 49) f.cue(DuelSound.BURST);
        switch (relic) {
            case 0 -> {
                double depth = -2.8 + Math.max(0, f.t - 49) * .25;
                for (int dir = -1; dir <= 1; dir += 2) {
                    Vec3 edge = f.at(gap, dir * 1.32, depth);
                    f.beam(edge, f.at(f.start, dir * 5.8, depth), .46, 0, live);
                    f.spark(edge, ParticleTypes.FLAME);
                }
            }
            case 1 -> {
                for (int i = -2; i <= 2; i++) {
                    if (i == side) continue;
                    Vec3 pearl = f.at(f.start, 1.92 * i, 0);
                    f.ring(pearl, .35, GOLD);
                    f.disk(pearl, .85, 0, live);
                }
            }
            case 2 -> {
                for (int i = -1; i <= 1; i += 2) {
                    f.beam(f.at(gap, 1.6 * i, -1.6), f.at(gap, 1.6 * i, 1.6), .35, 0, live);
                    f.beam(f.at(gap, -1.6, 1.6 * i), f.at(gap, 1.6, 1.6 * i), .35, 0, live);
                }
            }
            case 3 -> {
                Vec3 tail = f.at(gap, 0, -3.4);
                for (int i = -1; i <= 1; i += 2) {
                    f.beam(tail, f.at(gap, i * 3.22, 2.1), .39, 0, live);
                    f.dot(f.at(gap, i, .6), PAPER);
                }
            }
            default -> {
                Vec3 trunk = f.at(f.start, 0, -1.6);
                f.beam(trunk, f.at(f.start, 0, 3.5), .33, 0, live);
                for (int i = -1; i <= 1; i += 2) f.beam(trunk, f.at(f.start, i * 3, -3), .33, 0, live);
            }
        }
    }

    private static void mokou(BossArtFrame f) {
        Vec3 junction = f.at(f.start, 0, -.26);
        Vec3 wingRoot = f.at(f.start, -2.05 * f.side, -1.23);
        Vec3 farWing = f.at(f.start, 2.05 * f.side, 1.15);
        int returnAt = f.hard ? 69 : 63;
        if (f.lunatic && f.t >= 46 && !f.broken(0) && !f.broken(1)) f.disk(junction, 1.24, 2, f.t >= returnAt);
        if (f.t == 14) f.node(0, wingRoot, "白炽余火");
        if (f.t == 31) f.node(1, farWing, "白炽余火");
        for (int i = 0; i < 2; i++) {
            int fire = 26 + 17 * i;
            Vec3 a = i == 0 ? f.origin : wingRoot;
            Vec3 b = i == 0 ? wingRoot : farWing;
            if (f.t >= fire - 20 && f.t < fire + 10) {
                if (f.t == fire) f.cue(DuelSound.PULSE);
                if (f.t >= fire) f.move(b);
                f.beam(a, b, .42, i, f.t >= fire);
            }
            if (f.t < fire || f.broken(i)) continue;
            for (int n = 1; n <= 4; n++) {
                Vec3 feather = f.at(b, (2 * i - 1) * f.side * .42 * n, .36 * n);
                f.line(b, feather.add(0, .26 * (5 - n), 0), n % 2 == 0 ? GOLD : FIRE);
            }
            int echo = returnAt + (1 - i) * 6;
            if (f.t >= echo - 18 && f.t < echo + 4) {
                if (f.t == echo) f.cue(DuelSound.SURGE);
                f.beam(b, a, .48, 2, f.t >= echo);
            }
        }
        if (f.broken(0) && f.broken(1)) {
            f.counter("双翼熄灭");
            return;
        }
        if (f.t >= 50 && f.t < returnAt) {
            f.ring(junction.add(0, -.53, 0), (returnAt - f.t) * .09, FIRE);
            f.spark(junction, ParticleTypes.FLAME);
        }
    }
}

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

/** The market and mines. Every offer, constellation and vein is local to one cast. */
final class MarketArts {
    private MarketArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("goutokuzi_mike", "招客又送客", "方孔钱折返，爪纹钱继续向内", MarketArts::mike));
        add.accept(new BossArt("yamashiro_takane", "林子里有埋伏", "引开旗阵，再绕到旗后", MarketArts::takane));
        add.accept(new BossArt("komakusa_sannyo", "一口烟的工夫", "烟斗亮时从烟环远端穿出", MarketArts::sannyo));
        add.accept(new BossArt("tamatsukuri_misumaru", "勾玉的锁孔", "玉孔重合时，切进内圈", MarketArts::misumaru));
        add.accept(new BossArt("kudamaki_tsukasa", "狐狸指的那条路", "看尾影，绕到没有尾印的狐火后", MarketArts::tsukasa));
        add.accept(new BossArt("iizunamaru_megumu", "把星空钉在山顶", "击碎星影，让天图从中间断开", MarketArts::megumu));
        add.accept(new BossArt("tenkyu_chimata", "落槌前，谁是买家", "菱形换盾，双箭换快步，另一件归千亦", MarketArts::chimata));
        add.accept(new BossArt("himemushi_momoyo", "一口咬穿龙脉", "把掘进路线引向冒火花的硬矿结", MarketArts::momoyo));
    }

    private static void mike(BossArtFrame f) {
        if (f.t == 23 || f.t == 43 || (f.hard && f.t == 61)) f.cue(DuelSound.GLINT);
        boolean second = f.hard && f.t >= 61;
        if (!f.hard && f.t > 61) return;
        Vec3 paw = f.at(f.body(), (f.t < 43 || second ? f.side : -f.side) * .58, 0);
        f.line(f.body(), paw.add(0, .75, 0), BRASS);
        for (int i = -2; i <= 2; i++) {
            boolean coin = (i & 1) == 0;
            double z = 4.2 - 5.5 * progress(f.t - 23, 19);
            if (f.t >= 43) {
                z += (coin ? 4.6 : -3.4) * progress(f.t - 43, 16);
                if (second) z += (coin ? -5.4 : 6.4) * progress(f.t - 61, 18);
            }
            Vec3 p = f.at(f.start, 1.95 * i, z);
            Vec3 badge = p.add(0, .63, 0);
            if (coin) {
                for (int s = -1; s <= 1; s += 2) {
                    Vec3 a = f.at(badge, .27 * s, 0);
                    f.line(a.add(0, -.27, 0), a.add(0, .27, 0), BRASS);
                    f.line(f.at(badge, -.27, 0).add(0, .27 * s, 0),
                            f.at(badge, .27, 0).add(0, .27 * s, 0), BRASS);
                }
            } else {
                f.dot(badge, MINT);
                for (int j = -1; j <= 1; j++) f.dot(f.at(badge, .25 * j, 0).add(0, .32 - .1 * Math.abs(j), 0), MINT);
            }
            f.beam(f.at(p, -.41, 0), f.at(p, .41, 0), .28, second ? 2 : f.t >= 43 ? 1 : 0, f.t >= 23);
        }
    }

    private static void takane(BossArtFrame f) {
        if (f.t <= 12) {
            Vec3 retreat = f.target.subtract(f.start).multiply(1, 0, 1);
            f.points[0] = retreat.lengthSqr() < .25 ? f.forward : retreat.normalize();
            f.points[1] = f.target;
        }
        Vec3 road = f.points[0];
        Vec3 cross = new Vec3(road.z, 0, -road.x);
        for (int i = 0; i < 3; i++) {
            int planted = 12 + i * 7;
            if (f.t < planted) continue;
            int side = i == 1 ? -f.side : f.side;
            Vec3 anchor = f.points[1].add(road.scale(i * 1.55));
            if (i == 2 && f.hard) {
                Vec3 chase = f.past(Math.max(0, f.t - 33));
                anchor = anchor.lerp(chase, .65 * progress(f.t - planted, 7));
            }
            Vec3 pole = anchor.add(cross.scale(3.15 * side));
            Vec3 tip = pole.add(0, 1.24, 0);
            Vec3 edge = tip.add(cross.scale(-side * .84)).add(0, -.35 + .16 * Math.sin(f.t * .6), 0);
            f.line(pole.add(0, -.55, 0), tip, BRASS);
            f.line(tip, edge, f.color);
            f.line(edge, tip.add(0, -.75, 0), f.color);
            int shot = 51 + i * 7;
            if (f.t == planted) f.cue(DuelSound.PIN);
            if (f.t == shot) f.cue(DuelSound.NEEDLE);
            if (f.t < shot + 5) {
                Vec3 finish = anchor.subtract(cross.scale(2.7 * side)).add(road.scale(1.45 - i * 1.45));
                f.beam(pole, finish, .45, i, f.t >= shot);
            }
        }
        if (f.t == 71 && !f.struck() && f.target.subtract(f.points[1]).dot(road) < -1.6)
            f.counter("绕过伏兵");
    }

    private static void sannyo(BossArtFrame f) {
        Vec3 pipe = f.at(f.body(), .55 * f.side, 0).add(0, .59, 0);
        f.line(f.body().add(0, .54, 0), pipe, BRASS);
        if (f.t == 29) f.cue(DuelSound.SURGE);
        if (f.t >= 29 && f.t < 64) f.spark(pipe, ParticleTypes.FLAME);
        if (f.t == 65) f.cue(DuelSound.PIN);
        if (f.t >= 65) {
            f.spark(pipe, ParticleTypes.SMOKE);
            return;
        }
        for (int i = 0; i <= (f.hard ? 1 : 0); i++) {
            Vec3 center = f.at(f.start, i == 0 ? 0 : -f.side * 1.34, -2.4);
            double opened = progress(f.t - 23 + 6 * i, 26);
            double start = Math.PI - f.side * (.85 + i * .45);
            double gap = .14 + opened * .65;
            // Tilt both the illustrated arc and the collision segments, so its height is readable.
            Vec3 previous = null;
            for (int j = 0; j <= 8; j++) {
                double angle = start + gap + j * (Math.PI - gap) / 4;
                Vec3 p = polar(f, center, angle, 2.4).add(0, f.side * .58 * Math.sin(angle), 0);
                if (previous != null) f.beam(previous, p, .29, 0, f.t >= 49);
                if (j % 2 == 0) f.dot(p.lerp(pipe, progress(f.t - 29, 34)), BRASS);
                if (j == 0 || j == 8) f.spark(p, ParticleTypes.SMOKE);
                previous = p;
            }
        }
    }

    private static void misumaru(BossArtFrame f) {
        Vec3 center = f.at(f.start, 0, -2.7);
        int alignment = f.hard ? 53 : 46;
        double slot = Math.PI + .55 * f.side;
        if (f.t == alignment) {
            f.cue(DuelSound.GLINT);
            f.hint("玉孔重叠，向里走");
        }
        for (int i = 0; i < 2; i++) {
            double rotate = 1 - progress(f.t, i == 0 ? 46 : alignment);
            double angle = slot + (i == 0 ? -1 : 1) * f.side * rotate * Math.PI;
            double advance = progress(f.t - alignment, 23);
            double radius = i == 0 ? 4.2 - 1.77 * advance : 1.26 + 1.66 * advance;
            Vec3 hole = polar(f, center, angle, radius);
            f.ring(hole, .31, BRASS);
            f.dot(polar(f, center, angle + (i == 0 ? .16 : -.16), radius), f.color);
            if (f.hard && f.t < alignment) f.line(hole, polar(f, center, slot, radius), BRASS);
            // The outer lock stays live while the holes travel. A late inner lock waits
            // for the same gold mark, then the two openings stay aligned as they cross.
            if (f.t < 74) {
                arc(f, center, radius, angle, Math.min(1.24, 1.31 / radius), 8, 0, f.t >= 31);
            }
        }
        if (f.t == 74 && f.near(center, 1.4) && !f.struck()) f.counter("勾玉开锁");
    }

    private static void tsukasa(BossArtFrame f) {
        int side = f.side;
        Vec3 flame = f.at(f.start, 2.65 * side, 0);
        Vec3 safe = f.at(f.start, -2.65 * side, 0);
        Vec3 tail = f.body().add(0, -.42, 0);
        int pointing = f.hard && f.t < 24 ? -side : side;
        f.line(f.body(), f.at(f.body(), pointing * .93, .35).add(0, .43, 0), PEARL);
        for (int i = 0; i < 2; i++) {
            Vec3 point = i == 0 ? flame : safe;
            f.ring(point, .48, f.color);
            f.spark(point.add(0, .22, 0), ParticleTypes.FLAME);
        }
        for (int i = 1; i <= 7; i++) {
            Vec3 p = f.at(f.body().lerp(flame, i / 7.0), .4 * Math.sin(i * 1.7), 0).add(0, -.42, 0);
            f.line(tail, p, i == 7 ? BRASS : f.color);
            tail = p;
        }
        if (f.t == 30) f.cue(DuelSound.PIN);
        if (f.t == 52) f.cue(DuelSound.SURGE);
        if (f.t >= 30 && f.t < 65) {
            Vec3 end = f.at(safe, 1.28 * side, 0);
            f.beam(flame, end, .56, 0, f.t >= 52);
            f.spark(flame.lerp(end, progress(f.t - 52, 11)), ParticleTypes.FLAME);
        }
        if (f.t == 65 && f.near(safe, 1.04) && !f.struck()) f.counter("识破狐计");
    }

    private static void megumu(BossArtFrame f) {
        Vec3 hub = f.at(f.start, 0, -1.48);
        if (f.t == 2) f.node(0, hub, "主星星影");
        if (f.nodeAt(0) != null) hub = f.nodeAt(0);
        if (!f.broken(0)) {
            f.ring(hub, .59, BRASS);
            f.ring(hub, .9, PEARL);
        }
        for (int i = 0; i < (f.hard ? 6 : 4); i++) {
            int side = (i & 1) == 0 ? f.side : -f.side;
            int row = i / 2;
            Vec3 shadow = f.at(f.start, side * (row == 0 ? 2.24 : 2.93), 1.9 - row * 2.42);
            int age = f.t - 45 - i * 5;
            if (age >= 8) continue;
            Vec3 star = shadow.add(0, 2.72 * (1 - progress(age + 8, 8)), 0);
            f.line(f.at(star, -.36, 0), f.at(star, .36, 0), PEARL);
            f.line(star.add(0, -.36, 0), star.add(0, .36, 0), PEARL);
            if (age == 0) f.cue(DuelSound.PIN);
            if (!f.broken(0)) {
                f.line(hub.add(0, 2.72, 0), star, f.color);
                if (age >= -24) f.beam(hub, shadow, .49, row, age >= 0);
            }
            f.disk(shadow, .95, row, age >= 0);
        }
        if (!f.broken(0) && f.t >= 37 && f.t < 68) f.disk(hub, 1.68, 3, f.t >= 57);
        if (f.t == 78 && f.broken(0) && !f.struck()) f.counter("星图中断");
    }

    private static void chimata(BossArtFrame f) {
        int side = f.hard && (f.cycle & 1) == 1 ? -f.side : f.side;
        Vec3 shield = f.at(f.start, -side * 1.8, 0);
        Vec3 stride = f.at(f.start, side * 1.8, 0);
        if (f.t < 30) {
            // A hollow shield and two chevrons remain distinct without colour.
            for (int s = -1; s <= 1; s += 2) {
                Vec3 edge = f.at(shield, .56 * s, 0);
                f.line(shield.add(0, .71, 0), edge, MINT);
                f.line(shield.add(0, -.71, 0), edge, MINT);
                for (int i = 0; i < 2; i++) {
                    Vec3 tip = stride.add(0, i * .48, 0);
                    f.line(tip, f.at(tip, s * .42, 0).add(0, -.32, 0), BRASS);
                }
            }
            f.ring(shield.add(0, -.51, 0), .79, MINT);
            f.ring(stride.add(0, -.51, 0), .79, BRASS);
            if (f.flags[0] == 0 && f.near(shield, .79)) {
                f.flags[0] = 1;
                f.hint("已选护盾，千亦会快步换位");
            } else if (f.flags[0] == 0 && f.near(stride, .79)) {
                f.flags[0] = 2;
                f.hint("已选快步，千亦会格挡一次");
            }
            return;
        }
        if (f.t == 30) {
            f.cue(DuelSound.PIN);
            switch (f.flags[0]) {
                case 1 -> f.shieldTarget();
                case 2 -> {
                    f.hasteTarget();
                    f.shieldBoss();
                }
                default -> f.hint("流拍，避开虹弹");
            }
        }
        if (f.flags[0] == 1) f.move(f.at(f.origin, side * (f.t < 56 ? 3.4 : -2.3), 0));
        if (f.flags[0] == 2 && f.t < 40) f.ring(f.body(), .84, MINT);
        for (int i = 0; i < 2; i++) {
            int age = f.t - 49 - 19 * i;
            if (age < -19 || age > 8) continue;
            if (age == 0) f.cue(DuelSound.FAN);
            for (int ray = -2; ray <= 2; ray++) {
                double x = ray * 2.2 + side * i * 1.1;
                Vec3 from = f.at(f.start, x, -3.4);
                f.dot(from.add(0, 1, 0), switch (ray) {
                    case -2 -> 0xE77879;
                    case -1 -> BRASS;
                    case 0 -> MINT;
                    case 1 -> 0x6D8BC4;
                    default -> f.color;
                });
                if (f.flags[0] == 0) {
                    f.disk(f.at(from, 0, 4.5 * progress(age, 8)), .51, i, age >= 0);
                } else f.beam(from, f.at(from, 0, 6.8), .33, i, age >= 0);
            }
        }
    }

    private static void momoyo(BossArtFrame f) {
        Vec3 ore = f.at(f.start, 2.1 * f.side, 1.3);
        f.ring(ore, .79, BRASS);
        f.spark(ore, ParticleTypes.CRIT);
        if (f.hard) f.ring(f.at(f.start, -2.1 * f.side, 1.3), .79, f.color);
        if (f.t == 0) f.veil(true);
        if (f.t <= 30) {
            f.points[0] = f.target;
            f.points[1] = f.past(10);
            f.move(f.points[1]);
            f.spark(f.body().add(0, -.52, 0), ParticleTypes.CRIT);
            for (int i = 0; i <= f.t; i += 3) f.dot(f.past(i).add(0, -.6, 0), f.color);
        }
        // Resolve the ore contact once. Exposure or terrain changes during the lunge
        // cannot extend the bite beyond the announced tip.
        if (f.t < 31) return;
        if (f.t == 31) lockBite(f, ore);
        Vec3 jaw = f.points[2];
        Vec3 end = f.points[3];
        if (f.t == 51) {
            f.veil(false);
            f.cue(DuelSound.IMPACT);
        }
        f.move(f.t < 51 ? jaw : end);
        if (f.t < 66) f.beam(jaw, end, .57, 0, f.t >= 51);
        if (f.t == 66 && f.flags[0] == 1 && !f.struck()) f.counter("矿结卡住牙尖");
    }

    private static void lockBite(BossArtFrame f, Vec3 ore) {
        Vec3 delta = f.points[0].subtract(f.points[1]).multiply(1, 0, 1);
        Vec3 axis = delta.lengthSqr() > .09 ? delta.normalize() : f.forward;
        Vec3 jaw = f.points[0].subtract(axis.scale(1.6));
        Vec3 end = f.clip(jaw, jaw.add(axis.scale(5.2)));
        double depth = Math.clamp(ore.subtract(jaw).dot(axis), 0, jaw.distanceTo(end));
        Vec3 closest = jaw.add(axis.scale(depth));
        boolean caught = closest.distanceToSqr(ore) < .88;
        f.points[2] = jaw;
        f.points[3] = caught ? closest : end;
        f.flags[0] = caught ? 1 : 0;
        f.cue(DuelSound.PIN);
        f.hint(caught ? "矿结在咬合线上，离开牙尖" : "石屑停下，横移避开咬合线");
    }
}

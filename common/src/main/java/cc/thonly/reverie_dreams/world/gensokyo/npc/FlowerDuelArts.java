package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** The tree, the lily field, the mountain pass, and the sun garden. */
final class FlowerDuelArts {
    private static final int LEAF = 0x7FBB63;
    private static final int IVORY = 0xF2F6F3;
    private static final int HONEY = 0xE6C16C;

    private FlowerDuelArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("lunar", "月光下的休止符", "缺刻闭合前，走最后的亮口", FlowerDuelArts::lunar));
        add.accept(new BossArt("medicine_melancholy", "风从铃兰来", "花茎倒下时绕去上风口", FlowerDuelArts::medicine));
        add.accept(new BossArt("aya", "明日头条", "快门合拢，从取景框长边走出", FlowerDuelArts::aya));
        add.accept(new BossArt("kazami_yuka", "满园向日", "合伞时折返，贴花背穿入内圈", FlowerDuelArts::yuka));
    }

    private static void lunar(BossArtFrame f) {
        // Five successive glints fill a hexagon. The sixth edge stays absent, even during the release.
        if (f.hard && f.t <= 44) halo(f, 1.72, 39, 0);
        if (!f.hard || f.t >= 36) halo(f, 2.86, 59, 1);
        if (f.t >= 34 && f.t < 68) f.disk(f.start, 1.37, 1, f.t >= 59);
        Vec3 path = f.at(f.start, f.side * 3.3, 0);
        f.dot(path.add(0, -.45, 0), IVORY);
        if (f.t == 68 && f.near(path, 1) && !f.struck()) f.counter("穿过月晕");
    }

    private static void halo(BossArtFrame f, double radius, int fire, int pulse) {
        int first = fire - 39;
        for (int i = 0; i < 5; i++) {
            double angle = (i + .5) * Math.PI / 3;
            Vec3 a = f.at(f.start, f.side * radius * Math.cos(angle), radius * Math.sin(angle));
            Vec3 b = f.at(f.start, f.side * radius * Math.cos(angle + Math.PI / 3),
                    radius * Math.sin(angle + Math.PI / 3));
            int close = first + i * 4;
            if (f.t <= close) {
                f.dot(a, f.color);
                f.dot(b, f.color);
            } else if (f.t <= fire + 7) {
                f.beam(a, b, .29, pulse, f.t >= fire);
                if (f.t == fire && (i % 2 == 0 || f.lunatic)) f.fan(a.lerp(b, .5), f.start, 1, 0, .2);
            }
        }
        if (f.t == fire) f.cue(DuelSound.SHIMMER);
    }

    private static void medicine(BossArtFrame f) {
        for (int i = 0; i < 3; i++) {
            if (f.t <= i * 13 + 3) f.points[i] = f.target;
        }
        boolean turn = f.hard && f.t >= 54;
        int fire = turn ? 73 : 47;
        Vec3 wind = (turn ? f.forward : f.right).scale(turn && f.lunatic ? -f.side : f.side);
        for (int i = 0; i < 3; i++) {
            Vec3 lily = f.points[i];
            Vec3 root = lily.add(0, -.71, 0);
            Vec3 stem = lily.add(wind.scale(Math.clamp((f.t - fire + 28) * .045, 0, .6))).add(0, .51, 0);
            f.line(root, stem, LEAF);
            for (int n = 0; n < 3; n++)
                f.dot(stem.add(wind.scale(.18 * n)).add(0, -.12 - n * n * .065, 0), IVORY);
            Vec3 end = lily.add(wind.scale(4.4));
            if (f.t >= fire - 18 && f.t < fire + 7) f.beam(lily, end, .51, turn ? 1 : 0, f.t >= fire);
            if (f.t >= fire - 18)
                f.dot(lily.lerp(end, (f.t + i * 3) % 12 / 12.0).add(0, .2, 0), f.color);
        }
        if (f.t == 29) {
            // Pursue the densest cluster, not necessarily the last sample.
            int best = 0;
            double closest = Double.MAX_VALUE;
            for (int i = 0; i < 3; i++) {
                double spread = f.points[i].distanceToSqr(f.points[(i + 1) % 3])
                        + f.points[i].distanceToSqr(f.points[(i + 2) % 3]);
                if (spread < closest) {
                    closest = spread;
                    best = i;
                }
            }
            f.points[3] = f.points[best];
        }
        if (f.t >= 29 && f.t <= fire) f.move(f.points[3].add(wind.scale(1.46)));
        if (f.t == fire) f.cue(DuelSound.FAN);
        if (f.t == 79 && !f.struck() && f.near(f.points[3].subtract(wind.scale(1.48)), 1.15))
            f.counter("上风口");
    }

    private static void aya(BossArtFrame f) {
        boolean second = f.hard && f.t >= 55;
        int lock = second ? 55 : 29;
        int fire = second ? 73 : 47;
        if (f.t > fire + 7) return;
        if (f.t <= lock) f.points[0] = f.target;
        Vec3 photo = f.points[0];
        int sign = second ? -f.side : f.side;
        double width = (second ? 2.15 : 3.54) + Math.max(0, lock - f.t) * .038;
        double height = (second ? 1.02 : 1.53) + Math.max(0, lock - f.t) * .03;
        if (f.t == lock) {
            f.cue(DuelSound.CRACK);
            f.spark(photo.add(0, .7, 0), ParticleTypes.END_ROD);
        }
        int color = f.t < lock ? f.color : IVORY;
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                Vec3 corner = f.at(photo, width * x, height * z).add(0, -.48, 0);
                f.line(corner, f.at(corner, -x * 1.2, 0), color);
                f.line(corner, f.at(corner, 0, -z * .82), color);
            }
        }
        if (f.t < lock) return;
        if (f.lunatic && second) f.beam(f.at(photo, 0, -height), f.at(photo, 0, height), .3, 1, f.t >= fire);
        for (int z = -1; z <= 1; z += 2) {
            Vec3 a = f.at(photo, -sign * width, z * height * .7);
            Vec3 b = f.at(photo, sign * width, -z * height * .7);
            f.beam(a, b, .32, second ? 1 : 0, f.t >= fire);
        }
        if (f.t == fire) f.cue(DuelSound.DASH);
        f.move(f.at(photo, f.t < fire ? -sign * width : sign * width, 0));
    }

    private static void yuka(BossArtFrame f) {
        parasol(f);
        // The first row freezes at 1.6 s. Even the second row allows 18 ticks after its own lock.
        for (int row = 0; row < 2; row++) {
            int lock = 32 + (f.hard ? row * 10 : 0);
            if (f.t <= lock) f.points[row] = f.target;
            if (f.t == lock && (row == 0 || f.hard)) {
                f.cue(DuelSound.PIN);
                f.hint(row == 0 && f.hard ? "前排合伞 · 后排还在追" : "花盘锁定 · 折返");
            }
            for (int col = -1; col <= 1; col++) {
                int order = 1 + col * f.side * (row == 0 ? 1 : -1);
                int fire = 50 + row * 10 + order * 3;
                if (f.t > fire + 6) continue;
                Vec3 head = f.at(f.start, col * 2.25 + (row == 0 ? -.47 : .47), -2.95 - 2.3 * row);
                Vec3 look = f.points[row].subtract(head).multiply(1, 0, 1);
                Vec3 direction = look.lengthSqr() < .01 ? f.forward : look.normalize();
                double grown = Math.clamp((f.t - row * 4 - order * 2) / 11.0, 0, 1);
                sunflower(f, head, direction, grown, f.t >= lock);
                if (f.t >= lock) {
                    Vec3 end = head.add(direction.scale(Math.clamp(look.length() + 3.25, 4, 16)));
                    f.beam(head, end, f.lunatic ? .39 : .32, row, f.t >= fire);
                } else if (grown == 1) f.line(head, head.add(direction.scale(1.1)), HONEY);
                if (f.t == fire && order == 0) f.cue(DuelSound.BEAM);
            }
        }
        if (f.t == 75 && !f.struck() && f.near(f.body(), 3.15)) f.counter("穿过花背");
    }

    private static void sunflower(BossArtFrame f, Vec3 head, Vec3 direction, double grown, boolean locked) {
        if (grown == 0) return;
        Vec3 sprout = head.add(0, -.75, 0);
        Vec3 center = sprout.lerp(head, grown);
        f.line(sprout, center, LEAF);
        f.line(sprout.lerp(center, .31), sprout.add(f.right.scale(.33 * grown)).add(0, .4 * grown, 0), LEAF);
        Vec3 cross = direction.yRot((float) (Math.PI / 2));
        Vec3 face = center.add(direction.scale(.09));
        f.dot(face, locked ? IVORY : HONEY);
        for (int petal = 0; petal < 8; petal++) {
            double angle = petal * Math.PI / 4;
            Vec3 spoke = cross.scale(Math.cos(angle) * .48 * grown).add(0, Math.sin(angle) * .48 * grown, 0);
            Vec3 stem = face.add(spoke.scale(.24));
            Vec3 tip = center.add(spoke);
            Vec3 petalSide = cross.scale(-Math.sin(angle) * .12 * grown).add(0, Math.cos(angle) * .12 * grown, 0);
            Vec3 fold = stem.lerp(tip, .55).add(petalSide);
            f.line(stem, fold, 0xED953B);
            f.line(fold, tip, HONEY);
            f.line(tip, stem, petal % 2 == 0 ? f.color : 0xFFCE50);
        }
    }

    private static void parasol(BossArtFrame f) {
        Vec3 hand = f.at(f.origin, .45 * f.side, .2).add(0, .13, 0);
        double open = Math.clamp((32 - f.t) / 6.0, 0, 1);
        Vec3 top = hand.add(0, 1.33, 0);
        f.line(hand, top, LEAF);
        for (int rib = 0; rib < 8; rib++) {
            double angle = Math.PI * rib / 4 + Math.min(32, f.t) * .055;
            Vec3 brim = f.at(top, Math.cos(angle) * open, Math.sin(angle) * open).add(0, open * .65 - .93, 0);
            if (open == 0) {
                Vec3 seam = hand.lerp(top, .52).add(f.right.scale((rib - 1) * .115));
                f.line(top, seam, rib == 1 ? HONEY : IVORY);
                f.line(seam, brim, LEAF);
                if (rib == 2) break;
            } else f.line(top, brim, IVORY);
        }
    }
}

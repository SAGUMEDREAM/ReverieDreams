package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** Snowfields, the concert hall and the courts beyond the gate. */
final class NetherworldArts {
    private static final int BLOSSOM = 0xF0B9CB;
    private static final int MINT = 0xC7F5E4;
    private static final int GRASS = 0x7FBB63;
    private static final int[] VOICES = {0x9085FA, 0xFFE676, 0xFF81BA};

    private NetherworldArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("letty_whiterock", "雪被下的春天", "踩草痕穿过两道雪锋", NetherworldArts::letty));
        add.accept(new BossArt("chen", "猫又借墙", "等爪印落定，走到折角内侧", NetherworldArts::chen));
        add.accept(new BossArt("alice", "谢幕时请剪线", "解开蝴蝶结或从缺边离开", NetherworldArts::alice));
        add.accept(new BossArt("prismriver", "第四拍留给你", "看声部轮换，第四拍还击", NetherworldArts::trio));
        add.accept(new BossArt("lunasa_prismriver", "迟到的弓声", "沿不动的弦结穿过", NetherworldArts::lunasa));
        add.accept(new BossArt("merlin_prismriver", "喇叭口的晴天", "避开扇口，趁抬头时靠近", NetherworldArts::merlin));
        add.accept(new BossArt("lyrica_prismriver", "黑键之间", "踩刚响过的键", NetherworldArts::lyrica));
        add.accept(new BossArt("youmu", "斩开春雪", "沿刀路前进，半灵缩小时侧身", NetherworldArts::youmu));
        add.accept(new BossArt("yuyuko", "落花归枝", "走空扇骨，擦蝶可拓宽缺口", NetherworldArts::yuyuko));
        add.accept(new BossArt("ran", "九尾演算", "圈定之后改变步幅", NetherworldArts::ran));
        add.accept(new BossArt("yakumo_yukai", "借你的弹，开我的门", "将出口对准伞面，缎带扎紧再躲", NetherworldArts::yukari));
    }

    private static void letty(BossArtFrame f) {
        if (f.t <= 46) snowdrift(f, 0, 26, 1);
        if (f.t >= 33) snowdrift(f, 1, 57, -1);
    }

    private static void snowdrift(BossArtFrame f, int wave, int fire, int direction) {
        double progress = Math.clamp((f.t - fire) / 20.0, 0, 1);
        double depth = (progress * 7 - 3.5) * direction;
        double gap = f.side * (wave == 0 ? 1.05 : f.lunatic ? -1.05 : -.62);
        double width = wave == 1 && f.hard ? 1.6 - .52 * progress : 1.48;
        if (f.t == fire) f.cue(DuelSound.DASH);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 edge = f.at(f.start, gap + side * width, depth);
            f.beam(edge, f.at(f.start, side * 6.5, depth), .37, wave, f.t >= fire);
            f.spark(edge.add(0, .22, 0), ParticleTypes.SNOWFLAKE);
            for (int i = -3; i <= 3; i++) {
                if (wave == 1 && f.hard && f.t >= fire && i > depth + 1) continue;
                f.dot(f.at(f.start, gap + side * .32, i).add(0, -.72, 0), GRASS);
            }
        }
    }

    private static void chen(BossArtFrame f) {
        // The first pounce determines both rebound directions. They never re-aim on contact.
        if (f.t <= 19) {
            int side = Math.abs(f.travel.dot(f.right)) < .025 ? f.side : f.travel.dot(f.right) > 0 ? 1 : -1;
            f.points[0] = f.origin;
            f.points[1] = f.at(f.target, side * .55, .96);
            f.points[2] = f.at(f.target, -side * 3.65, -2.7);
            f.points[3] = f.at(f.target, side * 2.8, f.lunatic ? 1.95 : -1.6);
        }
        if (f.t == 19) f.cue(DuelSound.GLINT);
        int hops = f.hard ? 3 : 2;
        for (int i = 0; i < hops; i++) {
            int fire = 36 + i * 16;
            if (f.t > fire + 10) continue;
            Vec3 a = f.points[i], b = f.points[i + 1];
            for (int claw = -1; claw <= 1; claw++)
                f.dot(f.at(b, claw * .22, -.27 + .1 * Math.abs(claw)).add(0, -.5, 0), f.color);
            f.spark(b.add(0, -.6, 0), ParticleTypes.CRIT);
            if (f.t < 19 || f.t < fire - 23) f.line(a, b, f.color);
            else f.beam(a, b, .42, i, f.t >= fire);
            if (f.t == fire) f.cue(DuelSound.DASH);
            if (f.t >= fire) {
                double fraction = (f.t - fire) / 10.0;
                f.move(a.lerp(b, fraction).add(0, .68 * Math.sin(fraction * Math.PI), 0));
            }
        }
    }

    private static void alice(BossArtFrame f) {
        int sign = f.hard ? -1 : 1;
        Vec3 knot = f.at(f.start, 0, -2.35 * sign);
        if (f.t == 0) f.node(0, knot, "蝴蝶结");
        if (f.nodeAt(0) != null) knot = f.nodeAt(0);
        if (f.broken(0)) {
            f.cue(DuelSound.CRACK);
            f.counter("断线谢幕");
            return;
        }
        double pull = Math.clamp((f.t - 42) / 29.0, 0, 1);
        Vec3 top = knot.lerp(f.start, pull);
        Vec3 left = f.at(f.start, -3.4, 1.85 * sign).lerp(f.start, pull);
        Vec3 right = f.at(f.start, 3.4, 1.85 * sign).lerp(f.start, pull);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 bow = f.at(knot, side * .45, 0);
            f.line(knot, bow.add(0, .3, 0), BLOSSOM);
            f.line(knot, bow.add(0, -.3, 0), BLOSSOM);
            Vec3 doll = side < 0 ? left : right;
            f.line(doll, doll.add(0, 1.12, 0), f.color);
            f.spark(doll.add(0, .65, 0), ParticleTypes.END_ROD);
        }
        if (f.t == 42) f.cue(DuelSound.SLASH);
        if (f.t < 71) {
            f.beam(top, left, .31, 0, f.t >= 42);
            f.beam(top, right, .31, 0, f.t >= 42);
            if (f.t >= 27) f.beam(left, right, .31, 0, f.t >= (f.lunatic ? 48 : 55));
        } else {
            if (f.t == 71) f.removeNode(0);
            f.spark(f.start, ParticleTypes.CRIT);
        }
    }

    private static void trio(BossArtFrame f) {
        // Each soloist gets a beat of preview. The fourth beat remains empty in every arrangement.
        int lead = f.hard ? 1 + (f.cycle & 1) : 0;
        for (int beat = 0; beat < 3; beat++) {
            int voice = Math.floorMod(lead + (f.lunatic ? -beat : beat), 3);
            int fire = 28 + beat * 15;
            Vec3 podium = f.at(f.origin, 2.25 * (voice - 1), 0);
            f.line(podium, podium.add(0, f.t >= 73 ? -.4 : .85, 0), VOICES[voice]);
            if (f.t < fire - 22 || f.t > fire + 4) continue;
            if (f.t == fire - 22) f.points[beat] = f.target;
            Vec3 mark = f.points[beat];
            f.ring(podium, .52, VOICES[voice]);
            boolean live = f.t >= fire;
            switch (voice) {
                case 0 -> {
                    if (f.t == fire) f.cue(DuelSound.PIN);
                    f.beam(f.at(mark, -4.2, 0), f.at(mark, 4.2, 0), .32, beat, live);
                }
                case 1 -> {
                    if (f.t == fire) f.cue(DuelSound.FAN);
                    for (int n = -1; n <= 1; n++) f.beam(podium, f.at(mark, n * 2.6, 1), .33, beat, live);
                }
                case 2 -> {
                    if (f.t == fire) f.cue(DuelSound.GLINT);
                    f.disk(mark, 1.1, beat, live);
                    f.disk(f.at(mark, f.side * 3.2, 0), .95, beat, live);
                }
            }
        }
        if (f.t == 73 && !f.struck() && f.near(f.past(8), .45)) f.counter("第四拍休止");
    }

    private static void lunasa(BossArtFrame f) {
        stringWave(f, 0, 32, f.side * 1.12);
        if (f.hard) stringWave(f, 1, 62, (f.lunatic ? -1.32 : -.85) * f.side);
    }

    private static void stringWave(BossArtFrame f, int bow, int fire, double knot) {
        if (f.t < fire - 18 || f.t > fire + 17) return;
        Vec3 center = f.at(f.start, knot, 0);
        f.ring(center.add(0, -.57, 0), .45, MINT);
        if (f.t == fire) f.cue(DuelSound.SURGE);
        double phase = Math.clamp((f.t - fire) / 17.0, 0, 1);
        double bend = f.t < fire ? Math.sin(f.t * .47) * .25 : Math.sin(phase * Math.TAU) * 1.24;
        for (int side = -1; side <= 1; side += 2) {
            Vec3 a = f.at(center, side * 1.03, 0);
            Vec3 b = f.at(center, side * 3.25, bend * side);
            Vec3 c = f.at(center, side * 5.6, 0);
            f.beam(a, b, .31, bow, f.t >= fire);
            f.beam(b, c, .31, bow, f.t >= fire);
            f.dot(c.lerp(a, phase), MINT);
        }
    }

    private static void merlin(BossArtFrame f) {
        for (int wave = 0; wave < 3; wave++) {
            int fire = 31 + wave * 17;
            if (f.t < fire - 19 || f.t > fire + 13) continue;
            double bias = f.hard && wave == 1 ? f.side * 2.05 : f.lunatic && wave == 2 ? -f.side * 2.05 : 0;
            Vec3 aim = f.at(f.start, bias, 2.4);
            Vec3 bell = f.origin.lerp(aim, .14);
            f.ring(bell, .46 + wave * .18, f.color);
            if (f.t == fire) f.cue(DuelSound.FAN);
            double progress = Math.clamp((f.t - fire + 1) / 14.0, 0, 1);
            Vec3 front = bell.lerp(aim, progress);
            double width = 2.45 + wave * .55;
            for (int side = -1; side <= 1; side += 2)
                f.line(bell, f.at(aim, side * width, 0), f.color);
            if (f.t < fire) {
                f.beam(f.at(aim, -width, 0), f.at(aim, width, 0), .39, wave, false);
            } else {
                double span = .36 + (width - .36) * progress;
                f.beam(f.at(front, -span, 0), f.at(front, span, 0), .39, wave, true);
            }
        }
    }

    private static void lyrica(BossArtFrame f) {
        for (int key = -3; key <= 3; key++) {
            boolean ivory = key % 2 == 0;
            int fire = ivory ? 37 : f.hard && (key == f.side || f.lunatic && key == -3 * f.side) ? 74 : 60;
            Vec3 keyTop = f.at(f.start, key * 1.43, ivory ? -3.5 : -2.6);
            Vec3 keyEnd = f.at(f.start, key * 1.43, ivory ? 3.5 : 2.6);
            if (f.t == fire && (key == 0 || key == -f.side || f.hard && key == f.side))
                f.cue(ivory ? DuelSound.GLINT : DuelSound.NEEDLE);
            if (f.t > fire + 4) continue;
            if (f.t < fire - 19) f.line(keyTop.add(0, -.52, 0), keyEnd.add(0, -.52, 0), ivory ? 0xF2F6F3 : f.color);
            else f.beam(keyTop, keyEnd, .43, ivory ? 0 : 1, f.t >= fire);
            if (fire == 74) f.dot(keyTop.add(0, .46, 0), MINT);
        }
    }

    private static void youmu(BossArtFrame f) {
        // The wall parts before it reaches the player. Only the ghost's second cut can occupy that lane.
        double split = Math.clamp((f.t - 17) / 9.0, 0, 1);
        double advance = Math.clamp((f.t - 38) / 11.0, 0, 1);
        Vec3 front = f.at(f.start, 0, -3.4 + advance * 4.4);
        if (f.t == 17) f.cue(DuelSound.SLASH);
        if (f.t <= 49) {
            for (int side = -1; side <= 1; side += 2) {
                Vec3 outer = f.at(front, 5.1 * side, 0), edge = f.at(front, split * 1.45 * side, 0);
                f.beam(edge, outer, .38, 0, f.t >= 38);
                for (int i = 0; i < 3; i++) f.spark(edge.lerp(outer, (i + (f.t & 1) * .5) / 3.0), ParticleTypes.SNOWFLAKE);
            }
        }
        Vec3 ghost = f.at(f.start, 0, -4.8);
        if (f.t >= 20) {
            f.ring(ghost, Math.max(.09, (68 - f.t) * .016), MINT);
            Vec3 spirit = ghost.add(0, .35 + Math.sin(f.t * .2) * .08, 0);
            f.dot(spirit, MINT);
            for (int i = 1; i <= 6; i++) {
                Vec3 tail = f.at(ghost, Math.sin((f.t - i) * .24) * i * .047, -i * .072)
                        .add(0, .38 + i * .092, 0);
                f.line(spirit, tail, MINT);
                spirit = tail;
            }
            if (f.t % 4 == 0) f.spark(ghost.add(0, .32, 0), ParticleTypes.END_ROD);
        }
        if (f.t >= 36 && f.t < 57 && f.near(ghost, 3.2)) f.flags[0] = 1;
        if (f.t >= 48 && f.t < 73) {
            Vec3 tip = f.at(f.start, f.hard ? 1.44 * f.side : 0, 2.9);
            f.beam(ghost, tip, .43, 1, f.t >= 68);
            if (f.lunatic) f.beam(ghost, f.at(f.start, -1.44 * f.side, 2.9), .32, 1, f.t >= 68);
            if (f.t == 48) f.cue(DuelSound.GLINT);
            if (f.t == 68) f.cue(DuelSound.SLASH);
        }
        if (f.t == 73 && f.flags[0] != 0 && !f.struck() && f.near(f.origin, 3.5)) f.counter("抢入刀间");
    }

    private static void yuyuko(BossArtFrame f) {
        Vec3 hinge = f.at(f.start, 0, -5.3);
        int gap = f.side;
        if (f.hard && f.t >= 27) gap = -f.side;
        if (f.t == 27 && f.hard) f.cue(DuelSound.SHIMMER);
        // First butterflies use the actual projectile path. A real graze opens both adjacent ribs for the party.
        if (f.t < 25) f.line(hinge, f.start, BLOSSOM);
        // Leave both possible exits empty even when the fan flips at tick 27.
        if (f.t == 25) {
            f.fan(hinge, f.start, f.lunatic ? 3 : 1, 5, .255);
            for (int s = -1; s <= 1; s += 2) f.fan(hinge, f.at(f.start, s * 3.45, 0), 1, 0, .255);
        }
        for (int rib = -3; rib <= 3; rib++) {
            Vec3 edge = f.at(f.start, 2.04 * rib, 2.5 - .18 * rib * rib);
            boolean free = rib == gap || f.grazes > 0 && Math.abs(rib - gap) == 1;
            if (free) {
                f.dot(hinge.lerp(edge, .72).add(0, -.54, 0), MINT);
                continue;
            }
            int fire = 50 + 4 * Math.abs(rib);
            if (f.t > fire + 15) continue;
            if (f.t < 31) {
                f.spark(hinge.lerp(edge, f.t / 31.0), ParticleTypes.CHERRY_LEAVES);
                f.dot(edge, BLOSSOM);
            } else if (f.t < fire) f.beam(edge, hinge, .29, 0, false);
            else {
                if (f.t == fire && rib >= 0) f.cue(DuelSound.FAN);
                double fraction = (f.t - fire) / 15.0;
                Vec3 point = edge.lerp(hinge, fraction);
                f.beam(point, edge.lerp(hinge, Math.min(1, fraction + .12)), .33, 0, true);
                for (int wing = -1; wing <= 1; wing += 2)
                    f.dot(f.at(point, wing * .22, 0).add(0, .23 * Math.sin(f.t), 0), BLOSSOM);
            }
        }
        if (f.t == 39 && f.grazes > 0) f.hint("蝶影消散 · 沿空扇骨靠近");
    }

    private static void ran(BossArtFrame f) {
        // Extrapolate the latest three intervals; a reversal after the ninth seal beats the prediction.
        int a = f.hard ? 5 : 10, b = f.hard ? 19 : 20;
        if (f.t <= 32) {
            Vec3 last = f.past(a), middle = f.past(b), first = f.past(30);
            Vec3 lead = f.target.subtract(last).scale(7.0 / a)
                    .add(last.subtract(middle).scale(5.0 / (b - a)))
                    .add(middle.subtract(first).scale(3.0 / (30 - b))).multiply(1, 0, 1);
            if (lead.lengthSqr() > 9) lead = lead.normalize().scale(3);
            f.points[0] = f.target.add(lead);
        }
        Vec3 seal = f.points[0];
        double radius = f.lunatic ? 1.92 : 1.61;
        for (int i = 0; i < 9; i++) {
            double angle = i * Math.TAU / 9;
            Vec3 end = f.at(seal, Math.sin(angle) * radius, Math.cos(angle) * radius);
            double t = Math.clamp((f.t - i * 3) / 8.0, 0, 1);
            f.dot(f.origin.lerp(end, t), f.color);
            if (t == 1) f.spark(end, ParticleTypes.END_ROD);
        }
        if (f.t == 32) f.cue(DuelSound.PIN);
        if (f.t >= 32 && f.t < 59) f.disk(seal, radius, 0, f.t >= 52);
        if (f.t == 59 && !f.struck()) {
            f.ring(f.origin, .56, f.color);
            f.counter("演算落空");
        }
    }

    private static void yukari(BossArtFrame f) {
        Vec3 mouth = f.at(f.origin, -f.side * 1.35, 1.1);
        if (f.t < 34) {
            f.ring(mouth, .62, f.color);
            for (int i = -2; i <= 2; i++)
                f.dot(f.at(f.origin, i * .61, 0).lerp(mouth, (f.t % 11) / 10.0), MINT);
        }
        for (int i = 0; i < (f.hard ? 2 : 1); i++) {
            int sign = i == 0 ? f.side : -f.side;
            int lock = 28 + i * 19;
            int fire = lock + 21;
            Vec3 window = f.at(f.start, sign * 3.05, 2.25);
            if (f.t <= lock) f.points[i] = f.target;
            Vec3 aim = f.points[i];
            Vec3 axis = aim.subtract(window);
            if (axis.lengthSqr() < .04) axis = f.forward.scale(-1);
            Vec3 end = window.add(axis.normalize().scale(window.distanceTo(f.origin) + 2));
            Vec3 ribbon = window.add(0, .46, 0);
            f.ring(window, .58, f.color);
            if (f.t < lock) f.line(window, aim, f.color);
            else if (f.t <= fire + 4) {
                f.line(ribbon, f.at(ribbon, -.47, 0).add(0, .25, 0), BLOSSOM);
                f.line(ribbon, f.at(ribbon, .47, 0).add(0, .25, 0), BLOSSOM);
                f.beam(window, end, .35, i, f.t >= fire);
            }
            if (f.t == lock) f.cue(DuelSound.GLINT);
            if (f.t == fire) f.fan(window, end, f.lunatic ? 3 : 2, 25, .25);
            if (f.t == fire + 5 && !f.struck() && ScarletArts.distanceToLine(f.origin, window, f.clip(window, end)) < 1.15) {
                f.counter("伞面折返");
                return;
            }
        }
    }
}

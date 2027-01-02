package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** Opening duels and the mansion. Each gesture runs on the current non-spell's clock. */
final class ScarletArts {
    private static final int[] PAGES = {0xFF7044, 0x78E5FF, 0x7FBB63, 0xE6C16C, 0xAC805D};

    private ScarletArts() {}

    static void register(Consumer<BossArt> add) {
        add.accept(new BossArt("rumia", "月食留白", "跟着月牙，走进亮弧", ScarletArts::rumia));
        add.accept(new BossArt("cirno", "第一名的冰雕", "敲裂冰枝，沿断面进攻", ScarletArts::cirno));
        add.accept(new BossArt("meirin", "借力开门", "停火绕向扬尘的脚，再出手", ScarletArts::meirin));
        add.accept(new BossArt("patchouli", "缺页的五曜书", "击落书页可拆掉复合术", ScarletArts::patchouli));
        add.accept(new BossArt("sakuya", "借走的第十二秒", "跟着空刻度走，合表时横移", ScarletArts::sakuya));
        add.accept(new BossArt("remilia", "命运的红线", "牵红线穿过蝙蝠再侧闪", ScarletArts::remilia));
        add.accept(new BossArt("flandre", "捏碎这颗星", "击碎握紧的棱镜或离开裂区", ScarletArts::flandre));
        NetherworldArts.register(add);
        EternalNightArts.register(add);
        FlowerDuelArts.register(add);
    }

    private static void rumia(BossArtFrame f) {
        // The slim crescent is visible at eye level and projected onto the open lane below it.
        if (f.t == 8) f.veil(true);
        if (f.t == 48) f.veil(false);
        double gap = 1.8 * f.side;
        if (f.hard) gap *= Math.clamp((f.t - 18) / 8.0, -1, 1);
        Vec3 open = f.at(f.start, gap, 0);
        Vec3 moon = f.at(open, 0, -2.5).add(0, 1.15, 0);
        for (int i = -5; i <= 5; i++) {
            double arc = Math.cos(i * .27);
            f.dot(f.at(moon, f.side * arc * .8, 0).add(0, Math.sin(i * .27), 0), 0xFFF0B1);
            f.dot(f.at(open, f.side * arc * .55, i * .35).add(0, -.62, 0), 0xFFF0B1);
        }
        for (int i = 0; i < 3; i++) {
            int fire = 48 + i * 5;
            if (f.t > fire + 6) continue;
            double x = i == 0 ? -1.85 * f.side : i == 1 ? 0 : 2 * gap;
            Vec3 a = f.at(f.start, x, -3.4), b = f.at(f.start, x, 3.4);
            Vec3 orb = f.t < fire ? moon.lerp(a, Math.clamp((f.t - i * 7) / 15.0, 0, 1))
                    : a.lerp(b, (f.t - fire) / 6.0);
            f.spark(orb, ParticleTypes.SQUID_INK);
            f.dot(orb.add(0, .25, 0), f.color);
            if (f.t >= 29) f.beam(a, b, .52, f.lunatic && i == 2 ? 1 : 0, f.t >= fire);
            if (f.t == fire) f.cue(DuelSound.ORB);
        }
        if (f.t >= 58) f.move(f.at(open, 0, -1.9));
        if (f.t == 66 && f.near(open, 1.05) && !f.struck()) f.counter("月牙现身");
    }

    private static void cirno(BossArtFrame f) {
        Vec3 hub = f.at(f.start, 0, -2.55);
        if (f.t < 32) f.move(hub);
        for (int i = 0; i < 6; i++) {
            Vec3 arm = f.forward.yRot((float) (i * Math.PI / 3));
            Vec3 base = hub.add(arm.scale(.68)), tip = hub.add(arm.scale(4.4));
            int fire = 46 + (f.hard ? i % 3 * 9 : i * 5);
            int slot = i == 0 ? 0 : f.hard && i == 3 ? 1 : -1;
            if (slot >= 0) {
                if (f.t == 5) f.node(slot, tip, "裂冰枝");
                if (f.broken(slot)) {
                    if (f.t < fire) f.spark(tip, ParticleTypes.SNOWFLAKE);
                    continue;
                }
                if (f.t == fire) f.removeNode(slot);
            }
            if (f.t > fire + 5) continue;
            if (f.t < 22) f.line(base, base.lerp(tip, f.t / 22.0), f.color);
            else f.beam(tip, base, .34, 0, f.t >= fire);
            Vec3 bud = tip.lerp(base, Math.max(0, (f.t - fire) / 5.0));
            for (int side = -1; side <= 1; side += 2)
                f.dot(bud.subtract(arm.yRot(side * .72f).scale(.65)), 0xE3EEF0);
            if (f.t == fire) {
                f.spark(tip, ParticleTypes.SNOWFLAKE);
                if (i < 3 || !f.hard) f.cue(DuelSound.GLINT);
            }
        }
        if (f.lunatic && f.t >= 54 && !f.broken(0) && !f.broken(1)) f.disk(hub, 1.25, 1, f.t >= 74);
        if (f.t == 74 && (f.broken(0) || f.broken(1)) && f.near(hub, 2.3)) f.counter("踏雪破冰");
    }

    private static void meirin(BossArtFrame f) {
        // Charge only before each palm commits. Further incoming hits cannot widen a shown strike.
        int hand = f.hard && f.t >= 49 ? -f.side : f.side;
        int fire = hand == f.side ? 44 : 70;
        Vec3 foot = f.at(f.origin, hand * .76, .28).add(0, -.69, 0);
        f.ring(foot, .33, 0xFFF0B1);
        f.spark(foot, ParticleTypes.CRIT);
        Vec3 offset = f.target.subtract(f.origin);
        boolean hit = f.hits > f.flags[0];
        f.flags[0] = f.hits;
        if (hit && f.near(f.origin, 3.1) && offset.dot(f.right) * hand > .85) {
            f.counter("侧肩破势");
            return;
        }
        if (f.t == 6 && f.firing() && offset.dot(f.forward) > 0) f.shieldBoss();
        if (f.t < fire - 17) {
            if (offset.dot(f.forward) > 0 && (hit || f.firing() && f.t % 7 == 0))
                f.flags[1] = Math.min(3, f.flags[1] + 1);
            f.points[0] = f.target;
            f.points[1] = f.at(f.origin, -hand * .46, .7);
        }
        if (f.t == fire - 17) f.cue(DuelSound.FOCUS);
        if (f.t == fire) f.cue(DuelSound.PULSE);
        if (f.t > fire + 4) return;
        Vec3 palm = f.points[1];
        for (int i = 0; i <= 2 + f.flags[1]; i++) {
            double angle = f.t * .24 + i * 2 * Math.PI / (3 + f.flags[1]);
            f.dot(f.at(palm, .55 * Math.cos(angle), 0).add(0, .55 * Math.sin(angle), 0), PAGES[i % 5]);
        }
        Vec3 end = f.at(f.points[0], 0, 2);
        if (f.t < fire - 17) f.line(palm, end, f.color);
        else f.beam(palm, end, .32 + .09 * f.flags[1], hand == f.side ? 0 : 1, f.t >= fire);
        if (f.lunatic && f.t >= 53) f.beam(palm, f.at(end, 2.7 * hand, 0), .34, 1, f.t >= fire);
    }

    private static void patchouli(BossArtFrame f) {
        for (int i = 0; i < 5; i++) {
            double angle = i * Math.PI * .4 + f.t * .046;
            Vec3 page = f.at(f.origin, 1.6 * Math.cos(angle), .87 * Math.sin(angle));
            f.line(page.add(0, -.18, 0), page.add(0, .4, 0), PAGES[i]);
        }
        boolean wood = f.cycle % 2 != 0;
        pair(f, 0, 46, wood);
        if (f.hard) pair(f, 2, f.lunatic ? 66 : 72, !wood);
        if (f.t == (f.hard ? 77 : 52) && f.broken(0) && f.broken(1)
                && (!f.hard || f.broken(2) && f.broken(3))) f.counter("书页散落");
    }

    private static void pair(BossArtFrame f, int slot, int fire, boolean wood) {
        if (f.t < fire - 40 || f.t > fire + 4) return;
        if (f.t == fire - 40) {
            f.points[slot] = f.target;
            double depth = slot == 0 ? -1.4 : 1.4;
            f.node(slot, f.at(f.target, -1.9, depth), "火页");
            f.node(slot + 1, f.at(f.target, 1.9, depth), wood ? "木页" : "水页");
        }
        if (f.t == fire + 4) {
            f.removeNode(slot);
            f.removeNode(slot + 1);
            return;
        }
        Vec3 center = f.points[slot];
        boolean flame = !f.broken(slot), second = !f.broken(slot + 1);
        if (!flame && !second) return;
        for (int i = 0; i < 2; i++) {
            Vec3 page = f.nodeAt(slot + i);
            if (page != null && !f.broken(slot + i)) {
                Vec3 spine = page.lerp(center, .28);
                f.line(page, spine, PAGES[i == 0 ? 0 : wood ? 2 : 1]);
                f.dot(spine.add(0, .25, 0), 0xF2F6F3);
            }
        }
        if (f.t == fire) f.cue(DuelSound.BURST);
        if (f.t < fire - 20) return;
        // Both single-page attacks are subsets of the telegraphed compound spell.
        if (flame) f.beam(f.at(center, 0, -3), f.at(center, 0, 3), .42, slot, f.t >= fire);
        if (second) {
            int count = flame ? 2 : 1;
            for (int n = 0; n < count; n++) {
                int side = n == 0 ? f.side : -f.side;
                Vec3 base = f.at(center, wood ? 1.85 * side : .5 * side, -3);
                f.beam(base, f.at(center, side * (wood ? 1.85 : 3), 3), .34, slot, f.t >= fire);
            }
        }
    }

    private static void sakuya(BossArtFrame f) {
        int direction = f.hard ? -1 : 1;
        double step = direction * Math.PI / 6;
        Vec3 axis = f.forward.scale(-4.6);
        Vec3 watch = f.origin.add(0, 1.48, 0);
        // The dial above the hand is mirrored on the floor, so the back half stays readable in first person.
        for (int i = 1; i <= 12; i++) {
            int fire = i == 12 ? 73 : 25 + i * 3;
            double angle = i * step;
            Vec3 knife = f.start.add(axis.yRot((float) -angle));
            Vec3 tick = f.at(watch, Math.sin(angle), 0).add(0, Math.cos(angle), 0);
            if (f.t < fire) {
                int tint = i == 12 ? 0xFFAC57 : f.color;
                f.dot(tick, tint);
                Vec3 directionToCenter = f.start.subtract(knife).normalize();
                Vec3 guard = directionToCenter.yRot((float) (Math.PI * .5)).scale(.13);
                Vec3 tip = knife.add(directionToCenter.scale(.75));
                f.line(knife.subtract(directionToCenter.scale(.26)), knife, tint);
                f.line(knife.subtract(guard), knife.add(guard), tint);
                f.line(knife.add(guard.scale(.55)), tip, 0xD2EAFF);
                f.line(knife.subtract(guard.scale(.55)), tip, tint);
                if (i == 12) {
                    f.line(tick.add(-.14, .16, 0), tick.add(0, .28, 0), tint);
                    f.line(tick.add(.14, .16, 0), tick.add(0, .28, 0), tint);
                }
            }
            if (f.t == fire) {
                if (i < 12) f.fan(knife, f.start, f.lunatic && i % 3 == 0 ? 2 : 1, 15, .36);
                if (i % 3 == 0) f.cue(i == 12 ? DuelSound.CRACK : DuelSound.PIN);
            }
        }
        double hand = step * Math.clamp((f.t - 25) / 3.0, 0, f.t < 73 ? 11 : 12);
        f.line(watch, f.at(watch, Math.sin(hand), 0).add(0, Math.cos(hand), 0), 0xFFF0B1);
        if (f.t == 58) f.hint("最后一秒 · 向旁边走");
        if (f.t >= 55 && f.t <= 76)
            f.beam(f.start.add(axis), f.start.subtract(axis), .36, 0, f.t >= 73);
    }

    private static void remilia(BossArtFrame f) {
        if (f.t <= 30) f.points[0] = f.target;
        Vec3 end = f.points[0];
        Vec3 axis = end.subtract(f.origin);
        if (axis.horizontalDistanceSqr() < .04) axis = f.forward;
        Vec3 tip = end.add(axis.normalize().scale(1.8));
        if (f.t < 30) f.line(f.origin, tip, f.color);
        else if (f.t < 55) f.beam(f.origin, tip, .46, 0, f.t >= 48);
        if (f.t == 30) f.cue(DuelSound.FOCUS);
        if (f.t == 48) f.cue(DuelSound.DASH);
        if (f.t >= 48 && f.t < 64) f.move(tip);
        for (int i = 0; i < (f.hard ? 2 : 1); i++) {
            int sign = i == 0 ? f.side : -f.side;
            Vec3 swarm = f.at(f.origin.lerp(f.start, .73), sign * 1.6, 0);
            if (f.t == 30 && distanceToLine(swarm, f.origin, f.clip(f.origin, tip)) < .85) f.flags[i] = 1;
            if (f.t >= 48 && f.flags[i] != 0) continue;
            for (int j = -1; j <= 1; j++) {
                Vec3 bat = f.at(swarm, .52 * j, .35 * Math.abs(j));
                double flap = .36 * Math.sin(f.t * .54 + j);
                f.line(bat, f.at(bat, -.28, 0).add(0, flap, 0), f.color);
                f.line(bat, f.at(bat, .28, 0).add(0, flap, 0), f.color);
            }
            if (f.t >= 48 && f.t <= 72) f.disk(swarm, 1.25, 1, f.t >= 68);
        }
        boolean pierced = f.flags[0] != 0 || f.flags[1] != 0;
        if (f.lunatic && !pierced && f.t >= 50 && f.t <= 74) {
            f.beam(tip, f.origin, .42, 1, f.t >= 69);
            if (f.t >= 69) f.move(f.origin);
        }
        if (f.t == 74 && pierced && !f.struck()) f.counter("红线钉蝠");
    }

    static double distanceToLine(Vec3 p, Vec3 from, Vec3 to) {
        Vec3 path = to.subtract(from);
        double a = path.lengthSqr() < 1e-6 ? 0 : Math.clamp(p.subtract(from).dot(path) / path.lengthSqr(), 0, 1);
        return p.distanceTo(from.lerp(to, a));
    }

    private static void flandre(BossArtFrame f) {
        for (int i = 0; i < 4; i++) {
            Vec3 prism = f.at(f.start, (i % 2 == 0 ? 1 : -1) * 1.78, i < 2 ? -1.6 : 1.6);
            int index = (i - f.cycle) & 3;
            if (f.nodeAt(index) != null) prism = f.nodeAt(index);
            Vec3 jewel = prism.add(0, .54 + .15 * Math.cos(i + f.t * .18), 0);
            double width = .38;
            if (index == 0 || index == 1 && f.hard) {
                int fire = index == 0 ? 48 : 72;
                if (f.t == fire - 44) {
                    f.node(index, prism, "破坏之目");
                    f.points[index] = f.lunatic && index == 1 ? f.target.add(f.travel.scale(4)) : f.target;
                }
                if (f.broken(index)) {
                    if (f.t <= fire) f.line(prism, f.origin, PAGES[i]);
                    continue;
                }
                if (f.t >= fire - 44 && f.t < fire + 4) {
                    width *= Math.max(.1, (fire - f.t) / 44.0);
                    Vec3 mark = f.points[index];
                    Vec3 crack = mark.add(0, -.55, 0);
                    f.line(jewel, crack, PAGES[i]);
                    for (int n = 0; n < 3; n++)
                        f.line(crack, crack.add(f.right.yRot(2.094f * n).scale(1.6 - width * 3)), f.color);
                    if (f.t >= fire - 23) f.disk(mark, 1.78, index, f.t >= fire);
                    if (f.t == fire) {
                        f.cue(DuelSound.IMPACT);
                        f.fan(mark.add(0, 3, 0), mark, 3, 18, .24);
                    }
                }
                if (f.t == fire + 4) f.removeNode(index);
            }
            for (int side = -1; side <= 1; side += 2) {
                Vec3 corner = f.at(jewel, width * side, 0);
                f.line(corner, jewel.add(0, .42, 0), PAGES[i]);
                f.line(corner, jewel.add(0, -.42, 0), PAGES[i]);
            }
        }
        if (f.t == 76 && f.broken(0) && (!f.hard || f.broken(1))) f.counter("棱镜反噬");
    }
}

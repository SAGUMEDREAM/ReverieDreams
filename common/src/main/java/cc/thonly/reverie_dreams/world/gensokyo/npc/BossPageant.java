package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Non-damaging motifs occupy preparation, the pause between bars and the real stagger window. */
final class BossPageant {
    private final BossCanvas ink;
    private final ArenaOpponent actor;
    private final BossRoster.Entry role;
    private final BossFlight flight;
    private final int color;
    private static final int PEARL = 0xFFF1CC;
    private static final int[] PRISM = {0xFF8689, 0xFFAC75, 0xFFE781, 0xACE390, 0x82DFD7, 0x87B1FF, 0xB39CFF, 0xF398D3};
    private int stagger = -1;
    private int lastStand = -1;

    BossPageant(BossRoster.Entry role, ArenaOpponent actor, BossFlight flight) {
        this.actor = actor;
        this.role = role;
        this.flight = flight;
        ink = new BossCanvas(actor);
        color = role.id().equals("junko") ? 0xffffff : role.color();
    }

    void clear(List<ServerPlayer> team) {
        ink.clear(team);
        stagger = -1;
    }

    void entrance(List<ServerPlayer> team, int tick, int total) {
        if (tick == total / 2) actor.swing(InteractionHand.MAIN_HAND, true);
        stage(team, tick, Math.min(1, (tick + 1.0) / (total * .68)), false);
    }

    void change(List<ServerPlayer> team, int elapsed, int total, boolean last) {
        double progress = (double) elapsed / total;
        if (elapsed == 0) actor.swing(InteractionHand.MAIN_HAND, true);
        double scale = Math.sin(progress * Math.PI);
        stage(team, elapsed, scale * (last ? 1.55 : .88), false);
    }

    void active(List<ServerPlayer> team, BossAbilities abilities, int age, boolean last) {
        if (abilities != null && abilities.performance() != null) {
            stagger = -1;
            return;
        }
        if (abilities != null && abilities.stunned()) {
            if (stagger < 0) stagger = age;
            int dt = age - stagger;
            if (dt < 22) {
                stage(team, dt, 1 - dt / 25.0, true);
                return;
            }
        } else stagger = -1;
        if (last && age >= 22 && lastStand < 0 && actor.barFraction() < .32) lastStand = age;
        if (last && (age < 22 || (lastStand >= 0 && age - lastStand < 30))) {
            stage(team, age, age < 22 ? 1.5 - age / 20.0 : 1.45 - (age - lastStand) / 24.0, false);
        } else ink.clear(team);
    }

    private Vec3 offset(Vec3 p, double x, double y) {
        return p.add(flight.right.scale(x)).add(0, y, 0);
    }

    private Vec3 polar(Vec3 p, double a, double x, double y) {
        return offset(p, Math.sin(a) * x, Math.cos(a) * y);
    }

    private void oval(Vec3 p, double x, double y, int rgb) {
        Vec3 previous = polar(p, 0, x, y);
        for (int i = 1; i <= 24; i++) {
            Vec3 point = polar(p, i * Math.TAU / 24, x, y);
            ink.line(previous, point, rgb);
            previous = point;
        }
    }

    private void stage(List<ServerPlayer> team, int tick, double scale, boolean broken) {
        Vec3 core = actor.getBoundingBox().getCenter().subtract(flight.forward.scale(.38));
        double r = Math.max(.08, scale);
        double a = tick * .062;
        if (broken) core = core.add(0, -.035 * tick, 0);
        switch (role.id()) {
            case "sakuya" -> {
                double lift = Math.max(0, 1.64 * r + .44 - actor.getBbHeight() * .5);
                if (!broken) core = core.add(0, lift, 0);
                oval(core, r * 1.45, r * 1.45, color);
                if (!broken) {
                    oval(core, r * 1.35, r * 1.35, 0x7A89B9);
                    for (int mark = 0; mark < 60; mark++) {
                        double theta = Math.TAU * mark / 60;
                        double length = mark % 5 == 0 ? 1.17 : 1.29;
                        ink.line(polar(core, theta, length * r, length * r),
                                polar(core, theta, 1.35 * r, 1.35 * r), mark % 5 == 0 ? PEARL : color);
                    }
                }
                for (int i = 0; i < 12; i++) {
                    Vec3 p = polar(core, Math.TAU * i / 12, r * 1.64, r * 1.64);
                    if (broken) p = p.add(0, -tick * tick * .003 * (1 + i % 3), 0);
                    ink.line(p, p.add(0, -.29, 0), PEARL);
                    ink.line(offset(p, -.07, -.04), offset(p, .07, -.04), color);
                }
                if (!broken) {
                    ink.dot(core, PEARL);
                    ink.line(core, polar(core, a * 2, r * 1.28, r * 1.28), PEARL);
                    ink.line(core, polar(core, -.85, r * .86, r * .86), color);
                }
            }
            case "youmu" -> {
                Vec3 hand = offset(core, .46, -.12);
                Vec3 tip = broken ? offset(hand, .35, -.72) : polar(hand, 2.7 - 2.15 * r, r * 2, r * 2);
                ink.line(hand, tip, PEARL);
                ink.line(offset(hand, -.16, .04), offset(hand, .16, -.04), color);
                Vec3 spirit = offset(core, -1.12, .3 * Math.sin(a * 2) + .36);
                oval(spirit, .23 * r, .29 * r, color);
                ink.line(spirit, offset(spirit, -.46 * r, .5 * r), PEARL);
            }
            case "kazami_yuka", "tatara_kogasa" -> {
                Vec3 crown = offset(core, .45, 1.63);
                ink.line(offset(core, .45, -.23), crown, PEARL);
                for (int i = 0; i < 12; i++) {
                    Vec3 p = crown.add(flight.right.yRot((float) (a + i * Math.TAU / 12)).scale(1.34 * r)).add(0, -.4, 0);
                    ink.line(crown, p, color);
                    ink.dot(p, PEARL);
                }
                ink.ring(crown.add(0, -.4, 0), 1.34 * r, color);
            }
            case "yakumo_yukai", "matara_okina" -> {
                oval(core, .6 + r * 1.2, r * 1.32, color);
                for (int s : new int[]{-1, 1}) {
                    Vec3 eye = offset(core, s * (r + .15), .2 * Math.cos(a));
                    oval(eye, .34 * r, .14 * r, PEARL);
                    ink.dot(eye, color);
                }
            }
            case "alice", "cirno" -> {
                if (broken && role.id().equals("cirno")) {
                    for (int i = 0; i < 6; i++) ink.ring(core.add(0, i * .22 - .32, 0), r * .6, color);
                }
                int n = role.signature().lanes();
                for (int i = 0; i < n; i++) {
                    Vec3 p = polar(core, a + i * Math.TAU / n, 1.53, 1.12);
                    if (broken) p = p.add(0, -i * .12, 0);
                    if (!broken) ink.line(core, p, color);
                    double w = r * .28;
                    ink.line(offset(p, -w, 0), offset(p, 0, w), PEARL);
                    ink.line(offset(p, 0, w), offset(p, w, 0), PEARL);
                    ink.line(offset(p, w, 0), offset(p, 0, -w), color);
                    ink.line(offset(p, 0, -w), offset(p, -w, 0), color);
                }
            }
            case "patchouli", "kamishirasawa_keine", "hijiri_byakuren" -> book(core, r, a, broken);
            case "reimu" -> yinYang(core, r, a, broken);
            case "marisa", "iizunamaru_megumu" -> comet(core, r, a, broken);
            case "huziwara_no_mokou", "remilia", "flandre", "yuyuko", "reiuji_utsuh" -> {
                wings(core, r, a, broken);
                if (broken && role.id().equals("reiuji_utsuh") && tick % 3 == 0) {
                    Vec3 vent = offset(core, .65, .24);
                    for (var viewer : team)
                        viewer.level().sendParticles(viewer, ParticleTypes.CLOUD, false, false, vent.x, vent.y,
                                vent.z, 2, .09, .1, .05, .02);
                }
            }
            case "junko" -> oval(core, r * 1.62, r * 1.62, color);
            default -> motif(core, r, a, broken);
        }
        ink.flush(team, tick);
    }

    private void yinYang(Vec3 core, double r, double a, boolean broken) {
        Vec3 sun = offset(core, Math.sin(a) * 1.25, .9 + .54 * Math.cos(a));
        oval(sun, .58 * r, .58 * r, color);
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 eye = polar(sun, a, sign * r * .29, sign * r * .29);
            ink.dot(eye, sign > 0 ? PEARL : color);
            if (broken) continue;
            Vec3 prior = sun;
            for (int i = 1; i <= 8; i++) {
                Vec3 p = polar(eye, a + Math.PI * (1 - i / 8.0), sign * r * .29, sign * r * .29);
                ink.line(prior, p, PEARL);
                prior = p;
            }
        }
    }

    private void comet(Vec3 core, double r, double a, boolean broken) {
        for (int j = 0; j < 3; j++) {
            double phase = a * 1.6 + j * Math.TAU / 3;
            Vec3 star = polar(core, phase, 1.9, .95);
            for (int i = 0; i < 5; i++) {
                double start = a + i * Math.TAU / 5;
                ink.line(polar(star, start, .36 * r, .36 * r),
                        polar(star, start + Math.TAU * .4, .36 * r, .36 * r), j == 0 ? PEARL : color);
            }
            if (!broken) for (int i = 1; i < 5; i++) ink.dot(polar(core, phase - i * .14, 1.9, .95), color);
        }
    }

    private void book(Vec3 core, double r, double a, boolean broken) {
        Vec3 spine = core.add(flight.forward.scale(.96)).add(0, -.19 + .12 * Math.sin(a), 0);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 page = offset(spine, s * .63 * r, .6 - .42 * r);
            for (int i = 0; i <= 5; i++) {
                double y = i * .115;
                ink.line(spine.add(0, y, 0), page.add(0, y, 0), i % 5 == 0 ? PEARL : color);
            }
            ink.line(page, page.add(0, .575, 0), PEARL);
        }
        if (!broken) for (int i = 0; i < 5; i++) {
            Vec3 jewel = polar(core, a + i * Math.TAU / 5, 1.6 * r, 1.42 * r);
            oval(jewel, .16, .2, PRISM[i]);
        }
    }

    private void motif(Vec3 core, double r, double a, boolean broken) {
        int count = Math.clamp(role.signature().lanes(), 3, 9);
        switch (role.signature().technique()) {
            case CHORD -> {
                for (int i = -2; i <= 2; i++) {
                    Vec3 p = offset(core, -1.9 * r, i * .23 - .6);
                    for (int j = 1; j <= 8; j++) {
                        Vec3 end = offset(core, (j - 4) * .475 * r, i * .23 + .28 * Math.sin(a + j * .7));
                        if (!broken || j % 2 == 1) ink.line(p, end, color);
                        p = end;
                    }
                }
                for (int i = 0; i < count; i++) {
                    double u = i * Math.TAU / count + a;
                    Vec3 note = offset(core, Math.sin(u) * 1.65 * r, Math.cos(u) * .48);
                    ink.dot(note, PEARL);
                    ink.line(note, note.add(0, .38 * r, 0), PEARL);
                }
            }
            case PULSE, MINE, WIND, RAIN -> {
                for (int j = 0; j < 3; j++) {
                    double u = (a * .48 + j / 3.0) % 1;
                    double h = role.signature().technique() == BossSignature.Technique.WIND ? 2 * u : u * .55;
                    ink.ring(core.add(0, h - .68, 0), (.68 + 1.6 * u) * r, j == 0 ? PEARL : color);
                    if (!broken) ink.dot(polar(core, u * Math.TAU, r * 1.65, r), color);
                }
            }
            case WORLDS, ORBIT, QUEST, FIREFLY, MIRAGE, REVERSE -> {
                int n = role.signature().technique() == BossSignature.Technique.WORLDS ? 3 : count;
                for (int i = 0; i < n; i++) {
                    double angle = i * Math.TAU / n + a;
                    Vec3 p = polar(core, angle, 1.65 * r, r).add(flight.forward.scale(.72 * Math.cos(angle)));
                    double size = n == 3 ? .38 : .18;
                    if (!broken) oval(p, size, size, n == 3 ? PRISM[i * 3] : color);
                    ink.dot(p, PEARL);
                }
            }
            case PALM, CUT, BAT, CROSS, PILLAR, TURRET -> {
                for (int s = -1; s <= 1; s += 2) {
                    Vec3 base = offset(core, s * (.4 + .65 * r), -.35);
                    for (int i = 0; i < count; i++) {
                        Vec3 end = offset(base, s * i * .14 * r, (.48 + .94 * Math.cos(i * .32 + a)) * r);
                        ink.line(offset(base, s * i * .14 * r, -.4), end, i % 2 == 0 ? color : PEARL);
                        if (!broken) ink.dot(end, color);
                    }
                }
            }
            case MIND, BLIND, ECLIPSE, PREDICT, GAP, ECHO -> {
                Vec3 eye = core.add(0, 1.32, 0);
                oval(eye, 1.25 * r, .45 * r, color);
                oval(eye, .27 * r, .39 * r, PEARL);
                ink.dot(offset(eye, .18 * r * Math.sin(a * 2), 0), color);
                if (!broken) ink.line(eye, offset(core, .68, .28), color);
            }
            default -> seal(core, r, a, broken);
        }
    }

    private void wings(Vec3 core, double r, double a, boolean broken) {
        if (role.id().equals("reiuji_utsuh")) {
            Vec3 sun = core.add(0, 1.55, 0);
            oval(sun, .8 * r, .8 * r, PEARL);
            oval(sun, 1.02 * r, 1.02 * r, color);
        }
        boolean butterfly = role.id().equals("yuyuko");
        boolean phoenix = role.id().equals("huziwara_no_mokou");
        for (int s = -1; s <= 1; s += 2) {
            Vec3 root = offset(core, s * .34, .09);
            Vec3 last = root;
            for (int i = 0; i < 8; i++) {
                double u = i / 7.0;
                double arch = Math.sin(Math.PI * u) * (butterfly ? 1.55 : .48);
                double lift = broken ? -.75 : .74 + .35 * Math.sin(a);
                Vec3 p = offset(root, s * (.24 + 2.5 * u) * r, (lift * u + arch) * r);
                ink.line(last, p, color);
                Vec3 end = offset(p, -s * .38 * r, -(1 - u) * r * (butterfly ? 2 : .92));
                if (phoenix) {
                    double flare = Math.sin(u * Math.PI);
                    Vec3 tip = offset(p, s * (.12 + .46 * u) * r, -(.31 + flare * .94) * r);
                    Vec3 quill = offset(p, s * .37 * r, -.37 * flare * r);
                    ink.line(p, quill, 0xFF893C);
                    ink.line(quill, tip, color);
                    ink.line(p, tip, (i & 1) == 0 ? PEARL : 0xFFB255);
                    ink.dot(offset(tip, s * .08, -.16 + .1 * Math.sin(2 * a + i)), 0xFF812E);
                } else if (role.id().equals("flandre")) ink.dot(end, PRISM[i]);
                else ink.line(p, end, (i & 1) == 0 ? color : PEARL);
                last = p;
            }
        }
    }

    private void seal(Vec3 core, double r, double a, boolean broken) {
        int n = Math.clamp(role.signature().lanes(), 3, 10);
        double tilt = Math.toRadians(role.signature().angle());
        for (int i = 0; i < n; i++) {
            double angle = a + i * Math.TAU / n;
            Vec3 p = polar(core, angle, 1.6 * r, 1.45 * r);
            Vec3 q = polar(core, angle + tilt, 1.14 * r, 1.05 * r);
            ink.line(q, p, color);
            ink.dot(p, PEARL);
            if (!broken) ink.line(p, polar(core, angle + Math.TAU / n - tilt, 1.14 * r, 1.05 * r), color);
        }
    }
}

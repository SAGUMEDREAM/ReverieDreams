package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.networking.payload.SpellcardCuePacket;
import cc.thonly.reverie_dreams.client.camera.STGCameraController;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** A brief, non-blocking cut-in, independent of combat lock and camera mode. */
public final class SpellcardOverlay {
    private static final int INTRO = 32;
    private static final int[] THEMES = {0xbd96d2, 0x74d6cd, 0xe77879, 0xe6c16c};
    private static final Component LABEL = Component.literal("SPELLCARD").withStyle(style -> style.withItalic(true));
    private static SpellcardOverlay current;

    private final LocalPlayer viewer;
    private final SpellcardCuePacket cue;
    private final int theme;
    private final boolean petals;
    private int age;
    private int end;

    private SpellcardOverlay(LocalPlayer viewer, SpellcardCuePacket cue) {
        this.viewer = viewer;
        this.cue = cue;
        end = Math.max(INTRO, cue.duration());
        int design = cue.title().getContents().hashCode();
        theme = THEMES[Math.floorMod(cue.phase() > 0 ? cue.phase() - 1 : design, THEMES.length)];
        petals = cue.phase() == 3 || (design & 4) != 0;
    }

    public static void show(SpellcardCuePacket packet) {
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null && mc.level.dimension().identifier().equals(packet.dimension())) {
            if (packet.duration() < 0) {
                if (current != null && current.cue.castId() == packet.castId()) current.end = Math.max(INTRO, current.age);
                return;
            }
            // A newer declaration supersedes the old one, never queue stale attacks.
            current = new SpellcardOverlay(mc.player, packet);
        }
    }

    static void tick(Minecraft mc) {
        if (current == null) return;
        if (mc.player != current.viewer || mc.level != current.viewer.level()) {
            current = null;
        } else if (!mc.isPaused()) {
            if (++current.age >= current.end) current = null;
            else if (current.age <= 7) current.gather();
        }
    }

    private Vec3 origin(float partial) {
        var caster = viewer.level().getEntity(cue.entityId());
        if (caster == null) return cue.origin();
        if (caster.isInvisibleTo(viewer) || caster != viewer && !viewer.hasLineOfSight(caster)) return null;
        return caster.getPosition(partial);
    }

    private void gather() {
        Vec3 base = origin(1);
        if (base == null) return;
        var dust = new DustParticleOptions(theme, .65f);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + age * .18;
            double r = 1.65 - age * .18;
            viewer.level().addParticle(dust, base.x + Math.cos(a) * r, base.y + age * .115,
                    base.z + Math.sin(a) * r, 0, .03, 0);
        }
    }

    static void submit(PoseStack poses, Vec3 camera, SubmitNodeCollector output, float partial) {
        if (current == null || current.age >= INTRO || current.viewer != Minecraft.getInstance().player) return;
        Vec3 pos = current.origin(partial);
        if (pos == null) return;
        float t = (current.age + partial) / INTRO;
        DanmakuSeal.submit(poses, output, pos.subtract(camera), t, 1.85f, current.theme, current.petals);
        if (t > .4f) DanmakuSeal.ring(poses, output, pos.subtract(camera), 1.85f + (t - .4f) * 5, 1 - t, current.theme);
    }

    static void draw(GuiGraphicsExtractor g, Minecraft mc, float partial) {
        if (current == null || mc.options.hideGui || mc.player != current.viewer || mc.level != current.viewer.level()) return;
        current.render(g, mc.font, current.age + partial);
    }

    private void render(GuiGraphicsExtractor g, Font font, float time) {
        int width = g.guiWidth(), height = g.guiHeight();
        boolean stg = STGCameraController.Instance.get().isEnabled();
        float fold = Math.clamp((time - (stg ? 12 : 20)) / (stg ? 10 : 12), 0, 1);
        if (fold > 0 && end > INTRO) {
            int seconds = Math.max(1, (end - age + 19) / 20);
            String suffix = (cue.phase() > 0 ? "  ◆ " + cue.phase() : "") + "   " + seconds + "s";
            int budget = Math.min(178, width / 2 - 12);
            String text = fit(font, cue.title(), budget - font.width(suffix)) + suffix;
            int right = width - 6, left = right - font.width(text) - 8;
            // Leave the top centre to the challenge boss bar on small GUI scales.
            int top = (cue.phase() > 0 && left < width / 2 + 132 ? 24 : 6) + Math.round(12 * (1 - fold));
            g.fill(left, top, right, top + 15, tint(0xd9111426, fold));
            g.fill(left, top + 14, left + Math.round((right - left) * (1 - time / end)), top + 15, tint(theme | 0xff000000, fold));
            if (fold > .05f) g.text(font, text, left + 4, top + 3, tint(0xfffff9e8, fold));
        }
        if (fold >= 1) return;
        float enter = Math.clamp(time / 7, 0, 1);
        float exit = fold;
        float opacity = Math.min(1, time / 3) * (1 - exit);
        if (opacity < .03f) return;
        float slide = (1 - enter) * (1 - enter) * (1 - enter);
        float scale = Math.min(width / 320f, height / 240f) * (stg ? .62f : .83f) * (1 - fold * .38f);
        int half = (int) Math.ceil(width / (2 * scale)) + 1;
        int gold = tint(0xffe6c16c, opacity);
        int light = tint(0xfffff0b1, opacity);
        int edge = tint(theme | 0xff000000, opacity);

        g.nextStratum();
        if (DanmakuRenderOptions.current().flashes && time < 14) {
            g.fill(0, 0, width, height, tint(0x280f0b29, (float) Math.sin(time * Math.PI / 14)));
        }
        g.enableScissor(Math.round(width * exit * exit), 0, Math.round(width * (1 - slide)), height);
        var pose = g.pose();
        pose.pushMatrix();
        float center = height * (stg ? .12f : .19f) * (1 - fold * .44f);
        if (cue.phase() > 0) center = Math.max(center, 21 + scale * 22);
        pose.translate(width / 2f, center);
        pose.scale(scale, scale);
        g.fill(-half, -20, half, 20, tint(0xde111426, opacity));
        g.fill(-half, -18, half, -2, tint(0x80392653, opacity));
        g.fill(-half, -20, half, -19, gold);
        g.fill(-half, 19, half, 20, gold);
        g.fill(-half, 21, half, 22, edge);

        // Flecks stream behind the seal and along the edges, clear of the name.
        for (int i = 0; i < 16; i++) {
            int x = (int) ((i * 73 + time * (i % 3 + 2)) % (2 * half)) - half;
            int y = (i % 2 == 0 ? 1 : -1) * (17 + i % 6);
            g.fill(x - 7, y, x, y + 1, tint(0x998d60af, opacity));
            g.fill(x - 1, y, x + 2, y + 1, light);
            g.fill(x, y - 1, x + 1, y + 2, light);
        }

        pose.translate(-90 * slide + half * exit * .65f, 0);
        seal(g, time, gold, light, edge);
        pose.pushMatrix();
        pose.translate(-68, -15);
        pose.scale(1.65f, 1.5f);
        g.text(font, LABEL, 0, 0, light);
        pose.popMatrix();
        String caster = fit(font, cue.caster(), 88);
        g.text(font, caster, 116 - font.width(caster), -12, tint(0xffe8d5ee, opacity));
        g.fill(-68, -2, 116, -1, tint(0x99745e91, opacity));
        String title = fit(font, cue.title(), 184);
        float titleScale = Math.min(1.35f, 184f / Math.max(1, font.width(title)));
        pose.translate(-68 + 40 * slide, 3);
        pose.scale(titleScale, titleScale);
        g.text(font, title, 0, 0, tint(0xfff2f6f3, opacity));
        pose.popMatrix();
        g.disableScissor();
    }

    private static String fit(Font font, Component label, int width) {
        String text = label.getString().replace('\n', ' ').replace('\r', ' ');
        return font.width(text) <= width ? text : font.plainSubstrByWidth(text, width - font.width("…")) + "…";
    }

    private static void seal(GuiGraphicsExtractor g, float time, int gold, int light, int edge) {
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(-99, 0);
        pose.rotate(time * .035f);
        for (int i = 0; i < 8; i++) {
            g.fill(-13, -14, 14, -13, i % 2 == 0 ? gold : edge);
            g.fill(-1, -24, 1, -19, light);
            g.fill(-2, -22, 2, -21, light);
            pose.rotate((float) Math.PI / 4);
        }
        pose.rotate(-time * .09f);
        for (int i = 0; i < 4; i++) {
            g.fill(-1, -11, 1, 0, light);
            g.fill(-3, -5, 3, -3, gold);
            pose.rotate((float) Math.PI / 2);
        }
        g.fill(-3, -3, 3, 3, light);
        pose.popMatrix();
    }

    private static int tint(int color, float opacity) {
        return (Math.round((color >>> 24) * opacity) << 24) | (color & 0xffffff);
    }
}

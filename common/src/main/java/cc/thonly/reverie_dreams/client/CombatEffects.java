package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals;
import cc.thonly.reverie_dreams.networking.payload.DuelDrawing;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaOpponent;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;

/** Local feedback. Only the end card follows the player back out of an arena dimension. */
public final class CombatEffects {
    private static LocalPlayer viewer;
    private static DuelDrawing drawing;
    private static int ttl;

    public static void drawing(DuelDrawing packet) {
        bind(Minecraft.getInstance().player);
        if (viewer == null) return;
        if (!packet.strokes().isEmpty()) {
            drawing = packet;
            ttl = 5;
        } else if (drawing != null && drawing.boss() == packet.boss()) drawing = null;
    }
    private static final ArrayDeque<Shockwave> waves = new ArrayDeque<>();
    private static final DustParticleOptions GOLD = new DustParticleOptions(0xffe6a2, .76f);
    private static final DustParticleOptions JADE = new DustParticleOptions(0x74d6cd, .66f);
    private static CombatVisuals.Result result;
    private static int resultTicks, dash, shake, hit, hurt, chain, chainTicks, density;
    private static int hitChain, hitWindow;
    private static boolean heavy;
    private static Vec3 hitAt, hurtFrom;

    private CombatEffects() {}

    private static void bind(LocalPlayer player) {
        if (viewer == player) return;
        if (viewer == null || player == null || player.connection != viewer.connection) {
            result = null;
            resultTicks = 0;
        }
        viewer = player;
        drawing = null;
        waves.clear();
        dash = shake = hit = hurt = density = 0;
        resetChains();
    }

    static void resetChains() {
        chain = chainTicks = hitChain = hitWindow = 0;
    }

    public static void result(CombatVisuals.Result summary) {
        bind(Minecraft.getInstance().player);
        if (viewer == null) return;
        result = summary;
        resultTicks = 72;
        if (summary.captured()) {
            viewer.playSound(RDSoundEvents.COMBAT_CAPTURE.value(), .78f, 1f);
            burst(viewer, viewer.position().add(0, .75, 0), 18);
        }
    }

    public static void wave(CombatVisuals.Wave wave) {
        bind(Minecraft.getInstance().player);
        if (viewer == null) return;
        if (waves.size() == 4) waves.removeFirst();
        waves.addLast(new Shockwave(wave));
        var p = wave.center();
        viewer.level().playLocalSound(p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, .28f, .78f, false);
    }

    private static final class Shockwave {
        private final CombatVisuals.Wave wave;
        private int age;

        Shockwave(CombatVisuals.Wave wave) { this.wave = wave; }

        boolean advance() {
            Vec3 center = wave.center().add(0, .6, 0);
            if (age == 4 && !wave.fragments().isEmpty()) {
                viewer.level().playLocalSound(center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, .65f, 1.6f, false);
            }
            for (Vec3 pos : wave.fragments()) {
                int elapsed = age - (int) (center.distanceTo(pos) / 2.5);
                if (elapsed == 0) {
                    viewer.level().addParticle(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 0, .04, 0);
                } else if (elapsed > 0 && elapsed <= 8 && elapsed % 2 == 0) {
                    Vec3 glint = pos.lerp(center, elapsed * elapsed / 64.0);
                    viewer.level().addParticle(GOLD, glint.x, glint.y, glint.z, 0, 0, 0);
                }
            }
            return ++age > 24;
        }
    }

    static void dash() {
        dash = 7;
        if (viewer != null) burst(viewer, viewer.position().add(0, .15, 0), 5);
    }

    static void grazes(int count) {
        chain += count;
        chainTicks = 26;
    }

    public static void impact(CombatVisuals.Impact impact) {
        bind(Minecraft.getInstance().player);
        if (viewer == null) return;
        Vec3 p = impact.position();
        switch (impact.kind()) {
            case GRAZE -> {
                viewer.playSound(RDSoundEvents.GRAZE.value(), .4f, 1.18f + Math.min(chain, 12) * .044f);
                Vec3 center = viewer.getBoundingBox().getCenter();
                Vec3 tangent = new Vec3(center.z - p.z, .16, p.x - center.x).normalize();
                for (int i = -2; i <= 2; i++) {
                    Vec3 at = p.add(tangent.scale(i * .08));
                    viewer.level().addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 0, .01, 0);
                    Vec3 flow = p.lerp(center, (i + 2) * .2);
                    viewer.level().addParticle(JADE, flow.x, flow.y, flow.z, 0, 0, 0);
                }
            }
            case HIT, HEAVY -> {
                // Count confirmed attack bursts. A shotgun volley emits one cue.
                hitChain++;
                hitWindow = 26;
                heavy = impact.kind() == CombatVisuals.Kind.HEAVY;
                hitAt = p;
                hit = heavy ? 6 : 4;
                // Duel hits already have a positional, health-dependent cue on the server.
                // Unlocked weapons also send Impact. Allow for the actor's movement during interpolation.
                boolean duel = DanmakuCombatClient.lockTarget() instanceof ArenaOpponent boss && boss.isDuel()
                        || !viewer.level().getEntitiesOfClass(ArenaOpponent.class,
                                new AABB(p, p).inflate(2), ArenaOpponent::isDuel).isEmpty();
                if (!duel) viewer.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, heavy ? .46f : .25f, heavy ? .95f : 1.65f);
                if (heavy) {
                    shake = 4;
                    burst(viewer, p, 7);
                }
            }
            case HURT, HARD_HURT -> {
                resetChains();
                hurtFrom = p;
                hurt = 10;
                if (impact.kind() == CombatVisuals.Kind.HARD_HURT) shake = 5;
            }
        }
    }

    private static void burst(LocalPlayer player, Vec3 point, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            player.level().addParticle(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z,
                    Math.cos(angle) * .23, .07 + i % 3 * .04, Math.sin(angle) * .23);
        }
    }

    static void tick(Minecraft mc) {
        bind(mc.player);
        if (viewer == null || mc.isPaused()) return;
        if (drawing != null && --ttl <= 0) drawing = null;
        if (dash > 0 && --dash == 0) burst(viewer, viewer.position().add(0, .1, 0), 4);
        if (shake > 0) shake--;
        if (hit > 0) hit--;
        if (hurt > 0) hurt--;
        if (chainTicks > 0 && --chainTicks == 0) chain = 0;
        if (hitWindow > 0 && --hitWindow == 0) hitChain = 0;
        if (resultTicks > 0 && --resultTicks == 0) result = null;
        waves.removeIf(Shockwave::advance);
        if (!DanmakuCombatClient.active()) {
            density = 0;
            resetChains();
        } else {
            if (viewer.tickCount % 4 == 0 && !mc.options.getCameraType().isFirstPerson() && DanmakuRenderOptions.current().fadePlayer) {
                var nearby = viewer.level().getEntitiesOfClass(BaseDanmakuEntity.class, viewer.getBoundingBox().inflate(4),
                        bullet -> bullet.getOwner() != viewer);
                if (nearby.size() >= 10) density = 10;
            }
            if (density > 0) density--;
            if (critical() && viewer.tickCount % 26 == 0) viewer.playSound(SoundEvents.WARDEN_HEARTBEAT, .27f, 1.25f);
        }
    }

    private static boolean critical() {
        return viewer.isAlive() && viewer.getHealth() + viewer.getAbsorptionAmount() <= viewer.getMaxHealth() * .22f;
    }

    public static boolean fadePlayer() {
        return density > 0 && DanmakuRenderOptions.current().fadePlayer;
    }

    public static float fov(float fov, float partial) {
        if (dash <= 0 || !DanmakuRenderOptions.current().cameraMotion) return fov;
        return fov * (1 + .043f * (float) Math.sin((dash - partial) * Math.PI / 7));
    }

    public static float shake(float partial) {
        if (shake <= 0 || !DanmakuRenderOptions.current().cameraMotion) return 0;
        return .12f * (shake - partial) * (float) Math.sin((shake - partial) * 3.8);
    }

    static void submit(PoseStack poses, Vec3 camera, SubmitNodeCollector output, float partial) {
        if (drawing != null && viewer != null && Minecraft.getInstance().player == viewer
                && viewer.level().getEntity(drawing.boss()) instanceof ArenaOpponent)
            DuelStrokes.submit(poses, output, camera, drawing);
        for (var w : waves) {
            float age = w.age + partial;
            if (age < 14) DanmakuSeal.ring(poses, output, w.wave.center().subtract(camera), age * 2.5f, 1 - age / 14, 0xff9f97);
        }
        if (result != null && result.captured() && viewer != null && resultTicks > 52) {
            DanmakuSeal.submit(poses, output, viewer.getPosition(partial).subtract(camera), (72 - resultTicks + partial) / 20, 2, 0xffdd73);
        }
    }

    static void draw(GuiGraphicsExtractor g, Minecraft mc, float partial) {
        if (mc.options.hideGui || viewer == null || viewer != mc.player) return;
        int w = g.guiWidth(), h = g.guiHeight();
        if (hurt > 0) pointer(g, hurtFrom, 0xffff766d);
        if (DanmakuRenderOptions.current().flashes && (hurt > 0 || DanmakuCombatClient.active() && critical())) {
            int a = hurt > 0 ? hurt * 13 : 44 + (int) (18 * Math.cos(viewer.tickCount * .24));
            for (int i = 0; i < 5; i++) {
                int color = (a * (5 - i) / 5 << 24) | 0x9c2032;
                int d = i * 2;
                g.fill(d, d, w - d, d + 2, color);
                g.fill(d, h - d - 2, w - d, h - d, color);
                g.fill(d, d + 2, d + 2, h - d - 2, color);
                g.fill(w - d - 2, d + 2, w - d, h - d - 2, color);
            }
        }
        if (hit > 0) {
            Vec3 p = mc.gameRenderer.projectPointToScreen(hitAt);
            if (p.z >= 0 && p.z <= 1) {
                int x = Math.round((float) (1 + p.x) * w / 2), y = Math.round((float) (1 - p.y) * h / 2);
                int color = heavy ? 0xffffe18c : 0xfffff9e8;
                for (int dx : new int[]{-1, 1}) for (int dy : new int[]{-1, 1}) {
                    for (int i = 3; i < (heavy ? 9 : 6); i++) {
                        int u = x + dx * i, v = y + dy * i;
                        g.fill(u, v, u + 2, v + 1, color);
                    }
                }
            }
        }
        if (chain > 1 && chainTicks > 0) g.text(mc.font, "GRAZE × " + chain, 10, h - 133, 0xff92fbdf);
        if (hitChain > 1 && hitWindow > 0) g.text(mc.font, "HIT × " + hitChain, 10, h - 145, 0xffffe18c);
        if (result != null) {
            float reveal = Math.clamp(Math.min(72 - resultTicks + partial, resultTicks - partial) / 7, 0, 1);
            int mid = w / 2, y = h / 4 - Math.round((1 - reveal) * (1 - reveal) * 14);
            int gold = result.captured() ? 0xffffe28a : 0xff9ce6e0;
            String details = Component.translatable("reverie_dreams.combat.result", result.points(), result.grazes(),
                    result.precise(), result.hits()).getString() + "   Bomb " + result.bombs();
            int half = Math.min(mid - 4, Math.max(114, mc.font.width(details) / 2 + 10));
            int span = Math.max(1, Math.round(half * (1 - (1 - reveal) * (1 - reveal))));
            g.enableScissor(mid - span, y - 6, mid + span, y + 25);
            g.fill(mid - half, y - 6, mid + half, y + 25, 0xe0111426);
            g.fill(mid - half, y - 6, mid + half, y - 5, gold);
            g.fill(mid - half, y + 24, mid + half, y + 25, gold);
            g.centeredText(mc.font, Component.translatable("reverie_dreams.combat." +
                    (result.captured() ? "captured" : "cleared")), mid, y, gold);
            g.centeredText(mc.font, mc.font.plainSubstrByWidth(details, half * 2 - 6), mid, y + 12, 0xfff2f6f3);
            g.disableScissor();
        }
    }

    static void pointer(GuiGraphicsExtractor g, Vec3 location, int color) {
        if (viewer == null) return;
        Vec3 relative = location.subtract(viewer.position()).yRot((float) Math.toRadians(viewer.getYRot()));
        if (relative.horizontalDistanceSqr() < .001) return;
        float angle = (float) Math.atan2(-relative.x, relative.z);
        float radius = g.guiHeight() * .39f;
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(g.guiWidth() * .5f, g.guiHeight() * .5f);
        pose.rotate(angle);
        pose.translate(0, -radius);
        for (int i = 0; i <= 4; i++) {
            g.fill(-i - 1, i, i + 2, i + 2, 0xff301f36);
            g.fill(-i, i, i + 1, i + 1, color);
        }
        pose.popMatrix();
    }

    static void focus(GuiGraphicsExtractor g, int x, int y, float t) {
        int r = 6 + Math.round(5 * Math.max(0, 1 - t / 5));
        for (int i = 0; i < 16; i++) {
            double a = t * .06 + i * Math.PI / 8;
            int u = x + (int) Math.round(r * Math.cos(a)), v = y + (int) Math.round(r * Math.sin(a));
            g.fill(u, v, u + 1, v + 1, i % 4 == 0 ? 0xffff656c : 0xfffff9e8);
        }
        for (int i = -3; i <= 3; i++) {
            int half = (int) Math.sqrt(12 - i * i);
            g.fill(x - half, y + i, x + half + 1, y + i + 1, 0xff751e38);
            if (half > 1) g.fill(x - half + 1, y + i, x + half, y + i + 1, 0xfffff9e8);
        }
        g.fill(x - 1, y - 1, x + 2, y + 2, 0xffed3549);
    }
}

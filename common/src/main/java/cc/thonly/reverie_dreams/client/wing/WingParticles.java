package cc.thonly.reverie_dreams.client.wing;

import cc.thonly.reverie_dreams.client.renderer.danmaku.IrisShaderStatus;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.function.BiConsumer;

/** A bounded, wing-local particle pass. No world particles survive a slot or skin change. */
record WingParticles(WingAccessory wing, float time, float spread, int sign, int count)
        implements SubmitNodeCollector.CustomGeometryRenderer {
    private static final Identifier GLITTER = Identifier.withDefaultNamespace("textures/particle/glitter_3.png");
    private static final int[] PRISM = {0xff466c, 0xff862f, 0xffd83c, 0x5ae29a, 0x35d8ff, 0x768aff, 0xd977ff};
    // Offsets below the branch hinge for the seven uneven crystal drops, in model pixels.
    private static final float[] DROPS = {5, 1.5f, 4.5f, 1, 5.5f, 1.5f, 4};

    static RenderType layer() {
        // Iris has no debug-quad program. Both mirrored fans need the two-sided entity pass.
        return RenderTypes.entityTranslucentEmissive(GLITTER, false);
    }

    static ParticleStatus particleStatus(Minecraft mc) {
        // Keep the solid wing in the shadow map, without casting shadows from its light effects.
        if (IrisShaderStatus.active() && !IrisShaderStatus.colorPass()) return ParticleStatus.MINIMAL;
        return mc.options.particles().get();
    }

    static void emit(Player player, WingAccessory wing, WingModel model, WingModel.Frame frame, PoseStack poses,
                     BiConsumer<PoseStack, WingParticles> submit) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.distanceToSqr(player) > 32 * 32) return;
        emit(wing, model, frame, poses, particleStatus(mc), frame.age() + (player.getId() & 63), submit);
    }

    static void emit(WingAccessory wing, WingModel model, WingModel.Frame frame, PoseStack poses,
                     ParticleStatus setting, float time, BiConsumer<PoseStack, WingParticles> submit) {
        if (setting == ParticleStatus.MINIMAL) return;
        int count = setting == ParticleStatus.DECREASED ? 2 : 4;
        // Large silhouettes use up to six quads each. Keep the same per-player vertex budget.
        if (wing == WingAccessory.HATATE || wing == WingAccessory.LARVA || wing == WingAccessory.UTSUHO) count /= 2;
        float spread = Math.max(0, frame.spread());
        // Vanilla model submission is deferred, so its current pose can still belong to another player.
        model.setupAnim(frame);
        // Snapshot each fan's pose at submission. The deferred pass must not retain a shared animated model.
        for (int sign = -1; sign <= 1; sign += 2) {
            poses.pushPose();
            try {
                model.transformFan(poses, sign);
                poses.scale(sign / 16f, 1 / 16f, 1 / 16f);
                submit.accept(poses, new WingParticles(wing, time + sign * 3, spread, sign, count));
            } finally {
                poses.popPose();
            }
        }
    }

    @Override
    public void render(PoseStack.Pose pose, VertexConsumer out) {
        float period = switch (wing) {
            case FLANDRE -> 28;
            case REMILIA -> 34;
            case NUE -> 22;
            case CROW_TENGU -> 17;
            case CIRNO -> 43;
            case DAIYOUSEI -> 53;
            case LILY_WHITE -> 48;
            case MYSTIA -> 38;
            case UTSUHO -> 32;
            case CLOWNPIECE -> 19;
            case HATATE -> 30;
            case LARVA -> 46;
        };
        int limit = spread > .05f ? count * 2 : count;
        for (int i = 0; i < limit; i++) {
            float age = time / period + i * .618034f;
            int cycle = Mth.floor(age);
            float t = age - cycle;
            float pulse = Mth.sin(t * Mth.PI) * (i < count ? 1 : spread);
            if (pulse < .12f) continue;
            float size = pulse * (1 + .45f * spread);
            float drift = Mth.sin(5 * t + i * 2.4f + sign);
            float z = 3.1f + t * 2 + drift * .65f;
            switch (wing) {
                case FLANDRE -> {
                    int gem = Math.floorMod(i * 3 + cycle, PRISM.length);
                    float x = 2.35f + gem * 2.26f + t * (3 + spread * 5);
                    float y = DROPS[gem] + 1 + 8 * t * t + drift;
                    star(pose, out, x, y, z, size * 1.65f, PRISM[gem], 2, drift * .35f);
                }
                case REMILIA -> {
                    float x = 9 + (i + cycle) % 4 * 2 + (6 + spread * 6) * t + drift * 1.5f;
                    float y = 8 - (11 + spread * 4) * t + 2 * Mth.cos(8 * t + i);
                    bat(pose, out, x, y, z, size, Mth.sin(24 * t + i));
                }
                case NUE -> {
                    // The red hooks and the blue arrows of the authored model have different tips.
                    int arm = (cycle + i) % 3;
                    float x = (arm == 2 ? 9 : 14) + (6 + 5 * spread) * t;
                    float y = (arm * 7 - 4) + (arm - 1) * t * 3 + drift;
                    int color = sign > 0 ? 0xffff3153 : 0xff457bff;
                    int core = sign > 0 ? 0xffffdec0 : 0xff85f9f6;
                    float tip = x + 1.3f * size;
                    for (int edge = -1; edge <= 1; edge += 2) {
                        stroke(pose, out, x - size, y + edge * size, tip, y, z, .27f * size, color, core);
                    }
                    diamond(pose, out, x - size, y, z, .62f * size, .4f * size, core, color);
                }
                case CROW_TENGU -> {
                    float x = 7 + t * (13 + spread * 7);
                    float y = 3 + ((i + cycle) % 4) * 3 - 3 * t + drift;
                    gust(pose, out, x, y, z, size);
                }
                case CIRNO -> {
                    int shard = Math.floorMod(i + cycle, 3);
                    float x = (shard == 0 ? 13 : shard == 1 ? 15 : 9) + 2 + drift * 2 + 4 * t * spread;
                    float y = (shard == 0 ? -6 : shard == 1 ? 2 : 9) + 7 * t;
                    star(pose, out, x, y, z, size * 1.55f, 0x48ceff, 3, t * 2.6f + i);
                }
                case DAIYOUSEI -> {
                    float a = 2 * Mth.PI * t + i;
                    float x = 12 + (5 + 4 * spread) * Mth.cos(a) + 3 * t;
                    float y = 9 - 11 * t + 2 * Mth.sin(a * 2);
                    float glow = size * (1.35f + .38f * Mth.sin(a * 3));
                    diamond(pose, out, x, y, z, glow, glow, 0x3051f299, 0x7051f299);
                    diamond(pose, out, x, y, z + .02f, size * .66f, size * .8f, 0xffdaff81, 0xffffffdb);
                }
                case LILY_WHITE -> {
                    float x = 9 + (i + cycle) % 4 * 2 + (4 + spread * 5) * t + drift * 3;
                    float y = -2 + t * 16 + 2 * Mth.sin(10 * t + i);
                    petal(pose, out, x, y, z, size, drift + .5f * Mth.cos(13 * t + i));
                }
                case MYSTIA -> {
                    float x = 6 + (i + cycle) % 4 * 2 + (4 + 6 * spread) * t + drift * 2;
                    float y = 8 - (13 + 4 * spread) * t + drift;
                    note(pose, out, x, y, z, size, (i + cycle) % 2 == 0 ? 0xffff83bc : 0xffffc674);
                }
                case UTSUHO -> {
                    // Small eclipses climb around the outer feathers, bright rim first.
                    float a = t * Mth.PI;
                    float x = 8 + (7 + spread * 5) * Mth.sin(a) + (i % 2) * 4;
                    float y = 4 + 9 * Mth.cos(a);
                    eclipse(pose, out, x, y, z, size);
                }
                case CLOWNPIECE -> {
                    float x = 7 + Math.floorMod(i * 7 + cycle * 3, 11) + 4 * t + drift;
                    float y = 6 - t * (13 + 5 * spread) + (i % 3) * 2;
                    float tail = (1.8f + 3 * t) * size;
                    int ember = 0xffff742c;
                    vertex(pose, out, x - .4f * size, y, z, ember);
                    vertex(pose, out, x + .4f * size, y, z, ember);
                    vertex(pose, out, x - .25f * tail + .08f, y + tail, z, 0x00e02250);
                    vertex(pose, out, x - .25f * tail - .08f, y + tail, z, 0x00e02250);
                    star(pose, out, x, y, z + .03f, size * 1.15f, 0xff9025, 2, .24f);
                }
                case HATATE -> {
                    float x = 11 + (cycle + i) % 3 * 3 + t * (3 + 4 * spread);
                    float y = ((cycle + i * 3) % 4) * 3 - t * 3;
                    focus(pose, out, x, y, z, size, t);
                }
                case LARVA -> {
                    float x = 12 + (7 + 4 * spread) * t + 3 * Mth.sin(t * 9 + i);
                    float y = 10 - (14 + 3 * spread) * t + 2 * drift;
                    butterfly(pose, out, x, y, z, size, .7f + .3f * Mth.cos(28 * t + i));
                }
            }
        }
    }

    private static void bat(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float s, float beat) {
        float tip = y - s * (1 + .9f * beat);
        for (int side = -1; side <= 1; side += 2) {
            float dx = side * s;
            vertex(pose, out, x, y, z, 0xffff8184);
            vertex(pose, out, x + dx, y - .85f * s, z, 0xffff395a);
            vertex(pose, out, x + 2 * dx, tip, z, 0xffa60042);
            vertex(pose, out, x + .84f * dx, y + .42f * s, z, 0xffd20f45);
        }
        diamond(pose, out, x, y, z + .02f, .46f * s, .82f * s, 0xffa8083b, 0xffff8781);
    }

    private static void gust(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float s) {
        // Taper both ends of a curved silver-blue streak.
        stroke(pose, out, x - 4 * s, y - s, x - s, y, z, .15f * s, 0x0050afff, 0xd586dfff);
        stroke(pose, out, x - s, y, x + 2 * s, y - .3f * s, z, .18f * s, 0xd586dfff, 0xffedffff);
        stroke(pose, out, x + 2 * s, y - .3f * s, x + 4 * s, y - 1.6f * s, z, .13f * s, 0xffedffff, 0x158deaff);
    }

    private static void petal(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float s, float angle) {
        float dx = s * Mth.sin(angle), dy = s * Mth.cos(angle);
        for (int side = -1; side <= 1; side += 2) {
            float a = side * dy, b = -side * dx;
            vertex(pose, out, x + 1.3f * dx, y + 1.3f * dy, z, 0xffe95893);
            vertex(pose, out, x + .82f * a, y + .82f * b, z, 0xffffa5c4);
            vertex(pose, out, x + .5f * a - dx, y + .5f * b - dy, z, 0xfffff6fa);
            vertex(pose, out, x - .65f * dx, y - .65f * dy, z, 0xffffdfe2);
        }
    }

    private void note(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float s, int color) {
        // Compensate for the mirrored fan so both sides read as eighth notes.
        float stem = x - sign * .55f * s, top = y - 2.25f * s;
        diamond(pose, out, x, y, z, .85f * s, .65f * s, color, 0xffffe8c8);
        stroke(pose, out, stem, y, stem, top, z, .19f * s, color, 0xffffecd9);
        stroke(pose, out, stem, top, stem - sign * s, top + .7f * s, z, .24f * s, 0xffffecd9, color);
    }

    private static void eclipse(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float s) {
        // A hollow, coplanar rim leaves the core visible from either side of a folded wing.
        float core = .87f * s;
        float rim = 1.75f * s;
        diamond(pose, out, x, y, z, core, core, 0xff39162b, 0xff190f20);
        for (int u = -1; u <= 1; u += 2) {
            for (int v = -1; v <= 1; v += 2) {
                vertex(pose, out, x + u * core, y, z, 0xfffff38a);
                vertex(pose, out, x + u * rim, y, z, 0xcaff7309);
                vertex(pose, out, x, y + v * rim, z, 0xcaff5306);
                vertex(pose, out, x, y + v * core, z, 0xffffcc39);
            }
        }
    }

    private static void focus(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float s, float t) {
        float radius = s * (1.1f + 2 * Math.abs(t - .5f));
        for (int corner = -1; corner <= 1; corner += 2) {
            float a = x + corner * radius, b = y + corner * radius;
            stroke(pose, out, a, b, x, b, z, .18f * s, 0xffedd6ff, 0xffad65ff);
            stroke(pose, out, a, b, a, y, z, .18f * s, 0xffedd6ff, 0xffad65ff);
        }
        float flash = 1 - 5 * Math.abs(t - .55f);
        if (flash > 0) star(pose, out, x, y, z, 1.9f * s * flash, 0xffaeff, 2, 0);
    }

    private static void butterfly(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float s, float fold) {
        for (int side = -1; side <= 1; side += 2) {
            float dx = side * fold * s;
            vertex(pose, out, x, y, z, 0xffff9d1c);
            vertex(pose, out, x + .6f * dx, y - 1.2f * s, z, 0xffffac28);
            vertex(pose, out, x + 1.8f * dx, y - 1.55f * s, z, 0xfffff39c);
            vertex(pose, out, x + 1.3f * dx, y, z, 0xffff8b27);
            diamond(pose, out, x + .65f * dx, y + .5f * s, z, .72f * fold * s, .63f * s, 0xff2dbeae, 0xffadffdf);
        }
        diamond(pose, out, x, y, z + .02f, .22f * s, s, 0xff5a293d, 0xff3b1931);
    }

    private static void diamond(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z,
                                float w, float h, int vertical, int horizontal) {
        vertex(pose, out, x, y - h, z, vertical);
        vertex(pose, out, x + w, y, z, horizontal);
        vertex(pose, out, x, y + h, z, vertical);
        vertex(pose, out, x - w, y, z, horizontal);
    }

    private static void stroke(PoseStack.Pose pose, VertexConsumer out, float x, float y, float endX, float endY,
                               float z, float radius, int start, int end) {
        float dx = endX - x, dy = endY - y;
        float scale = radius / Mth.sqrt(dx * dx + dy * dy);
        float a = -dy * scale, b = dx * scale;
        vertex(pose, out, x + a, y + b, z, start);
        vertex(pose, out, x - a, y - b, z, start);
        vertex(pose, out, endX - a, endY - b, z, end);
        vertex(pose, out, endX + a, endY + b, z, end);
    }

    // Intersect two or three tapered diamonds around a pale centre.
    private static void star(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z,
                             float radius, int rgb, int rays, float angle) {
        for (int i = 0; i < rays; i++) {
            float a = angle + Mth.PI * i / rays;
            float dx = Mth.sin(a) * radius, dy = Mth.cos(a) * radius;
            float width = rays == 3 ? .16f : .24f;
            int tip = 0xda000000 | rgb;
            vertex(pose, out, x + dx, y + dy, z, tip);
            vertex(pose, out, x - width * dy, y + width * dx, z, 0xffffffff);
            vertex(pose, out, x - dx, y - dy, z, tip);
            vertex(pose, out, x + width * dy, y - width * dx, z, 0xffffffff);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, int color) {
        vertex(pose, out, x, y, z, color, 0, 1);
    }

    static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, int color,
                       float normalX, float normalZ) {
        // Sample the opaque white center. The geometry and vertex colors define the entire gradient.
        out.addVertex(pose, x, y, z).setColor(color).setUv(.5f, .5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
                .setNormal(pose, normalX, 0, normalZ);
    }
}

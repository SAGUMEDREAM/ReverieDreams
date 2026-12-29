package cc.thonly.reverie_dreams.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Geometry in the local XZ plane. Each stroke is a narrow quad, leaving the floor visible. */
final class DanmakuSeal {
    private static final double TURN = Math.PI * 2;
    private static final List<Stroke> RIM = rim();
    private static final List<Stroke> STAR = star();
    private static final List<Stroke> PETALS = petals();

    private static List<Stroke> petals() {
        var lines = new ArrayList<Stroke>();
        for (int i = 0; i < 6; i++) {
            double a = TURN * i / 6;
            for (int side : new int[] {-1, 1}) {
                line(lines, a, .18, a + side * .34, .5, .02, false);
                line(lines, a + side * .34, .5, a, .78, .02, true);
            }
        }
        return List.copyOf(lines);
    }

    private record Stroke(float x, float z, float u, float v, float nx, float nz, boolean accent) {
        void emit(PoseStack.Pose pose, VertexConsumer vertices, int color) {
            vertices.addVertex(pose, x + nx, 0, z + nz).setColor(color);
            vertices.addVertex(pose, u + nx, 0, v + nz).setColor(color);
            vertices.addVertex(pose, u - nx, 0, v - nz).setColor(color);
            vertices.addVertex(pose, x - nx, 0, z - nz).setColor(color);
        }
    }

    private static void line(List<Stroke> lines, double a, double r, double b, double s, double width, boolean accent) {
        double x = Math.cos(a) * r, z = Math.sin(a) * r;
        double u = Math.cos(b) * s, v = Math.sin(b) * s;
        double scale = width * .5 / Math.hypot(u - x, v - z);
        lines.add(new Stroke((float)x, (float)z, (float)u, (float)v,
                (float)((z - v) * scale), (float)((u - x) * scale), accent));
    }

    private static List<Stroke> rim() {
        var lines = new ArrayList<Stroke>();
        for (int i = 0; i < 80; i++) {
            double a = TURN * i / 80, b = TURN * (i + 1) / 80;
            line(lines, a, .85, b, .85, .014, false);
            if (i % 10 >= 2 && i % 10 < 8) line(lines, a, .97, b, .97, .022, false);
            if (i % 2 == 0 && i % 10 != 0) line(lines, a, .88, a, .92, .012, true);
        }
        for (int i = 0; i < 8; i++) {
            double a = TURN * i / 8;
            for (int side = -1; side <= 1; side += 2) {
                line(lines, a, .84, a + side * .068, .96, .022, true);
                line(lines, a, 1.09, a + side * .068, .96, .022, true);
            }
        }
        return List.copyOf(lines);
    }

    private static List<Stroke> star() {
        var lines = new ArrayList<Stroke>();
        for (int i = 0; i < 5; i++) {
            double a = TURN * i / 5;
            line(lines, a, .78, a + TURN * 2 / 5, .78, .018, false);
            line(lines, a, .66, a, .81, .027, true);
        }
        return List.copyOf(lines);
    }

    static void submit(PoseStack poses, SubmitNodeCollector output, Vec3 center, float time, float size, int rgb) {
        submit(poses, output, center, time, size, rgb, false);
    }

    static void ring(PoseStack poses, SubmitNodeCollector output, Vec3 center, float radius, float opacity, int rgb) {
        if (radius < .1f || opacity <= 0) return;
        poses.pushPose();
        poses.translate(center.x, center.y + .18, center.z);
        poses.scale(radius, 1, radius);
        layer(poses, output, RIM, rgb, (int) (opacity * 132));
        poses.popPose();
    }

    static void submit(PoseStack poses, SubmitNodeCollector output, Vec3 center, float time, float size, int rgb, boolean petals) {
        if (time < 0 || time >= 1) return;
        float appear = Math.min(1, time * 4);
        float radius = size * (1 - .72f * (1 - appear) * (1 - appear) + time * .07f);
        int alpha = Math.round(190 * Math.min(1, (1 - time) * 2.4f));
        poses.pushPose();
        poses.translate(center.x, center.y + .055, center.z);
        poses.scale(radius, 1, radius);
        poses.mulPose(Axis.YP.rotationDegrees(time * 48));
        layer(poses, output, RIM, rgb, alpha);
        poses.mulPose(Axis.YP.rotationDegrees(18 - time * 108));
        layer(poses, output, petals ? PETALS : STAR, rgb, alpha);
        poses.popPose();
    }

    private static void layer(PoseStack poses, SubmitNodeCollector output, List<Stroke> lines, int rgb, int alpha) {
        int color = (alpha << 24) | rgb;
        int highlight = (alpha << 24) | 0xfff9e8;
        output.submitCustomGeometry(poses, RenderTypes.lightning(), (pose, vertices) -> {
            for (Stroke stroke : lines) stroke.emit(pose, vertices, stroke.accent ? highlight : color);
        });
    }

    private DanmakuSeal() {}
}

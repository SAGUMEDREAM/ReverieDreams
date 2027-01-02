package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.networking.payload.DuelDrawing;
import cc.thonly.reverie_dreams.networking.payload.DuelDrawing.Kind;
import cc.thonly.reverie_dreams.networking.payload.DuelDrawing.Stroke;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

/** Batches the whole duel snapshot in one submission. World coordinates remain doubles until camera subtraction. */
final class DuelStrokes {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private final PoseStack.Pose pose;
    private final VertexConsumer vertices;
    private final Vec3 camera;

    private DuelStrokes(PoseStack.Pose pose, VertexConsumer vertices, Vec3 camera) {
        this.pose = pose;
        this.vertices = vertices;
        this.camera = camera;
    }

    static void submit(PoseStack stack, SubmitNodeCollector output, Vec3 camera, DuelDrawing drawing) {
        output.submitCustomGeometry(stack, RenderTypes.lightning(), (pose, vertices) -> {
            var renderer = new DuelStrokes(pose, vertices, camera);
            for (Stroke stroke : drawing.strokes()) renderer.draw(stroke);
        });
    }

    private void draw(Stroke s) {
        Vec3 a = s.a().subtract(camera);
        Vec3 b = s.b().subtract(camera);
        int rgb = s.color() & 0xffffff;
        switch (s.kind()) {
            case POINT -> {
                Vec3 side = a.cross(UP).normalize();
                Vec3 vertical = side.cross(a).normalize();
                if (side.lengthSqr() < .5) return;
                quad(a, side.scale(.08), vertical.scale(.115), 0xd0000000 | rgb);
                quad(a.scale(.999), side.scale(.036), vertical.scale(.05), 0xe0fffbea);
            }
            case LINE -> ribbon(a, b, .027, 0xc0000000 | rgb);
            case RING, WARNING, BURST -> circle(a, s, rgb);
            case GUIDE, RAY -> {
                Vec3 edge = b.subtract(a).cross(UP).normalize().scale(s.radius());
                if (edge.lengthSqr() < .0001) edge = new Vec3(s.radius(), 0, 0);
                boolean live = s.kind() == Kind.RAY;
                if (live) beam(a, b, s.radius(), rgb);
                int n = live ? 1 : Math.clamp((int) Math.ceil(a.distanceTo(b) / .68), 1, 48);
                for (int i = 0; i < n; i++) {
                    Vec3 p = a.lerp(b, (double) i / n), q = a.lerp(b, (i + (live ? 1 : .62)) / n);
                    ribbon(p.add(edge), q.add(edge), .018, 0xb6000000 | rgb);
                    ribbon(p.subtract(edge), q.subtract(edge), .018, 0xb6000000 | rgb);
                    if (!live) ribbon(p, q, .012, 0x78fffbea);
                }
            }
        }
    }

    private void circle(Vec3 center, Stroke s, int rgb) {
        int n = Math.clamp((int) (s.radius() * 14), 16, 64);
        boolean live = s.kind() == Kind.BURST;
        Vec3 last = center.add(s.radius(), 0, 0);
        for (int i = 1; i <= n; i++) {
            double angle = i * Math.TAU / n;
            Vec3 next = center.add(Math.cos(angle) * s.radius(), 0, Math.sin(angle) * s.radius());
            if (live) {
                beam(last, next, .105, rgb);
                if (i % 2 == 0) ribbon(center, next, .024, 0x5b000000 | rgb);
            } else if (s.kind() != Kind.WARNING || i % 2 == 0) ribbon(last, next, .03, 0xcf000000 | rgb);
            last = next;
        }
    }

    // The lightning pipeline writes depth. Adjacent bands share edges, never coplanar surfaces.
    private void beam(Vec3 a, Vec3 b, double radius, int rgb) {
        Vec3 side = a.cross(b.subtract(a)).normalize();
        if (side.lengthSqr() < .5) return;
        Vec3 edge = side.scale(radius);
        Vec3 glow = side.scale(Math.min(.089, radius * .48));
        Vec3 core = side.scale(Math.min(.041, radius * .23));
        int tip = 0x07000000 | rgb, hot = 0xdb000000 | rgb, white = 0xfffffbea;
        band(a, b, edge, glow, tip, hot);
        band(a, b, glow, core, hot, white);
        band(a, b, core, core.scale(-1), white, white);
        band(a, b, core.scale(-1), glow.scale(-1), white, hot);
        band(a, b, glow.scale(-1), edge.scale(-1), hot, tip);
    }

    private void band(Vec3 a, Vec3 b, Vec3 high, Vec3 low, int outer, int inner) {
        vertex(a.add(high), outer);
        vertex(b.add(high), outer);
        vertex(b.add(low), inner);
        vertex(a.add(low), inner);
    }

    private void ribbon(Vec3 a, Vec3 b, double radius, int color) {
        Vec3 axis = b.subtract(a);
        // Front faces must point back towards the camera for the lightning pipeline.
        Vec3 side = a.cross(axis).normalize();
        if (side.lengthSqr() < .5) return;
        Vec3 delta = side.scale(radius);
        vertex(a.add(delta), color);
        vertex(b.add(delta), color);
        vertex(b.subtract(delta), color);
        vertex(a.subtract(delta), color);
    }

    private void quad(Vec3 center, Vec3 horizontal, Vec3 vertical, int color) {
        vertex(center.add(vertical), color);
        vertex(center.subtract(horizontal), color);
        vertex(center.subtract(vertical), color);
        vertex(center.add(horizontal), color);
    }

    private void vertex(Vec3 v, int argb) {
        vertices.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(argb);
    }
}

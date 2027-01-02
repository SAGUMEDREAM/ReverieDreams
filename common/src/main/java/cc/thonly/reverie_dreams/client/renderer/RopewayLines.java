package cc.thonly.reverie_dreams.client.renderer;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayMap;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayPath;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewaySurvey;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayStations;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Permanent paired track ropes. The immutable mesh is independent of the tracked passenger entities. */
public final class RopewayLines {
    private static final Identifier METAL = Identifier.withDefaultNamespace("textures/block/snow.png");
    private static final int WIRE = 0xff394654;
    private static final int BRASS = 0xffcf9d50;
    private static final int IRON = 0xff657585;
    private static final int DARK = 0xff263541;

    private record Track(RopewayMap.Track input, RopewayPath path, List<Section> sections) {
        static Track build(RopewayMap.Track input) {
            var path = RopewayPath.custom(input.nodes());
            var sections = new ArrayList<Section>();
            double last = 0;
            for (int i = 0; i < path.towerCount(); i++) {
                double s = path.towerDistance(i);
                span(sections, path, last, s, false);
                supports(sections, path, s);
                last = s;
            }
            span(sections, path, last, path.length(), false);
            return new Track(input, path, List.copyOf(sections));
        }
    }

    private static Map<Integer, Track> built = Map.of();

    private RopewayLines() {}

    public static void clear() { built = Map.of(); }

    public static void receive(RopewayMap packet) {
        var next = new HashMap<Integer, Track>();
        for (var item : packet.tracks()) {
            if (item.lane() < 2 || RopewaySurvey.geometry(item.nodes()) != null) continue;
            var old = built.get(item.lane());
            next.put(item.lane(), old != null && old.input.equals(item) ? old : Track.build(item));
        }
        built = Map.copyOf(next);
    }

    public static RopewayPath path(int lane) {
        if (lane == 0 || lane == 1) return RopewayPath.of(lane);
        var track = built.get(lane);
        return track == null ? null : track.path;
    }

    private static final class Mesh {
        static final List<Section> SECTIONS = build();

        static List<Section> build() {
            List<Section> sections = new ArrayList<>();
            for (int lane = 0; lane < 2; lane++) {
                var path = RopewayPath.of(lane);
                // Run past the car stops to the machinery and the four existing shrine chains.
                span(sections, path, -6, 0, false);
                double previous = 0;
                for (int i = 0; i < RopewayPath.towers().size(); i++) {
                    double s = path.towerDistance(i);
                    span(sections, path, previous, s, false);
                    supports(sections, path, s);
                    previous = s;
                }
                span(sections, path, previous, path.bendStart(), false);
                // The entry bent is on the tangent, just before the guide (X 5622.5).
                supports(sections, path, path.bendStart() - 1.7);
                span(sections, path, path.bendStart(), path.bendEnd(), true);
                supports(sections, path, path.bendEnd());
                span(sections, path, path.bendEnd(), path.length(), false);
                span(sections, path, path.length(), path.length() + 3, false);
            }
            return List.copyOf(sections);
        }
    }

    public static void submit(PoseStack poses, CameraRenderState camera, SubmitNodeCollector output) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || !GensokyoWorlds.isGensokyo(level)) return;
        var at = camera.pos;
        int range = mc.options.getEffectiveRenderDistance() * 16;
        for (var track : built.values()) draw(poses, camera, output, track.sections, level, range);
        var lower = RopewayStations.button(false);
        var upper = RopewayStations.button(true);
        if (at.x < upper.getX() - range - 16 || at.x > lower.getX() + range + 16
                || at.z < upper.getZ() - range - 16 || at.z > lower.getZ() + range + 16) return;
        // Old station chunks may predate the line. Never query the opposite station's unloaded chunk.
        if (loaded(level, lower) && !RopewayStations.hasButton(level, false)
                || loaded(level, upper) && !RopewayStations.hasButton(level, true)) return;
        draw(poses, camera, output, Mesh.SECTIONS, level, range);
    }

    private static void draw(PoseStack poses, CameraRenderState camera, SubmitNodeCollector output,
                             List<Section> sections, ClientLevel level, int range) {
        var at = camera.pos;
        var type = RenderTypes.entitySolid(METAL);
        for (Section section : sections) {
            if (section.bounds.distanceToSqr(at) > range * range
                    || camera.cullFrustum != null && !camera.cullFrustum.isVisible(section.bounds)
                    || !loaded(level, section.center)) continue;
            int light = LevelRenderer.getLightCoords(level, section.center);
            output.submitCustomGeometry(poses, type, (pose, out) -> {
                for (var face : section.faces) face.draw(out, pose, at, light);
            });
        }
    }

    private static boolean loaded(ClientLevel level, BlockPos pos) {
        // ClientLevel.hasChunk always returns true, including for the distant stop's empty placeholder.
        return level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ()));
    }

    private record Section(AABB bounds, BlockPos center, List<Face> faces) {
        Section(Vec3 from, Vec3 to, List<Face> faces) {
            this(new AABB(from, to).inflate(2), BlockPos.containing(from.lerp(to, .5)), List.copyOf(faces));
        }
    }

    private record Frame(Vec3 center, Vec3 right) {
        static Frame at(RopewayPath path, double s) {
            double local = Math.clamp(s, 0, path.length());
            Vec3 forward = Vec3.directionFromRotation(0, path.yaw(local));
            return new Frame(path.cable(local).add(forward.scale(s - local)), new Vec3(-forward.z, 0, forward.x));
        }

        Vec3 point(double lateral, double height) {
            return center.add(right.x * lateral, height, right.z * lateral);
        }
    }

    // Split at every saddle, then into independently culled sections of at most sixteen blocks.
    private static void span(List<Section> sections, RopewayPath path, double start, double end, boolean guide) {
        int count = (int) Math.ceil((end - start) / 16);
        Frame previous = Frame.at(path, start);
        for (int part = 0; part < count; part++) {
            double from = start + (end - start) * part / count;
            double to = start + (end - start) * (part + 1) / count;
            boolean approach = from < 6 || to > path.length() - 6;
            int n = (int) Math.ceil((to - from) / (guide || approach ? .25 : 2));
            List<Face> faces = new ArrayList<>();
            Vec3 first = previous.center;
            for (int i = 1; i <= n; i++) {
                Frame next = Frame.at(path, from + (to - from) * i / n);
                for (int sign = -1; sign <= 1; sign += 2) {
                    beam(faces, previous, next, sign, 0, guide ? .125 : .073, .073, guide ? IRON : WIRE, false);
                    if (guide) beam(faces, previous, next, sign, -.10, .085, .027, BRASS, false);
                }
                previous = next;
            }
            sections.add(new Section(first, previous.center, faces));
        }
    }

    private static void supports(List<Section> sections, RopewayPath path, double s) {
        Frame frame = Frame.at(path, s);
        Vec3 forward = new Vec3(frame.right.z, 0, -frame.right.x);
        List<Face> faces = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            // Outboard hanger leaves an open throat for the inboard grip on the moving car.
            block(faces, frame, forward, side * 1.44, .65, .09, .90, .14, IRON);
            block(faces, frame, forward, side * 1.44, 1.38, .20, .18, .28, BRASS);
            block(faces, frame, forward, side * 1.28, -.23, .25, .07, .07, BRASS);
            block(faces, frame, forward, side, -.215, .10, .15, .15, DARK);
        }
        sections.add(new Section(frame.center, frame.center, faces));
    }

    private static void block(List<Face> faces, Frame frame, Vec3 forward, double x, double y,
                              double halfWidth, double halfHeight, double halfLength, int color) {
        Vec3 offset = forward.scale(halfLength);
        beam(faces, new Frame(frame.center.subtract(offset), frame.right),
                new Frame(frame.center.add(offset), frame.right), x, y, halfWidth, halfHeight, color, true);
    }

    private static void beam(List<Face> faces, Frame start, Frame end, double x, double y,
                             double w, double h, int color, boolean capped) {
        Vec3 a = start.point(x - w, y + h), b = start.point(x + w, y + h);
        Vec3 c = start.point(x + w, y - h), d = start.point(x - w, y - h);
        Vec3 e = end.point(x - w, y + h), f = end.point(x + w, y + h);
        Vec3 g = end.point(x + w, y - h), k = end.point(x - w, y - h);
        faces.add(new Face(a, b, f, e, color));
        faces.add(new Face(b, c, g, f, color));
        faces.add(new Face(c, d, k, g, color));
        faces.add(new Face(d, a, e, k, color));
        if (capped) {
            faces.add(new Face(d, c, b, a, color));
            faces.add(new Face(e, f, g, k, color));
        }
    }

    private record Face(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, Vec3 normal, float u, float v) {
        Face(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
            this(a, b, c, d, color, b.subtract(a).cross(d.subtract(a)).normalize(),
                    (float) a.distanceTo(b), (float) a.distanceTo(d));
        }

        void draw(VertexConsumer out, PoseStack.Pose pose, Vec3 eye, int light) {
            vertex(out, pose, eye, light, a, 0, 0);
            vertex(out, pose, eye, light, b, u, 0);
            vertex(out, pose, eye, light, c, u, v);
            vertex(out, pose, eye, light, d, 0, v);
        }

        private void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 eye, int light, Vec3 p, float s, float t) {
            out.addVertex(pose, (float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z))
                    .setColor(color).setUv(s, t).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
        }
    }
}

package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayPath;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayService;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayStations;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.ChunkAttachment;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Static display sections belong to loaded terrain, independently of cabin tracking and tickets. */
public final class RopewayCables {
    private static final Map<ServerLevel, Map<RopewayPath, RopewayCables>> ACTIVE = new IdentityHashMap<>();
    private final Map<ChunkPos, List<Section>> sections = new HashMap<>();
    private final Map<ChunkPos, ElementHolder> attached = new HashMap<>();

    static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % 10 == 0)
                refresh(level, level.players().isEmpty() ? List.of() : RopewayService.paths(level));
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
            var lines = ACTIVE.get(level);
            if (lines != null) lines.values().forEach(line -> line.detach(chunk.getPos()));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.entrySet().removeIf(entry -> {
            if (entry.getKey().getServer() != server) return false;
            entry.getValue().values().forEach(RopewayCables::close);
            return true;
        }));
    }

    private static void refresh(ServerLevel level, List<RopewayPath> paths) {
        if (paths.isEmpty() && !ACTIVE.containsKey(level)) return;
        // A pre-railway save can contain the old station without either operating platform.
        boolean fixed = !missingPlatform(level, false) && !missingPlatform(level, true);
        var lines = ACTIVE.computeIfAbsent(level, ignored -> new IdentityHashMap<>());
        lines.entrySet().removeIf(entry -> {
            if (paths.contains(entry.getKey()) && (fixed || !isFixed(entry.getKey()))) return false;
            entry.getValue().close();
            return true;
        });
        for (var path : paths) {
            if (!fixed && isFixed(path)) continue;
            var line = lines.computeIfAbsent(path, RopewayCables::new);
            for (var pos : line.sections.keySet()) {
                if (line.attached.containsKey(pos)) continue;
                var chunk = level.getChunkSource().getChunkNow(pos.x(), pos.z());
                if (chunk != null) line.attach(chunk);
            }
        }
        if (lines.isEmpty()) ACTIVE.remove(level);
    }

    private static boolean missingPlatform(ServerLevel level, boolean upper) {
        return level.hasChunkAt(RopewayStations.button(upper)) && !RopewayStations.hasButton(level, upper);
    }

    private static boolean isFixed(RopewayPath path) {
        return path.bendEnd() > path.bendStart();
    }

    public RopewayCables(RopewayPath path) {
        boolean fixed = isFixed(path);
        if (fixed) span(path, -6, 0, false);
        double previous = 0;
        for (int i = 0; i < path.towerCount(); i++) {
            double s = path.towerDistance(i);
            span(path, previous, s, false);
            saddle(path, s);
            previous = s;
        }
        if (fixed) {
            span(path, previous, path.bendStart(), false);
            saddle(path, path.bendStart() - 1.7);
            span(path, path.bendStart(), path.bendEnd(), true);
            saddle(path, path.bendEnd());
            previous = path.bendEnd();
        }
        span(path, previous, path.length(), false);
        if (fixed) span(path, path.length(), path.length() + 3, false);
    }

    private record Section(String model, Vec3 center, float yaw, float pitch, float length) {}

    private void add(Section section) {
        var chunk = ChunkPos.containing(BlockPos.containing(section.center));
        sections.computeIfAbsent(chunk, ignored -> new ArrayList<>()).add(section);
    }

    private void saddle(RopewayPath path, double s) {
        add(new Section("saddle", path.cable(s), -path.yaw(s) * Mth.DEG_TO_RAD, 0, 2));
    }

    private static Vec3 point(RopewayPath path, double s) {
        double local = Math.clamp(s, 0, path.length());
        return path.cable(local).add(Vec3.directionFromRotation(0, path.yaw(local)).scale(s - local));
    }

    /** Refine steep approaches and curved guides without spawning an entity per native mesh face. */
    private void span(RopewayPath path, double a, double b, boolean guide) {
        if (b <= a) return;
        double mid = (a + b) / 2;
        Vec3 from = point(path, a), to = point(path, b);
        Vec3 center = from.lerp(to, .5);
        if (b - a > 12 || b - a > .375 && (center.distanceToSqr(point(path, mid)) > .001
                || Math.abs(Mth.wrapDegrees(path.yaw(b) - path.yaw(a))) > 5
                || b - a > 2 && (a < 6 || b > path.length() - 6))) {
            span(path, a, mid, guide);
            span(path, mid, b, guide);
            return;
        }
        Vec3 delta = to.subtract(from);
        add(new Section(guide ? "guide" : "wire", center, (float) Math.atan2(delta.x, delta.z),
                (float) -Math.atan2(delta.y, delta.horizontalDistance()), (float) delta.length() + .12f));
    }

    /** Build only the display list for this section, without loading or altering a world. */
    public ElementHolder createHolder(ChunkPos pos) {
        var parts = sections.get(pos);
        if (parts == null) throw new IllegalArgumentException("No cable in chunk " + pos);
        var holder = new ElementHolder();
        var origin = parts.getFirst().center;
        for (var part : parts) {
            var display = RopewayModels.display(part.model);
            display.setOffset(part.center.subtract(origin));
            display.setViewRange(4);
            display.setLeftRotation(new Quaternionf().rotationY(part.yaw).rotateX(part.pitch));
            display.setScale(new Vector3f(2, 2, part.length));
            holder.addElement(display);
        }
        return holder;
    }

    /** Deliberately accepts only an already resident chunk. */
    public ElementHolder attach(LevelChunk chunk) {
        var pos = chunk.getPos();
        return attached.computeIfAbsent(pos, ignored -> {
            var holder = createHolder(pos);
            new ChunkAttachment(holder, chunk, sections.get(pos).getFirst().center, false);
            return holder;
        });
    }

    private void detach(ChunkPos pos) {
        var holder = attached.remove(pos);
        if (holder != null) holder.destroy();
    }

    public void close() {
        attached.values().forEach(ElementHolder::destroy);
        attached.clear();
    }
}

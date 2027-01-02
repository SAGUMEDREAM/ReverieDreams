package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.networking.payload.DuelDrawing;
import cc.thonly.reverie_dreams.networking.payload.DuelDrawing.Kind;
import cc.thonly.reverie_dreams.networking.payload.DuelDrawing.Stroke;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** One drawing per tick and lease. Reserve the end of the packet for collision geometry. */
final class BossCanvas {
    private final ArenaOpponent actor;
    private final List<Stroke> strokes = new ArrayList<>(64);
    private boolean visible;

    BossCanvas(ArenaOpponent actor) { this.actor = actor; }

    void dot(Vec3 p, int rgb) { ornament(Kind.POINT, p, p, 0, rgb); }
    void line(Vec3 a, Vec3 b, int rgb) { ornament(Kind.LINE, a, b, 0, rgb); }
    void ring(Vec3 p, double size, int rgb) { ornament(Kind.RING, p, p, size, rgb); }

    private void ornament(Kind kind, Vec3 a, Vec3 b, double size, int rgb) {
        if (strokes.size() < DuelDrawing.LIMIT - 64)
            strokes.add(new Stroke(kind, a, b, size, rgb));
    }

    boolean danger(Kind kind, Vec3 a, Vec3 b, double size, int rgb) {
        if (strokes.size() == DuelDrawing.LIMIT) return false;
        strokes.add(new Stroke(kind, a, b, size, rgb));
        return true;
    }

    void flush(List<ServerPlayer> players, int tick) {
        if (!visible && strokes.isEmpty()) return;
        visible = !strokes.isEmpty();
        var drawing = new DuelDrawing(actor.getId(), actor.position(), strokes);
        for (var player : players) {
            if (player.level() != actor.level() || player.isRemoved()) continue;
            if (NetworkManager.canPlayerReceive(player, DuelDrawing.TYPE))
                NetworkManager.sendToPlayer(player, drawing);
            else if (visible) fallback(player, tick);
        }
        strokes.clear();
    }

    void clear(List<ServerPlayer> players) {
        strokes.clear();
        flush(players, 0);
    }

    // A client without the optional batch receiver still gets the telegraph, never the decorative cloud.
    private void fallback(ServerPlayer player, int tick) {
        for (var stroke : strokes) {
            boolean disk = stroke.kind() == Kind.WARNING || stroke.kind() == Kind.BURST;
            boolean active = stroke.kind() == Kind.RAY || stroke.kind() == Kind.BURST;
            if (!active && (tick % 3 != 0 || (!disk && stroke.kind() != Kind.GUIDE))) continue;
            var tint = new DustParticleOptions(active ? 0xfff2d5 : stroke.color(), active ? 1.1f : .8f);
            int n = disk ? 12 : Math.clamp((int) Math.ceil(stroke.a().distanceTo(stroke.b())), 2, 18);
            for (int i = 0; i <= n; i++) {
                double u = (double) i / n;
                Vec3 p = disk ? stroke.a().add(Math.cos(Math.TAU * u) * stroke.radius(), 0,
                        Math.sin(Math.TAU * u) * stroke.radius()) : stroke.a().lerp(stroke.b(), u);
                player.level().sendParticles(player, tint, true, true, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
        }
    }
}

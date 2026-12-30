package cc.thonly.reverie_dreams.networking.payload;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Show the original translatable title to the cast's nearby audience using vanilla boss bars. */
public final class SpellcardCuePacket {
    private static final List<Cue> LIVE = new ArrayList<>();

    private SpellcardCuePacket() {}

    private record Cue(ServerLevel world, ServerBossEvent bar, long end, int duration) {}

    public static Runnable broadcast(ServerLevel level, Entity source, Component title, int duration, int phase) {
        if (source.level() != level) return () -> {};
        var name = source.getName().copy().append(" · ").append(title);
        if (phase > 0) name.append(" (" + phase + ")");
        var bar = new ServerBossEvent(UUID.randomUUID(), name, BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
        for (var player : level.players()) {
            if (player.distanceToSqr(source) <= 32 * 32) bar.addPlayer(player);
        }
        var cue = new Cue(level, bar, level.getGameTime() + duration, Math.max(1, duration));
        if (!bar.getPlayers().isEmpty()) LIVE.add(cue);
        return () -> {
            bar.removeAllPlayers();
            LIVE.remove(cue);
        };
    }

    public static void tick() {
        LIVE.removeIf(cue -> {
            var bar = cue.bar();
            for (var player : List.copyOf(bar.getPlayers())) {
                if (player.isRemoved() || player.level() != cue.world()) bar.removePlayer(player);
            }
            if (bar.getPlayers().isEmpty()) return true;
            long left = cue.end() - cue.world().getGameTime();
            if (left <= 0) {
                bar.removeAllPlayers();
                return true;
            }
            bar.setProgress(Math.min(1, left / (float) cue.duration()));
            return false;
        });
    }
}

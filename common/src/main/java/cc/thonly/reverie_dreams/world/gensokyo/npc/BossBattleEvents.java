package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Server-side cues for optional music / presentation adapters. Route only to cue.player().
 * Each attempt has an independent session, including simultaneous attempts against one actor. */
public final class BossBattleEvents {
    public enum Stage { OPEN, NORMAL, SPELL, BREAK, CLOSE, EXPIRED }
    public record Cue(UUID session, ServerPlayer player, Identifier challenge, String difficulty,
                      Stage stage, int bar, int bars, Identifier spell, int ticks) {}

    private static final CopyOnWriteArrayList<Consumer<Cue>> LISTENERS = new CopyOnWriteArrayList<>();

    private BossBattleEvents() {}

    public static AutoCloseable listen(Consumer<Cue> listener) {
        LISTENERS.add(Objects.requireNonNull(listener));
        return () -> LISTENERS.remove(listener);
    }

    static void fire(Cue cue) {
        for (var listener : LISTENERS) {
            try {
                listener.accept(cue);
            } catch (RuntimeException ex) {
                LogUtils.getLogger().error("Boss presentation listener failed for {}", cue.challenge(), ex);
            }
        }
    }
}

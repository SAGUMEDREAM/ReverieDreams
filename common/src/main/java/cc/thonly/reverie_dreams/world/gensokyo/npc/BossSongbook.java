package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** A view over both permanent journals. Never derive unlocks from the ten recent reports. */
public record BossSongbook(List<Choice> choices, int unlocked, int total) {
    public record Choice(String id, Component label, Component title, boolean playable) {}

    static boolean won(Map<String, BossJournal.Page> book, String id) {
        for (var difficulty : BossPlan.Difficulty.values()) {
            if (book.getOrDefault(id + "/" + difficulty.id, BossJournal.Page.EMPTY).wins() > 0) return true;
        }
        return false;
    }

    /** Called after the new journal page is durable. A song must never block arena recovery. */
    static void firstWin(ServerPlayer player, String id, boolean field) {
        var theme = BossThemes.ALL.get(id);
        if (theme == null || player == null || player.hasDisconnected()) return;
        try {
            var server = player.level().getServer();
            var other = field ? BossJournal.read(server, player.getUUID()) : BossCollection.read(server, player.getUUID()).pages();
            if (!won(other, id)) player.sendSystemMessage(Component.translatable("dialog.music.boss.unlock", theme.title())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        } catch (IOException | RuntimeException error) {
            LogUtils.getLogger().warn("Could not notify song unlock for {}", id, error);
        }
    }

    @Nullable
    public static BossSongbook read(ServerPlayer player) {
        try {
            var server = player.level().getServer();
            return from(BossCollection.read(server, player.getUUID()).pages(), BossJournal.read(server, player.getUUID()));
        } catch (IOException | RuntimeException error) {
            LogUtils.getLogger().warn("Could not read songbook for {}", player.getUUID(), error);
            player.sendSystemMessage(Component.translatable("dialog.music.boss.error"));
            return null;
        }
    }

    static BossSongbook from(Map<String, BossJournal.Page> field, Map<String, BossJournal.Page> duels) {
        var choices = new ArrayList<Choice>();
        Set<String> wins = new LinkedHashSet<>();
        Set<String> albums = new LinkedHashSet<>();
        Set<String> available = new LinkedHashSet<>();
        for (var theme : BossThemes.ALL.values()) {
            String id = theme.id();
            boolean seen = false, perfect = false;
            for (var difficulty : BossPlan.Difficulty.values()) {
                String key = id + "/" + difficulty.id;
                var a = field.getOrDefault(key, BossJournal.Page.EMPTY);
                var b = duels.getOrDefault(key, BossJournal.Page.EMPTY);
                seen |= a.fights() > 0 || b.fights() > 0;
                perfect |= a.flawless() > 0 || b.flawless() > 0;
            }
            boolean unlocked = won(field, id) || won(duels, id);
            if (!seen && !unlocked) continue;
            var label = Component.empty();
            if (perfect) label.append(Component.literal("★ ").withStyle(ChatFormatting.GOLD));
            label.append(BossRoster.require(id).name()).append(" · ");
            boolean playable = unlocked && BossMusic.available(theme);
            if (unlocked) {
                wins.add(id);
                albums.add(theme.album());
                label.append(theme.title());
                if (playable) available.add(id);
                else label.append(" · ").append(Component.translatable("dialog.music.boss.missing").withStyle(ChatFormatting.GRAY));
            } else label.append("???");
            choices.add(new Choice(id, label, theme.title(), playable));
        }
        for (String album : albums) {
            String id = "album/" + album;
            var tracks = BossThemes.tracks(id);
            if (tracks.size() < 2 || !tracks.stream().allMatch(t -> wins.contains(t.id()))) continue;
            var title = Component.translatable("dialog.music.boss.album", album.toUpperCase(Locale.ROOT));
            boolean playable = tracks.stream().anyMatch(t -> available.contains(t.id()));
            choices.add(new Choice(id, title, title, playable));
        }
        return new BossSongbook(List.copyOf(choices), wins.size(), BossThemes.ALL.size());
    }

    public List<Choice> playable() {
        return choices.stream().filter(Choice::playable).toList();
    }

    @Nullable
    public Choice find(String id) {
        for (var choice : choices) if (choice.playable() && choice.id().equals(id)) return choice;
        return null;
    }
}

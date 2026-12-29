package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.server.DelayedTask;
import cc.thonly.reverie_dreams.server.nota.model.Playlist;
import cc.thonly.reverie_dreams.server.nota.model.Song;
import cc.thonly.reverie_dreams.server.nota.player.RadioSongPlayer;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** One radio per fight. The arena publishes its events once per participant, including CLOSE. */
public final class BossMusic {
    private static final Map<UUID, RadioSongPlayer> FIGHTS = new HashMap<>();
    private static final Map<UUID, UUID> LISTENERS = new HashMap<>();
    private static BossMusicLibrary library;

    private BossMusic() {}

    public static void initialize() {
        BossBattleEvents.listen(BossMusic::cue);
        PlayerEvent.PLAYER_QUIT.register(player -> leave(player.getUUID()));
        LifecycleEvent.SERVER_STARTED.register(server -> library = BossMusicLibrary.local());
        LifecycleEvent.SERVER_STOPPING.register(server -> {
            FIGHTS.values().forEach(RadioSongPlayer::destroy);
            FIGHTS.clear();
            LISTENERS.clear();
            library = null;
        });
    }

    static boolean available(BossThemes.Theme theme) {
        return library != null && library.available(theme);
    }

    /** Called only for a server-authorized selection saved on a music box. */
    public static Playlist playlist(String selection) {
        if (library == null) return null;
        var songs = BossThemes.tracks(selection).stream().map(library::song)
                .filter(Objects::nonNull).toArray(Song[]::new);
        return songs.length == 0 ? null : new Playlist(songs);
    }

    @Nullable
    public static Component credit(String id) {
        var theme = BossThemes.ALL.get(id);
        Song song = theme == null || library == null ? null : library.song(theme);
        return song == null ? null : credit(song);
    }

    static Component credit(Song song) {
        String original = author(song.getOriginalAuthor());
        String author = author(song.getAuthor());
        // The roster's original compositions are by ZUN. Never infer a transcriber from a title.
        if (original.isBlank()) original = "ZUN";
        return (author.isBlank()
                ? Component.translatable("dialog.music.boss.original", original)
                : Component.translatable("dialog.music.boss.credit", original, author)).withStyle(ChatFormatting.GRAY);
    }

    static Component nowPlaying(BossThemes.Theme track, Song song) {
        return Component.literal("♫ ").append(track.title())
                .withStyle(style -> style.withHoverEvent(new HoverEvent.ShowText(credit(song))));
    }

    private static String author(String field) {
        if (field == null) return "";
        String value = field.replaceAll("[\\p{Cntrl}§]", " ").strip();
        return value.codePointCount(0, value.length()) <= 96 ? value : value.substring(0, value.offsetByCodePoints(0, 96));
    }

    private static void cue(BossBattleEvents.Cue cue) {
        UUID player = cue.player().getUUID();
        UUID session = cue.session();
        switch (cue.stage()) {
            case OPEN -> {
                if (session.equals(LISTENERS.get(player))) return;
                leave(player);
                var entry = BossRoster.byChallenge(cue.challenge());
                if (entry == null || library == null) return;
                var track = BossThemes.ALL.get(entry.id());
                if (track == null) return;
                var radio = FIGHTS.get(session);
                if (radio == null) {
                    Song song = library.song(track);
                    if (song == null) return;
                    radio = new RadioSongPlayer(song);
                    radio.setVolume((byte) 35);
                    FIGHTS.put(session, radio);
                }
                LISTENERS.put(player, session);
                radio.addPlayer(player);
                radio.setPlaying(true);
                cue.player().sendSystemMessage(nowPlaying(track, radio.getSong()));
            }
            case CLOSE -> {
                if (session.equals(LISTENERS.get(player))) leave(player);
            }
            case SPELL -> {
                var radio = FIGHTS.get(session);
                // One cue per fighter. Duck once for the declaration, without restarting playback.
                if (radio != null && radio.getVolume() == 35) {
                    radio.setVolume((byte) 18);
                    DelayedTask.create(cue.player().level().getServer(), 12, () -> {
                        if (FIGHTS.get(session) == radio) radio.setVolume((byte) 35);
                    });
                }
            }
            default -> { /* Phase changes never rewind the track. */ }
        }
    }

    private static void leave(UUID player) {
        UUID session = LISTENERS.remove(player);
        if (session == null) return;
        var radio = FIGHTS.get(session);
        if (radio == null) return;
        radio.removePlayer(player);
        if (radio.getPlayerUUIDs().isEmpty()) {
            FIGHTS.remove(session);
            radio.destroy();
        }
    }
}

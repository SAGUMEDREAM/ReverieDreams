package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.server.nota.utils.NBSDecoder;
import cc.thonly.reverie_dreams.util.nbs.Midi2Nbs;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import javax.sound.midi.MetaMessage;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequence;
import javax.sound.midi.ShortMessage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossMusicTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void everyDuelHasItsOwnSlotAndLocalizedTitle() {
        assertEquals(List.copyOf(BossRoster.entries().keySet()), List.copyOf(BossThemes.ALL.keySet()));
        assertEquals(98, BossThemes.ALL.size());
        assertEquals(93, BossThemes.ALL.values().stream().map(BossThemes.Theme::key).distinct().count());
        assertEquals(7, BossThemes.tracks("album/th06").size());
        assertTrue(BossThemes.tracks("album/../foo").isEmpty());
        assertTrue(BossThemes.tracks("../rumia.nbs").isEmpty());
        assertNotEquals(BossThemes.ALL.get("ran").key(), BossThemes.ALL.get("yakumo_yukai").key());
        assertEquals("th06_09", BossThemes.ALL.get("patchouli").key());
    }

    private static BossJournal.Page result(String id, boolean won, int hits) {
        var result = new ResidentChallengeResult(UUID.randomUUID(), ReverieDreams.id("boss/" + id), "normal",
                won ? ResidentChallengeResult.Outcome.WIN : ResidentChallengeResult.Outcome.LOSS,
                Map.of(ReverieDreams.id("eligible"), 1d, ReverieDreams.id("phases_started"), 1d,
                        ReverieDreams.id("hits"), (double) hits));
        return BossJournal.advance(BossJournal.Page.EMPTY, result);
    }

    @Test void combinesOldJournalsAndKeepsSharedThemesSeparate() {
        var book = BossSongbook.from(Map.of("rumia/easy", result("rumia", true, 0),
                        "cirno/hard", result("cirno", false, 1)),
                Map.of("rumia/normal", result("rumia", true, 1), "lunasa_prismriver/normal", result("lunasa_prismriver", true, 1)));
        assertEquals(2, book.unlocked());
        assertEquals(List.of("rumia", "cirno", "lunasa_prismriver"), book.choices().stream().map(BossSongbook.Choice::id).toList());
        assertTrue(book.choices().getFirst().label().getString().contains("★"));
        assertTrue(book.choices().get(1).label().getString().contains("???"));
        assertTrue(book.playable().isEmpty());
        assertNull(book.find("album/th06"));
        assertNull(book.find("prismriver"));
    }

    @Test void albumRequiresEveryEncounterEvenWhenSomeFilesAreMissing() {
        var wins = new HashMap<String, BossJournal.Page>();
        for (var theme : BossThemes.tracks("album/th06")) {
            assertTrue(BossSongbook.from(wins, Map.of()).choices().stream().noneMatch(c -> c.id().equals("album/th06")));
            wins.put(theme.id() + "/hard", result(theme.id(), true, 1));
        }
        var book = BossSongbook.from(wins, Map.of());
        assertEquals("album/th06", book.choices().getLast().id());
        assertFalse(book.choices().getLast().playable());
    }

    @Test void creditsDecodeUtf8AndPreserveAuthorRoles() {
        var data = ByteBuffer.allocate(160).order(ByteOrder.LITTLE_ENDIAN);
        data.putShort((short) 100).putShort((short) 0);
        for (var field : List.of("测试", "編曲者甲", "原作者乙", "")) {
            byte[] value = field.getBytes(StandardCharsets.UTF_8);
            data.putInt(value.length).put(value);
        }
        data.putShort((short) 1000);
        var song = NBSDecoder.parse(new ByteArrayInputStream(data.array()));
        assertNotNull(song);
        assertEquals("編曲者甲", song.getAuthor());
        assertEquals("原作者乙", song.getOriginalAuthor());
        var track = BossThemes.ALL.get("wriggle_nightbug");
        var message = BossMusic.nowPlaying(track, song);
        assertEquals("♫ " + track.title().getString(), message.getString());
        var credit = Component.translatable("dialog.music.boss.credit", "原作者乙", "編曲者甲").withStyle(ChatFormatting.GRAY);
        assertEquals(new HoverEvent.ShowText(credit), message.getStyle().getHoverEvent());
    }

    @Test void midiCreditsSurviveConversionWithoutGuessingFromCopyright(@TempDir Path root) throws Exception {
        var sequence = new Sequence(Sequence.PPQ, 480);
        var info = sequence.createTrack();
        byte[] notice = "© 团体丙".getBytes(StandardCharsets.UTF_8);
        info.add(new MidiEvent(new MetaMessage(0x02, notice, notice.length), 0));
        var track = sequence.createTrack();
        track.add(new MidiEvent(new ShortMessage(ShortMessage.NOTE_ON, 0, 60, 96), 0));
        track.add(new MidiEvent(new ShortMessage(ShortMessage.NOTE_OFF, 0, 60, 0), 120));
        Path midi = root.resolve("probe.mid");
        Path nbs = root.resolve("probe.nbs");
        MidiSystem.write(sequence, 1, midi.toFile());
        Midi2Nbs.midi2nbs(midi, nbs, new Midi2Nbs.Options());
        var unsigned = NBSDecoder.parse(nbs.toFile());
        assertTrue(BossMusicLibrary.playable(unsigned));
        assertEquals("", unsigned.getAuthor());
        assertEquals("", unsigned.getOriginalAuthor());
        assertEquals("© 团体丙", unsigned.getDescription());
        assertEquals(Component.translatable("dialog.music.boss.original", "ZUN").withStyle(ChatFormatting.GRAY),
                BossMusic.credit(unsigned));

        byte[] credits = "編曲：甲\nComposer: 乙\nArranger: 甲".getBytes(StandardCharsets.UTF_8);
        info.add(new MidiEvent(new MetaMessage(0x01, credits, credits.length), 0));
        MidiSystem.write(sequence, 1, midi.toFile());
        Midi2Nbs.midi2nbs(midi, nbs, new Midi2Nbs.Options());
        var signed = NBSDecoder.parse(nbs.toFile());
        assertEquals("甲", signed.getAuthor());
        assertEquals("乙", signed.getOriginalAuthor());
        assertEquals("© 团体丙", signed.getDescription());
    }

    @Test void missingAndTruncatedFilesAreSilent(@TempDir Path root) throws IOException {
        var library = new BossMusicLibrary(root, null);
        var theme = BossThemes.ALL.get("rumia");
        // Clean install without any local file: the jar-bundled default keeps the fight
        // audible (layered lookup added when tracks shipped inside the mod).
        assertNotNull(library.song(theme));
        assertTrue(BossMusicLibrary.playable(library.song(theme)));
        Path file = Files.createDirectories(root.resolve("boss")).resolve("rumia.nbs");
        Files.write(file, new byte[]{1, 0, 1, 0, -1, -1, -1, 127});
        // A corrupted local copy overrides the bundle; report it instead of masking.
        assertNull(library.song(theme));
        assertFalse(library.available(theme));
        Files.write(file, new byte[]{0, 0});
        assertNull(library.song(theme));
    }

    @EnabledIfSystemProperty(named = "rd.test.localNota", matches = ".+")
    @Test void localDevelopmentTracksDecodeWhenSupplied(@TempDir Path root) {
        String directory = System.getProperty("rd.test.localNota");
        var library = new BossMusicLibrary(root, Path.of(directory));
        var tracks = BossThemes.ALL.values().stream().filter(t -> t.legacyFile() != null).toList();
        assertEquals(7, tracks.size());
        for (var track : tracks) {
            var song = library.song(track);
            assertNotNull(song, track.id());
            assertSame(song, library.song(track));
            assertTrue(song.getLength() / song.getSpeed() > 45, track.id());
        }
    }
}

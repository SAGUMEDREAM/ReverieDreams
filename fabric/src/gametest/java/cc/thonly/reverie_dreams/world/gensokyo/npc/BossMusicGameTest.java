package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.api.nota.NotaAPI;
import cc.thonly.reverie_dreams.block.entity.MusicBlockEntity;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.server.CustomClickActionRegistry;
import cc.thonly.reverie_dreams.server.dialog.music.MusicSelectionDialog;
import cc.thonly.reverie_dreams.server.nota.player.RadioSongPlayer;
import cc.thonly.reverie_dreams.util.nbs.NotaUtils;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class BossMusicGameTest {
    @GameTest
    public void audienceAndUpgradedBlock(GameTestHelper test) throws IOException {
        // A single diagnostic harp hit. Never overwrite a server's music.
        var file = Files.createDirectories(NotaUtils.PATH.resolve("boss")).resolve("rumia.nbs");
        var data = ByteBuffer.allocate(128).order(ByteOrder.LITTLE_ENDIAN);
        data.putShort((short) 100).putShort((short) 1);
        data.position(20);
        data.putShort((short) 1000);
        data.position(49);
        data.putShort((short) 1).putShort((short) 1).put((byte) 0).put((byte) 45);
        data.putShort((short) 0).putShort((short) 0).putInt(0).put((byte) 100).put((byte) 0);
        Files.write(file, Arrays.copyOf(data.array(), data.position()), StandardOpenOption.CREATE_NEW);
        try {
            var a = ChallengeCombatGameTest.connectClient(test, new GameProfile(UUID.randomUUID(), "BgmFirst"), 0);
            var b = ChallengeCombatGameTest.connectClient(test, new GameProfile(UUID.randomUUID(), "BgmSecond"), 1);
            var observer = ChallengeCombatGameTest.connectClient(test, new GameProfile(UUID.randomUUID(), "BgmOutside"), 2);
            var session = UUID.randomUUID();
            var other = UUID.randomUUID();
            cue(a.player(), session, BossBattleEvents.Stage.OPEN);
            cue(b.player(), session, BossBattleEvents.Stage.OPEN);
            cue(a.player(), session, BossBattleEvents.Stage.SPELL);
            var radio = (RadioSongPlayer) NotaAPI.getSongPlayersByPlayer(a.player()).getFirst();
            test.assertTrue(radio.isPlaying() && radio.getVolume() == 18 && radio.getPlayerUUIDs().size() == 2
                    && NotaAPI.getSongPlayersByPlayer(b.player()).getFirst() == radio, "shared radio");
            radio.playTick(a.player(), 0);
            test.assertTrue(notes(a) == 1 && notes(b) == 0 && notes(observer) == 0, "private battle note");
            cue(a.player(), other, BossBattleEvents.Stage.OPEN);
            cue(a.player(), session, BossBattleEvents.Stage.CLOSE);
            test.assertTrue(radio.hasPlayer(b.player()) && !radio.hasPlayer(a.player())
                    && NotaAPI.isReceivingSong(a.player()), "old close cannot stop new fight");
            cue(b.player(), session, BossBattleEvents.Stage.CLOSE);
            cue(a.player(), other, BossBattleEvents.Stage.CLOSE);
            test.assertTrue(!radio.isPlaying() && !NotaAPI.isReceivingSong(a.player())
                    && !NotaAPI.isReceivingSong(b.player()), "last player stops radio");
            checkBox(test, a.player(), observer.player());
        } finally {
            Files.delete(file);
        }
        test.succeed();
    }

    private static void checkBox(GameTestHelper test, ServerPlayer winner, ServerPlayer observer) {
        var level = winner.level();
        var pos = winner.blockPosition().north(2);
        level.setBlockAndUpdate(pos, RDBlocks.MUSIC_BLOCK.value().defaultBlockState());
        var box = (MusicBlockEntity) level.getBlockEntity(pos);
        var result = new ResidentChallengeResult(UUID.randomUUID(), ReverieDreams.id("boss/rumia"), "normal",
                ResidentChallengeResult.Outcome.WIN, Map.of(ReverieDreams.id("eligible"), 1d,
                ReverieDreams.id("phases_started"), 1d, ReverieDreams.id("hits"), 0d));
        BossCollection.record(level.getServer(), winner.getUUID(), result);
        test.assertTrue(MusicSelectionDialog.selectBlock(winner, pos, "boss/rumia") == 0, "requires pedestal");
        level.setBlockAndUpdate(pos.below(), Blocks.AMETHYST_BLOCK.defaultBlockState());
        var tag = new CompoundTag();
        tag.putString("kind", "block");
        tag.putLong("pos", pos.asLong());
        tag.putBoolean("songbook", true);
        MusicSelectionDialog.handlePage(winner, new ServerboundCustomClickActionPacket(
                CustomClickActionRegistry.MUSIC_PAGE_KEY, Optional.of(tag)));
        test.assertTrue(MusicSelectionDialog.selectBlock(observer, pos, "boss/rumia") == 0
                && MusicSelectionDialog.selectBlock(winner, pos, "boss/album/th06") == 0
                && MusicSelectionDialog.selectBlock(winner, pos, "boss/../rumia.nbs") == 0, "reject unearned selections");
        test.assertTrue(MusicSelectionDialog.selectBlock(winner, pos, "boss/rumia") == 1
                && box.getSelfPlayer() == null && box.getPlayCooldown() == 0, "save without redstone");
        var saved = box.saveWithoutMetadata(level.registryAccess());
        box.setSelect("");
        box.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        test.assertTrue(box.playingBossTrack() && box.getSelect().equals("rumia"), "restore selected song");
        level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        MusicBlockEntity.tick(level, pos, level.getBlockState(pos), box);
        var speaker = box.getSelfPlayer();
        test.assertTrue(speaker != null && speaker.isPlaying() && speaker.hasPlayer(observer), "nearby player can listen");
        MusicSelectionDialog.previousBossTrack(observer, pos);
        test.assertTrue(box.getSelfPlayer() == speaker, "quick switch requires a win");
        level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState());
        test.assertTrue(!speaker.isPlaying() && box.playingBossTrack(), "keep selection while off");
        level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        test.assertTrue(box.getSelfPlayer() != null, "redstone restarts");
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        MusicBlockEntity.tick(level, pos, level.getBlockState(pos), box);
        test.assertTrue(box.getSelfPlayer() == null && !box.playingBossTrack(), "removing pedestal stops playback");
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    private static long notes(ChallengeCombatGameTest.Client client) {
        return client.channel().outboundMessages().stream().filter(packet ->
                packet instanceof ClientboundSoundPacket sound && sound.getSource() == SoundSource.RECORDS).count();
    }

    private static void cue(ServerPlayer player, UUID session, BossBattleEvents.Stage stage) {
        BossBattleEvents.fire(new BossBattleEvents.Cue(session, player, ReverieDreams.id("boss/rumia"),
                "normal", stage, 1, 2, null, 100));
    }
}

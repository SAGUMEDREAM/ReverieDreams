package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentChallengeResult.Recording;

public final class ChallengeRecoveryGameTest {
    public static final Set<Path> FAIL_ONCE = new HashSet<>();
    private static final String PAGE = "kawasiro_nitori/hard";

    @GameTest
    public void fieldWriteFailureKeepsPreviousStars(GameTestHelper test) throws IOException {
        var server = test.getLevel().getServer();
        var id = UUID.randomUUID();
        var challenge = BossRoster.entries().get("reimu").trial().challenge();
        var first = new ResidentChallengeResult(UUID.randomUUID(), challenge, "normal", ResidentChallengeResult.Outcome.WIN,
                Map.of(ReverieDreams.id("eligible"), 1.0, ReverieDreams.id("phases_started"), 2.0, ReverieDreams.id("hits"), 1.0));
        var clean = new ResidentChallengeResult(UUID.randomUUID(), challenge, "normal", ResidentChallengeResult.Outcome.WIN,
                Map.of(ReverieDreams.id("eligible"), 1.0, ReverieDreams.id("phases_started"), 2.0));
        test.assertTrue(BossCollection.record(server, id, first) == Recording.SAVED, "first field clear");
        FAIL_ONCE.add(ResidentFiles.fieldJournal(server, id));
        test.assertTrue(BossCollection.record(server, id, clean) == Recording.RETRY
                && BossCollection.read(server, id).stars() == 2, "atomic failure preserves prior book");
        test.assertTrue(BossCollection.record(server, id, clean) == Recording.SAVED
                && BossCollection.record(server, id, clean) == Recording.ALREADY_HANDLED, "replay is idempotent");
        var book = BossCollection.read(server, id);
        test.assertTrue(book.stars() == 3 && book.recent().size() == 2, "one new star and one record");
        test.succeed();
    }

    @GameTest(padding = 12)
    public void savedInventorySurvivesLostAcknowledgement(GameTestHelper test) throws IOException {
        var server = test.getLevel().getServer();
        var profile = new GameProfile(UUID.randomUUID(), "PrizeRetry");
        var id = profile.id();
        var challenge = BossRoster.entries().get("kawasiro_nitori").trial().challenge();
        var result = new ResidentChallengeResult(UUID.randomUUID(), challenge, "hard", ResidentChallengeResult.Outcome.WIN,
                Map.of(ReverieDreams.id("eligible"), 1.0, ReverieDreams.id("phases_started"), 2.0,
                        ReverieDreams.id("capture_point"), 1.0));
        test.assertTrue(BossJournal.record(server, id, result) == Recording.RETRY, "offline award queued");
        var player = ChallengeCombatGameTest.connect(test, profile, 0);
        try {
            var slots = player.getInventory().getNonEquipmentItems();
            slots.replaceAll(ignored -> new ItemStack(Items.STONE, 64));
            test.assertTrue(BossJournal.record(server, id, result) == Recording.RETRY && points(player) == 0,
                    "full inventory defers the entire reward");
            slots.set(0, ItemStack.EMPTY);
            FAIL_ONCE.add(ResidentFiles.bossJournal(server, id));
            test.assertTrue(BossJournal.record(server, id, result) == Recording.RETRY && points(player) == 4
                    && BossJournal.read(server, id).get(PAGE).pendingPoints() == 4, "inventory saved before ledger acknowledgement");
        } finally {
            server.getPlayerList().remove(player);
        }
        var rejoined = ChallengeCombatGameTest.connect(test, profile, 0);
        try {
            test.assertTrue(points(rejoined) == 4 && BossJournal.record(server, id, result) == Recording.SAVED
                    && points(rejoined) == 4 && BossJournal.read(server, id).get(PAGE).pendingPoints() == 0,
                    "persisted receipt prevents duplicate delivery after reconnect");
            test.succeed();
        } finally {
            server.getPlayerList().remove(rejoined);
        }
    }

    @GameTest(padding = 12, maxTicks = 850)
    public void returnBeforeJournalRetry(GameTestHelper test) throws IOException {
        startDuelWithFailedWrite(test, false);
    }

    void challengeSurvivesServerProcessRestart(GameTestHelper test, RestartPhase phase) throws IOException {
        if (phase == RestartPhase.PREPARE) {
            startDuelWithFailedWrite(test, true);
            return;
        }
        var server = test.getLevel().getServer();
        var marker = server.getWorldPath(LevelResource.ROOT).resolve("challenge-restart-player.json");
        var id = ResidentFiles.read(marker, UUIDUtil.STRING_CODEC).orElseThrow();
        test.runAfterDelay(30, () -> {
            try {
                var page = BossJournal.read(server, id).get(PAGE);
                test.assertTrue(page != null && page.wins() == 1 && page.pendingPoints() == 4, "offline first win and capture reserved");
                var player = ChallengeCombatGameTest.connect(test, new GameProfile(id, "BossRetry"), 0);
                test.assertTrue(points(player) == 0 && !ResidentPrototype.get(server).arena().busy(player),
                        "no early grant or return on rejoin");
                verifyAfterRetry(test, player);
            } catch (IOException error) {
                throw new IllegalStateException(error);
            }
        });
    }

    private void startDuelWithFailedWrite(GameTestHelper test, boolean restart) {
        var server = test.getLevel().getServer();
        var runtime = ResidentPrototype.get(server);
        var arena = runtime.arena();
        var player = ChallengeCombatGameTest.connect(test, "BossRetry", 0);
        var id = player.getUUID();
        var path = ResidentFiles.bossJournal(server, id);
        player.setItemInHand(InteractionHand.MAIN_HAND, RDItems.TRUMPET_GUN.createStack());
        player.getInventory().add(new ItemStack(RDItems.POWER.asItem(), 32));
        test.assertTrue(arena.startDuel(player, BossRoster.entries().get("kawasiro_nitori"),
                BossPlan.Difficulty.HARD, Optional.empty()), "start recovery duel");
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        FAIL_ONCE.add(path);
        test.runAfterDelay(5, () -> {
            var target = BossArenaGameTest.lock(test, arena, player);
            for (int delay : new int[]{6, 32}) {
                test.runAfterDelay(delay, () -> test.assertTrue(target.hurtServer(player.level(),
                        player.damageSources().playerAttack(player), 1000) && target.broken(), "clear bar"));
            }
        });
        test.runAfterDelay(48, () -> {
            try {
                test.assertTrue(!FAIL_ONCE.contains(path) && BossJournal.read(server, id).isEmpty(), "failed journal not acknowledged");
                test.assertTrue(player.level() == test.getLevel() && !arena.busy(player) && points(player) == 0,
                        "return completes independently of settlement");
                var receipts = runtime.questProfile(player).journal().receipts();
                test.assertTrue(receipts.size() == 1 && arena.ownsReceipt(receipts.iterator().next()), "session retained");
                if (restart) {
                    var marker = server.getWorldPath(LevelResource.ROOT).resolve("challenge-restart-player.json");
                    ResidentFiles.write(marker, UUIDUtil.STRING_CODEC, id);
                    server.getPlayerList().remove(player);
                    test.succeed();
                } else {
                    verifyAfterRetry(test, player);
                }
            } catch (IOException error) {
                throw new IllegalStateException(error);
            }
        });
    }

    private static int points(ServerPlayer player) {
        return player.getInventory().countItem(RDItems.POINT.asItem());
    }

    private static void verifyAfterRetry(GameTestHelper test, ServerPlayer player) {
        var server = test.getLevel().getServer();
        var id = player.getUUID();
        test.runAfterDelay(650, () -> {
            try {
                var history = ChallengeHistory.read(server, id);
                var page = BossJournal.read(server, id).get(PAGE);
                test.assertTrue(page != null && page.wins() == 1 && page.pendingPoints() == 0 && history.size() == 1,
                        "one recorded win after recovery");
                var result = history.getFirst();
                test.assertTrue(result.session().equals(page.session()) && points(player) == 4, "one first clear plus capture");
                test.assertTrue(!ResidentPrototype.get(server).arena().ownsReceipt(result.session())
                        && !ResidentPrototype.get(server).questProfile(player).journal().receipts().contains(result.session()),
                        "only completed session is acknowledged");
                test.assertTrue(BossJournal.record(server, id, result) == Recording.ALREADY_HANDLED
                        && points(player) == 4, "same session grants nothing on replay");
                test.succeed();
            } catch (IOException error) {
                throw new IllegalStateException(error);
            } finally {
                server.getPlayerList().remove(player);
            }
        });
    }
}

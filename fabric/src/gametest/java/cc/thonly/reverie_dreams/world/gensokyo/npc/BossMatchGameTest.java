package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombatRules;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.item.prop.BombItem;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

public final class BossMatchGameTest {
    private static int execute(ServerPlayer player, String args) {
        try {
            return player.level().getServer().getCommands().getDispatcher().execute(
                    "touhou challenge " + args, player.createCommandSourceStack());
        } catch (CommandSyntaxException ex) {
            throw new IllegalStateException("Cannot execute challenge " + args, ex);
        }
    }

    @GameTest(padding = 16)
    public void publicCommandRejectsBadPairAndCompletesArguments(GameTestHelper test) {
        var player = ChallengeCombatGameTest.connect(test, "MatchArgs", 0);
        var arena = ResidentPrototype.get(test.getLevel().getServer()).arena();
        int initial = arena.occupied();
        test.assertTrue(!BossMenu.canManage(player) && execute(player, "versus") == 1, "public help");
        test.assertTrue(execute(player, "versus default reimu reimu") == 0, "duplicate");
        test.assertTrue(execute(player, "versus default unknown reimu") == 0, "unknown left");
        test.assertTrue(execute(player, "versus default reimu unknown") == 0, "unknown right");
        test.assertTrue(execute(player, "versus absent:stage reimu marisa") == 0, "unknown map");
        test.assertTrue(!arena.busy(player) && arena.occupied() == initial, "no allocation on rejection");
        test.assertTrue(suggest(player, "").containsAll(List.of("youmu", "default")), "stage choices");
        test.assertTrue(suggest(player, "default ").containsAll(BossRoster.entries().keySet()), "all first choices");
        var second = suggest(player, "youmu reimu ");
        test.assertTrue(!second.contains("reimu") && second.size() == BossRoster.entries().size() - 1,
                "exclude the first character");
        test.succeed();
    }

    private static List<String> suggest(ServerPlayer player, String args) {
        var dispatcher = player.level().getServer().getCommands().getDispatcher();
        var parsed = dispatcher.parse("touhou challenge versus " + args, player.createCommandSourceStack());
        return dispatcher.getCompletionSuggestions(parsed).join().getList().stream().map(s -> s.getText()).toList();
    }

    @GameTest(padding = 16, maxTicks = 12000)
    public void realShotsDecideMatchAndReturnSpectator(GameTestHelper test) {
        // Other fixtures exercise exact lease counts. Wait until the initial eight-slot batch has cleared.
        test.runAfterDelay(350, () -> waitForArena(test, () -> begin(test)));
    }

    private static void waitForArena(GameTestHelper test, Runnable action) {
        var arena = ResidentPrototype.get(test.getLevel().getServer()).arena();
        if (arena.occupied() == 0) action.run();
        else test.runAfterDelay(10, () -> waitForArena(test, action));
    }

    private static void begin(GameTestHelper test) {
        var client = ChallengeCombatGameTest.connectClient(test, new GameProfile(UUID.randomUUID(), "MatchViewer"), 0);
        var player = client.player();
        var arena = ResidentPrototype.get(test.getLevel().getServer()).arena();
        test.assertTrue(execute(player, "versus default reimu marisa") == 1, "watch match");
        var stage = player.level();
        var box = player.getBoundingBox().inflate(20);
        test.assertTrue(execute(player, "versus default youmu sakuya") == 0, "cannot start a second match");
        test.assertTrue(arena.duelScore(player) == null, "no duel score");
        player.hasChangedDimension();
        test.runAfterDelay(75, () -> {
            // Entity section tracking can start after addFreshEntity on a newly ticketed platform.
            var fighters = stage.getEntitiesOfClass(ArenaOpponent.class, box, ArenaOpponent::inMatch);
            test.assertTrue(fighters.size() == 2, "expected two actors, found " + fighters.size() + " near " + player.blockPosition());
            test.assertTrue(fighters.stream().anyMatch(a -> a.skin() == BossRoster.require("reimu").skin(0)), "Reimu skin");
            test.assertTrue(fighters.stream().anyMatch(a -> a.skin() == BossRoster.require("marisa").skin(0)), "Marisa skin");
            test.assertTrue(fighters.getFirst().fights(fighters.getLast()) && fighters.getLast().fights(fighters.getFirst()),
                    "mutual pairing");
            test.assertTrue(fighters.stream().allMatch(ArenaOpponent::isInvulnerable)
                    && stage.getEntitiesOfClass(DanmakuEntity.class, box).isEmpty(), "wait for load");
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            test.runAfterDelay(65, () -> {
                for (var actor : fighters) {
                    test.assertTrue(!actor.isInvulnerable() && !actor.hurtServer(stage, player.damageSources().playerAttack(player), 500),
                            "spectator cannot hurt either fighter");
                    test.assertTrue(ArenaCombatRules.INSTANCE.target(player, actor) == DanmakuCombatRules.Target.DENY,
                            "cannot lock");
                    test.assertTrue(!player.hurtServer(stage, actor.damageSources().mobAttack(actor), 8), "spectator protected");
                }
                follow(test, client, stage, box, fighters, 0, 0);
            });
        });
    }

    private static void follow(GameTestHelper test, ChallengeCombatGameTest.Client client, ServerLevel stage,
                               AABB box, List<ArenaOpponent> fighters, int ticks, int shooters) {
        var p = client.player();
        if (p.level() == stage) {
            test.assertTrue(ticks < BossMatch.SECONDS * 20 + 60, "bounded match duration");
            int seen = shooters;
            for (var bullet : stage.getEntitiesOfClass(DanmakuEntity.class, box)) {
                test.assertTrue(!BombItem.hostile(p, bullet), "no bomb or graze rewards");
                if (bullet.getOwner() == fighters.getFirst()) seen |= 1;
                if (bullet.getOwner() == fighters.getLast()) seen |= 2;
            }
            int mask = seen;
            test.runAfterDelay(3, () -> follow(test, client, stage, box, fighters, ticks + 3, mask));
            return;
        }
        test.assertTrue(p.level() == test.getLevel() && p.getHealth() == p.getMaxHealth(), "safe automatic return");
        var trace = " t=" + ticks + " shooters=" + shooters + " fighters=" + fighters.stream()
                .map(a -> a.getName().getString() + " hits=" + a.damagingHits() + " hp=" + a.barHealth()
                        + " age=" + a.tickCount + " pos=" + a.position()).toList();
        test.assertTrue(shooters == 3, "missing volleys" + trace);
        for (var actor : fighters) test.assertTrue(actor.damagingHits() > 0, "missing hits" + trace);
        test.assertTrue(fighters.stream().allMatch(ArenaOpponent::isRemoved)
                && stage.getEntitiesOfClass(DanmakuEntity.class, box).isEmpty(), "clean arena");
        client.channel().flushOutbound();
        var packets = client.channel().outboundMessages();
        test.assertTrue(packets.stream().filter(ClientboundBossEventPacket.class::isInstance).count() >= 4, "health displays");
        test.assertTrue(packets.stream().anyMatch(packet -> packet instanceof ClientboundSystemChatPacket chat
                && (chat.content().getString().contains("获胜") || chat.content().getString().contains("平局"))), "verdict");
        noRewards(test, p);
        test.succeed();
    }

    @GameTest(padding = 16, maxTicks = 12000)
    public void borrowThirdCharactersGardenAndLeave(GameTestHelper test) {
        test.runAfterDelay(360, () -> waitForArena(test, () -> {
            var p = ChallengeCombatGameTest.connect(test, "MatchGarden", 0);
            test.assertTrue(execute(p, "versus youmu marisa sakuya") == 1, "select garden as a non-operator");
            var site = BossRoster.require("youmu").site();
            BossArenaGameTest.loadReservedField(test, BossRoster.require("youmu"));
            awaitGarden(test, p, site);
        }));
    }

    private static void awaitGarden(GameTestHelper test, ServerPlayer p, BossSite site) {
        var arena = ResidentPrototype.get(test.getLevel().getServer()).arena();
        if (!ArenaProtection.isField(p.level())) {
            test.assertTrue(arena.busy(p), "pending or admitted");
            test.runAfterDelay(2, () -> awaitGarden(test, p, site));
            return;
        }
        test.assertTrue(p.blockPosition().closerThan(site.resolve(p.level()), site.radius()), "correct garden");
        p.hasChangedDimension();
        p.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        var stage = p.level();
        var box = p.getBoundingBox().inflate(30);
        test.runAfterDelay(125, () -> {
            var fighters = stage.getEntitiesOfClass(ArenaOpponent.class, box, a -> a.inMatch() && !a.decoy());
            test.assertTrue(fighters.size() == 2 && fighters.stream().noneMatch(a -> a.skin() == BossRoster.require("youmu").skin(0)),
                    "stage independent of match cast");
            test.assertTrue(execute(p, "leave") == 1 && p.level() == test.getLevel() && !arena.busy(p), "leave during art");
            test.assertTrue(stage.getEntitiesOfClass(ArenaOpponent.class, box).isEmpty()
                    && stage.getEntitiesOfClass(DanmakuEntity.class, box).isEmpty(), "remove both sides and props");
            noRewards(test, p);
            test.succeed();
        });
    }

    private static void noRewards(GameTestHelper test, ServerPlayer player) {
        var server = test.getLevel().getServer();
        try {
            test.assertTrue(ChallengeHistory.read(server, player.getUUID()).isEmpty()
                    && BossCollection.read(server, player.getUUID()).recent().isEmpty()
                    && BossJournal.read(server, player.getUUID()).isEmpty(), "no player battle result");
        } catch (IOException ex) {
            throw new IllegalStateException("Reading spectator history for " + player.getUUID(), ex);
        }
    }
}

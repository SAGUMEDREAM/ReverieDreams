package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.item.weapon.LunarBulletDamageSource;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.RDDamageTypes;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpells;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

public final class ChallengeCombatGameTest {
    @GameTest
    public void ownerTagsAndReverseLookupsPreserveDifficulty(GameTestHelper test) {
        var registry = BuiltInRegistryProviders.DANMAKU_PATTERN;
        for (var spell : TouhouSpells.catalog()) {
            if (spell.patternFactory() == null) continue;
            var id = spell.id();
            var value = registry.findValue(id).orElseThrow();
            var owner = spell.characterKey();
            var tag = registry.createTagKey(ReverieDreams.id(owner.substring(owner.lastIndexOf('.') + 1)));
            test.assertTrue(id.equals(registry.getKey(value)), "reverse lookup " + id);
            test.assertTrue(id.equals(registry.getResourceKey(value).orElseThrow().identifier()), "key " + id);
            test.assertTrue(registry.byId(registry.getId(value)) == value, "raw ID " + id);
            test.assertTrue(registry.get(id).orElseThrow().is(tag), "owner " + tag + " for " + id);
        }
        test.succeed();
    }

    @GameTest(padding = 10)
    public void projectileCooldownAndRejectedCallbacks(GameTestHelper test) {
        var level = test.getLevel();
        var player = connect(test, "TrialHits", 0);
        var first = bullet(level, player);
        float lost = first.applyDamage(player, null);
        test.assertTrue(lost == 4 && player.getHealth() == 16 && player.invulnerableTime == 20, "ordinary bullet damage");
        var second = bullet(level, player);
        second.setHitCallback((self, victim, damage) -> test.fail("callback on blocked damage"));
        second.onHitEntity(new EntityHitResult(player));
        var trajectory = bullet(level, player);
        trajectory.setPlayerTrajectoryFlight(null);
        trajectory.onHitEntity(new EntityHitResult(player));
        test.assertTrue(player.getHealth() == 16 && player.invulnerableTime == 20, "shared cooldown");
        var firearm = new LunarBulletDamageSource(level.registryAccess(), RDDamageTypes.DANMAKU_GENERIC, null);
        player.hurtServer(level, firearm, 2);
        player.hurtServer(level, firearm, 2);
        test.assertTrue(player.getHealth() == 12 && player.invulnerableTime == 20, "explicit lunar multi-hit");
        player.invulnerableTime = 0;
        player.getAttribute(Attributes.ARMOR).setBaseValue(20);
        player.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(8);
        test.assertTrue(Math.abs(first.applyDamage(player, null) - .96F) < .001, "post armor callback amount");
        player.invulnerableTime = 0;
        player.hurtServer(level, RDDamageTypes.create(level.registryAccess(), RDDamageTypes.DANMAKU_REAL), 4);
        test.assertTrue(Math.abs(player.getHealth() - 7.04F) < .001, "real bypasses armor");
        test.succeed();
    }

    @GameTest(padding = 10, maxTicks = 80)
    public void blockingAndResistancePrecedeDefeat(GameTestHelper test) {
        var level = test.getLevel();
        var player = connect(test, "TrialGuard", 0);
        var server = level.getServer();
        var arena = server.getLevel(RDBuiltinLevels.NPC_PROTOTYPE_ARENA);
        var pool = ResidentPrototype.get(server).arena();
        test.assertTrue(pool.start(player, ResidentDefinition.prototype().trial().orElseThrow()), "guard trial");
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.invulnerableTime = 0;
        player.setItemInHand(InteractionHand.MAIN_HAND, Items.SHIELD.getDefaultInstance());
        player.startUsingItem(InteractionHand.MAIN_HAND);
        // EmbeddedChannel is not ticked by the server's network listener. Advance vanilla use time explicitly.
        var shield = player.getMainHandItem().get(DataComponents.BLOCKS_ATTACKS);
        for (int i = 0; i < shield.blockDelayTicks(); i++) player.doTick();
        player.setHealth(3);
        var shot = bullet(arena, player);
        player.setYHeadRot(0);
        shot.setPos(player.position().add(0, 0, 2));
        test.assertTrue(player.getItemBlockingWith() != null, "raised shield");
        test.assertTrue(shot.applyDamage(player, null) == 0 && player.getHealth() == 3, "full shield block");
        player.stopUsingItem();
        player.invulnerableTime = 0;
        player.addEffect(new MobEffectInstance(
                MobEffects.RESISTANCE, 100, 1));
        test.assertTrue(Math.abs(shot.applyDamage(player, null) - 2.4F) < .001, "resistance II");
        test.assertTrue(Math.abs(player.getHealth() - .6F) < .001, "survives resisted hit");
        test.assertTrue(pool.leave(player), "guard returns");
        try {
            var result = ChallengeHistory.read(server, player.getUUID()).getFirst();
            test.assertTrue(result.outcome() == ResidentChallengeResult.Outcome.EXIT
                    && metric(result, "damage_taken_hits") == 1, "shield block is not a hit");
        } catch (IOException failure) {
            throw new IllegalStateException(failure);
        }
        test.succeed();
    }

    @GameTest(padding = 12, maxTicks = 100)
    public void mitigationDeathProtectionAndPrivateReceipts(GameTestHelper test) {
        var world = test.getLevel();
        var server = world.getServer();
        var arena = server.getLevel(RDBuiltinLevels.NPC_PROTOTYPE_ARENA);
        var pool = ResidentPrototype.get(server).arena();
        var practice = ResidentDefinition.prototype().trial().orElseThrow();
        var trial = new ResidentDefinition.Trial(practice.pattern(), 120, ReverieDreams.id("damage_test"), "normal", true, Optional.empty(), 80);
        var low = connect(test, "TrialLow", 0);
        var fighter = connect(test, "TrialStrike", 2);
        var rescued = connect(test, "TrialTotem", 4);
        for (var player : new ServerPlayer[]{low, fighter, rescued}) {
            test.assertTrue(pool.start(player, player == fighter ? trial : practice) && player.level() == arena, "enter trial");
            player.hasChangedDimension();
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            player.invulnerableTime = 0;
        }
        var source = RDDamageTypes.create(arena.registryAccess(), RDDamageTypes.DANMAKU_GENERIC);
        low.getAttribute(Attributes.ARMOR).setBaseValue(20);
        low.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(8);
        low.setHealth(3);
        low.hurtServer(arena, source, 4);
        test.assertTrue(Math.abs(low.getHealth() - 2.04F) < .001, "mitigated 4 must not defeat 3 HP");
        fighter.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(4);
        fighter.setAbsorptionAmount(4);
        fighter.hurtServer(arena, source, 3);
        test.assertTrue(fighter.getHealth() == 20 && fighter.getAbsorptionAmount() == 1, "absorption only");
        rescued.setItemInHand(InteractionHand.OFF_HAND, Items.TOTEM_OF_UNDYING.getDefaultInstance());
        rescued.setHealth(2);
        test.assertTrue(bullet(arena, rescued).applyDamage(rescued, null) == 2, "totem must not hide the impact");
        test.assertTrue(rescued.isAlive() && rescued.getOffhandItem().isEmpty(), "totem before trial defeat");
        test.runAfterDelay(4, () -> {
            test.assertTrue(low.level() == arena && rescued.level() == arena, "both survivors remain");
            var targets = arena.getEntitiesOfClass(ArenaOpponent.class, new AABB(fighter.blockPosition()).inflate(10));
            test.assertTrue(targets.size() == 1, "one target");
            var target = targets.getFirst();
            float hp = target.getHealth();
            test.assertTrue(hp == 80, "per-challenge target health");
            target.hurtServer(arena, arena.damageSources().playerAttack(low), 6);
            test.assertTrue(target.getHealth() == hp, "cross-cell damage denied");
            var shot = bullet(arena, fighter);
            shot.setPos(target.position());
            test.assertTrue(shot.applyDamage(target, fighter) == 4 && target.getHealth() == hp - 4, "damageable target");
            target.invulnerableTime = 0;
            target.hurtServer(arena, arena.damageSources().playerAttack(fighter), 6);
            var pellet = new LunarBulletDamageSource(arena.registryAccess(), RDDamageTypes.DANMAKU_GENERIC, fighter);
            target.hurtServer(arena, pellet, 2);
            target.hurtServer(arena, pellet, 2);
            test.assertTrue(target.getHealth() == hp - 14, "melee and two pellets");
            test.assertTrue(pool.showStats(fighter, 0), "live metrics");
            low.invulnerableTime = 0;
            low.hurtServer(arena, source, 100);
            test.assertTrue(low.isAlive() && low.getHealth() == 1, "loss without player death");
            test.assertTrue(pool.leave(low), "same-tick leave");
            test.assertTrue(pool.leave(fighter) && pool.leave(rescued), "return players");
            try {
                var losses = ChallengeHistory.read(server, low.getUUID());
                var strikes = ChallengeHistory.read(server, fighter.getUUID());
                var saves = ChallengeHistory.read(server, rescued.getUUID());
                test.assertTrue(losses.size() == 1 && losses.getFirst().outcome() == ResidentChallengeResult.Outcome.LOSS,
                        "loss wins over exit");
                test.assertTrue(Math.abs(metric(losses.getFirst(), "damage_taken") - 3) < .001, "overkill clamped");
                test.assertTrue(strikes.size() == 1 && metric(strikes.getFirst(), "damage_dealt") == 14
                        && metric(strikes.getFirst(), "damage_dealt/bullet") == 4
                        && metric(strikes.getFirst(), "damage_dealt/melee") == 6
                        && metric(strikes.getFirst(), "damage_dealt/lunar") == 4
                        && metric(strikes.getFirst(), "damage_taken_absorbed") == 3
                        && metric(strikes.getFirst(), "phase/1/damage_dealt_hits") == 4, "private damage breakdown");
                test.assertTrue(saves.getFirst().outcome() == ResidentChallengeResult.Outcome.EXIT
                        && metric(saves.getFirst(), "damage_taken") == 2, "rescue preserves the round");
                test.assertTrue(pool.showStats(low, 1) && low.level() == world, "persisted summary after return");
            } catch (IOException ex) {
                throw new IllegalStateException(ex);
            }
            test.succeed();
        });
    }

    @GameTest(padding = 12, maxTicks = 100)
    public void autoWinAndLossReturnExactlyOnce(GameTestHelper test) {
        var world = test.getLevel();
        var server = world.getServer();
        var arena = server.getLevel(RDBuiltinLevels.NPC_PROTOTYPE_ARENA);
        var pool = ResidentPrototype.get(server).arena();
        var pattern = ResidentDefinition.prototype().trial().orElseThrow().pattern();
        var weak = new ResidentDefinition.Trial(pattern, 120, ReverieDreams.id("weak"), "normal", true,
                Optional.empty(), 3);
        var strong = new ResidentDefinition.Trial(pattern, 120, ReverieDreams.id("strong"), "hard", true,
                Optional.empty(), 50);
        var a = connect(test, "TrialA", 0);
        var b = connect(test, "TrialB", 2);
        test.assertTrue(pool.start(a, weak) && pool.start(b, strong), "concurrent trials");
        for (var player : new ServerPlayer[]{a, b}) {
            player.setHealth(7);
            player.getFoodData().setFoodLevel(6);
            player.getFoodData().setSaturation(0);
            player.hasChangedDimension();
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            player.invulnerableTime = 0;
        }
        test.runAfterDelay(3, () -> {
            var opponent = arena.getEntitiesOfClass(ArenaOpponent.class, new AABB(a.blockPosition()).inflate(10),
                    entity -> pool.ownsTarget(a, entity)).getFirst();
            test.assertTrue(opponent.getHealth() == 3, "weak target");
            test.assertTrue(bullet(arena, a).applyDamage(opponent, a) == 3, "overkill stops at zero");
            b.hurtServer(arena, RDDamageTypes.create(arena.registryAccess(), RDDamageTypes.DANMAKU_REAL), 100);
            test.assertTrue(b.isAlive() && b.getHealth() == 1, "survives fatal impact");
        });
        test.runAfterDelay(7, () -> {
            test.assertTrue(a.level() == world && b.level() == world, "automatic return");
            for (var player : new ServerPlayer[]{a, b}) {
                test.assertTrue(player.getHealth() == player.getMaxHealth() && player.getFoodData().getFoodLevel() == 20
                        && player.getFoodData().getSaturationLevel() > 0, "restore health and food after combat");
            }
            test.assertTrue(!pool.leave(a) && !pool.leave(b), "no duplicate returns");
            try {
                var wins = ChallengeHistory.read(server, a.getUUID());
                var losses = ChallengeHistory.read(server, b.getUUID());
                test.assertTrue(wins.size() == 1 && wins.getFirst().challenge().equals(weak.challenge())
                        && wins.getFirst().outcome() == ResidentChallengeResult.Outcome.WIN
                        && metric(wins.getFirst(), "health") == 7
                        && metric(wins.getFirst(), "damage_dealt") == 3, "one win");
                test.assertTrue(losses.size() == 1 && losses.getFirst().challenge().equals(strong.challenge())
                        && losses.getFirst().outcome() == ResidentChallengeResult.Outcome.LOSS
                        && metric(losses.getFirst(), "health") == 1
                        && metric(losses.getFirst(), "damage_taken_hits") == 1, "one loss");
            } catch (IOException failure) {
                throw new IllegalStateException(failure);
            }
            test.succeed();
        });
    }

    private static double metric(ResidentChallengeResult result, String path) {
        return result.metrics().get(ReverieDreams.id(path));
    }

    private static DanmakuEntity bullet(ServerLevel level, ServerPlayer player) {
        var bullet = new DanmakuEntity(level);
        bullet.setPos(player.position());
        bullet.setDanmakuProperties(DanmakuProperties.EMPTY.get().withDamage(4));
        return bullet;
    }

    static ServerPlayer connect(GameTestHelper test, String name, int offset) {
        return connect(test, new GameProfile(UUID.randomUUID(), name), offset);
    }

    static ServerPlayer connect(GameTestHelper test, GameProfile profile, int offset) {
        return connectClient(test, profile, offset).player();
    }

    record Client(ServerPlayer player, EmbeddedChannel channel) {}

    static Client connectClient(GameTestHelper test, GameProfile profile, int offset) {
        var level = test.getLevel();
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        var player = new ServerPlayer(level.getServer(), level, profile, cookie.clientInformation());
        level.getServer().getPlayerList().loadPlayerData(new NameAndId(profile))
                .ifPresent(tag -> player.load(TagValueInput.create(
                        ProblemReporter.DISCARDING, level.registryAccess(), tag)));
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        var site = test.absolutePos(new BlockPos(2 + offset, 5, 2));
        for (var block : BlockPos.betweenClosed(site.offset(-2, -1, -2), site.offset(2, -1, 2)))
            level.setBlock(block, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        player.snapTo(Vec3.atBottomCenterOf(site));
        return new Client(player, channel);
    }
}

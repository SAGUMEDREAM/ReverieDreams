package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.fabricmc.fabric.impl.networking.server.ServerNetworkingImpl;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class BossArtGameTest {
    private record Fight(ArenaOpponent actor, BossAttacks attacks, SpellScore score) implements AutoCloseable {
        @Override public void close() {
            attacks.clear();
            actor.discard();
        }
    }

    private static Fight fight(String id, BossPlan.Difficulty difficulty, ServerPlayer p, Vec3 start) {
        var entry = BossRoster.require(id);
        var plan = BossTuning.field(entry, difficulty);
        var actor = new ArenaOpponent(RDEntityTypes.NPC_PROTOTYPE_TARGET.get(), p.level());
        actor.setNoGravity(true);
        actor.setPos(start);
        actor.prepare(p, entry);
        actor.openBar(entry.skin(0), 100);
        var flight = new BossFlight(actor, actor.getBoundingBox().inflate(16), p.position());
        var score = new SpellScore();
        var stats = new ChallengeStats(20, 0, 0, 1);
        stats.startPhase(0, plan.bars().getFirst().ticks(), 100, false);
        var attacks = new BossAttacks(plan, actor, p, flight, 0, entry.newBrain(), score, stats);
        return new Fight(actor, attacks, score);
    }

    @GameTest(padding = 24, maxTicks = 80)
    public void mirrorOnSolidFloorAndEarlyPressure(GameTestHelper test) {
        var player = ChallengeCombatGameTest.connect(test, "ArtFloor", 0);
        player.setInvulnerable(true);
        test.runAfterDelay(24, () -> {
            Vec3 home = player.position().add(0, 0, -6);
            try (Fight f = fight("toramaru_shou", BossPlan.Difficulty.NORMAL, player, home)) {
                var powers = f.attacks.abilities();
                f.actor.setHealth(60);
                for (int t = 0; t < 19; t++) f.attacks.tick(t);
                test.assertTrue(powers.performance() != null, "short bar missed special");
                var art = powers.performance();
                var point = art.nodeAt(0);
                test.assertTrue(point != null && point.y - player.getY() < 1.2, "mirror raised off the ground");
                var actor = player.level().getEntitiesOfClass(ArenaOpponent.class, f.actor.getBoundingBox().inflate(16),
                        add -> add.summonedBy(f.actor)).getFirst();
                test.assertTrue(actor.veiled() && point.distanceToSqr(actor.getBoundingBox().getCenter()) < .0001,
                        "visible decoy or detached weak point");
                test.assertTrue(actor.getY() >= player.getY() - .001 && actor.getY() < player.getY() + .15,
                        "node intersects floor or floats");
            }
            test.succeed();
        });
    }

    @GameTest(padding = 24, maxTicks = 320)
    public void skipEntranceAndReflectFirstMirror(GameTestHelper test) {
        var player = ChallengeCombatGameTest.connect(test, "ArtLotus", 0);
        var pool = ResidentPrototype.get(player.level().getServer()).arena();
        var role = BossRoster.require("toramaru_shou");
        var tier = BossPlan.Difficulty.NORMAL;
        var opener = BossPlan.build(role, tier).bars().getFirst();
        test.assertTrue(pool.startDuel(player, role, tier, Optional.empty()), "mirror duel");
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 310, 4));
        test.runAfterDelay(13, () -> player.setShiftKeyDown(true));
        test.runAfterDelay(19, () -> player.setShiftKeyDown(false));
        // Without the skip the first mirror would not be available until 60 + the opener.
        test.runAfterDelay(30 + Math.max(50, opener.cadence() * 2), () -> {
            var bounds = player.getBoundingBox().inflate(24);
            var boss = player.level().getEntitiesOfClass(ArenaOpponent.class, bounds,
                    actor -> pool.ownsTarget(player, actor)).getFirst();
            var node = player.level().getEntitiesOfClass(ArenaOpponent.class, bounds,
                    actor -> actor.summonedBy(boss)).getFirst();
            var score = pool.duelScore(player);
            int before = score.points(false);
            var source = player.damageSources().playerAttack(player);
            test.assertTrue(node.hurtServer(player.level(), source, 4) && node.broken(), "lotus resisted hit");
            test.assertTrue(!node.hurtServer(player.level(), source, 4), "lotus broke twice");
            test.runAfterDelay(14, () -> {
                try {
                    test.assertTrue(node.isRemoved() && score.points(false) == before + 150, "reflection credit");
                } finally {
                    pool.leave(player);
                }
                test.succeed();
            });
        });
    }

    @GameTest(padding = 24, maxTicks = 110)
    public void hidingDoesNotDropTheDuelLock(GameTestHelper test) {
        var p = ChallengeCombatGameTest.connect(test, "ArtLock", 0);
        var pool = ResidentPrototype.get(test.getLevel().getServer()).arena();
        p.setItemInHand(InteractionHand.MAIN_HAND, RDItems.TRUMPET_GUN.createStack());
        test.assertTrue(pool.startDuel(p, BossRoster.require("komeiji_koishi"),
                BossPlan.Difficulty.NORMAL, Optional.empty()), "practice duel");
        p.hasChangedDimension();
        p.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        ServerNetworkingImpl.getAddon(p.connection).handle(new RegistrationPayload(
                RegistrationPayload.REGISTER, List.of(DanmakuCombatPacket.SYNC.id())));
        test.runAfterDelay(20, () -> {
            var actor = p.level().getEntitiesOfClass(ArenaOpponent.class, p.getBoundingBox().inflate(16),
                    target -> pool.ownsTarget(p, target)).getFirst();
            p.lookAt(EntityAnchorArgument.Anchor.EYES, actor.getEyePosition());
            DanmakuCombat.handle(p, new DanmakuCombatPacket(DanmakuCombatPacket.Action.TOGGLE_LOCK, 0, 0));
            test.assertTrue(DanmakuCombat.target(p) == actor, "lock acquired");
            actor.setVeiled(true);
            test.runAfterDelay(14, () -> {
                try {
                    test.assertTrue(actor.veiled() && DanmakuCombat.maintainsLock(p, actor), "veil dropped selection");
                    actor.setVeiled(false);
                    test.assertTrue(DanmakuCombat.target(p) == actor, "unveil dropped selection");
                } finally {
                    pool.leave(p);
                }
                test.succeed();
            });
        });
    }

    @GameTest(padding = 26, maxTicks = 320)
    public void everyArtRunsInEveryTier(GameTestHelper test) {
        var client = ChallengeCombatGameTest.connectClient(test, new GameProfile(UUID.randomUUID(), "ArtTiers"), 0);
        var p = client.player();
        p.setNoGravity(true);
        p.setInvulnerable(true);
        Vec3 center = p.position().add(0, 7, -5);
        int delay = 24;
        for (String id : BossRoster.entries().keySet()) {
            test.runAfterDelay(delay++, () -> {
                double speed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
                for (var tier : BossPlan.Difficulty.values()) {
                    String label = id + " " + tier;
                    p.snapTo(center.add(0, 0, 6));
                    try (Fight f = fight(id, tier, p, center)) {
                        var powers = f.attacks.abilities();
                        test.assertTrue(powers.tryArt(p, Vec3.ZERO, f.score, 0), label);
                        var art = powers.performance();
                        test.assertTrue(f.attacks.status().contains(BossArt.forRole(id).title()), label + " status");
                        for (int t = 1; t <= art.duration(); t++) {
                            double step = tier == BossPlan.Difficulty.NORMAL ? 0 : t % 40 < 20 ? .105 : -.105;
                            Vec3 move = new Vec3(step, 0, 0);
                            p.snapTo(p.position().add(move));
                            powers.tick(t, p, move, t / 32, f.score, true);
                            test.assertTrue(f.attacks.live() <= 96, label + " overflow");
                        }
                        test.assertTrue(powers.performance() == null && !f.actor.veiled() && f.attacks.live() == 0,
                                label + " incomplete release");
                        test.assertTrue(!powers.tryArt(p, Vec3.ZERO, f.score, 0), label + " no cooldown");
                        test.assertTrue(speed == p.getAttributeValue(Attributes.MOVEMENT_SPEED), label + " speed");
                        var adds = p.level().getEntitiesOfClass(ArenaOpponent.class, f.actor.getBoundingBox().inflate(22),
                                actor -> actor.summonedBy(f.actor));
                        test.assertTrue(adds.isEmpty(), label + " leaked node");
                    }
                }
                client.channel().flush();
                client.channel().outboundMessages().clear();
            });
        }
        test.runAfterDelay(delay + 1, test::succeed);
    }

    @GameTest(padding = 24, maxTicks = 80)
    public void teammateDoesNotSpoilFocusCounter(GameTestHelper test) {
        var p = ChallengeCombatGameTest.connect(test, "ArtMark", 0);
        var ally = ChallengeCombatGameTest.connect(test, "ArtAlly", 4);
        test.runAfterDelay(30, () -> {
            Vec3 home = p.position().add(0, 0, -6);
            try (Fight f = fight("kazami_yuka", BossPlan.Difficulty.NORMAL, p, home)) {
                f.attacks.participants(List.of(p, ally));
                var powers = f.attacks.abilities();
                test.assertTrue(powers.tryArt(p, Vec3.ZERO, f.score, 0), "art did not start");
                var art = powers.performance();
                powers.damaged(ally, ally.damageSources().playerAttack(ally), 1);
                float before = ally.getHealth();
                Vec3 point = ally.getBoundingBox().getCenter();
                art.disk(point, .8, 45, true);
                float after = ally.getHealth();
                test.assertTrue(after < before && !art.struck() && art.hits == 0, "teammate penalized focus");
                ally.invulnerableTime = 0;
                art.disk(point, .8, 45, true);
                test.assertTrue(ally.getHealth() == after, "repeated hit in one pulse");
                powers.damaged(p, p.damageSources().playerAttack(p), 1);
                art.disk(p.getBoundingBox().getCenter(), .8, 45, true);
                test.assertTrue(art.struck() && art.hits == 1, "target was not tracked independently");
            }
            test.succeed();
        });
    }

    @GameTest(padding = 24, maxTicks = 80)
    public void firstArtReleasesComboAndRetargetCancels(GameTestHelper test) {
        var p = ChallengeCombatGameTest.connect(test, "ArtLead", 0);
        var other = ChallengeCombatGameTest.connect(test, "ArtParty", 3);
        p.setNoGravity(true);
        other.setNoGravity(true);
        p.setInvulnerable(true);
        Vec3 home = p.position().add(0, 6, -7);
        p.snapTo(home.add(0, 0, 7));
        other.snapTo(home.add(4, 0, 7));
        test.runAfterDelay(24, () -> {
            try (Fight f = fight("marisa", BossPlan.Difficulty.NORMAL, p, home)) {
                var powers = f.attacks.abilities();
                boolean started = false, resumed = false;
                for (int t = 0; t < 260; t++) {
                    f.attacks.tick(t);
                    if (powers.performance() != null) {
                        started = true;
                        test.assertTrue(powers.cast() == null, "kit overlapped special");
                    } else if (started && powers.cast() != null) resumed = true;
                }
                test.assertTrue(started && resumed, "pending skill never resumed");
            }
            for (String id : List.of("komeiji_koishi", "toramaru_shou")) {
                try (Fight f = fight(id, BossPlan.Difficulty.NORMAL, p, home)) {
                    var powers = f.attacks.abilities();
                    f.attacks.participants(List.of(p, other));
                    test.assertTrue(powers.tryArt(p, Vec3.ZERO, f.score, 0), id);
                    var adds = p.level().getEntitiesOfClass(ArenaOpponent.class, f.actor.getBoundingBox().inflate(19),
                            actor -> actor.summonedBy(f.actor));
                    if (id.equals("toramaru_shou")) test.assertTrue(!adds.isEmpty(), "mirror missing");
                    else test.assertTrue(f.actor.veiled() && !f.actor.isInvisibleTo(p), "veil changed lock eligibility");
                    f.attacks.retarget(other, new SpellScore(), new ChallengeStats(20, 0, 0, 2));
                    test.assertTrue(!f.actor.veiled() && adds.stream().allMatch(ArenaOpponent::isRemoved)
                            && powers.performance() == null && f.attacks.live() == 0, "old focus state " + id);
                }
            }
            try (Fight f = fight("sakuya", BossPlan.Difficulty.HARD, p, home)) {
                var powers = f.attacks.abilities();
                var winners = new ArrayList<ServerPlayer>();
                f.attacks.participants(List.of(p, other));
                f.attacks.onInterrupt(winners::add);
                powers.tryArt(p, Vec3.ZERO, f.score, 0);
                powers.damaged(other, other.damageSources().playerAttack(other), 12);
                test.assertTrue(powers.stunned() && powers.performance() == null && winners.equals(List.of(other)),
                        "interruption belongs to teammate");
            }
            try (Fight f = fight("tenkyu_chimata", BossPlan.Difficulty.NORMAL, p, home)) {
                double before = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
                var powers = f.attacks.abilities();
                powers.tryArt(p, Vec3.ZERO, f.score, 0);
                var art = powers.performance();
                p.snapTo(p.position().add(art.right.scale(1.8 * art.side)));
                for (int t = 1; t <= 31; t++) powers.tick(t, p, Vec3.ZERO, 0, f.score, true);
                var source = p.damageSources().playerAttack(p);
                test.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) > before, "stride not granted");
                test.assertTrue(powers.incoming(source, 4) == 0 && powers.incoming(source, 4) == 4, "one shield");
                powers.retarget();
                test.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) == before, "stride survived retarget");
            }
            test.succeed();
        });
    }
}

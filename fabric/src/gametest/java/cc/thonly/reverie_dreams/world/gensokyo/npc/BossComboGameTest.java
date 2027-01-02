package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class BossComboGameTest {
    private static ChallengeCombatGameTest.Client player(GameTestHelper test, String name, int offset) {
        var client = ChallengeCombatGameTest.connectClient(test, new GameProfile(UUID.randomUUID(), name), offset);
        client.player().setNoGravity(true);
        return client;
    }

    private static void place(ServerPlayer player, Vec3 pos) {
        player.snapTo(pos);
        player.setHealth(20);
        player.setDeltaMovement(Vec3.ZERO);
        player.invulnerableTime = 0;
    }

    private static ArenaOpponent actor(BossRoster.Entry role, ServerPlayer player, Vec3 origin) {
        var boss = new ArenaOpponent(RDEntityTypes.NPC_PROTOTYPE_TARGET.get(), player.level());
        boss.setPos(origin);
        boss.setNoGravity(true);
        boss.prepare(player, role);
        boss.openBar(role.skin(0), 200);
        return boss;
    }

    private static BossAttacks attacks(BossPlan plan, ArenaOpponent boss, ServerPlayer player, int bar) {
        var bounds = boss.getBoundingBox().inflate(14);
        var stats = new ChallengeStats(20, 0, 0, 1);
        var phase = plan.bars().get(bar);
        stats.startPhase(0, phase.ticks(), phase.hp(), false);
        return new BossAttacks(plan, boss, player, new BossFlight(boss, bounds, player.position()), bar,
                plan.entry().newBrain(), new SpellScore(), stats);
    }

    private static long sounds(ChallengeCombatGameTest.Client client, DuelSound sound) {
        // GameTestTicker runs inside the server's suspendFlushing / resumeFlushing window.
        client.channel().flush();
        return client.channel().outboundMessages().stream()
                .filter(p -> p instanceof ClientboundSoundPacket packet
                        && packet.getSound().value().location().equals(sound.event.location())).count();
    }

    @GameTest(padding = 18)
    public void driftShowsItsEndpointAndSettlesBeforeTheNextShotPattern(GameTestHelper test) {
        var client = player(test, "DuelDrift", 0);
        var player = client.player();
        var origin = player.position().add(0, 4, 0);
        place(player, origin.add(0, 0, 8));
        var role = BossRoster.require("rumia");
        var boss = actor(role, player, origin);
        var attacks = attacks(BossTuning.field(role, BossPlan.Difficulty.NORMAL), boss, player, 0);
        try {
            for (int t = 0; t < 6; t++) {
                attacks.tick(t);
                test.assertTrue(boss.position().equals(origin), "moved before the cue finished");
            }
            client.channel().flush();
            var markers = client.channel().outboundMessages().stream()
                    .filter(p -> p instanceof ClientboundLevelParticlesPacket packet && packet.getCount() == 4
                            && packet.getParticle() instanceof DustParticleOptions)
                    .map(ClientboundLevelParticlesPacket.class::cast).toList();
            test.assertTrue(markers.size() == 2, "missing destination cue");
            var marker = markers.getFirst();
            var end = new Vec3(marker.getX(), marker.getY() - .25, marker.getZ());
            test.assertTrue(end.distanceTo(origin) > 2, "meaningful displacement");
            place(player, origin.add(-5, 0, 6));
            var steps = new ArrayList<Double>();
            for (int t = 6; t < 40; t++) {
                Vec3 before = boss.position();
                attacks.tick(t);
                double step = boss.position().distanceTo(before);
                test.assertTrue(step <= .4 && end.distanceTo(boss.position()) <= end.distanceTo(before) + 1e-6,
                        "abrupt step or reversed course at " + t);
                if (step > 0) steps.add(step);
                if (t >= 30) test.assertTrue(step == 0, "no recovery");
            }
            test.assertTrue(end.distanceTo(boss.position()) < 1e-5 && steps.size() > 6, "missed shown endpoint");
            double peak = steps.get(steps.size() / 2);
            test.assertTrue(steps.getFirst() < peak && steps.getLast() < peak, "missing acceleration or braking");
        } finally {
            attacks.clear();
            boss.discard();
        }
        test.succeed();
    }

    @GameTest(padding = 18)
    public void ordinaryMovementRespectsWallsMeleeAndChaseDistance(GameTestHelper test) {
        var player = player(test, "GlideLimits", 0).player();
        var origin = Vec3.atBottomCenterOf(player.blockPosition().above(4));
        var role = BossRoster.require("youmu");
        var boss = actor(role, player, origin);
        var stand = origin.add(0, 0, 7);
        place(player, stand);
        var flight = new BossFlight(boss, boss.getBoundingBox().inflate(30), stand);
        var wall = BlockPos.containing(origin).east(2);
        var saved = player.level().getBlockState(wall);
        try {
            flight.follow(stand.add(0, 1.2, 0));
            test.assertTrue(flight.home.equals(origin), "player hop moved the formation");
            flight.reposition(origin.add(5, 0, 0), .8, stand, 2, 40, role.color());
            for (int i = 0; i < 6; i++) flight.tick(stand, true);
            player.level().setBlock(wall, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int i = 0; i < 30; i++) flight.tick(stand, true);
            test.assertTrue(boss.getX() > origin.x && boss.getBoundingBox().maxX <= wall.getX(), "went through wall");
            var close = boss.position().add(0, 0, 2.5);
            var start = boss.position();
            flight.reposition(start.add(0, 0, 5), .4, close, 2, 40, role.color());
            for (int i = 0; i < 40; i++) {
                var before = boss.position();
                flight.tick(close, true);
                test.assertTrue(boss.position().distanceTo(before) <= .13, "too fast for a melee swing");
            }
            test.assertTrue(boss.getZ() > start.z && boss.position().distanceTo(close) >= 2, "crossed the player");
            var far = start.add(0, 0, 22);
            for (int i = 0; i < 40; i++) {
                var before = boss.position();
                flight.tick(far, true);
                test.assertTrue(boss.position().distanceTo(before) <= .550001, "unbounded chase");
            }
            double gap = boss.position().distanceTo(far);
            test.assertTrue(gap > 11 && gap <= 12, "failed to reacquire at range " + gap);
        } finally {
            player.level().setBlock(wall, saved, Block.UPDATE_CLIENTS);
            boss.discard();
        }
        test.succeed();
    }

    @GameTest(padding = 22, maxTicks = 1200)
    public void extendedSpellsKeepFiringWithoutChangingPlayerCasts(GameTestHelper test) {
        var player = player(test, "DuelClocks", 0).player();
        player.setInvulnerable(true);
        var chunk = player.chunkPosition();
        var origin = new Vec3(chunk.getMinBlockX() + 8, player.getY() + 5, chunk.getMinBlockZ() + 4);
        place(player, origin.add(0, 0, 8));
        player.setXRot(-90);
        test.runAfterDelay(25, () -> checkSpellClocks(test, player, origin));
    }

    private static void checkSpellClocks(GameTestHelper test, ServerPlayer player, Vec3 origin) {
        var source = BlockPos.containing(origin);
        test.assertTrue(player.level().isPositionEntityTicking(source), "inactive spell probe");
        // One looping card and one finite score. Advance both via the real server director.
        for (String id : List.of("cirno", "aki_shizuha")) {
            var role = BossRoster.require(id);
            var phase = BossTuning.field(role, BossPlan.Difficulty.NORMAL).bars().get(1);
            var boss = actor(role, player, origin);
            var cast = DanmakuPatternRuntime.castPhase(player.level(), boss, boss.getEyePosition(), player,
                    phase.card().id(), 2, phase.ticks());
            var nativeCast = DanmakuPatternRuntime.cast(player.level(), player, phase.card().id());
            test.assertTrue(cast != null && nativeCast != null && cast.usesSpellFormation(), id + " missing cast");
            var original = cast.getPattern().timing();
            int nativeTicks = original.duration();
            test.assertTrue(nativeTicks == Math.ceilDiv(phase.card().originalFrames(), 3)
                    && (original.loopLength() > 0) == id.equals("cirno"), id + " original timing");
            int[] shots = {0};
            test.runAfterDelay(nativeTicks + 4, () -> {
                test.assertTrue(nativeCast.isDone() && !cast.isDone(), id + " clocks not independent");
                shots[0] = cast.measure().spawned();
                test.assertTrue(shots[0] > 0, id + " no opening fire");
            });
            test.runAfterDelay(phase.ticks() - 4, () -> {
                test.assertTrue(player.level().isPositionEntityTicking(source), id + " lost probe chunk");
                test.assertTrue(!cast.isDone(), id + " ended at " + cast.getTick() + "/" + phase.ticks());
                test.assertTrue(cast.measure().spawned() > shots[0], id + " shots " + shots[0] + " -> "
                        + cast.measure().spawned() + " tick=" + cast.getTick() + " available=" + cast.availableShots());
            });
            test.runAfterDelay(phase.ticks() + 4, () -> {
                test.assertTrue(cast.isDone() && cast.getTick() == phase.ticks(), id + " deadline mismatch");
                test.assertTrue(cast.measure().peak() <= 384, id + " exceeded live shot limit");
                boss.discard();
            });
        }
        test.runAfterDelay(1100, test::succeed);
    }

    @GameTest(padding = 24, maxTicks = 350)
    public void everyNonSpellSequencePlaysAndClears(GameTestHelper test) {
        var client = player(test, "ComboCatalog", 0);
        var player = client.player();
        var chunk = player.chunkPosition();
        Vec3 origin = new Vec3(chunk.getMinBlockX() + 8, player.getY() + 4, chunk.getMinBlockZ() + 5);
        test.assertTrue(BossRoster.entries().size() == 98, "roster size");
        var failures = new ArrayList<String>();
        int delay = 25;
        for (var entry : BossRoster.entries().values()) {
            test.runAfterDelay(delay++, () -> {
                place(player, origin.add(0, 0, 6));
                var combo = BossCombos.forRole(entry.id());
                var plan = BossTuning.field(entry, BossPlan.Difficulty.HARD);
                var boss = actor(entry, player, origin);
                var attacks = attacks(plan, boss, player, 2);
                client.channel().flush();
                var packets = client.channel().outboundMessages();
                packets.clear();
                try {
                    int age = 0;
                    boolean struck = false;
                    for (var move : combo.steps()) {
                        int before = attacks.emitted();
                        float health = player.getHealth();
                        for (int t = 0; t < move.windup(); t++) attacks.tick(age++);
                        if (player.getHealth() != health || attacks.emitted() != before)
                            failures.add(entry.id() + " active during windup " + move);
                        // Advance the attack clock in one fixture tick. Independent moves can hit again.
                        player.invulnerableTime = 0;
                        for (int t = 0; t < move.active(); t++) attacks.tick(age++);
                        if (move instanceof BossCombo.Volley) {
                            if (attacks.emitted() <= before || player.getHealth() != health)
                                failures.add(entry.id() + " ranged release " + move);
                        } else {
                            if (player.getHealth() < health) struck = true;
                            if (attacks.emitted() != before) failures.add(entry.id() + " stray projectile during strike");
                        }
                        health = player.getHealth();
                        int count = attacks.emitted();
                        for (int t = 0; t < move.recovery(); t++) attacks.tick(age++);
                        if (player.getHealth() != health || attacks.emitted() != count)
                            failures.add(entry.id() + " active during recovery");
                    }
                    if (struck != combo.hasContact()) failures.add(entry.id() + " contact " + struck);
                    if (attacks.live() > 96) failures.add(entry.id() + " projectile cap");
                    if (sounds(client, combo.call()) == 0) failures.add(entry.id() + " missing opening " + combo.call());
                    if (sounds(client, combo.finish()) == 0) failures.add(entry.id() + " missing final " + combo.finish());
                    if (packets.stream().noneMatch(packet -> packet instanceof ClientboundLevelParticlesPacket p
                            && p.getParticle().getType() == combo.trail())) failures.add(entry.id() + " missing particles");
                    if (!combo.hasContact() && !boss.position().equals(origin)) failures.add(entry.id() + " ranged lunge");
                } finally {
                    attacks.clear();
                    boss.discard();
                }
                if (attacks.live() != 0) failures.add(entry.id() + " uncleared");
            });
        }
        test.runAfterDelay(delay, () -> {
            test.assertTrue(failures.isEmpty(), failures.size() + " failures " + failures.stream().limit(12).toList());
            test.succeed();
        });
    }

    @GameTest(padding = 18)
    public void chargesHitEachFighterOnceAndMissSpectators(GameTestHelper test) {
        var first = player(test, "ComboFirst", 0);
        var second = player(test, "ComboSecond", 1);
        var other = player(test, "ComboOutside", 2);
        var target = first.player();
        var origin = target.position().add(0, 4, 0);
        place(target, origin.add(0, 0, 3.8));
        place(second.player(), origin.add(.18, 0, 2.1));
        place(other.player(), origin.add(-.18, 0, 2.5));
        var entry = BossRoster.require("meirin");
        var plan = BossTuning.field(entry, BossPlan.Difficulty.HARD);
        var boss = actor(entry, target, origin);
        var attacks = attacks(plan, boss, target, 0);
        attacks.participants(List.of(target, second.player()));
        var dash = (BossCombo.Strike) BossCombos.forRole(entry.id()).steps().getFirst();
        try {
            for (int t = 0; t < dash.windup(); t++) attacks.tick(t);
            test.assertTrue(target.getHealth() == 20 && second.player().getHealth() == 20
                    && boss.position().equals(origin), "premature dash");
            for (int t = 0; t < dash.active(); t++) {
                // Disable vanilla immunity here to exercise per-target deduplication specifically.
                target.invulnerableTime = second.player().invulnerableTime = 0;
                attacks.tick(dash.windup() + t);
            }
            test.assertTrue(target.getHealth() == 18 && second.player().getHealth() == 18
                    && other.player().getHealth() == 20, "party damage " + target.getHealth() + "/"
                    + second.player().getHealth() + "/" + other.player().getHealth());
            test.assertTrue(sounds(first, DuelSound.DASH) == 1 && sounds(second, DuelSound.DASH) == 1,
                    "one positional dash per listener");
            test.assertTrue(boss.getZ() > target.getZ(), "must travel past target");
            var hold = boss.position();
            for (int t = 0; t < dash.recovery(); t++) attacks.tick(dash.windup() + dash.active() + t);
            test.assertTrue(hold.equals(boss.position()), "recovery should be punishable");
        } finally {
            attacks.clear();
            boss.discard();
        }
        test.succeed();
    }

    @GameTest(padding = 18)
    public void lockedDashCanMissOrStopAtTerrain(GameTestHelper test) {
        var client = player(test, "ComboFootwork", 0);
        var player = client.player();
        var origin = player.position().add(0, 4, 0);
        var role = BossRoster.require("youmu");
        var plan = BossTuning.field(role, BossPlan.Difficulty.NORMAL);
        var dash = (BossCombo.Strike) BossCombos.forRole(role.id()).steps().getFirst();
        for (int pass = 0; pass < 2; pass++) {
            place(player, origin.add(0, 0, 4));
            var boss = actor(role, player, origin);
            var attacks = attacks(plan, boss, player, 0);
            try {
                for (int t = 0; t < dash.windup(); t++) attacks.tick(t);
                if (pass == 0) {
                    player.snapTo(player.position().add(2.5, 0, 0));
                } else {
                    var wall = BlockPos.containing(origin.add(0, 0, 2));
                    for (int y = 0; y < 3; y++)
                        player.level().setBlock(wall.above(y), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                for (int t = 0; t < dash.active(); t++) attacks.tick(t + dash.windup());
                test.assertTrue(player.getHealth() == 20, "unavoidable charge " + pass);
                double travel = boss.getZ() - origin.z;
                test.assertTrue(pass == 0 ? travel > 4 : travel > 0 && travel < 1.6, "charge distance " + travel);
                test.assertTrue(sounds(client, DuelSound.CRACK) == 0, "false hit audio");
            } finally {
                attacks.clear();
                boss.discard();
            }
        }
        test.succeed();
    }

    @GameTest(padding = 18)
    public void phaseCleanupAndNewFocusCancelCommittedHits(GameTestHelper test) {
        var a = player(test, "ComboFocusA", 0);
        var b = player(test, "ComboFocusB", 1);
        var origin = a.player().position().add(0, 4, 0);
        place(a.player(), origin.add(0, 0, 3));
        place(b.player(), origin.add(0, 0, 3.2));
        var role = BossRoster.require("chen");
        var plan = BossPlan.build(role, BossPlan.Difficulty.NORMAL);
        for (int pass = 0; pass < 2; pass++) {
            var boss = actor(role, a.player(), origin);
            var attacks = attacks(plan, boss, a.player(), 0);
            try {
                int windup = BossCombos.forRole(role.id()).steps().getFirst().windup();
                for (int t = 0; t < windup; t++) attacks.tick(t);
                if (pass == 0) attacks.clear();
                else {
                    attacks.participants(List.of(b.player()));
                    var stats = new ChallengeStats(20, 0, 0, 1);
                    stats.startPhase(0, plan.bars().getFirst().ticks(), plan.bars().getFirst().hp(), false);
                    attacks.retarget(b.player(), new SpellScore(), stats);
                }
                for (int t = windup; t < windup + 9; t++) attacks.tick(t);
                test.assertTrue(a.player().getHealth() == 20 && b.player().getHealth() == 20
                        && sounds(a, DuelSound.DASH) == 0, "stale hit after cancel " + pass);
            } finally {
                attacks.clear();
                boss.discard();
            }
        }
        test.succeed();
    }

    @GameTest(padding = 18)
    public void lastTickCounterDoesNotSilenceTheNextChain(GameTestHelper test) {
        var client = player(test, "ComboCounter", 0);
        var player = client.player();
        var origin = player.position().add(0, 4, 0);
        var stand = origin.add(0, 0, 6);
        place(player, stand);
        var entry = BossRoster.require("aya");
        var plan = BossTuning.field(entry, BossPlan.Difficulty.EASY);
        int bar = 8;
        test.assertTrue(plan.bars().get(bar).cadence() == 28, "56 tick wind window");
        var boss = actor(entry, player, origin);
        var attacks = attacks(plan, boss, player, bar);
        var combo = BossCombos.forRole(entry.id());
        int duration = combo.steps().stream().mapToInt(BossCombo.Step::duration).sum();
        try {
            for (int t = 0; t < duration; t++) attacks.tick(t);
            place(player, stand);
            for (int t = 0; t < 56; t++) {
                if (t == 38) player.snapTo(stand.add(2.4, 0, 0));
                attacks.tick(duration + t);
                if (t >= 38) test.assertTrue(attacks.live() == 0, "counter failed at " + t);
            }
            int before = attacks.emitted();
            for (int t = 0; t < duration; t++) attacks.tick(duration + 56 + t);
            test.assertTrue(attacks.emitted() > before, "wing follow-up stayed muted after counter");
        } finally {
            attacks.clear();
            boss.discard();
        }
        test.succeed();
    }

    @GameTest(padding = 18, maxTicks = 160)
    public void fullDuelHonorsVanillaCooldownBetweenBlows(GameTestHelper test) {
        var client = player(test, "ComboRealTime", 0);
        var player = client.player();
        var origin = player.position().add(0, 4, 0);
        var stand = origin.add(0, 0, 3.5);
        place(player, stand);
        var entry = BossRoster.require("meirin");
        var plan = BossTuning.field(entry, BossPlan.Difficulty.HARD);
        var boss = actor(entry, player, origin);
        var duel = new BossDuel(plan, boss, UUID.randomUUID(), boss.getBoundingBox().inflate(14), stand);
        var bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(),
                BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
        duel.join(player, new ChallengeStats(20, 0, 0, 1));
        var moves = BossCombos.forRole(entry.id()).steps();
        int total = moves.stream().limit(3).mapToInt(BossCombo.Step::duration).sum();
        for (int age = 0; age < total; age++) {
            int now = age;
            test.runAfterDelay(3 + age, () -> {
                // Keep the target still without resetting health, immunity or the attack clock.
                player.snapTo(stand);
                player.setDeltaMovement(Vec3.ZERO);
                duel.tick(now, bar);
                if (now < moves.getFirst().windup()) test.assertTrue(player.getHealth() == 20, "opening hit");
            });
        }
        test.runAfterDelay(total + 3, () -> {
            duel.close();
            boss.discard();
            test.assertTrue(sounds(client, DuelSound.CRACK) == 3 && Math.abs(player.getHealth() - 12.5f) < .01,
                    "expected three separate hits, health=" + player.getHealth() + " hits=" + sounds(client, DuelSound.CRACK));
            test.succeed();
        });
    }
}

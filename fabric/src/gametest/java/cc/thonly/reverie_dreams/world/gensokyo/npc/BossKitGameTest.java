package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.BUTTERFLY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.DELAY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.DRAIN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.ELEMENT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.FLANK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.ICE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.KNIVES;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.LANCE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.LASER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.MIRAGE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.PORTAL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.RING;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.THREAD;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.TRAP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.WIND;

public final class BossKitGameTest {
    private record Fixture(ArenaOpponent actor, BossAttacks attacks, BossFlight flight,
                           SpellScore score, BossPlan plan) implements AutoCloseable {
        @Override public void close() {
            attacks.clear();
            actor.discard();
        }
    }

    private static Fixture setup(String id, ServerPlayer p, Vec3 start, int bar) {
        var role = BossRoster.require(id);
        var plan = BossTuning.field(role, BossPlan.Difficulty.HARD);
        var actor = new ArenaOpponent(RDEntityTypes.NPC_PROTOTYPE_TARGET.get(), p.level());
        actor.setNoGravity(true);
        actor.setPos(start);
        actor.prepare(p, role);
        actor.openBar(role.skin(0), 100);
        var flight = new BossFlight(actor, actor.getBoundingBox().inflate(19), p.position());
        var score = new SpellScore();
        var stats = new ChallengeStats(20, 0, 0, 1);
        stats.startPhase(0, plan.bars().get(bar).ticks(), 100, bar == 1);
        var attacks = new BossAttacks(plan, actor, p, flight, bar, role.newBrain(), score, stats);
        return new Fixture(actor, attacks, flight, score, plan);
    }

    private static Vec3 place(ServerPlayer p) {
        p.setNoGravity(true);
        var chunk = p.chunkPosition();
        Vec3 start = new Vec3(chunk.getMinBlockX() + 8, p.getY() + 5, chunk.getMinBlockZ() + 4);
        p.snapTo(start.add(0, 0, 6));
        p.setDeltaMovement(Vec3.ZERO);
        return start;
    }

    @GameTest(padding = 24, maxTicks = 280)
    public void allKitsTelegraphRecoverAndClear(GameTestHelper test) {
        var player = ChallengeCombatGameTest.connect(test, "KitBook", 0);
        Vec3 start = place(player);
        player.setInvulnerable(true);
        int delay = 25;
        for (var role : BossRoster.entries().values()) {
            test.runAfterDelay(delay++, () -> {
                player.snapTo(start.add(0, 0, 6));
                try (var f = setup(role.id(), player, start, 0)) {
                    var abilities = f.attacks.abilities();
                    // A stationary target intentionally provokes a random replacement.
                    // Supply neutral forward travel here. Reaction selection has its own test.
                    var travel = f.flight.forward.scale(.08);
                    int age = 64;
                    for (var skill : BossKit.forRole(role.id()).rotation()) {
                        String label = role.id() + " " + skill;
                        f.actor.setPos(start);
                        abilities.tick(age, player, travel, 0, f.score, true);
                        test.assertTrue(abilities.tryStart(player, travel, f.score), label + " failed to begin");
                        var cast = abilities.cast();
                        test.assertTrue(cast.skill == skill && f.attacks.status().contains(skill.name),
                                label + " got " + cast.skill + " " + f.attacks.status());
                        var nodes = cast.nodes();
                        if (skill == ICE || skill == THREAD) test.assertTrue(nodes.size() == 2, label + " missing targets");
                        int before = f.attacks.emitted(), endFire = -1;
                        for (int t = 1; t < skill.duration(); t++) {
                            test.assertTrue(abilities.tick(age + t, player, travel, 0, f.score, true), label + " gap " + t);
                            test.assertTrue(f.attacks.live() <= 96, label + " bullet cap");
                            if (t < skill.windup) test.assertTrue(f.attacks.emitted() == before
                                    && f.actor.position().equals(start), label + " active before warning");
                            if (t == skill.windup + skill.active) endFire = f.attacks.emitted();
                            if (endFire >= 0) test.assertTrue(endFire == f.attacks.emitted(), label + " fired during recovery");
                        }
                        test.assertTrue(nodes.stream().allMatch(ArenaOpponent::isRemoved), label + " leaked node");
                        test.assertTrue(!f.actor.isShiftKeyDown(), label + " lingering stealth");
                        if (skill == LANCE || skill == ELEMENT || skill == KNIVES || skill == RING || skill == MIRAGE
                                || skill == WIND || skill == FLANK || skill == DELAY || skill == TRAP || skill == BUTTERFLY
                                || skill == ICE || skill == PORTAL)
                            test.assertTrue(endFire > before, label + " no live projectiles");
                        age += 140;
                    }
                    f.attacks.clear();
                    test.assertTrue(f.attacks.live() == 0 && abilities.cast() == null, role.id() + " incomplete cleanup");
                }
            });
        }
        test.runAfterDelay(delay + 1, test::succeed);
    }

    @GameTest(padding = 20, maxTicks = 80)
    public void castStopsOnRetargetStaggerAndSpellTransition(GameTestHelper test) {
        var p = ChallengeCombatGameTest.connect(test, "KitA", 0);
        var other = ChallengeCombatGameTest.connect(test, "KitB", 3);
        var start = place(p);
        other.setNoGravity(true);
        other.snapTo(start.add(0, 0, 9));
        test.runAfterDelay(24, () -> {
            try (var f = setup("alice", p, start, 0)) {
                var a = f.attacks.abilities();
                a.tick(90, p, Vec3.ZERO, 0, f.score, true);
                test.assertTrue(a.tryStart(p, Vec3.ZERO, f.score), "puppet cast");
                var nodes = a.cast().nodes();
                test.assertTrue(nodes.size() == 2, "missing pair");
                f.attacks.retarget(other, new SpellScore(), new ChallengeStats(20, 0, 0, 1));
                test.assertTrue(nodes.stream().allMatch(ArenaOpponent::isRemoved) && a.cast() == null, "puppet leak");
            }
            try (var f = setup("marisa", p, start, 0)) {
                var a = f.attacks.abilities();
                var source = other.damageSources().playerAttack(other);
                var interrupts = new ArrayList<ServerPlayer>();
                f.attacks.onInterrupt(interrupts::add);
                f.attacks.participants(List.of(p, other));
                for (int t = 0; t < 190 && a.cast() == null; t++) f.attacks.tick(t);
                test.assertTrue(a.cast() != null && a.cast().skill == LASER, "scheduler missed charge");
                a.damaged(other, source, 6);
                test.assertTrue(interrupts.equals(List.of(other)) && a.stunned() && a.cast() == null, "interrupt attribution");
                test.assertTrue(f.attacks.live() == 0 && a.incoming(source, 10) == 10, "interrupt is not a guard break");
                a.tick(230, p, Vec3.ZERO, 0, f.score, true);
                a.countered();
                a.damaged(other, source, 22);
                a.countered();
                test.assertTrue(a.stunned() && Math.abs(a.incoming(source, 10) - 12) < .001, "stagger vulnerability");
                for (int t = 231; t < 270; t++) f.attacks.tick(t);
                test.assertTrue(f.attacks.live() == 0 && interrupts.size() == 1, "staggered boss attacked");
                f.attacks.tick(270);
                test.assertTrue(!a.stunned() && a.incoming(source, 10) == 10, "damage modifier leaked");
            }
            try (var spell = setup("marisa", p, start, 1)) {
                test.assertTrue(spell.attacks.abilities() == null && spell.attacks.status().isEmpty(), "spell override");
            }
            test.succeed();
        });
    }

    @GameTest(padding = 18)
    public void laserRespectsParticipantsWallsAndSingleContact(GameTestHelper test) {
        var p = ChallengeCombatGameTest.connect(test, "KitBeam", 0);
        var outsider = ChallengeCombatGameTest.connect(test, "KitViewer", 3);
        var start = place(p);
        outsider.snapTo(p.position());
        var wall = BlockPos.containing(start.add(0, .9, 3));
        var level = p.level();
        var prior = level.getBlockState(wall);
        try (var f = setup("marisa", p, start, 0)) {
            var field = new BossSkillField(f.plan, f.actor, f.flight, p.getBoundingBox().getCenter());
            var from = field.origin;
            var to = from.add(0, 0, 10);
            level.setBlock(wall, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            test.assertTrue(!field.strike(List.of(p), from, to, .5, 0, 3), "hit behind wall");
            level.setBlock(wall, prior, Block.UPDATE_CLIENTS);
            test.assertTrue(field.strike(List.of(p), from, to, .5, 0, 3), "open beam missed");
            p.invulnerableTime = 0;
            test.assertTrue(!field.strike(List.of(p), from, to, .5, 0, 3) && p.getHealth() == 17
                    && outsider.getHealth() == 20, "repeat damage or spectator hit");
            p.snapTo(p.position().add(2, 0, 0));
            test.assertTrue(!field.strike(List.of(p), from, to, .5, 1, 3), "side dodge failed");
        } finally {
            level.setBlock(wall, prior, Block.UPDATE_CLIENTS);
        }
        test.succeed();
    }

    @GameTest(padding = 18, maxTicks = 360)
    public void realDuelAwardsOnlySuccessfulInterrupt(GameTestHelper test) {
        var p = ChallengeCombatGameTest.connect(test, "KitCredit", 0);
        var pool = ResidentPrototype.get(p.level().getServer()).arena();
        var role = BossRoster.require("marisa");
        var tier = BossPlan.Difficulty.NORMAL;
        var opener = BossPlan.build(role, tier).bars().getFirst();
        test.assertTrue(pool.startDuel(p, role, tier, Optional.empty()), "practice opening failed");
        p.hasChangedDimension();
        p.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 330, 4));
        // Unarmed practice starts after 60 ticks. No melee opener for this role.
        test.runAfterDelay(60 + Math.max(50, opener.cadence() * 2) + 9, () -> {
            try {
                var boss = p.level().getEntitiesOfClass(ArenaOpponent.class, p.getBoundingBox().inflate(24),
                        e -> pool.ownsTarget(p, e)).getFirst();
                var score = pool.duelScore(p);
                int prior = score.points(false);
                var source = p.damageSources().playerAttack(p);
                test.assertTrue(boss.hurtServer(p.level(), source, 8), "attack was rejected");
                test.assertTrue(score.points(false) == prior + 150, "missing real interrupt reward");
                boss.invulnerableTime = 0;
                boss.hurtServer(p.level(), source, 2);
                test.assertTrue(score.points(false) == prior + 150 && !boss.broken(), "double reward");
            } finally {
                pool.leave(p);
            }
            test.succeed();
        });
    }

    @GameTest(padding = 18)
    public void leechGuardAndGrazeHaveLimits(GameTestHelper test) {
        var p = ChallengeCombatGameTest.connect(test, "KitLimits", 0);
        var start = place(p);
        try (var f = setup("remilia", p, start, 0)) {
            f.actor.setHealth(70);
            var a = f.attacks.abilities();
            a.tick(62, p, Vec3.ZERO, 0, f.score, true);
            test.assertTrue(a.tryStart(p, Vec3.ZERO, f.score), "drain start");
            for (int t = 1; t < DRAIN.duration(); t++) {
                p.invulnerableTime = 0;
                a.tick(62 + t, p, Vec3.ZERO, 0, f.score, true);
            }
            test.assertTrue(p.getHealth() < 20 && f.actor.getHealth() == 72, "drain must heal once " + f.actor.getHealth());
        }
        try (var f = setup("meirin", p, start, 0)) {
            var a = f.attacks.abilities();
            a.tick(64, p, Vec3.ZERO, 0, f.score, true);
            test.assertTrue(a.tryStart(p, Vec3.ZERO, f.score), "guard start");
            var source = p.damageSources().playerAttack(p);
            test.assertTrue(a.incoming(source, 10) == 4.5f, "front guard");
            p.snapTo(start.add(0, 0, -3));
            test.assertTrue(a.incoming(source, 10) == 10, "back must remain vulnerable");
        }
        try (var f = setup("yuyuko", p, start, 0)) {
            var a = f.attacks.abilities();
            a.tick(64, p, Vec3.ZERO, 0, f.score, true);
            test.assertTrue(a.tryStart(p, Vec3.ZERO, f.score), "butterfly start");
            f.score.graze();
            a.tick(65, p, Vec3.ZERO, 0, f.score, true);
            test.assertTrue(a.stunned() && a.cast() == null && f.attacks.live() == 0, "graze failed to dispel");
        }
        test.succeed();
    }
}

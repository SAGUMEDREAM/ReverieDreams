package cc.thonly.reverie_dreams.paper;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuMath.V;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuUpgrades;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuUpgrades.Cost;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuUpgrades.Stat;
import cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectory;
import cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static cc.thonly.reverie_dreams.paper.danmaku.DanmakuUpgrades.NONE;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.BEAT_BURST;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.CORKSCREW_SHOT;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.IDS;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.LANE_SWEEP;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.LOB_SHOT;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.NEEDLE_PIERCE;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.PLUNGE_SHOT;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.PROXIMITY_SEED;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.RAMP_SHOT;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.RANGE_CONVERGENCE;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.RETURN_ARC;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.WALL_RICOCHET;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.WEAVE_SHOT;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.forChest;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.fromId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerTrajectoryTest {
    private static final double EPS = 1e-6;

    @Test
    void allFivePathsRequireExactMaterialsAndChargeTheTargetRank() {
        var starters = List.of("minecraft:gunpowder", "minecraft:feather", "reverie_dreams:fairy_dust",
                "minecraft:redstone", "minecraft:amethyst_shard");
        var colours = List.of("red", "green", "purple", "yellow", "blue");
        int[] prices = {0, 4, 1, 2, 4, 6};
        for (Stat path : Stat.values()) {
            var ranks = NONE;
            String starter = starters.get(path.ordinal());
            String orb = "reverie_dreams:" + colours.get(path.ordinal()) + "_orb";
            assertNull(ranks.upgrade(orb, 64));
            for (int level = 1; level <= path.limit; level++) {
                String id = level == 1 ? starter : orb;
                assertNull(ranks.upgrade(id, prices[level] - 1));
                var upgrade = ranks.upgrade(id, 64);
                assertEquals(new Cost(id, prices[level]), upgrade.material());
                assertEquals(level, upgrade.levels());
                assertEquals(path, upgrade.stat());
                ranks = upgrade.result();
                assertEquals(level, ranks.rank(path));
                assertNull(ranks.upgrade(starter, 64));
                assertEquals(ranks, DanmakuUpgrades.decode(ranks.encode()));
            }
            assertNull(ranks.upgrade(orb, 64));
        }
        var speed = NONE.upgrade("reverie_dreams:speed_feather", 1);
        assertEquals(1, speed.material().amount());
        assertNull(speed.result().upgrade("reverie_dreams:speed_feather", 2));
        assertNull(NONE.upgrade("minecraft:iron_sword", 1));
        assertNull(NONE.upgrade("minecraft:slime_block", 1));
    }

    @Test
    void rejectInvalidLedgersAndRefundOnlyPaidOrbsInPathOrder() {
        assertEquals(NONE, DanmakuUpgrades.decode(null));
        assertThrows(IllegalArgumentException.class, () -> DanmakuUpgrades.decode(new int[]{1}));
        assertThrows(IllegalArgumentException.class, () -> new DanmakuUpgrades(1, 1, 3, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new DanmakuUpgrades(-1, 0, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new DanmakuUpgrades(5, 4, 2, 0, 0));
        var full = new DanmakuUpgrades(5, 3, 2, 0, 0);
        assertNull(full.upgrade("minecraft:redstone", 4));
        assertEquals(List.of(new Cost("reverie_dreams:red_orb", 6), new Cost("reverie_dreams:green_orb", 2)),
                full.refunds());
        assertTrue(new DanmakuUpgrades(1, 1, 1, 1, 1).refunds().isEmpty());
        int[] spent = {0, 0, 1, 3, 7, 13};
        for (int p = 0; p <= 5; p++) for (int v = 0; v <= 4; v++) for (int s = 0; s <= 2; s++)
            for (int r = 0; r <= 3; r++) for (int a = 0; a <= 3; a++) {
                if (p + v + s + r + a > 10) continue;
                var ranks = new DanmakuUpgrades(p, v, s, r, a);
                assertEquals((spent[p] + spent[v] + spent[s] + spent[r] + spent[a]) / 2,
                        ranks.refunds().stream().mapToInt(Cost::amount).sum(), ranks.toString());
            }
    }

    @Test
    void rankedStatsAreDerivedFromBaseAndDoNotCompound() {
        var ranks = new DanmakuUpgrades(2, 1, 2, 2, 3);
        assertEquals(1.4 * 1.6 * 3, ranks.damage(3) * 3, EPS);
        assertEquals(1.25, ranks.actualSpeed(1), EPS);
        assertEquals(1, ranks.cooldown(2));
        assertEquals(8, ranks.cooldown(10));
        assertEquals(.55, ranks.spreadFactor(), EPS);
        assertEquals(-3.3, ranks.yawOffset(0), EPS);
        assertEquals(0, ranks.yawOffset(1), EPS);
        assertEquals(3.3, ranks.yawOffset(2), EPS);
    }

    @Test
    void templatesHaveDisjointAcquisitionRoutesAndFixedChestPools() {
        assertEquals(16, Set.copyOf(IDS).size());
        assertNull(fromId("reverie_dreams:fan"));
        assertNull(fromId("foreign:ramp_shot"));
        assertNull(forChest("minecraft:chests/village/village_weaponsmith"));
        assertEquals(WEAVE_SHOT, forChest("minecraft:chests/abandoned_mineshaft"));
        assertEquals(RETURN_ARC, forChest("minecraft:chests/shipwreck_treasure"));
        assertEquals(CORKSCREW_SHOT, forChest("minecraft:chests/end_city_treasure"));
        assertEquals(WALL_RICOCHET, forChest("minecraft:chests/trial_chambers/supply"));
        assertEquals(NEEDLE_PIERCE, forChest("minecraft:chests/pillager_outpost"));
    }

    @Test
    void convergenceAndTimedShotsShareDamageAcrossRoundsAndLanes() {
        var ranks = new DanmakuUpgrades(0, 0, 2, 3, 2);
        for (var type : PlayerTrajectoryType.values()) {
            var volley = PlayerTrajectory.plan(type, 0, 0, 1, 3, 3, ranks, 6);
            int rounds = type == BEAT_BURST || type == LANE_SWEEP ? 3 : 1;
            assertEquals(rounds, volley.rounds().size());
            assertEquals(rounds == 3 ? 2 : 0, volley.interval());
            int size = type == PROXIMITY_SEED ? 1 : type == RANGE_CONVERGENCE ? 6 : 3;
            for (var round : volley.rounds()) assertEquals(size, round.size(), type.name());
        }
        var spread = PlayerTrajectory.plan(LANE_SWEEP, 0, 0, 1, 3, 1, NONE, 10);
        assertEquals(3, spread.interval());
        assertEquals(1, spread.rounds().getFirst().getFirst().damage());
        assertEquals(-Math.sin(Math.toRadians(12)), spread.rounds().getFirst().getFirst().velocity().x(), EPS);
        assertEquals(1, PlayerTrajectory.plan(BEAT_BURST, 0, 0, 1, 3, 1, NONE, 1).interval());
        var pair = PlayerTrajectory.plan(RANGE_CONVERGENCE, 0, 0, 1, 3, 1, NONE, 10).rounds().getFirst();
        for (var shot : pair) {
            var at = shot.offset().add(shot.velocity().scale(10 / shot.velocity().z()));
            assertEquals(0, at.x(), EPS);
            assertEquals(10, at.z(), EPS);
            assertEquals(1.5, shot.damage(), EPS);
        }
        assertThrows(IllegalArgumentException.class, () -> PlayerTrajectory.plan(RAMP_SHOT, 0, 0, 0, 1, 1, NONE, 1));
    }

    @Test
    void motionSegmentsSwitchOnTheSourceTickAndWavesCloseAfterTwelveSteps() {
        var aim = PlayerTrajectory.Frame.of(0, 0);
        assertEquals(.45 + .75 / 8, PlayerTrajectory.step(RAMP_SHOT, aim, 1, 0, aim.forward()).length(), EPS);
        assertEquals(1.2, PlayerTrajectory.step(RAMP_SHOT, aim, 1, 8, aim.forward()).length(), EPS);
        assertEquals(4, PlayerTrajectory.step(RAMP_SHOT, aim, 4, 8, aim.forward()).length(), EPS);
        assertEquals(.8, PlayerTrajectory.step(RETURN_ARC, aim, 1, 6, aim.forward()).z(), EPS);
        assertEquals(-.8, PlayerTrajectory.step(RETURN_ARC, aim, 1, 15, aim.forward()).z(), EPS);
        assertEquals(-Math.sin(Math.toRadians(63)), PlayerTrajectory.step(PLUNGE_SHOT, aim, 1, 8, aim.forward()).y(), EPS);
        assertEquals(-.065, PlayerTrajectory.step(LOB_SHOT, aim, 1, 0, aim.forward()).y(), EPS);
        for (var type : List.of(WEAVE_SHOT, CORKSCREW_SHOT)) {
            V sum = new V(0, 0, 0);
            for (int tick = 0; tick < 12; tick++) sum = sum.add(PlayerTrajectory.step(type, aim, 1, tick, aim.forward()));
            assertEquals(0, sum.x(), EPS);
            assertEquals(0, sum.y(), EPS);
            assertEquals(12, sum.z(), EPS);
        }
    }
}

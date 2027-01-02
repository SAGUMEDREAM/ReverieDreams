package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.FLANK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.LANCE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.LASER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.TRAP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossKitTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void allRotationsAreReachableAndDoNotReplaceTheFollowingCombo() {
        var skills = EnumSet.noneOf(BossKit.Skill.class);
        var passives = EnumSet.noneOf(BossKit.Passive.class);
        assertEquals(98, BossRoster.entries().size());
        for (var id : BossRoster.entries().keySet()) {
            var kit = BossKit.forRole(id);
            assertEquals(3, Set.copyOf(kit.rotation()).size(), id);
            skills.addAll(kit.rotation());
            passives.addAll(kit.passives());
            var logic = new BossTactics(kit);
            assertNull(logic.choose(47, 0));
            for (int i = 0; i < 6; i++) {
                int at = 60 + 120 * i;
                var skill = logic.choose(at, 1);
                assertEquals(kit.rotation().get(i % 3), skill, id);
                assertTrue(skill.windup >= 18 && skill.recovery >= 15, id);
                assertNull(logic.choose(at + skill.duration(), 0), id);
            }
        }
        assertEquals(EnumSet.allOf(BossKit.Skill.class), skills);
        assertEquals(EnumSet.allOf(BossKit.Passive.class), passives);
        assertThrows(IllegalArgumentException.class, () -> BossKit.forRole("unregistered"));
    }

    @Test void pressureNeedsRealDamageAndProtectionCannotBeChained() {
        var tactics = new BossTactics(BossKit.forRole("youmu"));
        assertFalse(tactics.hit(0, 0, 100));
        assertEquals(100, tactics.poise());
        assertFalse(tactics.hit(1, 20, 100));
        assertFalse(tactics.hit(11, 20, 100));
        assertTrue(tactics.counter(21));
        assertTrue(tactics.staggered(60));
        assertFalse(tactics.staggered(61));
        for (int i = 22; i < 141; i++) assertFalse(tactics.counter(i));
        assertEquals(100, tactics.poise());
        assertFalse(tactics.counter(141));
        assertEquals(60, tactics.poise());
        for (int i = 142; i < 330; i++) tactics.observe(i, 6, .1, 0, false, 0);
        assertEquals(100, tactics.poise());
    }

    @Test void rememberedHabitsHaveDifferentCountersAndExpireOnRetarget() {
        for (var habit : BossTactics.Habit.values()) {
            if (habit == BossTactics.Habit.NONE) continue;
            var logic = new BossTactics(BossKit.forRole("marisa"));
            for (int i = 0; i <= 50; i++) {
                double distance = switch (habit) { case CLOSE -> 2; case DISTANT -> 13; default -> 6; };
                logic.observe(i, distance, habit == BossTactics.Habit.STATIC ? 0 : .12,
                        habit == BossTactics.Habit.CIRCLING ? -.12 : 0,
                        habit == BossTactics.Habit.SHIELD, habit == BossTactics.Habit.DASHING ? i / 20 : 0);
            }
            assertEquals(habit, logic.habit(50));
            logic.forgetTarget();
            assertEquals(BossTactics.Habit.NONE, logic.habit(50));
        }
        var logic = new BossTactics(BossKit.forRole("marisa"));
        for (int i = 0; i < 45; i++) logic.observe(i, 7, .1, 0, true, 0);
        assertEquals(LASER, logic.choose(50, 0));
        assertEquals(FLANK, logic.choose(160, 0));
        assertEquals(LANCE, logic.choose(270, 0));
        assertEquals(TRAP, logic.choose(440, 1));
    }

    @Test void interruptBonusDoesNotCountAsAGrazeOrEraseHits() {
        var score = new SpellScore();
        score.hit();
        score.phaseCleared();
        int before = score.points(true);
        score.interruptCast();
        assertEquals(before + 150, score.points(true));
        assertEquals(0, score.grazes());
        assertFalse(score.captured(true));
        for (int i = 0; i < 100; i++) score.interruptCast();
        assertEquals(before + 6000, score.points(true));
    }
}

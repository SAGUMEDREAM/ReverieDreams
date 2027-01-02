package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossTimeline.State.BREAK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossTimeline.State.EXPIRED;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossTimeline.State.FAILED;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossTimeline.State.SPELL;

class BossCoverTest {
    @BeforeAll static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private BossTimeline timeline(boolean stage) {
        var plan = BossTuning.field(BossRoster.entries().values().iterator().next(), BossPlan.Difficulty.NORMAL);
        var spell = plan.bars().stream().filter(BossPlan.Bar::spell).findFirst().orElseThrow();
        var bar = new BossPlan.Bar(true, spell.card(), 100, 10, 30, false);
        return new BossTimeline(new BossPlan(plan.entry(), plan.difficulty(), plan.signature(), List.of(bar), stage));
    }

    @Test void peekingAndPhaseReset() {
        var cover = new BossCover();
        for (int i = 0; i < 19; i++) cover.observe(true);
        assertFalse(cover.sheltered());
        cover.observe(true);
        assertTrue(cover.sheltered());
        cover.observe(false);
        assertFalse(cover.sheltered());
        cover.observe(true);
        assertTrue(cover.sheltered());
        for (int i = 0; i < 30; i++) cover.observe(true);
        assertTrue(cover.prolonged());
        cover.reset();
        assertFalse(cover.sheltered());
    }

    @Test void oneVisibleAllyResumesDeadlineWithoutReplayingAttacks() {
        var clock = timeline(true);
        var a = new BossCover();
        var b = new BossCover();
        clock.tick(0, false);
        for (int i = 1; i <= 120; i++) {
            if (i % 4 == 0) {
                a.observe(true);
                b.observe(i < 100);
            }
            assertEquals(i == 120 ? EXPIRED : SPELL, clock.tick(i, false, a.sheltered() && b.sheltered()));
        }
        assertEquals(120, clock.age(120));
        assertEquals(100, clock.progress(120));
    }

    @Test void boundedHoldAndBreakPriority() {
        var clock = timeline(true);
        clock.tick(0, false);
        assertEquals(SPELL, clock.tick(599, false, true));
        assertEquals(FAILED, clock.tick(600, false, true));
        var tie = timeline(true);
        tie.tick(0, false);
        assertEquals(BREAK, tie.tick(600, true, true));
        var room = timeline(false);
        room.tick(0, false);
        assertEquals(EXPIRED, room.tick(100, false, true));
    }
}

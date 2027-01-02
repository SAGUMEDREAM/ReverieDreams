package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Blow;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Step;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Strike;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Volley;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossComboTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void rosterOwnsDistinctTimedChainsAndOnlyFightersCanStrike() {
        var contact = new HashSet<String>();
        var cues = new HashSet<List<?>>();
        var sequences = new HashSet<List<Step>>();
        var shots = EnumSet.noneOf(Formation.class);
        var blows = EnumSet.noneOf(Blow.class);
        for (var entry : BossRoster.entries().values()) {
            var id = entry.id();
            var combo = BossCombos.forRole(id);
            assertTrue(cues.add(List.of(combo.trail(), combo.call(), combo.finish())), id);
            assertTrue(sequences.add(combo.steps()), id);
            assertTrue(combo.steps().getLast().recovery() >= 13, id);
            if (combo.hasContact()) contact.add(id);
            int duration = 0;
            int maximumShots = 0;
            for (Step step : combo.steps()) {
                assertTrue(step.windup() >= 6 && step.active() > 0 && step.recovery() >= 3, id);
                duration += step.duration();
                if (step instanceof Strike hit) {
                    blows.add(hit.blow());
                    if (hit.blow().travels()) assertTrue(hit.windup() >= 8, id);
                } else {
                    var volley = (Volley) step;
                    shots.add(volley.formation());
                    int sources = switch (volley.formation()) {
                        case PETALS, SCISSORS, GATE, CROSS -> 2;
                        case CHORD -> 3;
                        default -> 1;
                    };
                    maximumShots += sources * volley.waves() * (volley.lanes() + BossPlan.Difficulty.LUNATIC.spread + 1);
                }
            }
            assertTrue(maximumShots <= 96, id + " truncates a formation at " + maximumShots);
            for (var tier : BossPlan.Difficulty.values()) {
                var plan = BossTuning.field(entry, tier);
                for (var bar : plan.bars()) if (!bar.spell())
                    assertTrue(duration + 2 * bar.cadence() < bar.ticks(), id + " " + tier);
            }
        }
        assertEquals(98, sequences.size());
        assertEquals(EnumSet.allOf(Formation.class), shots);
        assertEquals(EnumSet.allOf(Blow.class), blows);
        assertEquals(Set.of("meirin", "sakuya", "remilia", "flandre", "chen", "youmu", "ran", "reimu",
                "huziwara_no_mokou", "aya", "onozuka_komachi", "moriya_suwako", "hoshiguma_yugi",
                "kaenbyou_rin", "komeiji_koishi", "tatara_kogasa", "ichirin_unzan", "mizuhashi_murasa",
                "toramaru_shou", "hijiri_byakuren", "miyako_yoshika", "imaizumi_kagerou", "sakata_nemuno",
                "komano_aunn", "ushizaki_urumi", "kurokoma_saki", "himemushi_momoyo"), contact);
        assertThrows(IllegalArgumentException.class, () -> BossCombos.forRole("missing"));
    }

    private static AABB body(double x, double y, double z) {
        return new AABB(x - .3, y, z - .3, x + .3, y + 1.8, z + .3);
    }

    private static BossMelee attack(Blow blow) {
        return new BossMelee(new Strike(blow, 10, 4, 4, .48, 3, 18),
                Vec3.ZERO, new Vec3(0, 0, 4), new Vec3(0, 0, 1), 1);
    }

    @Test void chargeSweepsOnlyActualTravelIncludingDiagonalAndHeight() {
        var hit = attack(Blow.DASH);
        Vec3 end = new Vec3(3, 0, 3);
        assertTrue(hit.intersects(body(1.4, 0, 1.4), Vec3.ZERO, end, 0));
        assertFalse(hit.intersects(body(.1, 0, 2.7), Vec3.ZERO, end, 0));
        assertFalse(hit.intersects(body(1.4, 2, 1.4), Vec3.ZERO, end, 0));
        assertFalse(hit.intersects(body(1, 0, 1), Vec3.ZERO, Vec3.ZERO, 0));
        assertTrue(attack(Blow.DIVE).path(.5).y > 1);
    }

    @Test void thrustIsNarrowSweepHasABlindSideAndStompCanBeJumped() {
        var thrust = attack(Blow.THRUST);
        var sweep = attack(Blow.SLASH);
        assertTrue(thrust.intersects(body(0, 0, 2), Vec3.ZERO, Vec3.ZERO, 0));
        assertFalse(thrust.intersects(body(1.5, 0, 2), Vec3.ZERO, Vec3.ZERO, 0));
        boolean side = false;
        for (int t = 0; t < 4; t++) {
            side |= sweep.intersects(body(1.5, 0, 2), Vec3.ZERO, Vec3.ZERO, t);
            assertFalse(sweep.intersects(body(0, 0, -1.6), Vec3.ZERO, Vec3.ZERO, t));
        }
        assertTrue(side);
        var quake = attack(Blow.STOMP);
        assertTrue(quake.intersects(body(1, 0, -2), Vec3.ZERO, Vec3.ZERO, 0));
        assertFalse(quake.intersects(body(1, 1, -2), Vec3.ZERO, Vec3.ZERO, 0));
        assertFalse(quake.intersects(body(3.5, 0, 3.5), Vec3.ZERO, Vec3.ZERO, 0));
    }
}

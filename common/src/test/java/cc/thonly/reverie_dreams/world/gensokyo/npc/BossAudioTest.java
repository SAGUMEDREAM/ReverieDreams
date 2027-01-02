package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BossAudioTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void firingChoicesCoverEveryBossAndCard() {
        var roster = BossRoster.entries();
        assertEquals(98, roster.size());
        var seen = new HashSet<String>();
        var voices = EnumSet.noneOf(DuelSound.class);
        for (var boss : roster.values()) {
            var type = boss.bullet().getPath();
            for (var style : BossRoster.Style.values()) {
                assertNotNull(DuelSound.normal(type, style, 5));
            }
            assertNotNull(DuelSound.signature(boss.signature().technique(), type));
            for (var spell : boss.deck().repertoire()) {
                if (spell.patternFactory() != null || !seen.add(spell.id().toString())) continue;
                var card = DuelPatterns.require(spell.id());
                for (int beat = 0; beat < 24; beat++) {
                    int count = 0;
                    DuelPatterns.Shot first = null;
                    for (int lane = 0; lane < card.lanes(); lane++) {
                        var shot = card.plot(lane, beat);
                        if (shot == null) continue;
                        if (first == null) first = shot;
                        count++;
                    }
                    assertNotNull(first);
                    voices.add(DuelSound.volley(card.type().getPath(), first.motion(), count, card.interval(beat)));
                }
            }
        }
        assertEquals(253, seen.size());
        assertEquals(EnumSet.of(DuelSound.NEEDLE, DuelSound.FAN, DuelSound.ORB, DuelSound.BURST, DuelSound.BEAM), voices);
    }

    @Test void separatesTightStreamsHeavyWavesAndLasers() {
        assertEquals(DuelSound.FAN, DuelSound.projectile("medium_orb"));
        assertEquals(DuelSound.NEEDLE, DuelSound.normal("medium_orb", BossRoster.Style.RIPOSTE, 5));
        assertEquals(DuelSound.NEEDLE, DuelSound.signature(BossSignature.Technique.ECLIPSE, "medium_orb"));
        assertEquals(DuelSound.NEEDLE, DuelSound.volley("medium_orb", List.of(), 4, 5));
        assertEquals(DuelSound.FAN, DuelSound.volley("yin_yang", List.of(), 4, 5));
        assertEquals(DuelSound.ORB, DuelSound.volley("yin_yang", List.of(), 4, 18));
        assertEquals(DuelSound.NEEDLE, DuelSound.volley("throwing_knife", List.of(), 14, 6));
        assertEquals(DuelSound.FAN, DuelSound.volley("amulet", List.of(), 5, 10));
        assertEquals(DuelSound.ORB, DuelSound.volley("amulet", List.of(DuelPatterns.hold(6, 10)), 5, 10));
        assertEquals(DuelSound.BURST, DuelSound.volley("star", List.of(), 12, 22));
        assertEquals(DuelSound.BEAM, DuelSound.volley("short_laser", List.of(), 12, 22));
    }
}

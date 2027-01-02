package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossBrainTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static BossBrain.Observation input(int s, int t) {
        int a = t % 8;
        boolean walk = s >= 3 && s < 8, vary = s == 5;
        return new BossBrain.Observation(0, false, false, vary ? 1 - .11 * a : s == 10 ? .2 : 1,
                s == 1 ? 2 : s == 2 ? 10 : vary ? 2 + 1.5 * a : 6,
                vary ? (a - 4) * 1.6 : s == 6 ? 5 : s == 7 ? t % 2 == 0 ? -4 : 4 : walk ? 3 : 0,
                walk ? (s == 3 ? .16 : t % 2 == 1 ? .18 : -.18) : 0,
                vary ? (a - 3) * .06 : s == 8 ? -.13 : s == 9 ? .17 : 0,
                s == 4 || s == 10 || vary && a < 4, s == 11 || vary && a < 5,
                vary ? t / 5 : 0, vary ? t / 2 : 0, vary ? t / 11 : 0, vary ? t / 4 : 0);
    }

    @Test void allBrainsReactWithoutIdenticalTracesOrStuckActions() {
        var classes = new HashSet<Class<?>>();
        var signatures = new HashSet<List<BossBrain.Move>>();
        assertEquals(98, BossRoster.entries().size());
        for (String id : BossRoster.entries().keySet()) {
            assertTrue(classes.add(BossBrain.create(id).getClass()), id);
            var trace = new ArrayList<BossBrain.Move>();
            var scenarios = new HashSet<List<BossBrain.Move>>();
            for (int s = 0; s < 12; s++) {
                var brain = BossBrain.create(id);
                int start = trace.size();
                for (int t = 0; t < 32; t++) {
                    trace.add(Objects.requireNonNull(brain.next(input(s, t))));
                    assertTrue(brain.repeats < 5, id + " scenario " + s + " stuck on " + brain.last);
                }
                scenarios.add(List.copyOf(trace.subList(start, trace.size())));
            }
            assertTrue(scenarios.size() >= 2, id);
            assertTrue(new HashSet<>(trace).size() >= 3, id);
            assertTrue(signatures.add(trace), id);
        }
    }

    @Test void twoPlayersCanFightTheSameCharacterWithoutSharingMemory() {
        for (String id : BossRoster.entries().keySet()) {
            var control = BossBrain.create(id);
            var one = BossBrain.create(id);
            var two = BossBrain.create(id);
            assertNotSame(one, two);
            var expected = new ArrayList<BossBrain.Move>();
            for (int i = 0; i < 32; i++) expected.add(control.next(input(5, i)));
            for (int i = 0; i < 32; i++) {
                two.next(input(i % 4, i));
                assertEquals(expected.get(i), one.next(input(5, i)), id);
            }
            one.next(new BossBrain.Observation(1, true, true, 1, 6, 0, 0, 0, false, false, 2, 4, 6, 8));
            assertTrue(one.first && one.spell && !one.hurt && !one.bomb && !one.dash, id);
            assertEquals(1, one.round, id);
            assertEquals(32, two.round, id);
        }
    }

    @Test void locationsArePrivateAndNeverReuseAnotherCrop() {
        var ids = new HashSet<Object>();
        var sites = new HashSet<String>();
        for (String id : BossRoster.entries().keySet()) {
            var site = BossSite.of(id);
            var map = site.map();
            assertEquals(id, site.role());
            assertTrue(ids.add(map.structure()), id);
            assertTrue(sites.add(site.location() + site.offset()), id);
            assertFalse(map.canPreview(UUID.randomUUID(), false), id);
            assertEquals(ChallengeArenaMap.Access.PREVIEW, map.access());
            var scene = new ArenaPool.Scene(map, null, site);
            assertFalse(scene.matches(scene));
            var lease = new ArenaPool.Lease(0, UUID.randomUUID(), scene);
            boolean garden = Set.of("youmu", "yuyuko", "yakumo_yukai").contains(id);
            assertEquals(garden, site.terrain() == BossSite.Terrain.NETHERWORLD);
            assertEquals(garden, !ArenaProtection.field(0).equals(lease.dimension()));
            assertEquals(site.radius(), map.radius());
            var center = new BlockPos(17, 735, -23);
            var bounds = BossStageCopy.bounds(center, -64, 1087, site.radius());
            assertEquals(site.width(), bounds.getXsize());
            assertEquals(site.width(), bounds.getZsize());
            assertEquals(1152, bounds.getYsize());
            for (int edge : new int[]{-site.radius(), site.radius() - 1}) {
                assertTrue(bounds.contains(center.offset(edge, 64, edge).getCenter()), id);
                assertTrue(bounds.contains(center.offset(edge, -64, edge).getCenter()), id);
                assertFalse(bounds.contains(center.offset(edge + Integer.signum(edge), 0, edge).getCenter()), id);
            }
        }
    }

    @Test void fieldRefusesStorageButAllowsOrdinaryBlocks() {
        for (var block : List.of(Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.ENDER_CHEST, Blocks.BARREL,
                Blocks.SHULKER_BOX, Blocks.HOPPER, Blocks.FURNACE, Blocks.DISPENSER, Blocks.DECORATED_POT))
            assertTrue(ArenaProtection.container(block.defaultBlockState()), block.toString());
        for (var block : List.of(Blocks.COBBLESTONE, Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.TORCH))
            assertFalse(ArenaProtection.container(block.defaultBlockState()), block.toString());
    }
}

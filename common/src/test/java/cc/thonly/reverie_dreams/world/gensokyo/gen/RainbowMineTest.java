package cc.thonly.reverie_dreams.world.gensokyo.gen;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RainbowMineTest {
    private static CavePlan plan;

    @BeforeAll static void prepare() throws Exception {
        GensokyoOreGenerationTest.bootstrap();
        plan = RainbowMine.build();
    }

    @Test void gradesMeetAtFlatLandingsWithStairsFacingUphill() {
        int distance = 0;
        for (var d : RainbowMine.DRIFTS) {
            distance += d.length();
            for (int i = d.start(); i <= d.end(); i++) {
                int y = d.floor(i);
                int delta = Math.max(d.floor(i - 1), d.floor(i + 1)) - y;
                assertTrue(delta <= 1);
                for (int w = -1; w <= 1; w++) {
                    int x = d.x(i, w), z = d.z(i, w);
                    var floor = plan.at(x, y, z);
                    assertNotNull(floor);
                    assertFalse(floor.isAir());
                    BlockPos foot = new BlockPos(x, y + 1, z);
                    if (foot.getX() == MineFittings.SEAM.getX() && Math.abs(z - 5988) <= 1
                            || foot.getZ() == MineFittings.GRILLE.getZ() && Math.abs(x - 4352) <= 1) {
                        assertEquals(0, delta);
                        continue;
                    }
                    var step = plan.at(x, y + 1, z);
                    if (delta == 1) {
                        assertTrue(step.is(Blocks.POLISHED_ANDESITE_STAIRS), foot.toString());
                        assertEquals(d.uphill(), step.getValue(StairBlock.FACING));
                    } else assertTrue(step.isAir(), foot.toString());
                    assertTrue(plan.at(x, y + 2, z).isAir(), foot.toString());
                    assertTrue(plan.at(x, y + 3, z).isAir(), foot.toString());
                }
            }
        }
        assertEquals(252, distance);
    }

    @Test void bothIronShuttersHaveMatchingHalvesAndAFullSill() {
        for (BlockPos base : new BlockPos[]{MineFittings.SEAM, MineFittings.GRILLE}) {
            var sill = plan.at(base.getX(), base.getY() - 1, base.getZ());
            assertTrue(sill.is(Blocks.POLISHED_ANDESITE));
            var lower = plan.at(base.getX(), base.getY(), base.getZ());
            assertTrue(lower.is(Blocks.IRON_DOOR));
            assertFalse(lower.getValue(DoorBlock.OPEN));
            assertEquals(DoubleBlockHalf.LOWER, lower.getValue(DoorBlock.HALF));
            assertEquals(lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
                    plan.at(base.getX(), base.getY() + 1, base.getZ()));
            for (int side : new int[]{-1, 1}) {
                var neighbor = base.relative(lower.getValue(DoorBlock.FACING), side);
                for (int y = 0; y < 2; y++) {
                    assertTrue(plan.at(neighbor.getX(), neighbor.getY() + y, neighbor.getZ()).isAir(),
                            "A stair beside the lintel can trap the player at " + neighbor);
                }
            }
        }
    }

    @Test void everyInteractionHasTheCorrectSocketAndDoesNotClaimOtherSites() {
        for (MineStation site : MineStation.values()) {
            var pos = site.pos;
            assertEquals(site, MineStation.at(pos));
            assertTrue(plan.at(pos.getX(), pos.getY(), pos.getZ()).is(site.block), site.name());
            assertTrue(plan.at(pos.getX(), pos.getY() - 1, pos.getZ()).is(Blocks.WAXED_CHISELED_COPPER));
        }
        assertNull(plan.at(4368, 823, 6070));
        assertNull(plan.at(4390, 823, 6070));
        assertNull(plan.at(4430, 807, 6070));
    }

    @Test void portalHasPitchedTileCoursesAndAnOpenVerge() {
        for (int x = 4366; x <= 4371; x++) {
            var ridge = plan.at(x, 834, 6048);
            assertTrue(ridge.is(Blocks.DEEPSLATE_TILE_SLAB));
            assertEquals(SlabType.BOTTOM, ridge.getValue(SlabBlock.TYPE));
            for (int side : new int[]{-1, 1}) {
                var towardRidge = side < 0 ? Direction.SOUTH : Direction.NORTH;
                for (int offset = 1; offset <= 3; offset++) {
                    var course = plan.at(x, 834 - offset, 6048 + side * offset);
                    assertTrue(course.is(Blocks.DEEPSLATE_TILE_STAIRS));
                    assertEquals(towardRidge, course.getValue(StairBlock.FACING));
                    assertEquals(Half.BOTTOM, course.getValue(StairBlock.HALF));
                }
                int eave = 6048 + side * 4;
                assertTrue(plan.at(x, 831, eave).is(Blocks.DEEPSLATE_TILE_SLAB));
                var support = plan.at(x, 830, eave);
                if (x % 2 == 0) {
                    assertTrue(support.is(Blocks.DARK_OAK_STAIRS));
                    assertEquals(Half.TOP, support.getValue(StairBlock.HALF));
                    assertEquals(towardRidge, support.getValue(StairBlock.FACING));
                } else assertNull(support);
            }
        }
    }

    @Test void entranceHasTwoAscendingStepsAndOpenHeadroom() {
        for (int z = 6047; z <= 6049; z++) {
            for (int x = 4370; x <= 4371; x++) {
                int y = x == 4370 ? 825 : 824;
                assertEquals(Direction.WEST, plan.at(x, y, z).getValue(StairBlock.FACING));
                assertTrue(plan.at(x, y + 1, z).isAir());
                assertTrue(plan.at(x, y + 2, z).isAir());
            }
        }
    }

    @Test void surveyAndClaimArePersonalButTheReturningWindIsShared() {
        var ledger = new MineLedger(false, Map.of());
        UUID owner = UUID.randomUUID();
        UUID guest = UUID.randomUUID();
        var trained = ledger.card(owner).mark(MineLedger.SOUND | MineLedger.STONE | MineLedger.JEWEL | MineLedger.HOLLOW);
        assertTrue(trained.trained());
        assertFalse(trained.mark(MineLedger.VENT).payable());
        var cleared = trained.mark(MineLedger.FOUND | MineLedger.CLEARED);
        assertFalse(cleared.payable());
        var ready = cleared.mark(MineLedger.VENT);
        assertTrue(ready.payable());
        assertEquals(ready, ready.next().next().next().next());
        ledger.save(owner, ready.next().mark(MineLedger.PAID | MineLedger.RUBBING));
        var data = MineLedger.CODEC.encodeStart(JsonOps.INSTANCE, ledger).getOrThrow();
        var restored = MineLedger.CODEC.parse(JsonOps.INSTANCE, data).getOrThrow();
        assertTrue(restored.ventilated());
        assertEquals(ledger.card(owner), restored.card(owner));
        assertFalse(restored.card(owner).payable());
        assertEquals(MineLedger.Card.EMPTY, restored.card(guest));
    }
}

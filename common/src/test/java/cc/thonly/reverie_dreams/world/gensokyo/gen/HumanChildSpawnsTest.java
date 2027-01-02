package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.settlement.HumanFamily;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HumanChildSpawnsTest {
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }

    private List<StructureTemplate.StructureBlockInfo> beds() {
        var blocks = new ArrayList<StructureTemplate.StructureBlockInfo>();
        var state = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        for (int z : new int[]{2, 5}) {
            blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(1, 1, z), state.setValue(BedBlock.PART, BedPart.FOOT), null));
            blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(2, 1, z), state.setValue(BedBlock.PART, BedPart.HEAD), null));
        }
        return blocks;
    }

    @Test void onlySomeHomesGainChildrenAndEveryAdultBedIdentityIsRetained() {
        int families = 0, singles = 0;
        var origin = new BlockPos(100, 664, 200);
        var dimension = Identifier.parse("reverie_dreams:gensokyo");
        for (int n = 0; n < 90; n++) {
            var anchor = new GensokyoMapData.Anchor(Identifier.parse("reverie_dreams:human_village_lot_" + n),
                    "template", Identifier.parse("reverie_dreams:gensokyo/human_village_house_b"),
                    null, origin, "NONE", "NONE", 1, 1);
            var actual = HumanResidenceSpawns.beds(anchor, beds());
            var reversed = new ArrayList<>(beds()); Collections.reverse(reversed);
            assertEquals(actual, HumanResidenceSpawns.beds(anchor, reversed));
            assertEquals(2, actual.size(), "children never replace an adult bed");
            assertNull(actual.get(1).children(), "one birth owner per house even across chunks");
            for (var bed : actual) {
                String oldMarker = "human_residence_v1:" + bed.head().getX() + "," + bed.head().getY() + "," + bed.head().getZ();
                assertEquals(UUID.nameUUIDFromBytes(("42|" + dimension + "|" + oldMarker).getBytes(StandardCharsets.UTF_8)),
                        bed.residentId(42, dimension), "existing adult UUIDs cannot change");
            }
            var plan = actual.getFirst().children();
            if (plan == null) { singles++; continue; }
            families++;
            assertEquals(actual.stream().map(HumanResidenceSpawns.Bed::head).toList(), plan.guardians());
            assertTrue(plan.count() >= 1 && plan.count() <= 2);
            assertNotEquals(plan.childId(42, dimension, 0), actual.getFirst().residentId(42, dimension));
            assertNotEquals(plan.childId(42, dimension, 0), plan.childId(42, dimension, 1));
            assertNotEquals(plan.childId(42, dimension, 0), plan.childId(43, dimension, 0));
        }
        assertTrue(families >= 20 && families <= 40 && singles >= 40, "a stable minority of homes has extra children");
    }

    @Test void familyCodecRetainsActualGuardiansAndImmutableHome() {
        var pos = new BlockPos.MutableBlockPos(12, 665, 34);
        var parents = new ArrayList<>(List.of(UUID.randomUUID(), UUID.randomUUID()));
        var family = new HumanFamily(UUID.randomUUID(), pos, parents);
        pos.set(0, 0, 0); parents.clear();
        assertEquals(new BlockPos(12, 665, 34), family.home());
        var encoded = HumanFamily.CODEC.encodeStart(JsonOps.INSTANCE, family).getOrThrow();
        assertEquals(family, HumanFamily.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
        assertThrows(IllegalArgumentException.class, () -> new HumanFamily(UUID.randomUUID(), BlockPos.ZERO, List.of()));
    }
}

package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HumanResidenceSpawnsTest {
    private static final Identifier HOME = Identifier.parse("reverie_dreams:gensokyo/human_village_house_b");
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }

    private List<StructureTemplate.StructureBlockInfo> pair() {
        var state = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        return List.of(new StructureTemplate.StructureBlockInfo(new BlockPos(1, 2, 3), state.setValue(BedBlock.PART, BedPart.FOOT), null),
                new StructureTemplate.StructureBlockInfo(new BlockPos(2, 2, 3), state.setValue(BedBlock.PART, BedPart.HEAD), null));
    }

    @Test void oneResidentPerCompleteBedNotPerHalf() {
        var beds = HumanResidenceSpawns.beds(HOME, pair(), new BlockPos(100, 640, 200));
        assertEquals(1, beds.size());
        assertEquals(new BlockPos(102, 642, 203), beds.getFirst().head());
        assertEquals(new BlockPos(101, 642, 203), beds.getFirst().foot());
    }

    @Test void allRotationsAndMirrorsPreservePairAndWorldPosition() {
        for (var mirror : Mirror.values()) for (var rotation : Rotation.values()) {
            var transformed = pair().stream().map(b -> new StructureTemplate.StructureBlockInfo(
                    StructureTemplate.transform(b.pos(), mirror, rotation, BlockPos.ZERO), b.state().mirror(mirror).rotate(rotation), null)).toList();
            var origin = new BlockPos(-50, 650, -80);
            var beds = HumanResidenceSpawns.beds(HOME, transformed, origin);
            assertEquals(1, beds.size(), mirror + " " + rotation);
            assertEquals(StructureTemplate.transform(new BlockPos(2, 2, 3), mirror, rotation, BlockPos.ZERO).offset(origin), beds.getFirst().head());
            assertEquals(beds.getFirst().head().relative(beds.getFirst().facing().getOpposite()), beds.getFirst().foot());
        }
    }

    @Test void brokenMismatchedAndNonHumanBedsDoNotCreateResidents() {
        assertTrue(HumanResidenceSpawns.beds(HOME, pair().subList(1, 2), BlockPos.ZERO).isEmpty());
        var wrong = new ArrayList<>(pair());
        wrong.set(0, new StructureTemplate.StructureBlockInfo(wrong.getFirst().pos(), Blocks.BLUE_BED.defaultBlockState()
                .setValue(BedBlock.PART, BedPart.FOOT).setValue(BedBlock.FACING, Direction.EAST), null));
        assertTrue(HumanResidenceSpawns.beds(HOME, wrong, BlockPos.ZERO).isEmpty());
        for (String id : List.of("reverie_dreams:gensokyo/old_capital_residence", "addon:gensokyo/human_village_house_b", "reverie_dreams:gensokyo/hakurei_shrine"))
            assertTrue(HumanResidenceSpawns.beds(Identifier.parse(id), pair(), BlockPos.ZERO).isEmpty());
    }

    @Test void stableIdentityIsPerWorldBedAndIndependentOfTemplateOrder() {
        var bed = HumanResidenceSpawns.beds(HOME, pair(), BlockPos.ZERO).getFirst();
        var dimension = Identifier.parse("reverie_dreams:gensokyo");
        assertEquals(bed.residentId(42, dimension), bed.residentId(42, dimension));
        assertNotEquals(bed.residentId(42, dimension), bed.residentId(43, dimension));
        assertNotEquals(bed.residentId(42, dimension), bed.residentId(42, Identifier.parse("minecraft:overworld")));
        var other = new HumanResidenceSpawns.Bed(bed.head().above(), bed.foot().above(), bed.facing());
        assertNotEquals(bed.marker(), other.marker());
        assertNotEquals(bed.residentId(42, dimension), other.residentId(42, dimension));
    }

    @Test void onlyMatchingResidentialLandmarksGetResidentsAndTheInnKeepsItsGuestBeds() {
        var plots = List.of("indigo_works", "gentouza", "apothecary", "festival_square",
                        "wagasa", "bell_tower", "tsukimi_inn").stream()
                .map(name -> Identifier.parse("reverie_dreams:human_village_" + name)).toList();
        var inn = Identifier.parse("reverie_dreams:human_village_tsukimi_inn");
        for (var id : plots) {
            for (var building : plots) {
                var plot = new GensokyoMapData.Anchor(id, "template", building.withPrefix("gensokyo/"),
                        null, BlockPos.ZERO, "NONE", "NONE", 1, 1);
                int expected = !id.equals(inn) && id.equals(building) ? 1 : 0;
                assertEquals(expected, HumanResidenceSpawns.beds(plot, pair()).size());
            }
        }
    }

    @Test void fixedLandmarksNeverReceiveResidentsEvenWhenReusingAHouseTemplate() {
        var origin = new BlockPos(100, 640, 200);
        for (String id : List.of("human_village_lot_502", "human_village_infill_east_1", "human_village_quarter_south_1")) {
            var plot = new GensokyoMapData.Anchor(Identifier.fromNamespaceAndPath("reverie_dreams", id), "template",
                    HOME, null, origin, "NONE", "NONE", 1, 1);
            assertEquals(1, HumanResidenceSpawns.beds(plot, pair()).size(), id);
        }
        for (String name : List.of("seiran_ringo", "hieda", "terakoya", "suzunaan", "geidontei", "kirisame_family", "curio_shop", "house_b")) {
            var fixed = new GensokyoMapData.Anchor(Identifier.parse("reverie_dreams:human_village_" + name), "template",
                    HOME, null, origin, "NONE", "NONE", 1, 1);
            assertTrue(HumanResidenceSpawns.beds(fixed, pair()).isEmpty(), name);
        }
        var addon = new GensokyoMapData.Anchor(Identifier.parse("addon:human_village_lot_502"), "template",
                HOME, null, origin, "NONE", "NONE", 1, 1);
        assertTrue(HumanResidenceSpawns.beds(addon, pair()).isEmpty());
    }
}

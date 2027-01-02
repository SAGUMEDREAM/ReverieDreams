package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoVillageRenewalTest {
    private static Identifier id(String path) { return Identifier.parse("reverie_dreams:" + path); }
    private static GensokyoMapData.Anchor anchor(String name, String template, int x, int z) {
        return new GensokyoMapData.Anchor(id(name), "template", id("gensokyo/" + template), null,
                new BlockPos(x, 665, z), "NONE", "NONE", 1, 1);
    }

    @Test void specialBuildingsAreProtectedButOrdinaryResolvedLotsAreNotLandmarks() {
        for (String name : List.of("suzunaan", "terakoya", "hieda", "mystia_cottage", "kogasa_smithy", "gate_1"))
            assertTrue(GensokyoVillageRenewal.fullProtectedPlot(anchor("human_village_" + name,
                    "human_village_" + (name.equals("gate_1") ? "gate" : name), 7000, 5200)), name);
        for (String name : List.of("lot_1", "infill_east_0", "quarter_rear_0", "frontage_1"))
            assertFalse(GensokyoVillageRenewal.fullProtectedPlot(anchor("human_village_" + name,
                    "human_village_house_b", 7000, 5200)), name);
        for (String name : List.of("wall", "bridge", "dock_landing", "canalworks", "public_realm", "waterfront_realm"))
            assertFalse(GensokyoVillageRenewal.fullProtectedPlot(anchor("human_village_" + name,
                    "human_village_" + name, 7000, 5200)), name);
    }

    @Test void immediateRepeatPenaltyOutweighsDistrictPreference() {
        var position = new BlockPos(7040, 665, 5160);
        var tea = id("gensokyo/human_village_court_tea");
        var family = id("gensokyo/human_village_court_family");
        var neighbour = anchor("human_village_lot_1", "human_village_court_tea", 7045, 5160);
        assertTrue(GensokyoVillageRenewal.preference(family, position, List.of(neighbour))
                > GensokyoVillageRenewal.preference(tea, position, List.of(neighbour)));
        assertEquals(GensokyoVillageRenewal.preference(tea, position, List.of()),
                GensokyoVillageRenewal.preference(tea, position,
                        List.of(anchor("human_village_lot_2", "human_village_court_tea", 7200, 5160))));
    }

    @Test void districtPreferencesAndBreathingPocketsAreDeterministic() {
        assertEquals(GensokyoVillageRenewal.District.RIVERSIDE, GensokyoVillageRenewal.district(new BlockPos(6800, 665, 5180)));
        assertEquals(GensokyoVillageRenewal.District.SCHOOL, GensokyoVillageRenewal.district(new BlockPos(7000, 665, 5000)));
        assertEquals(GensokyoVillageRenewal.District.CRAFT, GensokyoVillageRenewal.district(new BlockPos(7200, 665, 5160)));
        assertEquals(GensokyoVillageRenewal.District.RESIDENTIAL, GensokyoVillageRenewal.district(new BlockPos(7000, 665, 5300)));
        assertEquals(GensokyoVillageRenewal.District.MARKET, GensokyoVillageRenewal.district(new BlockPos(7000, 665, 5160)));
        int pockets = 0;
        for (int x = 6900; x < 7140; x += 24) {
            var p = new BlockPos(x, 665, 5300);
            boolean result = GensokyoVillageRenewal.breathingSpace(p, 42);
            assertEquals(result, GensokyoVillageRenewal.breathingSpace(p, 42));
            if (result) pockets++;
            assertFalse(GensokyoVillageRenewal.breathingSpace(new BlockPos(x, 665, 5160), 42));
        }
        assertTrue(pockets > 0 && pockets < 10);
    }

    @Test void newOriginalsHaveClosedDecksClearDoorsAndDifferentUpperSilhouettes() throws Exception {
        Path root = Path.of(System.getProperty("village.renewal.source-root",
                "src/main/resources/data/reverie_dreams/structure/gensokyo"));
        int checked = 0;
        for (int[] size : List.of(new int[]{13,7},new int[]{11,6},new int[]{9,5},new int[]{8,6},new int[]{7,6},
                new int[]{7,5},new int[]{6,5},new int[]{5,5},new int[]{5,4},new int[]{4,4})) {
            Set<Set<List<Integer>>> silhouettes = new HashSet<>();
            for (String form : List.of("gable", "hip", "lean_to")) {
                Path file = root.resolve("human_village_machiya_" + size[0] + "x" + size[1] + "_" + form + ".nbt");
                assertTrue(Files.isRegularFile(file), file.toString());
                var template = NbtIo.readCompressed(file, NbtAccounter.create(4L * 1024 * 1024));
                var palette = template.getListOrEmpty("palette");
                Map<List<Integer>, String> occupied = new HashMap<>();
                Set<List<Integer>> upper = new HashSet<>();
                for (var raw : template.getListOrEmpty("blocks")) {
                    var block = (CompoundTag) raw;
                    assertFalse(block.contains("nbt"), "Authored shells must not carry block-entity payloads");
                    var pos = block.getListOrEmpty("pos");
                    var xyz = List.of(pos.getIntOr(0,-1),pos.getIntOr(1,-1),pos.getIntOr(2,-1));
                    String name = palette.getCompoundOrEmpty(block.getIntOr("state",-1)).getStringOr("Name","");
                    assertFalse(name.endsWith("_trapdoor") || name.endsWith("_sign"), file + " facade " + xyz);
                    assertNull(occupied.put(xyz, name));
                    if (xyz.get(1) == 5) upper.add(xyz);
                }
                silhouettes.add(upper);
                assertFalse(occupied.get(List.of(size[0]/2,5,size[1]/2)).endsWith("_slab"),
                        "Raised roof centre must not sit below the adjacent stair high edges");
                for (int x=0;x<size[0];x++) for(int z=0;z<size[1];z++) {
                    assertNotNull(occupied.get(List.of(x,0,z)),file.toString());
                    assertNotNull(occupied.get(List.of(x,4,z)),file.toString());
                }
                int front = size[1] >= 5 ? 1 : 0;
                int[] doors = GensokyoVillageMachiya.doors(size[0]);
                for (int door : doors) {
                    String entry = occupied.get(List.of(door,1,front));
                    assertTrue(Set.of("reverie_dreams:fusuma_door", "reverie_dreams:shoji_door", "minecraft:spruce_door")
                            .contains(entry), file + " entrance");
                    assertEquals(entry, occupied.get(List.of(door,2,front)));
                    for (int x : new int[]{door - 1, door + 1})
                        assertNotEquals("reverie_dreams:shoji_pane", occupied.get(List.of(x,2,front)), file + " door jamb");
                    assertEquals("reverie_dreams:shoji_pane", occupied.get(List.of(door,2,size[1]-1)));
                    for(int z=0;z<size[1]-1;z++) if (z != front)
                        for(int y=1;y<=2;y++) assertNull(occupied.get(List.of(door,y,z)),file+" door aisle");
                }
                Map<String, List<Integer>> slots = new HashMap<>();
                for(var point:template.getCompoundOrEmpty("reverie_structure_metadata").getListOrEmpty("function_points")) {
                    var slot = (CompoundTag) point;
                    var p = slot.getListOrEmpty("pos");
                    var xyz = List.of(p.getIntOr(0,-1),p.getIntOr(1,-1),p.getIntOr(2,-1));
                    assertFalse(occupied.containsKey(xyz) || slots.containsValue(xyz), file + " obstructed slot " + xyz);
                    assertNull(slots.put(slot.getStringOr("id",""), xyz));
                }
                if (size[0] == 4) {
                    assertEquals(Set.of("work_0", "lamp_0"), slots.keySet(), "An annex has no shop front");
                } else for (int room = 0; room < doors.length; room++) {
                    var display = slots.get("display_" + room);
                    assertNotNull(display, file + " missing merchandise");
                    int x = display.getFirst();
                    assertEquals(List.of(x,2,0), display);
                    assertEquals(List.of(x,3,0), slots.get("noren_" + room));
                    assertTrue(occupied.get(List.of(x,1,0)).endsWith("_stairs"), file + " counter");
                    assertNotNull(occupied.get(List.of(x,2,1)), file + " open hole behind merchandise");
                    assertTrue(slots.keySet().containsAll(Set.of("work_"+room, "lamp_"+room, "goods_"+room)));
                    assertEquals(5 * doors.length, slots.size(), file + " unexpected shop slots");
                }
                assertTrue(template.getListOrEmpty("entities").isEmpty());
                checked++;
            }
            assertEquals(3,silhouettes.size(),"Three forms must differ in geometry, not just colour");
        }
        assertEquals(30,checked);
    }
}

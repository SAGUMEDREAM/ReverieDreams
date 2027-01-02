package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData.Anchor;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OldCapitalSettlementTest {
    @BeforeAll static void bootstrap() throws Exception { GensokyoOreGenerationTest.bootstrap(); }

    private static BlockPos pos(JsonArray a) {
        return new BlockPos(a.get(0).getAsInt(),a.get(1).getAsInt(),a.get(2).getAsInt());
    }

    @Test void finishedLoftsKeepBothStairLanesClear() throws Exception {
        Path templates=Path.of("src/generated/resources/data/reverie_dreams/structure/gensokyo");
        for (String kind : List.of("residence","residence_inn","teahouse","storehouse","warehouse")) {
            var root=NbtIo.readCompressed(templates.resolve("old_capital_"+kind+".nbt"),NbtAccounter.create(16L*1024*1024));
            var palette=root.getListOrEmpty("palette");
            var blocks=new HashMap<BlockPos,CompoundTag>();
            for (var raw : root.getListOrEmpty("blocks")) {
                var block=(CompoundTag)raw;
                var p=block.getListOrEmpty("pos");
                blocks.put(new BlockPos(p.getIntOr(0,-1),p.getIntOr(1,-1),p.getIntOr(2,-1)),
                        palette.getCompoundOrEmpty(block.getIntOr("state",-1)));
            }
            for (int x : new int[]{5,6}) for (int z=6;z<=11;z++) {
                var floor=new BlockPos(x,Math.clamp(z-6,0,4),z);
                boolean tread=z>=7 && z<=10;
                if (tread) {
                    var stair=blocks.get(floor);
                    assertEquals("minecraft:spruce_stairs",stair.getStringOr("Name",""),kind+" "+floor);
                    assertEquals("south",stair.getCompoundOrEmpty("Properties").getStringOr("facing",""),kind+" "+floor);
                } else assertNotEquals("minecraft:air",blocks.get(floor).getStringOr("Name",""),kind+" "+floor);
                // A standing player's trailing edge still overlaps this tread while stepping up.
                for (int h=1;h<=(tread ? 3 : 2);h++) {
                    var head=floor.above(h);
                    assertEquals("minecraft:air",blocks.get(head).getStringOr("Name",""),kind+" "+head);
                }
            }
        }
    }

    @Test void realLotsStayDisjointAndLeaveThreeThroughStreets() throws Exception {
        var sizes=new HashMap<Identifier,BlockPos>();
        var lots=new ArrayList<Anchor>();
        Path data=Path.of("src/generated/resources/data/reverie_dreams/gensokyo_structure_metadata");
        var map=JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/reverie_dreams/gensokyo/map.json")));
        for (var element:map.getAsJsonObject().getAsJsonArray("anchors")) {
            var a=element.getAsJsonObject();
            var id=Identifier.parse(a.get("id").getAsString());
            if (!id.getPath().startsWith("old_capital_house_")) continue;
            var template=Identifier.parse(a.get("template").getAsString());
            var metadata=JsonParser.parseString(Files.readString(data.resolve(template.getPath()+".json")));
            sizes.put(template,pos(metadata.getAsJsonObject().getAsJsonArray("size")));
            lots.add(new Anchor(id,"template",template,null,pos(a.getAsJsonArray("pos")),
                    a.get("rotation").getAsString(),a.get("mirror").getAsString(),1,1));
        }
        assertEquals(74,lots.size());
        try (var files=Files.list(data.resolve("gensokyo/former_capital"))) {
            for (var file:files.toList()) {
                String name=file.getFileName().toString().replace(".json","");
                var metadata=JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                sizes.put(Identifier.fromNamespaceAndPath("reverie_dreams","gensokyo/former_capital/"+name),pos(metadata.getAsJsonArray("size")));
            }
        }
        // The resident of this lot is placed relative to its anchor.
        var yugi=lots.stream().filter(a->a.id().getPath().equals("old_capital_house_6")).findFirst().orElseThrow();
        var topologies=new HashSet<Set<Long>>();
        for (long seed=0;seed<128;seed++) {
            var plan=OldCapitalSettlement.layout(lots,seed,sizes::get);
            assertEquals(plan,OldCapitalSettlement.layout(lots,seed,sizes::get));
            assertTrue(plan.stream().anyMatch(a->a.id().equals(yugi.id()) && a.pos().equals(yugi.pos())));
            assertEquals(plan.size(),plan.stream().map(Anchor::id).distinct().count());
            var boxes=new ArrayList<BoundingBox>();
            for (var a:plan) {
                var box=GensokyoNaturalCaves.templateBounds(a,sizes.get(a.template()));
                for (var other:boxes) assertFalse(box.intersects(other),()->a.id()+" "+box+" / "+other);
                assertEquals(240,box.minY());
                assertFalse(box.intersects(3917,7784,3923,7856));
                assertFalse(box.intersects(3914,7834,3926,8043),"palace avenue "+a.id());
                if (OldCapitalRows.terraced(a)) {
                    // One lot stands behind the brewery stalls; every other front is on the street line.
                    int middle=sizes.get(a.template()).getX()/2;
                    assertTrue(IntStream.rangeClosed(1,12)
                            .mapToObj(d->new BlockPos(middle,0,-d).rotate(Rotation.valueOf(a.rotation())).offset(a.pos()))
                            .anyMatch(p->GensokyoOldCapitalDistrict.walkway(p.getX(),p.getZ())),"street door "+a.id());
                }
                if (!a.template().getPath().contains("/former_capital/")) for (var b:plan) {
                    if (a!=b && a.pos().getZ()==b.pos().getZ() && Math.abs(a.pos().getX()-b.pos().getX())<=42)
                        assertNotEquals(a.template(),b.template(),a.id()+" and "+b.id()+" seed "+seed);
                }
                boxes.add(box);
            }
            var lanes=OldCapitalSettlement.lanes(boxes);
            assertEquals(5*(55+55+67),lanes.size());
            if (!topologies.contains(lanes)) checkFestival(plan,sizes,boxes,lanes);
            topologies.add(lanes);
        }
        assertEquals(8,topologies.size());
    }

    private static void checkFestival(List<Anchor> lots,Map<Identifier,BlockPos> sizes,List<BoundingBox> boxes,Set<Long> lanes) {
        var yards=new HashMap<Long,OldCapitalFrontage.Yard>();
        var approaches=new HashSet<Long>();
        var exits=new HashSet<Long>();
        for (var lot:lots) {
            var size=sizes.get(lot.template());
            var rotation=Rotation.valueOf(lot.rotation());
            OldCapitalFrontage.planSouthernYards(yards,lot,size);
            int doorway=size.getX()<=9 ? 1 : 2;
            for (int u=-doorway;u<=doorway;u++) for (int v=-20;v<size.getZ()+OldCapitalRows.rearPath(size);v++) {
                var p=new BlockPos(size.getX()/2+u,0,v).rotate(rotation).offset(lot.pos());
                if (v<=4) approaches.add(BlockPos.asLong(p.getX(),0,p.getZ()));
                if (size.getX()<=15 && Math.abs(u)<=1 && v>=size.getZ()) exits.add(BlockPos.asLong(p.getX(),0,p.getZ()));
            }
        }
        var materials=new OldCapitalFestival.Materials(Blocks.LANTERN,Blocks.OCHRE_FROGLIGHT,Blocks.FLOWER_POT,
                Blocks.RED_CARPET,Blocks.DEEPSLATE_TILES,Blocks.DEEPSLATE_TILE_SLAB,
                Blocks.OAK_LOG,Blocks.OAK_LEAVES,Blocks.BIRCH_LOG,Blocks.BIRCH_LEAVES,
                Blocks.CARVED_PUMPKIN,Blocks.CARVED_PUMPKIN,Blocks.CAMPFIRE,Blocks.SEA_LANTERN);
        var scene=OldCapitalFestival.plan(boxes,approaches,exits,lanes,Set.of(),yards,materials);
        assertTrue(Collections.disjoint(scene.keySet(),lanes));
        for (var b:boxes) for (int x=b.minX();x<=b.maxX();x++) for (int z=b.minZ();z<=b.maxZ();z++)
            assertFalse(scene.containsKey(BlockPos.asLong(x,0,z)),"eave "+x+","+z);
        int lamps=0;
        for (var entry:scene.entrySet()) {
            long k=entry.getKey();
            var column=new ArrayList<GensokyoOldHellTerrain.Span>();
            column.add(new GensokyoOldHellTerrain.Span(1,32,Blocks.AIR.defaultBlockState()));
            column.addAll(entry.getValue());
            int x=BlockPos.getX(k),z=BlockPos.getZ(k);
            boolean bridge=GensokyoOldCapitalDistrict.terrace(x,z);
            boolean clear=exits.contains(k) || bridge && Math.abs(x-3756)<=2
                    || !bridge && GensokyoOldCapitalDistrict.walkway(x,z)
                    || x>=3806 && x<=3847 && Math.abs(z-7961)<=1
                    || x>=3597 && x<=3618 && Math.abs(z-7959)<=1
                    || Math.abs(x-3767)<=1 && z>=7865 && z<=7919
                    || Math.abs(x-3836)<=1 && z>=7912 && z<=7919
                    || x>=3657 && x<=3659 && z>=7940 && z<=7969
                    || x>=3757 && x<=3759 && z>=7829 && z<=7854;
            if (clear) for (int y=bridge?4:1;y<=(bridge?7:3);y++)
                assertTrue(GensokyoOldHellTerrainTest.at(column,y).isAir(),"clearance "+x+","+y+","+z);
            for (var span:column) if (span.state().is(Blocks.LANTERN) && span.state().getValue(LanternBlock.HANGING)) {
                int y=span.top();
                while (GensokyoOldHellTerrainTest.at(column,y).is(Blocks.IRON_CHAIN)) y++;
                assertFalse(GensokyoOldHellTerrainTest.at(column,y).isAir(),"lamp "+x+","+z);
                lamps++;
            }
        }
        assertTrue(lamps>200,"hanging lanterns "+lamps);
        for (int z:new int[]{7934,7949,7965,7980}) {
            for (int x:new int[]{3756,3758}) {
                int height=x==3756?6:5;
                for (int side:new int[]{x,7519-x}) {
                    var pendant=scene.get(BlockPos.asLong(side,0,z));
                    assertTrue(GensokyoOldHellTerrainTest.at(pendant,height).is(Blocks.LANTERN));
                }
            }
        }
        for (var pool:List.of(new int[]{3818,7955},new int[]{3834,7968})) {
            var water=scene.get(BlockPos.asLong(pool[0],0,pool[1]));
            assertTrue(GensokyoOldHellTerrainTest.at(water,0).is(Blocks.WATER));
            assertTrue(GensokyoOldHellTerrainTest.at(water,-1).is(Blocks.DARK_PRISMARINE));
        }
        for (int z:new int[]{7871,7915}) {
            var lantern=scene.get(BlockPos.asLong(3756,0,z));
            assertTrue(GensokyoOldHellTerrainTest.at(lantern,13).is(Blocks.IRON_CHAIN));
            assertTrue(GensokyoOldHellTerrainTest.at(lantern,14).is(Blocks.STRIPPED_DARK_OAK_LOG));
        }
        for (int dx=-8;dx<=8;dx++) for (int dz=-8;dz<=8;dz++) {
            var column=new ArrayList<GensokyoOldHellTerrain.Span>();
            column.add(new GensokyoOldHellTerrain.Span(1,32,Blocks.AIR.defaultBlockState()));
            column.addAll(scene.get(BlockPos.asLong(3836+dx,0,7906+dz)));
            int roof=16+(8-Math.max(Math.abs(dx),Math.abs(dz)))/2;
            assertFalse(GensokyoOldHellTerrainTest.at(column,roof).isAir());
            assertFalse(GensokyoOldHellTerrainTest.at(column,roof-1).isAir());
        }
    }

    @Test void clippedPalaceCrownsReachTrunksOutsideTheBlueprint() {
        var map=GensokyoOldHellTerrainTest.map(640);
        for (var tree:List.of(new int[]{3824,7678,2,4,6},new int[]{3903,7678,6,7},
                new int[]{3946,7678,2,6,8},new int[]{4015,7678,3,7,9},
                new int[]{3855,7770,3,4,6},new int[]{3894,7770,3,6,8},
                new int[]{3938,7770,4,6},new int[]{4016,7770,2,4},
                new int[]{3822,7708,8},new int[]{4018,7755,2})) {
            int x=tree[0],z=tree[1];
            boolean pale=x==3822 || x==3903;
            var trunk=GensokyoOldHellTerrain.column(map,x,z);
            assertTrue(GensokyoOldHellTerrainTest.at(trunk,240).is(Blocks.MOSS_BLOCK));
            for (int y=241;y<240+tree[tree.length-1];y++)
                assertTrue(GensokyoOldHellTerrainTest.at(trunk,y).is(pale ? Blocks.PALE_OAK_LOG : Blocks.SPRUCE_LOG));
            var contact=GensokyoOldHellTerrain.column(map,Math.clamp(x,3823,4017),Math.clamp(z,7679,7769));
            for (int i=2;i<tree.length;i++)
                assertTrue(GensokyoOldHellTerrainTest.at(contact,240+tree[i]).is(pale ? Blocks.PALE_OAK_LEAVES : Blocks.SPRUCE_LEAVES));
        }
        assertFalse(GensokyoPalaceGardens.walkway(3894,7821));
    }

    @Test void palaceApproachHasFullWidthFoundationsAndClearance() {
        var map=GensokyoOldHellTerrainTest.map(640);
        for (int z=7769;z<=7860;z++) for (int x=3891;x<=3932;x++) {
            if (z>=7788 && z<=7856)
                assertEquals(Math.abs(x-3920)<=3,GensokyoPalaceGardens.southApproach(x,z),x+","+z);
            if (!GensokyoPalaceGardens.southApproach(x,z) && !(z>7856 && Math.abs(x-3920)<=3)) continue;
            var column=GensokyoOldHellTerrain.column(map,x,z);
            for(int y=237;y<=240;y++) assertFalse(GensokyoOldHellTerrainTest.at(column,y).isAir(),x+","+y+","+z);
            for(int y=241;y<=243;y++) assertTrue(GensokyoOldHellTerrainTest.at(column,y).isAir(),x+","+y+","+z);
        }
        for (int dx=4;dx<=29;dx++) for (int z=7814;z<=7818;z++) {
            var left=GensokyoOldHellTerrain.column(map,3920-dx,z);
            var right=GensokyoOldHellTerrain.column(map,3920+dx,z);
            assertEquals(GensokyoOldHellTerrainTest.at(left,240),GensokyoOldHellTerrainTest.at(right,240));
        }
        for (int x : new int[]{3911,3929}) for (int z=7769;z<=7784;z++)
            assertTrue(GensokyoPalaceGardens.southApproach(x,z));
        assertFalse(GensokyoPalaceGardens.southApproach(3920,7772));
        assertFalse(GensokyoPalaceGardens.southApproach(3920,7768));
    }
}

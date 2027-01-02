package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.living.FutonBlock;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData.Anchor;
import cc.thonly.reverie_dreams.world.settlement.FarmHousehold;
import cc.thonly.reverie_dreams.world.settlement.HumanEconomyData;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmHouseholdTest {
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }
    static final Identifier DIM=Identifier.parse("reverie_dreams:gensokyo");

    @Test void householdSurvivesCodecAndKeepsDistinctResidentIds() {
        var home=new BlockPos(7407,665,5460);
        var anchor=Identifier.parse("reverie_dreams:farmstead_01");
        var id=FarmHousehold.identity(42,DIM,anchor,home);
        for(int member=0;member<4;member++) {
            var household=new FarmHousehold(id,home,member,4,17);
            var encoded=FarmHousehold.CODEC.encodeStart(JsonOps.INSTANCE,household).getOrThrow();
            assertEquals(household,FarmHousehold.CODEC.parse(JsonOps.INSTANCE,encoded).getOrThrow());
        }
        assertNotEquals(id,FarmHousehold.identity(43,DIM,anchor,home));
        assertNotEquals(id,FarmHousehold.identity(42,Identifier.parse("minecraft:overworld"),anchor,home));
        assertNotEquals(id,FarmHousehold.identity(42,DIM,Identifier.parse("reverie_dreams:farmstead_02"),home));
        var a=new HumanResidenceSpawns.Bed(home,home.north(),Direction.SOUTH);
        var b=new HumanResidenceSpawns.Bed(home.east(2),home.east(2).north(),Direction.SOUTH);
        assertNotEquals(a.residentId(42,DIM),b.residentId(42,DIM));
    }

    @Test void nearestFieldIsSharedAndDeterministicEvenWithTies() {
        var a=new GensokyoFarmField(2,new BlockPos(10,64,0),100,Blocks.WHEAT);
        var b=new GensokyoFarmField(1,new BlockPos(-10,64,0),100,Blocks.CARROTS);
        var home=new BlockPos(0,64,0);
        assertEquals(b,FarmHousehold.nearestField(List.of(a,b),home));
        assertEquals(b,FarmHousehold.nearestField(List.of(b,a),home));
        assertNull(FarmHousehold.nearestField(List.of(),home));
    }

    @Test void authoredFarmhousesHaveRealIndependentBedsAndStableFamilySlots() throws Exception {
        for(String kind:List.of("f1","f2","f3","f4")) {
            var template=Identifier.parse("reverie_dreams:gensokyo/human_village_farm_"+kind);
            var anchor=new Anchor(Identifier.parse("reverie_dreams:farmstead_01"),"template",template,null,
                    new BlockPos(7000,665,5000),"NONE","NONE",1,1);
            var root=NbtIo.readCompressed(Path.of(System.getProperty("farm.household.templates","src/generated/resources/data/reverie_dreams/structure/gensokyo"),"human_village_farm_"+kind+".nbt"),NbtAccounter.defaultQuota());
            var palette=root.getListOrEmpty("palette");
            var blocks=new ArrayList<StructureTemplate.StructureBlockInfo>();
            for(var entry:root.getListOrEmpty("blocks")) {
                var raw=(CompoundTag)entry;
                var state=palette.getCompoundOrEmpty(raw.getIntOr("state",-1));
                var name=state.getStringOr("Name","");
                if(!name.endsWith("_bed") && !name.equals("reverie_dreams:futon"))continue;
                assertTrue(BedBlock.class.isAssignableFrom(FutonBlock.class));
                var block=name.equals("reverie_dreams:futon") ? Blocks.BLUE_BED : BuiltInRegistries.BLOCK.getValue(Identifier.parse(name));
                var props=state.getCompoundOrEmpty("Properties");
                var bed=block.defaultBlockState().setValue(BedBlock.FACING,Direction.byName(props.getStringOr("facing","north")))
                        .setValue(BedBlock.PART,props.getStringOr("part","").equals("head")?BedPart.HEAD:BedPart.FOOT);
                var pos=raw.getListOrEmpty("pos");
                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(pos.getIntOr(0,0),pos.getIntOr(1,0),pos.getIntOr(2,0)),bed,null));
            }
            var beds=HumanResidenceSpawns.beds(anchor,blocks);
            assertTrue(beds.size()>=2,kind+" requires at least two actual beds");
            assertEquals(beds.size(),beds.stream().map(b->b.residentId(42,DIM)).distinct().count());
            var reversed=new ArrayList<>(blocks);Collections.reverse(reversed);
            assertEquals(beds,HumanResidenceSpawns.beds(anchor,reversed));
            for(int i=0;i<beds.size();i++) {
                var member=beds.get(i).farmhouse();
                assertNotNull(member);assertEquals(anchor.id(),member.anchor());
                assertEquals(i,member.member());assertEquals(beds.size(),member.size());
            }
            System.out.println(kind+": "+beds.size()+" household beds");
        }
        var windmill=new Anchor(Identifier.parse("reverie_dreams:windmill_01"),"template",Identifier.parse("reverie_dreams:gensokyo/human_village_farm_w1"),null,BlockPos.ZERO,"NONE","NONE",1,1);
        assertFalse(HumanResidenceSpawns.allowsResidence(windmill));
        var landmark=new Anchor(Identifier.parse("reverie_dreams:human_village_kirisame_family"),"template",Identifier.parse("reverie_dreams:gensokyo/human_village_farm_f1"),null,BlockPos.ZERO,"NONE","NONE",1,1);
        assertFalse(HumanResidenceSpawns.allowsResidence(landmark));
    }

    @Test void chosenFarmProfessionIsPersistentWithoutIssuingMoneyTwice() {
        var data=new HumanEconomyData();var id=new UUID(0,72);var home=new BlockPos(7000,665,5000);
        var first=data.enroll(id,home,0,HumanEconomyData.Profession.RICE_GROWER);
        var treasury=data.treasury();
        assertSame(first,data.enroll(id,home,100,HumanEconomyData.Profession.FARMER));
        assertEquals(HumanEconomyData.Profession.RICE_GROWER,first.profession());
        assertEquals(treasury,data.treasury());assertEquals(HumanEconomyData.INITIAL_MONEY,data.totalMoney());
        var restored=HumanEconomyData.CODEC.parse(JsonOps.INSTANCE,HumanEconomyData.CODEC.encodeStart(JsonOps.INSTANCE,data).getOrThrow()).getOrThrow();
        assertEquals(HumanEconomyData.Profession.RICE_GROWER,restored.account(id).profession());
        assertEquals(data.totalMoney(),restored.totalMoney());
    }
}

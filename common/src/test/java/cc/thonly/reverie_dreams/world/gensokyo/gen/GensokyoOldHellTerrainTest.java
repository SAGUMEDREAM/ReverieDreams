package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.ticks.ProtoChunkTicks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoOldHellTerrainTest {
    @BeforeAll static void bootstrap() throws Exception { GensokyoOreGenerationTest.bootstrap(); }

    @Test void palaceRoofTrimDoesNotHangInsideTheCapitalCavity() {
        var map = map(640);
        for (int[] sample : List.of(new int[]{3849,272,7845}, new int[]{3850,267,7846})) {
            var spans = GensokyoOldHellTerrain.column(map, sample[0], sample[2]);
            for (int y = sample[1] - 2; y <= sample[1]; y++) {
                assertTrue(at(spans, y).isAir(), "floating trim at " + Arrays.toString(sample));
            }
            assertTrue(at(spans, 349).is(Blocks.TUFF), "capital ceiling above the junction");
        }
    }

    @Test void upperPrecinctsAndReactorRestOnContinuousRock() {
        var map=map(640);
        var footprints=List.of(
                new int[]{3824,4016,7680,7768,216,239},
                new int[]{3532,GensokyoOldHellTerrain.CITY_EAST,7824,8048,216,239},
                new int[]{3881,3960,7685,7763,1,47});
        var failures=new ArrayList<String>();
        for(int[] area:footprints) {
            int unsupported=0;
            String first=null;
            for(int z=area[2];z<=area[3];z++)for(int x=area[0];x<=area[1];x++) {
                if(area[4]>1&&GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.DESCENT,x,z).distanceSquared()<=101)
                    continue; // This rock layer has an authored through route.
                var spans=GensokyoOldHellTerrain.column(map,x,z);
                int top=area[5];
                if(area[0]==3532)top=240+GensokyoOldCapitalLandscape.foundationTopOffset(x,z);
                for(int y=area[4];y<=top;y++) {
                    var state=at(spans,y);
                    if(!state.isAir()&&state.getFluidState().isEmpty())continue;
                    unsupported++;
                    if(first==null)first=x+","+y+","+z;
                    break;
                }
            }
            if(unsupported>0)failures.add(area[0]+","+area[2]+": "+unsupported+" unsupported columns, first "+first);
        }
        assertTrue(failures.isEmpty(),failures.toString());
        for(int z=7675;z<=7715;z+=8) {
            var spans=GensokyoOldHellTerrain.column(map,3875,z);
            for(int y=1;y<48;y++) {
                var state=at(spans,y);
                assertTrue(!state.isAir()&&state.getFluidState().isEmpty(),"stair pier at y="+y+", z="+z);
            }
        }
    }

    @Test void reactorAxisFollowsTheSameRotatedAndMirroredAnchorsAsTheTemplates() {
        // Mirror X and rotate 180 degrees. The resulting transform negates local Z.
        var furnace = Identifier.parse("reverie_dreams:gensokyo/nuclear_fusion_furnace");
        var palace = Identifier.parse("reverie_dreams:gensokyo/chireiden");
        var map = map(640, List.of(
                new GensokyoMapData.Anchor(furnace, "template", furnace, null, new BlockPos(100,48,100),
                        "180","front_back",1,1),
                new GensokyoMapData.Anchor(palace, "template", palace, null, new BlockPos(43,240,105),
                        "180","front_back",1,1)));
        var spans = new ArrayList<GensokyoOldHellTerrain.Span>();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            ReactorAxis.column(spans, map, 139 + dx, 61 + dz);
            if (Math.abs(dx) + Math.abs(dz) <= 1) {
                assertEquals(1, spans.size());
                assertEquals(70, spans.getFirst().bottom());
                assertEquals(240, spans.getFirst().top());
                assertTrue(spans.getFirst().state().isAir());
            } else {
                assertTrue(spans.isEmpty());
            }
            spans.clear();
        }
        ReactorAxis.column(spans,map,3919,7727);
        assertTrue(spans.isEmpty());
    }

    @Test void palaceStairSpansTheReactorRoofWithPairedHangers() {
        var map = map(640);
        var entry = GensokyoOldHellTerrain.DESCENT.getFirst();
        for (int z : List.of(7740, 7758)) {
            int floor = map.seaLevel() + GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.DESCENT, entry.x(), z).floor();
            for (int dx = -5; dx <= 5; dx++) {
                var column = GensokyoOldHellTerrain.column(map, entry.x()+dx, z);
                assertTrue(at(column, floor-3).is(Blocks.POLISHED_BLACKSTONE_BRICKS));
                if (Math.abs(dx) == 5) {
                    for (int y = floor+1; y < 239; y++) assertTrue(at(column, y).is(Blocks.IRON_CHAIN));
                    assertFalse(at(column, 239).isAir());
                }
                assertFalse(at(column, 158).is(Blocks.STONE_BRICKS), "stair pier still ends over template air");
            }
        }
    }

    @Test void capitalRiverIsOneSealedReachAndBothBridgeLandingsStayWalkable() {
        var map=map(640);
        var surface=new HashSet<BlockPos>();
        for(int x=3498;x<=3850;x++)for(int z=7775;z<=8090;z++) {
            double river=GensokyoOldCapitalLandscape.riverMargin(x,z);
            if(river>0)continue;
            var spans=GensokyoOldHellTerrain.column(map,x,z);
            assertTrue(at(spans,235).is(Blocks.WATER),x+","+z);
            int bed=240+GensokyoOldCapitalLandscape.bedOffset(river);
            for(int y=216;y<=bed;y++)assertTrue(at(spans,y).getFluidState().isEmpty()&&!at(spans,y).isAir(),x+","+y+","+z);
            var position=new BlockPos(x,235,z);
            surface.add(position);
            for(var direction:Direction.Plane.HORIZONTAL) {
                var neighbor=position.relative(direction);
                assertFalse(at(GensokyoOldHellTerrain.column(map,neighbor.getX(),neighbor.getZ()),235).isAir(),
                        "open bank at "+neighbor);
            }
        }
        assertTrue(surface.size()>5000,"continuous city reach");
        var queue=new ArrayDeque<BlockPos>();
        queue.add(surface.iterator().next());
        while(!queue.isEmpty()) {
            var current=queue.remove();
            for(var direction:Direction.Plane.HORIZONTAL) {
                var next=current.relative(direction);
                if(surface.remove(next))queue.add(next);
            }
        }
        assertTrue(surface.isEmpty(),"every water column connects");
        for(int[] route:List.of(new int[]{3740,7789,3740,7860},new int[]{3740,7789,3787,7789},
                new int[]{3787,7789,3787,7816},new int[]{3787,7816,3808,7816})) {
            int dx=Integer.compare(route[2],route[0]),dz=Integer.compare(route[3],route[1]);
            int length=Math.abs(route[2]-route[0])+Math.abs(route[3]-route[1]);
            for(int step=0;step<=length;step++)for(int lane=-2;lane<=2;lane++) {
                int x=route[0]+step*dx+lane*dz,z=route[1]+step*dz+lane*dx;
                var spans=GensokyoOldHellTerrain.column(map,x,z);
                assertFalse(at(spans,240).isAir(),"path floor "+x+","+z);
                assertTrue(at(spans,241).isAir()&&at(spans,242).isAir(),"path clearance "+x+","+z);
            }
        }
        var bridge=GensokyoOldHellTerrain.column(map,3740,7807);
        assertTrue(at(bridge,240).is(Blocks.SPRUCE_PLANKS));
        assertTrue(at(bridge,235).is(Blocks.WATER));
        assertTrue(at(GensokyoOldHellTerrain.column(map,3736,7807),241).is(Blocks.SPRUCE_FENCE));
        assertTrue(GensokyoOldHellTerrain.inDeepChamber(3747.5,242.62,7790.5,640),"north landing atmosphere");
        assertTrue(GensokyoOldHellTerrain.inDeepChamber(3725.5,238.62,7807.5,640),"low river atmosphere");
    }

    @Test void furnaceSurroundingsHaveABuriedLavaLakeWithAContinuousRockBed() {
        var map=map(640);int lava=0;
        for(int x=3970;x<=4000;x+=3)for(int z=7700;z<=7740;z+=3) {
            var spans=GensokyoOldHellTerrain.column(map,x,z);
            if(at(spans,40).is(Blocks.LAVA)) {
                lava++;
                for(int y=1;y<=40;y++)assertFalse(at(spans,y).isAir(),"unsupported lake bed "+x+","+y+","+z);
                assertTrue(at(spans,41).isAir(),"lake must leave air above its surface");
            }
        }
        assertTrue(lava>50,"lake must extend beyond the old small ellipse");
        for(int z=7690;z<=7740;z++) {
            assertTrue(at(GensokyoOldHellTerrain.column(map,3960,z),46).is(Blocks.BASALT),"basalt should meet the platform at z="+z);
            assertTrue(at(GensokyoOldHellTerrain.column(map,3990,z),40).is(Blocks.LAVA),"rock bank must taper into the lake at z="+z);
        }
    }

    @Test void upperInsideCornerHasHalfStepTransitionsAcrossThePlayerFootprint() {
        var map=map(640);double ax=3920.5,az=7766.5,bx=3934.5,bz=7774.65;
        double dx=bx-ax,dz=bz-az,length=Math.hypot(dx,dz);
        for(int lane=-2;lane<=2;lane++) {
            double previous=Double.NaN;
            for(double along=0;along<=length;along+=.25) {
                double x=ax+along*dx/length-lane*dz/length,z=az+along*dz/length+lane*dx/length;
                double surface=Double.NEGATIVE_INFINITY;
                for(int xx=(int)Math.floor(x-.29);xx<=(int)Math.floor(x+.29);xx++)for(int zz=(int)Math.floor(z-.29);zz<=(int)Math.floor(z+.29);zz++) {
                    var spans=GensokyoOldHellTerrain.column(map,xx,zz);
                    for(int y=194;y<=204;y++)for(var box:at(spans,y).getCollisionShape(null,BlockPos.ZERO).toAabbs())
                        if(xx+box.maxX>x-.29&&xx+box.minX<x+.29&&zz+box.maxZ>z-.29&&zz+box.minZ<z+.29)surface=Math.max(surface,y+box.maxY);
                }
                assertTrue(Double.isFinite(surface),"missing inside-corner floor");
                if(Double.isFinite(previous))assertTrue(Math.abs(surface-previous)<=.50001,"corner lane="+lane+" x="+x+" z="+z+" "+previous+" -> "+surface);
                previous=surface;
            }
        }
    }

    @Test void westernStairRestsOnRockAboveTheChamberFloor() {
        var map=map(640);
        var bend=GensokyoOldHellTerrain.ARRIVAL.get(5);
        for(int side=-2;side<=2;side++) {
            int x=bend.x()+side,z=bend.z();
            var spans=GensokyoOldHellTerrain.column(map,x,z);
            int deck=640+GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.MAIN,x,z).floor();
            for(int y=240;y<deck;y++) assertFalse(at(spans,y).isAir(),"unsupported landing at "+x+","+y+","+z);
        }
    }

    @Test void prisonExcavationDoesNotLeaveFloorRocksFloatingAboveTheBasin() {
        assertTrue(at(GensokyoOldHellTerrain.column(map(640),4198,7782),163).isAir(),"basin excavation must not sever the bottom of an upper floor outcrop");
    }

    @Test void expandedCityStreetsStayClearAcrossTheIncomingBridge() {
        var map=map(640);
        for(int street:new int[]{7860,7924,8000})for(int x=3532;x<=GensokyoOldCapitalDistrict.EAST_STREET;x++)for(int lane=-2;lane<=2;lane++) {
            var spans=GensokyoOldHellTerrain.column(map,x,street+lane);
            assertFalse(at(spans,240).isAir(),"street support "+x+","+street);
            for(int y=241;y<=242;y++)assertTrue(at(spans,y).getCollisionShape(null,BlockPos.ZERO).isEmpty(),"bridge/street clearance "+x+","+y+","+(street+lane));
        }
        for(int street:new int[]{3536,3632,3740,3852,3894,3920,GensokyoOldCapitalDistrict.EAST_STREET})for(int z=7856;z<=8005;z++)for(int lane=-1;lane<=1;lane++) {
            var spans=GensokyoOldHellTerrain.column(map,street+lane,z);
            for(int y=241;y<=242;y++)assertTrue(at(spans,y).getCollisionShape(null,BlockPos.ZERO).isEmpty(),"north/south street clearance "+(street+lane)+","+y+","+z);
        }
    }

    @Test void diagonalStairRowsShareTheirElevationAcrossTheWholeWalkingWidth() {
        for(var route:List.of(GensokyoOldHellTerrain.MAIN,GensokyoOldHellTerrain.DESCENT)) {
            int x=route==GensokyoOldHellTerrain.MAIN?3470:4005,z=route==GensokyoOldHellTerrain.MAIN?7924:7637;
            var middle=GensokyoOldHellTerrain.routeSample(route,x,z);
            for(int offset=-2;offset<=2;offset++) {
                var side=GensokyoOldHellTerrain.routeSample(route,x+(route==GensokyoOldHellTerrain.MAIN?offset:0),z+(route==GensokyoOldHellTerrain.MAIN?0:offset));
                assertEquals(middle.floor(),side.floor(),"one stair row must not slope sideways");
                assertEquals(middle.ground(),side.ground(),"one stair row must have a continuous tread");
            }
        }
    }

    @Test void ordinaryDescentsHaveContinuousFoundationsAndTheFurnaceJoinHasNoEndCap() {
        var map=map(640);
        for(var p:List.of(new BlockPos(4100,0,7779),new BlockPos(3470,0,7924))) {
            var route=p.getX()>4000?GensokyoOldHellTerrain.DESCENT:GensokyoOldHellTerrain.MAIN;
            int floor=640+GensokyoOldHellTerrain.routeSample(route,p.getX(),p.getZ()).floor();
            int base=GensokyoOldHellTerrain.roadBase(map,p.getX(),p.getZ(),floor);
            assertTrue(base<=floor-3,"a suspended flight needs masonry beneath its deck");
            var spans=GensokyoOldHellTerrain.column(map,p.getX(),p.getZ());
            for(int y=base;y<floor;y++)assertFalse(at(spans,y).isAir(),"continuous load path "+p+" y="+y);
        }
        for(int x=3919;x<=3923;x++)for(int z=7662;z<=7669;z++) {
            var spans=GensokyoOldHellTerrain.column(map,x,z);
            for(int y=49;y<=51;y++)assertTrue(at(spans,y).isAir(),"furnace branch end-cap "+x+","+y+","+z);
        }
        for(int x=3923;x<=3927;x++)for(int z=7668;z<=7672;z++)for(int y=49;y<=51;y++)
            assertTrue(at(GensokyoOldHellTerrain.column(map,x,z),y).isAir(),"reported platform join must be open across its width");
    }

    @Test void everyFlightAndTurnHasHalfStepCollisionTransitionsOnFiveWalkingLanes() {
        var map=map(640);
        for(var route:List.of(GensokyoOldHellTerrain.MAIN,GensokyoOldHellTerrain.DESCENT))for(int i=1;i<route.size();i++) {
            var a=route.get(i-1);var b=route.get(i);double dx=b.x()-a.x(),dz=b.z()-a.z(),length=Math.hypot(dx,dz);
            if(a.z()>=8636&&b.z()>=8636)continue;
            for(int lane=-2;lane<=2;lane++) {
                double previous=Double.NaN;
                for(double distance=.125;distance<length;distance+=.25) {
                    double t=distance/length,x=a.x()+.5+t*dx-lane*dz/length,z=a.z()+.5+t*dz+lane*dx/length;
                    double surface=routeSurface(map,route,x,z);
                    assertTrue(Double.isFinite(surface),"missing walking surface "+x+","+z);
                    if(Double.isFinite(previous))assertTrue(Math.abs(surface-previous)<=.50001,
                            "collision step segment="+i+" lane="+lane+" at="+x+","+z+" previous="+previous+" next="+surface);
                    previous=surface;
                }
            }
        }
    }

    static double routeSurface(GensokyoMapData map,List<GensokyoOldHellTerrain.Node> route,double x,double z) {
        int bx=(int)Math.floor(x),bz=(int)Math.floor(z),floor=map.seaLevel()+GensokyoOldHellTerrain.routeSample(route,bx,bz).floor();
        var spans=GensokyoOldHellTerrain.column(map,bx,bz);double surface=Double.NEGATIVE_INFINITY;
        for(int y=floor-2;y<=floor+2;y++)for(var box:at(spans,y).getCollisionShape(null,BlockPos.ZERO).toAabbs())
            if(x-bx>=box.minX&&x-bx<box.maxX&&z-bz>=box.minZ&&z-bz<box.maxZ)surface=Math.max(surface,y+box.maxY);
        return surface;
    }

    @Test void suspendedFlightStartsAtTheSideGalleryAndDescendsInHalfSteps() {
        var map=map(1024);
        // The side-gallery landing joins the retained flight at world Z7737.
        for(int x=3917;x<=3923;x++)for(int z=7737;z<=7761;z++) {
            var spans=GensokyoOldHellTerrain.column(map,x,z);
            assertTrue(at(spans,624-(z-7722)).is(Blocks.COBBLESTONE_STAIRS),"step "+x+","+z);
            assertTrue(at(spans,626-(z-7722)).isAir(),"head clearance "+x+","+z);
            if(z>=7727)assertTrue(624-(z-7722)+3<624,"Head must pass below the retained palace floor");
        }
    }

    @Test void palacePorchCapDoesNotExtrudeAMasonrySheetBesideTheFurnace() {
        var map = map(640);
        for (int x = 3905; x <= 3915; x++) {
            var column = GensokyoOldHellTerrain.column(map, x, 7684);
            for (int y = 49; y <= 157; y++)
                assertFalse(at(column, y).is(Blocks.STONE_BRICKS), "porch cap pier " + x + "," + y);
            assertFalse(at(column, 239).isAir(), "supported porch paving");
        }
    }

    @Test void undergroundFogCoversTheGalleryStratumBelowThePalace() {
        for (var p : List.of(new BlockPos(3917,211,7764), new BlockPos(3916,236,7736),
                new BlockPos(3934,204,7766), new BlockPos(3934,231,7731))) {
            assertTrue(GensokyoOldHellTerrain.inDeepChamber(p.getX()+0.5, p.getY()+1.62, p.getZ()+0.5, 640));
        }
        assertFalse(GensokyoOldHellTerrain.inDeepChamber(3920, 650, 7724, 640));
    }

    @Test void formerPrisonAndLavaBasinHaveDifferentFloorsAndTheLavaHasASolidBottom() {
        var map=map(1024);
        var prison=GensokyoOldHellTerrain.column(map,4190,7750);
        int rockFloor=IntStream.range(505,541).filter(y->!at(prison,y).isAir()).max().orElseThrow();
        assertTrue(at(prison,rockFloor).is(Blocks.BASALT)||at(prison,rockFloor).is(Blocks.TUFF)||at(prison,rockFloor).is(Blocks.MAGMA_BLOCK));
        var furnace=GensokyoOldHellTerrain.column(map,3920,7650);
        assertTrue(at(furnace,424).is(Blocks.BLACKSTONE));
        assertTrue(at(furnace,427).is(Blocks.LAVA));
        assertTrue(GensokyoOldHellTerrain.reserved(map,new BlockPos(3920,427,7650)));
        assertTrue(at(furnace,431).isAir());
        assertTrue(GensokyoOldHellTerrain.inDeepChamber(3920.5,586.62,7768.5,1024),"connecting tunnel also hides the sky");
        assertFalse(GensokyoOldHellTerrain.inDeepChamber(3424.5,1080,8700.5,1024),"surface approach keeps its sky");
    }
    @Test void formerHellPondAndLavaStayInTheirBedsAndTheStairReachesTheShore() {
        var map=map(640);
        var leaks=new ArrayList<String>();
        boolean blood=false,lava=false;
        for(int x=4064;x<=4222;x++)for(int z=7669;z<=7831;z++) {
            var spans=GensokyoOldHellTerrain.column(map,x,z);
            for(int y=125;y<=140;y++) {
                var fluid=at(spans,y).getFluidState();
                if(fluid.isEmpty())continue;
                blood|=at(spans,y).is(Blocks.WATER);
                lava|=at(spans,y).is(Blocks.LAVA);
                for(var side:List.of(new BlockPos(1,0,0),new BlockPos(-1,0,0),new BlockPos(0,0,1),new BlockPos(0,0,-1),new BlockPos(0,-1,0))) {
                    var next=at(GensokyoOldHellTerrain.column(map,x+side.getX(),z+side.getZ()),y+side.getY());
                    if(next.isAir()||!next.getFluidState().isEmpty()&&next.getFluidState().getType()!=fluid.getType())leaks.add(x+","+y+","+z);
                }
            }
        }
        assertTrue(blood&&lava,"both liquids are present");
        assertTrue(leaks.isEmpty(),leaks.size()+" open sides, first "+leaks.stream().findFirst());
        for(int x=4113;x<=4138;x++)for(int z=7778;z<=7782;z++) {
            var spans=GensokyoOldHellTerrain.column(map,x,z);
            int y=160-(x-4113);
            assertTrue(at(spans,y).is(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS)&&at(spans,y+1).isAir()&&at(spans,y+2).isAir(),"stair at "+x+","+z);
        }
        assertFalse(at(GensokyoOldHellTerrain.column(map,4139,7780),134).isAir(),"the last step meets the shore");
    }

    @Test void heatGlowFollowsTheFormerPrisonWithoutLightingOtherScenes() {
        for(int sea:new int[]{1024,640}) {
            assertEquals(1,GensokyoOldHellTerrain.prisonWarmth(4140.5,sea-478,7750.5,sea));
            for(var p:List.of(new int[]{3792,sea-399,7860},new int[]{3920,sea-591,7660},new int[]{4140,sea+10,7750},new int[]{3424,sea+20,8580}))
                assertEquals(0,GensokyoOldHellTerrain.prisonWarmth(p[0],p[1],p[2],sea));
            assertTrue(GensokyoOldHellTerrain.prisonWarmth(4245,sea-470,7750,sea)<1,"boundary blends instead of abruptly lighting the next tunnel");
        }
    }
    @Test void springsOutsideSteepWallsCannotDrainIntoTheAuthoredCavity() throws Exception {
        for(int sea:new int[]{1024,640}) {
            var generator=GensokyoBorderGenerationTest.generator(map(sea));
            for(var p:List.of(new BlockPos(3873,sea-536,7645),new BlockPos(3931,sea-568,7629),new BlockPos(3951,sea-591,7632)))
                assertTrue(generator.protectsOldHellSpring(p),"observed spring outlet "+p);
            assertFalse(generator.protectsOldHellSpring(new BlockPos(7000,sea-536,5000)));
            assertFalse(generator.protectsOldHellSpring(new BlockPos(3873,sea+20,7645)),"surface springs keep their original behavior");
        }
    }
    @Test void gardensStayOutsideTheManualSelectionAndHaveSealedPoolAndStableSoil() {
        var map=map(640);int front=0,back=0;
        for(int x=3806;x<=4012;x++)for(int z=7614;z<=7826;z++) {
            var garden=new ArrayList<GensokyoOldHellTerrain.Span>();GensokyoPalaceGardens.column(garden,map,x,z);
            if(x>=3824&&x<=4016&&z>=7680&&z<=7768)assertTrue(garden.isEmpty(),"manual selection must remain untouched");
            if(garden.isEmpty())continue;
            if(z<7680)front++;else back++;
            assertFalse(at(garden,239).isAir(),"garden support");
            assertFalse(at(garden,240).isAir(),"garden floor");
            if(GensokyoPalaceGardens.walkway(x,z)) {
                assertTrue(at(garden,241).isAir()&&at(garden,242).isAir(),"garden walking clearance "+x+","+z);
            }
            if(at(garden,240).is(Blocks.WATER)) {
                assertTrue(at(garden,239).is(Blocks.SMOOTH_QUARTZ));
                for(var d:List.of(Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST)) {
                    var adjacent=new ArrayList<GensokyoOldHellTerrain.Span>();GensokyoPalaceGardens.column(adjacent,map,x+d.getStepX(),z+d.getStepZ());
                    assertFalse(at(adjacent,240).isAir(),"pool has no open edge");
                }
            }
        }
        assertTrue(front>5000&&back>4000);
        for(int z=7769;z<=7786;z++)for(int x:new int[]{3910,3928}) {
            var spans=GensokyoOldHellTerrain.column(map,x,z);
            assertFalse(at(spans,240).isAir(),"rear external doorway support");
            assertTrue(at(spans,241).isAir()&&at(spans,242).isAir(),"rear external doorway route");
        }
        for(int[] side:List.of(new int[]{3865,3919,7802},new int[]{3919,3975,7793})) {
            for(int x=side[0];x<=side[1];x++) {
                var spans=GensokyoOldHellTerrain.column(map,x,side[2]);
                assertTrue(at(spans,241).isAir()&&at(spans,242).isAir(),"rear trail reaches the outer walk "+x);
            }
        }
    }
    static GensokyoMapData map(int sea) { return map(sea, List.of()); }

    static GensokyoMapData map(int sea, List<GensokyoMapData.Anchor> anchors) {
        int width=1024,depth=1216;short[] heights=new short[width*depth];Arrays.fill(heights,(short)(sea+112));
        for(int z=8648;z<=8664;z++)for(int x=3416;x<=3432;x++)heights[x-3264+(z-7552)*width]=(short)(sea+43);
        return new GensokyoMapData(1,46,GensokyoChunkGenerator.DEFAULT_MAP,width,depth,3264,7552,0,sea+512,sea,3,0,
                new GensokyoMapData.Spawn(new BlockPos(3424,sea+44,8656),0,0),List.of(),List.of(Blocks.GRASS_BLOCK.defaultBlockState()),
                heights,new byte[heights.length],new short[heights.length],anchors,Map.of());
    }
    @Test void generatedCavesBaseColumnsAndHeightmapsAgreeIncludingOpenMouth() throws Exception {
        var map=map(1024);var generator=GensokyoBorderGenerationTest.generator(map);
        var accessor=LevelHeightAccessor.create(0,1536);var factory=PalettedContainerFactory.create(GensokyoOreGenerationTest.registries);
        for(var at:List.of(new ChunkPos(214,541),new ChunkPos(214,539),new ChunkPos(214,536),new ChunkPos(206,525),new ChunkPos(245,482),new ChunkPos(235,499),new ChunkPos(211,520),new ChunkPos(235,491),new ChunkPos(239,491))) {
            var sections=new LevelChunkSection[96];
            for(int i=0;i<96;i++)sections[i]=new LevelChunkSection(new PalettedContainer<>(Blocks.AIR.defaultBlockState(),factory.blockStatesStrategy()),factory.createForBiomes());
            var chunk=new ProtoChunk(at,UpgradeData.EMPTY,sections,new ProtoChunkTicks<>(),new ProtoChunkTicks<>(),accessor,factory,null);
            generator.fillFromNoise(null,null,null,chunk).join();
            for(int x=0;x<16;x+=3)for(int z=0;z<16;z+=3) {
                int wx=at.getMinBlockX()+x,wz=at.getMinBlockZ()+z;var base=generator.getBaseColumn(wx,wz,accessor,null);
                for(int y=0;y<1536;y++)assertEquals(base.getBlock(y),chunk.getBlockState(new BlockPos(wx,y,wz)),"column parity "+wx+","+y+","+wz);
                for(var type:List.of(Heightmap.Types.WORLD_SURFACE_WG,Heightmap.Types.OCEAN_FLOOR_WG))
                    assertEquals(chunk.getOrCreateHeightmapUnprimed(type).getFirstAvailable(x,z),generator.getBaseHeight(wx,wz,type,accessor,null));
            }
        }
    }
    static BlockState at(List<GensokyoOldHellTerrain.Span> spans,int y) {
        BlockState state=Blocks.STONE.defaultBlockState();for(var s:spans)if(y>=s.bottom()&&y<s.top())state=s.state();return state;
    }
    static double walkingSurface(GensokyoMapData map,int x,double z) {
        var spans=GensokyoOldHellTerrain.column(map,x,(int)Math.floor(z));
        var ground=spans.stream().filter(s->!s.state().isAir()).reduce((a,b)->b).orElseThrow();
        double surface=Double.NEGATIVE_INFINITY;
        for(var box:ground.state().getCollisionShape(null,BlockPos.ZERO).toAabbs())
            if(.5>=box.minX&&.5<=box.maxX&&z-Math.floor(z)>=box.minZ&&z-Math.floor(z)<=box.maxZ)
                surface=Math.max(surface,ground.top()-1+box.maxY);
        return surface;
    }
    @Test void mouthCrestAndBothJoinsHaveAtMostHalfBlockCollisionStepsAcrossWalkingWidth() {
        for (int sea : new int[]{640, 1024}) {
            var map = map(sea);
            for (int x = 3422; x <= 3426; x++) {
                // Sample at walking height. The vault and lintel also have solid upper surfaces.
                double previous = routeSurface(map, GensokyoOldHellTerrain.MAIN, x + .5, 8619.75);
                for (double sample = 8620; sample < 8714; sample += .25) {
                    double next = routeSurface(map, GensokyoOldHellTerrain.MAIN, x + .5, sample);
                    assertTrue(Math.abs(next - previous) <= .5, "unwalkable seam " + x + "," + sample);
                    previous = next;
                    int z = (int) sample;
                    if (sample != z + .5) continue;
                    var column = GensokyoOldHellTerrain.column(map, x, z);
                    int floor = (int) Math.ceil(next) - 1;
                    assertFalse(at(column, floor - 1).isAir(), "unsupported paving " + x + "," + z);
                    for (int y = floor + 1; y <= floor + 3; y++)
                        assertTrue(at(column, y).isAir(), "headroom " + x + "," + y + "," + z);
                    if (z == 8656) assertEquals(sea + 44, next);
                    if (z >= 8704) assertEquals(sea + 35, next);
                    if (z >= 8712) assertTrue(at(column, floor).is(Blocks.GRASS_BLOCK));
                }
            }
        }
    }

    @Test void entranceVaultAndFrameMeetTheHillsideAndCarryBothHangingLights() {
        var map = map(640);
        for (int x = 3421; x <= 3427; x++) {
            for (int z = 8620; z < 8628; z++) {
                var column = GensokyoOldHellTerrain.column(map, x, z);
                assertTrue(at(column, 676).isAir(), "open arch " + x + "," + z);
                assertFalse(at(column, 688).isAir(), "unbroken rock cover " + x + "," + z);
            }
        }
        for (int side : new int[]{-1, 1}) {
            for (int z : new int[]{8628, 8630}) {
                var post = GensokyoOldHellTerrain.column(map, 3424 + 4 * side, z);
                for (int y = 670; y <= 679; y++) assertFalse(at(post, y).isAir(), "post gap " + side + "," + y + "," + z);
                assertTrue(at(post, 675).is(Blocks.STRIPPED_MANGROVE_LOG));
            }
            var light = GensokyoOldHellTerrain.column(map, 3424 + 3 * side, 8631);
            assertTrue(at(light, 676).is(Blocks.LANTERN));
            assertTrue(at(light, 676).getValue(BlockStateProperties.HANGING));
            assertTrue(at(light, 677).is(Blocks.IRON_CHAIN));
            assertTrue(at(light, 678).is(Blocks.DARK_OAK_LOG));
        }
    }
    @Test void bridgeHasARealVoidGuardedEdgesAndFlatFullWidthJoins() {
        var map=map(1024);
        for(int x=3343;x<=3409;x++)for(int z=8318;z<=8322;z++) {
            var spans=GensokyoOldHellTerrain.column(map,x,z);
            assertEquals(897,walkingSurface(map,x,z+.5),"bridge join "+x+","+z);
            assertTrue(at(spans,897).isAir());assertTrue(at(spans,898).isAir());
            assertTrue(GensokyoOldHellTerrain.reserved(map,new BlockPos(x,897,z)));
        }
        for(int x=3348;x<=3404;x++)for(int z:new int[]{8317,8323})
            assertFalse(at(GensokyoOldHellTerrain.column(map,x,z),897).isAir(),"missing guard rail");
        for(int x=3360;x<=3392;x+=8) {
            var spans=GensokyoOldHellTerrain.column(map,x,8320);
            assertTrue(at(spans,880).isAir(),"bridge must cross a void");
            assertFalse(at(spans,970).isAir(),"underground roof remains");
        }
        for(int centerX:new int[]{3344,3408})for(int z=8308;z<=8332;z++) {
            if(centerX==3344&&z<8320||centerX==3408&&z>8320)continue;
            for(int x=centerX-2;x<=centerX+2;x++)
                assertEquals(897,walkingSurface(map,x,z+.5),"flat turning approach "+x+","+z);
        }
    }
    @Test void windCaveKeepsItsWalkingWidthAndAttachedDecorationsAfterLowering() {
        for(int sea:new int[]{1024,640}) {
            var map=map(sea);var otherMap=map(1664-sea);int lamps=0,tips=0;
            for(int z=8536;z<8620;z++)for(int x=3416;x<=3432;x++) {
                var spans=GensokyoOldHellTerrain.column(map,x,z);
                int floor=sea+GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.MAIN,3424,z).floor();
                if(Math.abs(x-3424)<=2)for(int y=floor+1;y<=floor+3;y++)assertTrue(at(spans,y).isAir(),"clear core "+x+","+y+","+z);
                for(var s:spans) {
                    if(s.state().is(Blocks.LANTERN)){lamps++;assertFalse(at(spans,s.bottom()-1).isAir(),"lamp support");}
                    if(s.state().is(Blocks.POINTED_DRIPSTONE)){tips++;assertFalse(at(spans,s.top()).isAir(),"stalactite support");assertTrue(s.bottom()>floor+3);}
                }
                var other=GensokyoOldHellTerrain.column(otherMap,x,z);
                assertEquals(spans.size(),other.size());
                for(int i=0;i<spans.size();i++) {
                    assertEquals(spans.get(i).state(),other.get(i).state());
                    assertEquals(1664-2*sea,other.get(i).bottom()-spans.get(i).bottom());
                }
            }
            assertEquals(21,lamps);assertTrue(tips>100);
        }
    }
    @Test void originalTemplateSelectionsFitEntirelyAndSurfaceBandRemainsSolid() {
        var map=map(1024);
        for(int[] b:List.of(new int[]{3824,624,7680,193,104,89},new int[]{3881,432,7685,80,110,79}))
            for(int z=b[2];z<b[2]+b[5];z++)for(int x=b[0];x<b[0]+b[3];x++) {
                var spans=GensokyoOldHellTerrain.column(map,x,z);
                assertFalse(at(spans,b[1]-1).isAir(),"template foundation "+x+","+z);
                for(int y=b[1]+1;y<b[1]+b[4];y++)assertTrue(at(spans,y).isAir(),"template clearance "+x+","+y+","+z);
                assertTrue(at(spans,1000).is(Blocks.STONE),"surface/mining cover");
            }
        assertTrue(GensokyoOldHellTerrain.column(map,7000,5000).isEmpty());
    }
    @Test void capitalStreetPreservesFiveBlockCoreAndSupportedLampsAcrossLayouts() {
        for(int sea:new int[]{1024,640}) {
            var map=map(sea);var other=map(1664-sea);int lamps=0,core=0;
            for(int z=7856;z<=7864;z++)for(int x=3760;x<=3824;x++) {
                var spans=GensokyoOldHellTerrain.column(map,x,z);int floor=sea-400;
                var ground=at(spans,floor);
                assertTrue(ground.is(Blocks.STONE_BRICKS)||ground.is(Blocks.POLISHED_ANDESITE)||ground.is(Blocks.POLISHED_TUFF)||ground.is(Blocks.TUFF_BRICKS)||ground.is(Blocks.POLISHED_BASALT)||ground.is(Blocks.OCHRE_FROGLIGHT));
                assertFalse(at(spans,floor-1).isAir(),"supported pavement");
                if(z>=7858&&z<=7862) {
                    core++;for(int y=floor+1;y<=floor+3;y++)assertTrue(at(spans,y).isAir(),"street core");
                    assertTrue(GensokyoOldHellTerrain.reserved(map,new BlockPos(x,floor+1,z)));
                }
                if(ground.is(Blocks.OCHRE_FROGLIGHT)) {
                    lamps++;assertTrue(at(spans,floor+1).isAir());
                }
                var moved=GensokyoOldHellTerrain.column(other,x,z);assertEquals(spans.size(),moved.size());
                for(int i=0;i<spans.size();i++) {
                    assertEquals(spans.get(i).state(),moved.get(i).state());
                    assertEquals(1664-2*sea,moved.get(i).bottom()-spans.get(i).bottom());
                    assertEquals(1664-2*sea,moved.get(i).top()-spans.get(i).top());
                }
            }
            assertEquals(2,lamps,"inlaid corner lamps at both shoulders");assertEquals(325,core);
        }
    }
    @Test void districtHasTwoConnectedStreetsAndEveryNewDoorHasSupportedClearApproach() {
        var map=map(640);
        var doors=List.of(new int[]{3785,7851,7855},new int[]{3835,7851,7855},new int[]{3875,7851,7855},
                new int[]{3875,7865,7872},new int[]{3785,7915,7919},new int[]{3811,7915,7919},
                new int[]{3873,7915,7919},new int[]{3785,7929,7939},new int[]{3875,7929,7939});
        for(var d:doors)for(int x=d[0]-1;x<=d[0]+1;x++)for(int z=d[1];z<=d[2];z++) {
            var column=GensokyoOldHellTerrain.column(map,x,z);
            assertFalse(at(column,240).isAir(),"doorway support");
            assertTrue(at(column,241).isAir()&&at(column,242).isAir(),"clear entrance "+x+","+z);
        }
        for(int z=7860;z<=7924;z++)for(int x=3850;x<=3854;x++) {
            var column=GensokyoOldHellTerrain.column(map,x,z);
            assertTrue(at(column,241).isAir()&&at(column,242).isAir(),"connecting avenue");
        }
        for(int x:new int[]{3848,3856,3892,3896}) for(int z:new int[]{7866,7918}) {
            var column=GensokyoOldHellTerrain.column(map,x,z);
            assertTrue(at(column,240).is(Blocks.OCHRE_FROGLIGHT),"junction lighting");
            assertTrue(at(column,241).isAir() && at(column,242).isAir());
        }
        for(int z=7904;z<=7908;z++)for(int x=3834;x<=3838;x++) {
            var column=GensokyoOldHellTerrain.column(map,x,z);
            assertTrue(at(column,239).is(Blocks.STONE_BRICKS));
            assertTrue(at(column,240).is(x==3834||x==3838||z==7904||z==7908?Blocks.STONE_BRICKS:Blocks.WATER));
        }
    }
    @Test void capitalAtmosphereFollowsTheActualCavityAndLeavesOtherScenesOutside() {
        for(int sea:new int[]{1024,640}) {
            assertTrue(GensokyoOldHellTerrain.inCapitalSpace(3792.5,sea-399,7860.5,sea));
            assertTrue(GensokyoOldHellTerrain.inCapitalSpace(3792.5,sea-369,7860.5,sea));
            assertFalse(GensokyoOldHellTerrain.inCapitalSpace(3792.5,sea-400,7860.5,sea));
            assertFalse(GensokyoOldHellTerrain.inCapitalSpace(3792.5,sea+100,7860.5,sea));
            assertFalse(GensokyoOldHellTerrain.inCapitalSpace(3424.5,sea+23,8604.5,sea));
            assertFalse(GensokyoOldHellTerrain.inCapitalSpace(3376.5,sea-127,8320.5,sea));
            assertFalse(GensokyoOldHellTerrain.inCapitalSpace(3920.5,sea-590,7728.5,sea));
        }
    }
    @Test void futureUniformLoweringPreservesEverySampleAndProtection() {
        var old=map(1024);var lower=map(640);
        for(var route:List.of(GensokyoOldHellTerrain.MAIN,GensokyoOldHellTerrain.DESCENT))for(var node:route) {
            var a=GensokyoOldHellTerrain.column(old,node.x(),node.z());var b=GensokyoOldHellTerrain.column(lower,node.x(),node.z());
            assertEquals(a.size(),b.size());
            for(int i=0;i<a.size();i++){assertEquals(a.get(i).bottom()-384,b.get(i).bottom());assertEquals(a.get(i).top()-384,b.get(i).top());assertEquals(a.get(i).state(),b.get(i).state());assertTrue(b.get(i).bottom()>0);}
            int y=lower.seaLevel()+node.y()+2;
            assertTrue(at(b,y).isAir());assertTrue(GensokyoOldHellTerrain.reserved(lower,new BlockPos(node.x(),y,node.z())));
        }
    }
}

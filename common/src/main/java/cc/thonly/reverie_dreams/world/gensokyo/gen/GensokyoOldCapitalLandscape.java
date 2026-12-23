package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeProfile;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiPredicate;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.rockNoise;

/** River, bank walk and copses outside the capital's building lots. Heights are relative to the city streets. */
final class GensokyoOldCapitalLandscape {
    private record Point(int x, int z) {}
    private record Green(int x, int z, int rx, int rz) {}
    private record HouseLots(GensokyoMapData map, GensokyoChunkIndex<BoundingBox> bounds, java.util.Set<Long> doors,
                             Map<Long,OldCapitalFrontage.Tile> frontage, Map<Long,OldCapitalFrontage.Yard> yards,
                             java.util.Set<Long> lanes, Map<Long,List<Span>> trees, Map<Long,List<Span>> festival) {}
    record Planting(int x, int z, int ground, GensokyoTreeProfile profile, Block log, Block leaves) {}
    private static final List<Point> RIVER = List.of(
            new Point(3768,7809), new Point(3740,7807), new Point(3714,7800), new Point(3680,7796),
            new Point(3645,7803), new Point(3614,7802), new Point(3588,7809), new Point(3557,7809),
            new Point(3536,7821), new Point(3520,7848), new Point(3520,7885), new Point(3515,7919),
            new Point(3522,7957), new Point(3518,7985), new Point(3527,8022), new Point(3543,8044),
            new Point(3585,8057), new Point(3620,8066), new Point(3660,8063), new Point(3703,8070),
            new Point(3748,8066), new Point(3785,8073), new Point(3825,8065));
    private static final List<Point> RIVER_WALK = List.of(new Point(3740,7860), new Point(3740,7789),
            new Point(3787,7789), new Point(3787,7816), new Point(3808,7816));
    private static final List<Point> WEST_WALK = List.of(new Point(3536,7924), new Point(3534,7955),
            new Point(3536,8000), new Point(3541,8028), new Point(3563,8043), new Point(3614,8053),
            new Point(3656,8050), new Point(3704,8056), new Point(3745,8052), new Point(3745,8000));
    private static final List<Green> COMMONS = List.of(
            new Green(3748,7839,49,21), new Green(3753,7902,27,19), new Green(3595,7969,50,25),
            new Green(3818,7978,59,21), new Green(3657,8042,101,16), new Green(3800,8047,54,16),
            new Green(3888,8042,24,14), new Green(3976,8038,40,14), new Green(4019,7930,8,100));
    private static final GensokyoChunkIndex<BoundingBox> NO_LOTS = new GensokyoChunkIndex<>(List.of(),box->box);
    private static final Map<Long,List<Span>> PREVIEW_TREES = cityTrees(NO_LOTS,java.util.Set.of());
    private static volatile HouseLots houseLots;

    private GensokyoOldCapitalLandscape() {}

    static void column(List<Span> spans, GensokyoMapData map, int x, int z) {
        if (outside(x,z)) return;
        var lots=houseLots;
        if (!map.anchors().isEmpty() && (lots==null || lots.map!=map)) lots=indexHouseLots(map);
        var index=map.anchors().isEmpty()?NO_LOTS:lots.bounds;
        if (insideHouseLot(index,x,z)) return;
        var trees=map.anchors().isEmpty()?PREVIEW_TREES:lots.trees;
        int y = map.seaLevel()-400;
        double river = riverMargin(x,z);
        double green = commonsWeight(x,z);
        boolean riverWalk = distance(RIVER_WALK,x,z) <= 2.5;
        boolean westWalk = distance(WEST_WALK,x,z) <= 1.5;
        boolean deck = onDeck(x,z);
        if (river <= 0) {
            int bed = y + bedOffset(river);
            spans.add(new Span(y-24,bed,Blocks.STONE.defaultBlockState()));
            boolean light = river < -2 && Math.floorMod(x*17+z*11,89)==0;
            spans.add(new Span(bed,bed+1,(light?Blocks.OCHRE_FROGLIGHT:Blocks.GRAVEL).defaultBlockState()));
            spans.add(new Span(bed+1,y-4,Blocks.WATER.defaultBlockState()));
            spans.add(new Span(y-4,y+8,Blocks.AIR.defaultBlockState()));
        } else if (river < 12 || green > 0 || treeRoot(trees,x,z)) {
            int ground = y + groundOffset(x,z,river,green);
            spans.add(new Span(y-24,ground-2,Blocks.STONE.defaultBlockState()));
            boolean quay = z>GensokyoOldHellTerrain.CITY_GATE.z()+160 && z<8068 && river<6
                    && z<RIVER.get(RIVER.size()-3).z && x>3550 && x<3800;
            spans.add(new Span(ground-2,ground,(quay ? Blocks.TUFF_BRICKS : Blocks.TUFF).defaultBlockState()));
            double cover = rockNoise(x,z,7,607);
            Block surface = river < 1.5 ? cover<-.30?Blocks.COBBLESTONE:Blocks.GRAVEL
                    : quay ? Blocks.POLISHED_TUFF : green>0 && green<.55 && cover<.25 ? Blocks.TUFF
                    : cover < -.25 ? Blocks.ROOTED_DIRT : cover>.18 ? Blocks.MOSS_BLOCK : Blocks.ANDESITE;
            spans.add(new Span(ground,ground+1,surface.defaultBlockState()));
            spans.add(new Span(ground+1,Math.max(ground+2,y+7),Blocks.AIR.defaultBlockState()));
            if (!riverWalk && !westWalk && !deck && !GensokyoOldCapitalDistrict.walkway(x,z)) {
                double plant = rockNoise(x,z,2,619);
                if (surface == Blocks.MOSS_BLOCK && plant > .22) {
                    Block plantBlock = plant > .73 ? Blocks.AZALEA : plant > .48 ? Blocks.FERN : Blocks.MOSS_CARPET;
                    spans.add(new Span(ground+1,ground+2,plantBlock.defaultBlockState()));
                }
            }
        }
        // The south city bank is worked stone. Three low wharf platforms open onto
        // the continuous towpath; the opposite bank keeps its sediment and rock.
        var gate=GensokyoOldHellTerrain.CITY_GATE;
        int east=x-gate.x(),south=z-gate.z();
        if(east>=-198 && east<=49 && south>=179 && south<=211 && river>0 && river<=7) {
            double centre=0;
            for(int i=RIVER.size()-7;i<RIVER.size()-1;i++) {
                var a=RIVER.get(i);var b=RIVER.get(i+1);
                if(x>=a.x && x<=b.x) {centre=a.z+(b.z-a.z)*(x-a.x)/(double)(b.x-a.x);break;}
            }
            if (z<centre) {
                int quayY=y-1;
                spans.add(new Span(y-7,quayY,Blocks.TUFF_BRICKS.defaultBlockState()));
                spans.add(new Span(quayY,quayY+1,(river<=1.8 ? Blocks.CHISELED_TUFF_BRICKS : Blocks.SPRUCE_PLANKS).defaultBlockState()));
                spans.add(new Span(quayY+1,y+6,Blocks.AIR.defaultBlockState()));
                // The inner half-step joins the higher promenade without a jump.
                if(river>=5) spans.add(new Span(quayY+1,quayY+2,Blocks.SPRUCE_SLAB.defaultBlockState()));
                boolean bollard=(east==-144 || east==-137 || east==-52 || east==-45 || east==12 || east==19);
                if(bollard && river<=1.4) {
                    spans.add(new Span(quayY+1,quayY+2,Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()));
                    spans.add(new Span(quayY+2,quayY+3,Blocks.LANTERN.defaultBlockState()));
                }
            }
        }
        if (riverWalk || westWalk || deck) {
            // Bridge deck spans water. The abutments only occupy dry banks.
            if (river > 0) spans.add(new Span(y-24,y,Blocks.STONE.defaultBlockState()));
            spans.add(new Span(y,y+1,(deck?Blocks.SPRUCE_PLANKS:westWalk?Blocks.COBBLESTONE:Blocks.STONE_BRICKS).defaultBlockState()));
            spans.add(new Span(y+1,y+7,Blocks.AIR.defaultBlockState()));
            if (deck && Math.abs(x-3740)==4) {
                var fence = Blocks.SPRUCE_FENCE.defaultBlockState()
                        .setValue(FenceBlock.NORTH,z>7795)
                        .setValue(FenceBlock.SOUTH,z<7819);
                spans.add(new Span(y+1,y+2,fence));
                if (z==7795 || z==7807 || z==7819)
                    spans.add(new Span(y+2,y+3,Blocks.LANTERN.defaultBlockState()));
            }
        }
        if (!map.anchors().isEmpty() && river>12 && !riverWalk && !westWalk && !deck && !atMarket(x,z)) {
            var tile=lots.frontage.get(BlockPos.asLong(x,0,z));
            if (tile!=null) OldCapitalFrontage.column(spans,tile,y);
        }
        if (atMarket(x,z)) marketLanding(spans,x,z,y);
        treeColumn(spans,trees,y,x,z);
    }

    static void southernYard(List<Span> spans,GensokyoMapData map,int x,int z) {
        if (outside(x,z) || map.anchors().isEmpty()) return;
        var lots=houseLots;
        if(lots==null || lots.map!=map) lots=indexHouseLots(map);
        long cell=BlockPos.asLong(x,0,z);
        if (lots.lanes.contains(cell)) {
            int grade=map.seaLevel()-400;
            boolean curb=!lots.lanes.contains(BlockPos.asLong(x-1,0,z)) || !lots.lanes.contains(BlockPos.asLong(x+1,0,z));
            Block paving=curb ? (Math.floorMod(z,12)==0 ? Blocks.OCHRE_FROGLIGHT : Blocks.POLISHED_BASALT)
                    : Blocks.TUFF_BRICKS;
            spans.add(new Span(grade-3,grade,Blocks.STONE.defaultBlockState()));
            spans.add(new Span(grade,grade+1,paving.defaultBlockState()));
            spans.add(new Span(grade+1,grade+7,Blocks.AIR.defaultBlockState()));
            return;
        }
        var yard=lots.yards.get(cell);
        int y=map.seaLevel()-400;
        if(yard!=null) {
            spans.add(new Span(y-3,y,Blocks.STONE.defaultBlockState()));
            spans.add(new Span(y,y+1,yard.paving().defaultBlockState()));
            spans.add(new Span(y+1,y+6,Blocks.AIR.defaultBlockState()));
            int h=y;
            for(var block:yard.stack()) {
                h++;
                spans.add(new Span(h,h+1,OldCapitalFrontage.yardState(lots.yards,x,z,block)));
            }
        }
        treeColumn(spans,lots.festival,y,x,z);
    }

    private static boolean outside(int x, int z) {
        return x<3498 || x>GensokyoOldHellTerrain.CITY_EAST+8 || z<7775 || z>8090;
    }

    private static boolean onDeck(int x, int z) {
        return x>=3736 && x<=3744 && z>=7795 && z<=7819;
    }

    private static boolean atMarket(int x, int z) {
        return x>=3743 && x<=3762 && z>=7820 && z<=7827;
    }

    static boolean containsLowCavity(double x, double y, double z, int seaLevel) {
        double ground=y-(seaLevel-400);
        if (ground<=-10 || ground>=30) return false;
        int bx=(int)Math.floor(x),bz=(int)Math.floor(z);
        return !outside(bx,bz) && (riverMargin(bx,bz)<13 || onDeck(bx,bz)
                || distance(RIVER_WALK,bx,bz)<5 || distance(WEST_WALK,bx,bz)<4);
    }

    private static boolean insideHouseLot(GensokyoChunkIndex<BoundingBox> lots, int x, int z) {
        for (var bounds : lots.at(x>>4,z>>4))
            if (x>=bounds.minX() && x<=bounds.maxX() && z>=bounds.minZ() && z<=bounds.maxZ()) return true;
        return false;
    }

    private static synchronized HouseLots indexHouseLots(GensokyoMapData map) {
        if (houseLots!=null && houseLots.map==map) return houseLots;
        var bounds=new ArrayList<BoundingBox>();
        var doors=new HashSet<Long>();
        var rearPassages=new HashSet<Long>();
        var frontage=new HashMap<Long,OldCapitalFrontage.Tile>();
        var yards=new HashMap<Long,OldCapitalFrontage.Yard>();
        for (var anchor : map.anchors()) {
            if (!anchor.id().getPath().startsWith("old_capital_house_") || anchor.template()==null) continue;
            var size=BuiltInRegistryProviders.GENSOKYO_STRUCTURE_METADATA.get(anchor.template())
                    .orElseThrow(() -> new IllegalStateException("Missing capital house dimensions: "+anchor.template()))
                    .value().size();
            bounds.add(GensokyoNaturalCaves.templateBounds(anchor,size));
            var rotation=net.minecraft.world.level.block.Rotation.valueOf(anchor.rotation());
            var mirror=net.minecraft.world.level.block.Mirror.valueOf(anchor.mirror());
            int doorway=size.getX()<=9 ? 1 : 2;
            for (int offset=-doorway; offset<=doorway; offset++) for (int depth=-20; depth<=4; depth++) {
                var local=new BlockPos(size.getX()/2+offset,0,depth);
                var door=net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(local,mirror,rotation,BlockPos.ZERO).offset(anchor.pos());
                doors.add(BlockPos.asLong(door.getX(),0,door.getZ()));
            }
            // The short counters open through their rear wall. A perpendicular lot's
            // garden fence must stop clear of these exits, regardless of anchor order.
            if (size.getX()<=15) {
                for (int dx=-1;dx<=1;dx++) for (int dz=0;dz<OldCapitalRows.rearPath(size);dz++) {
                    var local=new BlockPos(size.getX()/2+dx,0,size.getZ()+dz);
                    var exit=net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate
                            .transform(local,mirror,rotation,BlockPos.ZERO).offset(anchor.pos());
                    rearPassages.add(BlockPos.asLong(exit.getX(),0,exit.getZ()));
                }
            }
            OldCapitalFrontage.plan(frontage,anchor,size);
            OldCapitalFrontage.planSouthernYards(yards,anchor,size);
        }
        var index=new GensokyoChunkIndex<>(bounds,box->box);
        yards.entrySet().removeIf(entry->{
            int x=BlockPos.getX(entry.getKey()),z=BlockPos.getZ(entry.getKey());
            return insideHouseLot(index,x,z) || riverMargin(x,z)<=12 || distance(WEST_WALK,x,z)<=2.5;
        });
        for (long cell:rearPassages)
            yards.computeIfPresent(cell,(key,yard)->new OldCapitalFrontage.Yard(Blocks.GRAVEL));
        var lanes=OldCapitalSettlement.lanes(bounds);
        var cleared=new HashSet<>(frontage.keySet());
        cleared.addAll(lanes);
        yards.keySet().removeAll(lanes);
        cleared.addAll(yards.keySet());
        var trees=cityTrees(index,cleared);
        var festival=bounds.isEmpty() ? Map.<Long,List<Span>>of() : OldCapitalFestival.plan(
                bounds,doors,rearPassages,lanes,trees.keySet(),yards,OldCapitalFestival.Materials.registered());
        return houseLots=new HouseLots(map,index,java.util.Set.copyOf(doors),Map.copyOf(frontage),Map.copyOf(yards),lanes,trees,festival);
    }

    static boolean doorApproach(GensokyoMapData map,int x,int z) {
        if (map.anchors().isEmpty()) return false;
        var lots=houseLots;
        if (lots==null || lots.map!=map) lots=indexHouseLots(map);
        return lots.doors.contains(BlockPos.asLong(x,0,z));
    }

    static int foundationTopOffset(int x, int z) {
        double margin=riverMargin(x,z);
        if (margin<=0) return bedOffset(margin);
        return margin<12?Math.min(-1,groundOffset(x,z,margin,0)):-1;
    }

    private static void marketLanding(List<Span> spans, int x, int z, int y) {
        spans.add(new Span(y-24,y,Blocks.STONE.defaultBlockState()));
        spans.add(new Span(y,y+1,Blocks.STONE_BRICKS.defaultBlockState()));
        spans.add(new Span(y+1,y+6,Blocks.AIR.defaultBlockState()));
        int bay=Math.floorMod(x-3747,8);
        if(x<3747 || bay>4 || z>7822) return;
        if((bay==0 || bay==4) && (z==7820 || z==7822))
            spans.add(new Span(y+1,y+4,Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()));
        if (z==7821 && bay==2)
            spans.add(new Span(y+1,y+2,Blocks.BARREL.defaultBlockState()));
        spans.add(new Span(y+4,y+5,(bay%2==0?Blocks.TERRACOTTA:Blocks.BROWN_TERRACOTTA).defaultBlockState()));
        if (z==7822 && bay==2) spans.add(new Span(y+3,y+4,Blocks.LANTERN.defaultBlockState()
                .setValue(LanternBlock.HANGING,true)));
    }

    private static boolean treeRoot(Map<Long,List<Span>> trees, int x, int z) {
        var column=trees.get(BlockPos.asLong(x,0,z));
        if (column == null) return false;
        int root=groundOffset(x,z,riverMargin(x,z),commonsWeight(x,z))+1;
        return column.stream().anyMatch(span -> span.bottom()==root && span.state().getBlock() instanceof RotatedPillarBlock);
    }

    static int bedOffset(double riverMargin) {
        return -7-Math.min(3,(int)Math.floor(-riverMargin*.48));
    }

    private static int groundOffset(int x, int z, double river, double green) {
        if (river < 5) return -4+Math.clamp((int)Math.floor(river+rockNoise(x,z,6,673)),0,4);
        double shore=Math.clamp((river-5)/3,0,1)*Math.clamp((12-river)/3,0,1);
        double relief=2.7*rockNoise(x,z,18,593)+1.7*rockNoise(x,z,7,599);
        return (int)Math.round(shore*relief+green*Math.max(0,.3+relief*.45));
    }

    static double riverMargin(int x, int z) {
        return distance(RIVER,x,z)-(5.7+1.6*rockNoise(x,z,18,587));
    }

    private static double distance(List<Point> line, int x, int z) {
        double best = Double.POSITIVE_INFINITY;
        for (int i=1;i<line.size();i++) {
            var a=line.get(i-1);
            var b=line.get(i);
            double dx=b.x-a.x, dz=b.z-a.z;
            double t=Math.clamp(((x-a.x)*dx+(z-a.z)*dz)/(dx*dx+dz*dz),0,1);
            double qx=x-a.x-t*dx, qz=z-a.z-t*dz;
            best=Math.min(best,qx*qx+qz*qz);
        }
        return Math.sqrt(best);
    }

    private static double commonsWeight(int x, int z) {
        double weight=0;
        for (var green : COMMONS) {
            double dx=(x-green.x)/(double)green.rx,dz=(z-green.z)/(double)green.rz;
            weight=Math.max(weight,1-dx*dx-dz*dz);
        }
        return Math.clamp((weight+.23*rockNoise(x,z,10,677)-.18)*2.2,0,1);
    }

    private static Map<Long,List<Span>> cityTrees(GensokyoChunkIndex<BoundingBox> lots, java.util.Set<Long> frontage) {
        var plantings = new ArrayList<Planting>();
        for (Point point : List.of(new Point(3734,7830),new Point(3755,7838),new Point(3768,7828),
                new Point(3733,7848),new Point(3765,7851),new Point(3758,7874),new Point(3753,7906),
                new Point(3770,7910),new Point(3616,7949),new Point(3604,7976),new Point(3586,7987),
                new Point(3815,7974),new Point(3776,7980),new Point(3835,7985),new Point(3860,7977),
                new Point(3800,8043),new Point(3714,8044),new Point(3651,8043),new Point(3559,8037),
                new Point(3722,7813),new Point(3707,7787),new Point(3680,7809),
                new Point(3648,7792),new Point(3627,7814),new Point(3598,7793),new Point(3567,7821),
                new Point(3537,7843),new Point(3509,7868),new Point(3535,7897),new Point(3504,7914),
                new Point(3509,7957),new Point(3531,7972),new Point(3512,8006),new Point(3539,8046),
                new Point(3571,8064),new Point(3588,8046),new Point(3639,8053),new Point(3674,8075),
                new Point(3696,8059),new Point(3724,8076),new Point(3764,8058),new Point(3791,8062),
                new Point(3823,8053),new Point(3834,8069))) {
            if (commonsWeight(point.x,point.z)>.25 && riverMargin(point.x,point.z)>12) continue;
            if (riverMargin(point.x,point.z)>0 && distance(WEST_WALK,point.x,point.z)>3
                    && !GensokyoOldCapitalDistrict.walkway(point.x,point.z)) addTree(plantings,point);
        }
        return trees(plantings,(plant,point)->{
            int x=plant.x+point.x(),z=plant.z+point.z(),y=plant.ground+1+point.y();
            if (frontage.contains(BlockPos.asLong(x,0,z)) || GensokyoOldCapitalDistrict.terrace(x,z)) return false;
            if (outside(x,z) || insideHouseLot(lots,x,z) || onDeck(x,z) || atMarket(x,z)) return false;
            if (riverMargin(x,z)<=0 && y<1) return false;
            if (distance(RIVER_WALK,x,z)<=2.5 || distance(WEST_WALK,x,z)<=1.5) return y>=7;
            if (GensokyoOldCapitalDistrict.walkway(x,z)) return y>=8;
            var route=GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.MAIN,x,z);
            return route.distanceSquared()>64 || y+(-400)<route.floor()-4 || y+(-400)>route.floor()+14;
        });
    }

    private static void addTree(List<Planting> plantings, Point point) {
        boolean birch = (plantings.size()%4)==1;
        plantings.add(new Planting(point.x,point.z,groundOffset(point.x,point.z,
                riverMargin(point.x,point.z),commonsWeight(point.x,point.z)),
                birch?GensokyoTreeProfile.YOUNG_BIRCH:GensokyoTreeProfile.UNDERSTORY_OAK,
                birch?Blocks.MANGROVE_LOG:Blocks.DARK_OAK_LOG,birch?Blocks.AZALEA_LEAVES:Blocks.DARK_OAK_LEAVES));
    }

    static Map<Long,List<Span>> trees(List<Planting> plantings, BiPredicate<Planting,GensokyoTreeShape.Point> fits) {
        Map<Long,List<Span>> columns = new HashMap<>();
        for (Planting planting : plantings) {
            var tree=GensokyoTreeShape.create(planting.profile.settings(),new Random(BlockPos.asLong(planting.x,0,planting.z)));
            // Keep the complete branch skeleton. Remove leaf tips disconnected by corridor clearance.
            var allowed=new HashSet<GensokyoTreeShape.Point>();
            var connected=new HashSet<GensokyoTreeShape.Point>();
            var pending=new ArrayDeque<GensokyoTreeShape.Point>();
            for (var voxel : tree.voxels()) {
                if (!fits.test(planting,voxel.point())) continue;
                if (voxel.log()) {
                    connected.add(voxel.point());
                    pending.add(voxel.point());
                } else allowed.add(voxel.point());
            }
            if (connected.size()!=tree.voxels().stream().filter(GensokyoTreeShape.Voxel::log).count()) continue;
            while (!pending.isEmpty()) {
                var point=pending.removeFirst();
                for (var dir : Direction.values()) {
                    var neighbor=new GensokyoTreeShape.Point(point.x()+dir.getStepX(),point.y()+dir.getStepY(),point.z()+dir.getStepZ());
                    if (allowed.remove(neighbor)) {
                        connected.add(neighbor);
                        pending.add(neighbor);
                    }
                }
            }
            for (var voxel : tree.voxels()) {
                var point=voxel.point();
                if (!connected.contains(point)) continue;
                var state=voxel.log()
                        ? planting.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.valueOf(voxel.axis().name()))
                        : planting.leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true);
                int y=planting.ground+1+point.y();
                long key=BlockPos.asLong(planting.x+point.x(),0,planting.z+point.z());
                columns.computeIfAbsent(key,ignored->new ArrayList<>()).add(new Span(y,y+1,state));
            }
        }
        return Map.copyOf(columns);
    }

    static void treeColumn(List<Span> spans, Map<Long,List<Span>> trees, int y, int x, int z) {
        var column=trees.get(BlockPos.asLong(x,0,z));
        if (column != null)
            for (Span part : column) spans.add(new Span(y+part.bottom(),y+part.top(),part.state()));
    }
}

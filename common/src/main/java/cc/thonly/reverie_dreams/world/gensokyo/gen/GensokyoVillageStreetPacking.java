package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Fit the remaining street frontages before furnishing the yards. Planning runs once per level. */
final class GensokyoVillageStreetPacking {
    private static final Identifier POOL=Identifier.parse("reverie_dreams:gensokyo/human_village/courtyard_homes/start");
    private record Front(int x,int z,Direction outward,int distance,long order) {}
    private record Home(GensokyoMapData.Anchor anchor,BoundingBox box,BlockPos entry) {}

    static List<GensokyoMapData.Anchor> arrange(ServerLevel level,GensokyoMapData map,
            List<GensokyoMapData.Anchor> houses,Set<Long> fixed,long seed) {
        if(!GensokyoVillageJigsaw.hasVillageLots(houses)) return houses;
        var result=new ArrayList<>(houses);var blocked=new HashSet<>(fixed);
        var village=GensokyoVillageDecorations.villageBoundary(level);
        int minX=Integer.MAX_VALUE,minZ=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,maxZ=Integer.MIN_VALUE;
        for(var a:houses) {
            var box=box(level,a);reserve(blocked,box,1);
            minX=Math.min(minX,box.minX()-12);maxX=Math.max(maxX,box.maxX()+12);
            minZ=Math.min(minZ,box.minZ()-12);maxZ=Math.max(maxZ,box.maxZ()+12);
            reserveDoors(level,a,blocked,map);
        }
        for(var a:map.anchors()) if(isProtectedBuilding(a)) reserve(blocked,box(level,a),3);
        if(GensokyoVillageBlock.active(houses)) GensokyoVillageBlock.reserveCourtyard(blocked);
        if(houses.stream().anyMatch(a->a.id().getPath().startsWith("human_village_quarter_")))
            GensokyoVillageQuarter.layout(seed,map).reserve(blocked);
        var fronts=new ArrayList<Front>();
        for(int x=minX;x<=maxX;x++) for(int z=minZ;z<=maxZ;z++) {
            if(!village.contains(x,z)||blocked.contains(column(x,z))||!land(map,x,z)) continue;
            for(var d:Direction.Plane.HORIZONTAL) {
                // A short, straight approach joins an existing street; no new roads are invented.
                int distance=0;
                for(int step=1;step<=7;step++) {
                    int xx=x+d.getStepX()*step,zz=z+d.getStepZ()*step;
                    if(map.roads().pavementY(xx,zz)==GensokyoVillageHeight.ground(map)){distance=step;break;}
                    if(blocked.contains(column(xx,zz))||!land(map,xx,zz))break;
                }
                if(distance==0)continue;
                // Reject narrow strips before asking native jigsaw for a weighted house.
                boolean room=true;var side=d.getClockWise();
                for(int depth=1;depth<=7&&room;depth++) for(int width=-3;width<=3;width++) {
                    int xx=x-d.getStepX()*depth+side.getStepX()*width,zz=z-d.getStepZ()*depth+side.getStepZ()*width;
                    if(blocked.contains(column(xx,zz))||!land(map,xx,zz)||!village.contains(xx,zz)){room=false;break;}
                }
                if(room)fronts.add(new Front(x,z,d,distance,Mth.getSeed(new BlockPos(x,d.ordinal(),z))^seed*0x632BE59BD9B4E019L));
            }
        }
        // Keep all original street lots ahead of homes with a longer setback.
        fronts.sort(Comparator.comparingInt((Front f) -> f.distance <= 3 ? 0 : f.distance)
                .thenComparingLong(Front::order).thenComparingInt(Front::x).thenComparingInt(Front::z));
        var options=new EnumMap<Direction,List<Home>>(Direction.class);
        for(var d:Direction.Plane.HORIZONTAL) {
            Rotation rotation=switch(d){case EAST->Rotation.CLOCKWISE_90;case SOUTH->Rotation.CLOCKWISE_180;case WEST->Rotation.COUNTERCLOCKWISE_90;default->Rotation.NONE;};
            var socket=new GensokyoMapData.Anchor(Identifier.parse("reverie_dreams:human_village_frontage_probe"),"jigsaw",null,POOL,new BlockPos(0,GensokyoVillageHeight.ground(map)+1,0),rotation.name(),"NONE",1,1);
            var choices=new ArrayList<Home>();var seen=new HashSet<Identifier>();
            for(int i=0;i<48;i++) {
                var a=GensokyoVillageJigsaw.choose(level,socket,seed+i*0x9E3779B97F4A7C15L);
                if(!seen.add(a.template()))continue;
                var t=level.getStructureManager().getOrCreate(a.template());
                var connector=((StructureTemplateAccessor)t).reverie$getPalettes().getFirst().blocks().stream().filter(b->b.state().is(Blocks.JIGSAW)).findFirst().orElseThrow();
                var entry=StructureTemplate.transform(connector.pos(),Mirror.NONE,rotation,BlockPos.ZERO).offset(a.pos());
                choices.add(new Home(a,box(level,a),entry));
            }
            options.put(d,List.copyOf(choices));
        }
        int additions = 0;
        for(var f:fronts) {
            boolean recessed = f.distance > 3;
            if (recessed && additions >= 8) break;
            if (recessed && !clearApproach(f, blocked, village, map)) continue;
            if(blocked.contains(column(f.x,f.z)))continue;
            var choices=options.get(f.outward);int start=Math.floorMod(f.order,choices.size());
            var ranked = new ArrayList<>(choices);
            Collections.rotate(ranked, -start);
            ranked.sort(Comparator.comparingInt(h -> -GensokyoVillageRenewal.preference(h.anchor.template(),
                    new BlockPos(f.x, GensokyoVillageHeight.ground(map) + 1, f.z), result)));
            for(var h:ranked) {
                int dx=f.x-h.entry.getX(),dz=f.z-h.entry.getZ();
                var b=h.box.moved(dx,0,dz);boolean fits=true;
                for(int x=b.minX();x<=b.maxX()&&fits;x++) for(int z=b.minZ();z<=b.maxZ();z++)
                    if(blocked.contains(column(x,z))||!land(map,x,z)||!village.contains(x,z)){fits=false;break;}
                if(!fits)continue;
                var id=Identifier.parse("reverie_dreams:human_village_frontage_"+f.x+"_"+f.z+"_"+f.outward.getSerializedName());
                var a=new GensokyoMapData.Anchor(id,"template",h.anchor.template(),null,h.anchor.pos().offset(dx,0,dz),h.anchor.rotation(),"NONE",1,1);
                if (recessed) {
                    additions++;
                    for (int step = 1; step < f.distance; step++)
                        blocked.add(column(f.x + step * f.outward.getStepX(), f.z + step * f.outward.getStepZ()));
                }
                result.add(a);reserve(blocked,b,1);reserveDoors(level,a,blocked,map);break;
            }
        }
        return List.copyOf(result);
    }

    // Earlier lots may have filled a gap since the initial street scan.
    private static boolean clearApproach(Front f, Set<Long> blocked,
            Polygon2D village, GensokyoMapData map) {
        for (int step = 1; step < f.distance; step++) {
            int x = f.x + step * f.outward.getStepX();
            int z = f.z + step * f.outward.getStepZ();
            if (blocked.contains(column(x,z)) || !village.contains(x,z) || !land(map,x,z)) return false;
        }
        return true;
    }

    private static boolean land(GensokyoMapData map,int x,int z){return map.heightAt(x,z)==GensokyoVillageHeight.ground(map) && map.surfaceStateAt(x,z).is(Blocks.GRASS_BLOCK)&&map.roads().pavementY(x,z)==GensokyoMapData.NO_SURFACE;}
    private static long column(int x,int z){return BlockPos.asLong(x,0,z);}
    static boolean isProtectedBuilding(GensokyoMapData.Anchor a) {
        if(a.template()==null || !a.id().getPath().startsWith("human_village_")) return false;
        String p=a.template().getPath();
        return !p.contains("public_realm")&&!p.contains("canal")&&!p.contains("wall")&&!p.contains("bridge");
    }
    private static BoundingBox box(ServerLevel l,GensokyoMapData.Anchor a){return l.getStructureManager().getOrCreate(a.template()).getBoundingBox(new StructurePlaceSettings().setRotation(Rotation.valueOf(a.rotation())).setMirror(Mirror.valueOf(a.mirror())),a.pos());}
    private static void reserve(Set<Long> blocked,BoundingBox b,int margin){for(int x=b.minX()-margin;x<=b.maxX()+margin;x++)for(int z=b.minZ()-margin;z<=b.maxZ()+margin;z++)blocked.add(column(x,z));}
    private static void reserveDoors(ServerLevel l,GensokyoMapData.Anchor a,Set<Long> blocked,GensokyoMapData map) {
        var rotation=Rotation.valueOf(a.rotation());
        for(var b:((StructureTemplateAccessor)l.getStructureManager().getOrCreate(a.template())).reverie$getPalettes().getFirst().blocks()) {
            if(!(b.state().getBlock() instanceof DoorBlock)||b.state().getValue(DoorBlock.HALF)!=DoubleBlockHalf.LOWER)continue;
            var p=StructureTemplate.transform(b.pos(),Mirror.NONE,rotation,BlockPos.ZERO).offset(a.pos());if(p.getY()>GensokyoVillageHeight.ground(map)+2)continue;
            var outward=b.state().rotate(rotation).getValue(DoorBlock.FACING);
            for(var d:List.of(outward,outward.getOpposite())) for(int step=1;step<=4;step++) for(int width=-1;width<=1;width++) {
                var q=p.relative(d,step).relative(d.getClockWise(),width);blocked.add(column(q.getX(),q.getZ()));
            }
        }
    }
}

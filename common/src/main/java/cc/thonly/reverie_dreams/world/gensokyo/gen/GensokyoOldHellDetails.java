package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.ARRIVAL;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.CITY_GATE;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.DESCENT;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.MAIN;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Node;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.basinRoof;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.chamberGround;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.rockNoise;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.routeSample;

/** Rocky former prison, deeper lava basin, and Minecraft walking aids. */
final class GensokyoOldHellDetails {
    private static final Map<Long,Node> LAMPS=lamps();
    private static final BlockState RAIL=Blocks.COBBLESTONE_WALL.defaultBlockState()
            .setValue(WallBlock.NORTH,WallSide.LOW).setValue(WallBlock.SOUTH,WallSide.LOW)
            .setValue(WallBlock.EAST,WallSide.LOW).setValue(WallBlock.WEST,WallSide.LOW);
    private GensokyoOldHellDetails() {}

    static void basins(List<Span> spans,GensokyoMapData map,int x,int z) {
        int sea=map.seaLevel();
        double thermal=thermalRadius(x,z);
        if(thermal<1&&!furnaceFootprint(x,z)) {
            int bed=thermalBed(x,z,sea,thermal),lava=sea-600;
            int surface=Math.max(bed,lava);
            int roof=basinRoof(x,z,sea,surface);
            if(surface<roof) {
                spans.add(new Span(Math.max(map.minY()+1,sea-639),bed+1,Blocks.BASALT.defaultBlockState()));
                if(bed<lava)spans.add(new Span(bed+1,lava+1,Blocks.LAVA.defaultBlockState()));
                if(surface+1<roof)spans.add(new Span(surface+1,roof,Blocks.AIR.defaultBlockState()));
            }
        }
        double q=prisonRadius(x,z);
        if(q<1) {
            int floor=prisonFloor(x,z,sea,q);
            spans.add(new Span(floor+1,sea-478,Blocks.AIR.defaultBlockState()));
            FormerHellGrounds.ground(spans,x,z,sea,floor);
        }
        // A lower, continuous lava basin distinguishes stage 6 from stage 5's broken rock.
        q=square((x-3920)/55.0)+square((z-7660)/29.0);
        if(q<1) {
            spans.add(new Span(sea-602,sea-598,Blocks.BLACKSTONE.defaultBlockState()));
            spans.add(new Span(sea-598,sea-594,Blocks.LAVA.defaultBlockState()));
            spans.add(new Span(sea-594,sea-590,Blocks.AIR.defaultBlockState()));
        }
        furnaceBank(spans,x,z,sea);
    }

    private static void furnaceBank(List<Span> spans,int x,int z,int sea) {
        double distance = furnaceEdge(x,z);
        if (distance == 0 || distance >= 30) return;
        double width=20+7*rockNoise(x,z,26,487)+3*rockNoise(x,z,9,491);
        // Carry the foundation's exposed edge down to the lava along an irregular basalt bank.
        if(distance<width) {
            int top=sea-600+(int)Math.floor(8*(1-distance/width));
            spans.add(new Span(sea-639,top+1,Blocks.BASALT.defaultBlockState()));
        }
    }

    static boolean inBasin(double x,double y,double z,int sea) {
        double q=prisonRadius(x,z);
        if (q<1 && y>prisonFloor(x,z,sea,q) && y<sea-478) return true;
        double thermal = thermalRadius(x,z);
        if (thermal < 1 && !furnaceFootprint(x,z)) {
            int surface = Math.max(sea-600, thermalBed(x,z,sea,thermal));
            if (y > surface && y < basinRoof((int)Math.floor(x),(int)Math.floor(z),sea,surface)) return true;
        }
        return square((x-3920)/55.0)+square((z-7660)/29.0)<1 && y>sea-602 && y<sea-590;
    }

    private static double prisonRadius(double x,double z) {
        double warp=1+.08*Math.sin(x*.037)+.06*Math.cos(z*.041);
        return (square((x-4140)/90.0)+square((z-7750)/85.0))/warp;
    }

    private static int prisonFloor(double x,double z,int sea,double q) {
        double natural=-508+Math.round(18*q+12*rockNoise(x,z,24,191)+5*rockNoise(x,z,9,211));
        return sea+Math.min(-481,FormerHellGrounds.floor(x,z,natural));
    }

    static int foundation(int x,int z,int sea,int base) {
        double thermal=thermalRadius(x,z);
        if(thermal<1&&!furnaceFootprint(x,z))base=Math.min(base,thermalBed(x,z,sea,thermal)-4);
        double q=prisonRadius(x,z);
        if(q<1)base=Math.min(base,prisonFloor(x,z,sea,q)-3);
        if(square((x-3920)/55.0)+square((z-7660)/29.0)<1)base=Math.min(base,sea-603);
        return base;
    }

    static void navigation(List<Span> spans,GensokyoMapData map,int x,int z) {
        var lamp=LAMPS.get(BlockPos.asLong(x,0,z));
        if(lamp!=null&&!(upperTurn(x,z)&&routeSample(DESCENT,x,z).distanceSquared()<=16)) {
            var main=routeSample(MAIN,x,z);var descent=routeSample(DESCENT,x,z);
            var route=main.distanceSquared()<descent.distanceSquared()?main:descent;
            int y=map.seaLevel()+route.floor();
            if(!(route==main&&main.floor()>=-400&&main.floor()<=-396&&GensokyoOldCapitalDistrict.walkway(x,z))) {
                spans.add(new Span(GensokyoOldHellTerrain.roadBase(map,x,z,y),y+2,Blocks.COBBLESTONE.defaultBlockState()));
                spans.add(new Span(y+2,y+3,Blocks.LANTERN.defaultBlockState()));
            }
        }
        // Only the exposed arrival slope and the deep descent need continuous side guards.
        guard(spans,map,x,z,ARRIVAL);
        guard(spans,map,x,z,DESCENT);
        int cacheFloor=map.seaLevel()+12;
        if(x==3430&&z==8580)spans.add(new Span(cacheFloor+1,cacheFloor+2,Blocks.BARREL.defaultBlockState()
                .setValue(BarrelBlock.FACING,Direction.WEST)));
        if(x==3430&&z==8581) {
            spans.add(new Span(cacheFloor,cacheFloor+2,Blocks.MOSSY_COBBLESTONE.defaultBlockState()));
            spans.add(new Span(cacheFloor+2,cacheFloor+3,Blocks.LANTERN.defaultBlockState()));
        }
    }

    private static void guard(List<Span> spans,GensokyoMapData map,int x,int z,List<Node> route) {
        if(x>=3760&&x<=3824&&z>=7856&&z<=7864)return;
        var sample=routeSample(route,x,z);
        double best=sample.distanceSquared(),grade=sample.grade();
        if(route==ARRIVAL && sample.floor()<=-396 && (GensokyoOldCapitalDistrict.walkway(x,z)
                || sample.floor()==-400 && GensokyoOldCapitalLandscape.riverMargin(x,z)>2))return;
        // The first part lies below the palace; never add anything to its original floor or room.
        if(sample.endCap()||route==DESCENT&&grade>-406)return;
        if(best<10.3||best>20.3)return;
        double clear=upperTurn(x,z)?16:9;
        if(routeSample(MAIN,x,z).distanceSquared()<=clear||routeSample(DESCENT,x,z).distanceSquared()<=clear)return;
        int y=map.seaLevel()+sample.floor();
        spans.add(new Span(GensokyoOldHellTerrain.roadBase(map,x,z,y),y+1,Blocks.STONE.defaultBlockState()));
        spans.add(new Span(y+1,y+2,RAIL));
    }

    private static boolean upperTurn(int x,int z) {return x>=3914&&x<=3940&&z>=7756&&z<=7784;}

    private static Map<Long,Node> lamps() {
        var result=new HashMap<Long,Node>();
        for(var route:List.of(MAIN,DESCENT))for(int i=1;i<route.size();i++) {
            var a=route.get(i-1);var b=route.get(i);double dx=b.x()-a.x(),dz=b.z()-a.z(),length=Math.hypot(dx,dz);
            for(double along=4;along<length-2;along+=8)for(int side:new int[]{-1,1}) {
                double t=along/length;int x=(int)Math.round(a.x()+t*dx-side*5*dz/length),z=(int)Math.round(a.z()+t*dz+side*5*dx/length);
                int y=(int)Math.floor(a.y()+t*(b.y()-a.y()));
                if(route==MAIN&&(z>=8640||z>=8536&&z<=8636||x>=3338&&x<=3414&&z>=8304&&z<=8336))continue;
                // Storefronts and junctions light the level city streets. Tall road markers
                // are for the descent; on the last west-to-east leg they block door approaches.
                if(route==MAIN && y==-400 && x>=3530 && x<=CITY_GATE.x()+6 && z>=CITY_GATE.z()-12)continue;
                if(y>=-404&&x>=3824&&x<=4016&&z>=7680&&z<=7768)continue;
                if(x>=3756&&x<=3900&&z>=7828&&z<=7964)continue;
                result.put(BlockPos.asLong(x,0,z),new Node(x,z,y));
            }
        }
        return Map.copyOf(result);
    }
    private static double square(double v){return v*v;}
    // Inclusive footprint of the 80 by 79 authored selection after placement.
    private static double furnaceEdge(double x,double z) {
        return Math.hypot(Math.max(3881-x,Math.max(0,x-3960)),Math.max(7685-z,Math.max(0,z-7763)));
    }
    static boolean furnaceFootprint(double x,double z){return furnaceEdge(x,z) == 0;}
    private static double thermalRadius(double x,double z) {
        if(prisonRadius(x,z)<1||chamberGround(x,z,0)==Integer.MAX_VALUE)return Double.POSITIVE_INFINITY;
        double dx=(x-3940+17*rockNoise(x,z,83,443))/205;
        double dz=(z-7730+14*rockNoise(x,z,71,449))/165;
        return dx*dx+dz*dz;
    }
    private static int thermalBed(double x,double z,int sea,double q) {
        double bed=sea-620+150*q*q+12*rockNoise(x,z,37,457)+5*rockNoise(x,z,13,461);
        double edge=Math.clamp((q-.55)/.45,0,1);edge=edge*edge*(3-2*edge);
        bed=bed+(chamberGround(x,z,sea)-bed)*edge;
        double prison=prisonRadius(x,z),join=Math.clamp((1.6-prison)/.6,0,1);join=join*join*(3-2*join);
        bed=bed+(prisonFloor(x,z,sea,prison)-bed)*join;
        return Math.max(sea-630,(int)Math.round(bed));
    }
}

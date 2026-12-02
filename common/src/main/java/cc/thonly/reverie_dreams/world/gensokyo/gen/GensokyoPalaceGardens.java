package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeProfile;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import java.util.*;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.rockNoise;

/** User-requested exterior gardens, matching the manual palace. Minecraft landscape adaptation. */
final class GensokyoPalaceGardens {
    // X of the central reactor beacon and the matching row of original palace glazing.
    static final int PALACE_AXIS_X=3919;
    private static final BlockState LEAVES=Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true);
    private static final List<int[]> LAMPS=lamps();
    private static final Map<Long,List<Span>> GROVE=grove();
    private GensokyoPalaceGardens() {}

    static void column(List<Span> spans,GensokyoMapData map,int x,int z) {
        // Never write any block inside the original author's complete selection.
        if(x>=3824&&x<=4016&&z>=7680&&z<=7768)return;
        boolean front=z<7680;double q=ellipse(x,z,3920,front?7648:7796,front?90:85,front?31:27);
        boolean apron=front&&z>=7673&&z<=7679&&x>=3824&&x<=4016;
        boolean forecourt=front&&z>=7658&&z<=7679&&x>=3824&&x<=4016;
        boolean spur=x>=3808&&x<=3920&&Math.abs(z-7816)<=3;
        boolean entry=front&&(Math.abs(x-3910)<=2||Math.abs(x-3928)<=2)&&z>=7670&&z<=7679
                ||!front&&rearDoor(x,z);
        if(q>=1&&!spur&&!entry&&!apron&&!forecourt)return;
        if(z<7616||z>7824)return;
        int grade=map.seaLevel()-400;
        boolean path=walkway(x,z)||apron;
        int y=grade+(path||front?0:rearRelief(x,z));
        spans.add(new Span(grade-3,y,Blocks.DIRT.defaultBlockState()));
        double texture=rockNoise(x,z,6,641);
        Block ground=path?(texture<-.12?Blocks.POLISHED_ANDESITE:Blocks.STONE_BRICKS):Blocks.MOSS_BLOCK;
        if(!path&&q>.62&&texture<-.22)ground=Blocks.TUFF;
        spans.add(new Span(y,y+1,ground.defaultBlockState()));
        spans.add(new Span(y+1,Math.max(y+3,grade+8),Blocks.AIR.defaultBlockState()));
        if(front&&z==7674&&x>=3832&&x<=4008&&Math.floorMod(x-3832,16)==0)
            spans.add(new Span(y,y+1,Blocks.SEA_LANTERN.defaultBlockState()));
        if(front&&ellipse(x,z,PALACE_AXIS_X,7648,8,5)<1) {
            double pool=ellipse(x,z,PALACE_AXIS_X,7648,8,5);
            spans.add(new Span(y-2,y+1,Blocks.SMOOTH_QUARTZ.defaultBlockState()));
            if(pool<.48)spans.add(new Span(y,y+1,Blocks.WATER.defaultBlockState()));
            else spans.add(new Span(y+1,y+2,Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState()));
            if(x==PALACE_AXIS_X&&z==7648)spans.add(new Span(y,y+2,Blocks.SEA_LANTERN.defaultBlockState()));
            return;
        }
        if(!path) {
            if(!front && ground==Blocks.MOSS_BLOCK && rockNoise(x,z,3,653)>.30) {
                Block plant=texture>.24?Blocks.FERN:texture<-.17?Blocks.AZALEA:Blocks.MOSS_CARPET;
                spans.add(new Span(y+1,y+2,plant.defaultBlockState()));
            }
            int[] centres=front?new int[]{3885,3955}:new int[]{3874,3966};
            for(int cx:centres) {
                int cz=front?7646:cx<3920?7788:7801;
                double bed=ellipse(x,z,cx,cz,front?22:14,front?8:7);
                if(bed<1.18) {
                    spans.add(new Span(y,y+1,Blocks.DIRT.defaultBlockState()));
                    if(bed>.87)spans.add(new Span(y+1,y+2,LEAVES));
                    else if(Math.sin(x*.43)+Math.cos(z*.39)>1) {
                        spans.add(new Span(y+1,y+2,Blocks.ROSE_BUSH.defaultBlockState().setValue(DoublePlantBlock.HALF,DoubleBlockHalf.LOWER)));
                        spans.add(new Span(y+2,y+3,Blocks.ROSE_BUSH.defaultBlockState().setValue(DoublePlantBlock.HALF,DoubleBlockHalf.UPPER)));
                    } else if(Math.sin(x*.31)-Math.cos(z*.47)>.2)
                        spans.add(new Span(y+1,y+2,(x<cx?Blocks.PINK_TULIP:Blocks.LILY_OF_THE_VALLEY).defaultBlockState()));
                    else if(front && rockNoise(x,z,4,691)>.05)
                        spans.add(new Span(y+1,y+2,(texture>.18?Blocks.AZALEA:Blocks.MOSS_CARPET).defaultBlockState()));
                    if(Math.abs(x-cx)==7&&Math.abs(z-cz)==3) {
                        spans.add(new Span(y,y+1,Blocks.SEA_LANTERN.defaultBlockState()));
                        spans.add(new Span(y+1,y+3,Blocks.AIR.defaultBlockState()));
                        spans.add(new Span(y+1,y+2,Blocks.MOSS_CARPET.defaultBlockState()));
                    }
                }
            }
            if(!front)for(var shrub:List.of(new int[]{3884,7808},new int[]{3951,7781})) {
                double r=ellipse(x,z,shrub[0],shrub[1],4,3);
                if(r<1) {
                    spans.add(new Span(y,y+1,Blocks.DIRT.defaultBlockState()));
                    spans.add(new Span(y+1,y+(r<.35?4:3),LEAVES));
                }
            }
        }
        for(var lamp:LAMPS)if(x==lamp[0]&&z==lamp[1]) {
            spans.add(new Span(y,y+3,Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()));
            spans.add(new Span(y+3,y+4,Blocks.LANTERN.defaultBlockState()));
        }
        if(!front)GensokyoOldCapitalLandscape.treeColumn(spans,GROVE,grade,x,z);
    }

    static boolean walkway(int x,int z) {
        boolean front=z<7680;
        var route=GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.MAIN,x,z);
        if(route.floor()==-400&&route.distanceSquared()<=9)return true;
        if(front&&z>=7673&&z<=7679&&x>=3824&&x<=4016)return true;
        return path(x,z,front)||rearSpur(x,z)
                ||front&&(Math.abs(x-3910)<=2||Math.abs(x-3928)<=2)&&z>=7670&&z<=7679
                ||!front&&rearDoor(x,z);
    }
    private static boolean path(int x,int z,boolean front) {
        int cz=front?7648:7796;
        double rz=front?16:17,q=ellipse(x,z,PALACE_AXIS_X,cz,56,rz);
        double gradient=2*Math.hypot((x-PALACE_AXIS_X)/(56.0*56),(z-cz)/(rz*rz));
        if(gradient>0&&Math.abs(q-1)/gradient<=2)return true;
        if(front) {
            if(Math.abs(z-7668)<=2&&x>=3830&&x<=3910)return true;
            if(z>=7673&&Math.abs(z-7675)<=2&&x>=3908&&x<=3930)return true;
            if(Math.abs(x-PALACE_AXIS_X)<=2&&Math.abs(z-cz)>7)return true;
            return Math.abs(Math.hypot(x-PALACE_AXIS_X,(z-cz)*1.35)-11)<2;
        }
        return Math.abs(x-PALACE_AXIS_X)<=2||Math.abs(z-7786)<=1&&x>=3908&&x<=3930
                ||Math.abs(z-7802)<=1&&x>=3865&&x<=PALACE_AXIS_X
                ||Math.abs(z-7793)<=1&&x>=PALACE_AXIS_X&&x<=3975;
    }

    private static boolean rearDoor(int x,int z) {
        return (Math.abs(x-3910)<=2||Math.abs(x-3928)<=2)&&z>=7769&&z<=7786;
    }

    private static boolean rearSpur(int x,int z) {
        return x>=3808&&x<=3920&&Math.abs(z-7816)<=2;
    }

    private static boolean rearWalk(int x,int z) {
        return z>=7769&&(path(x,z,false)||rearDoor(x,z)||rearSpur(x,z));
    }

    private static int rearRelief(int x,int z) {
        double nearWall=Math.clamp((z-7771)/10.0,0,1);
        double outer=Math.clamp((1-ellipse(x,z,3920,7796,85,27))*4,0,1);
        int height=Math.max(0,(int)Math.round(nearWall*outer*(1.5+2.2*rockNoise(x,z,15,659)+1.2*rockNoise(x,z,6,661))));
        for(int step=1;step<=height;step++)
            if(rearWalk(x-step,z)||rearWalk(x+step,z)||rearWalk(x,z-step)||rearWalk(x,z+step))return step-1;
        return height;
    }

    private static Map<Long,List<Span>> grove() {
        var plantings=new ArrayList<GensokyoOldCapitalLandscape.Planting>();
        for(int[] p : List.of(new int[]{3851,7797},new int[]{3875,7796},new int[]{3895,7794},
                new int[]{3906,7808},new int[]{3940,7785},new int[]{3948,7804},
                new int[]{3960,7805},new int[]{3983,7802})) {
            boolean cherry=plantings.size()%3==1;
            plantings.add(new GensokyoOldCapitalLandscape.Planting(p[0],p[1],rearRelief(p[0],p[1]),
                    cherry?GensokyoTreeProfile.YOUNG_CHERRY:GensokyoTreeProfile.UNDERSTORY_OAK,
                    cherry?Blocks.CHERRY_LOG:Blocks.DARK_OAK_LOG,
                    cherry?Blocks.CHERRY_LEAVES:Blocks.DARK_OAK_LEAVES));
        }
        return GensokyoOldCapitalLandscape.trees(plantings,(plant,point)->{
            int x=plant.x()+point.x(),z=plant.z()+point.z(),y=plant.ground()+1+point.y();
            return z>7768 && z<=7824 && ellipse(x,z,3920,7796,85,27)<1
                    && (!rearWalk(x,z)||y>=8);
        });
    }

    private static double ellipse(double x,double z,double cx,double cz,double rx,double rz) {
        return Math.pow((x-cx)/rx,2)+Math.pow((z-cz)/rz,2);
    }
    private static List<int[]> lamps() {
        var out=new ArrayList<int[]>();
        for(int cz:new int[]{7648,7796})for(int i=0;i<16;i++) {
            double angle=i*Math.PI/8;
            int x=PALACE_AXIS_X+(int)Math.round(61*Math.cos(angle)),z=cz+(int)Math.round((cz==7648?21:22)*Math.sin(angle));
            for(int attempt=0;attempt<4&&walkway(x,z);attempt++){x+=3;z+=z>cz?2:-2;}
            if(z<7680||z>7768)out.add(new int[]{x,z});
        }
        // Low lights at the new garden routes and seams, outside their five-block walking width.
        for(int z:new int[]{7628,7636,7660,7668,7772,7784,7792,7800,7808,7817,7820})out.add(new int[]{3923,z});
        out.addAll(List.of(new int[]{3908,7648},new int[]{3932,7648},new int[]{3906,7678},new int[]{3932,7678},new int[]{3906,7770},new int[]{3932,7770}));
        for(int x=3836;x<=3908;x+=8)out.add(new int[]{x,7819});
        out.removeIf(p->walkway(p[0],p[1]));
        return List.copyOf(out);
    }
}

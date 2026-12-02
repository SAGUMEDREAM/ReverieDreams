package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.world.level.block.Blocks;
import java.util.List;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;

/** TH11's stone streets and tiled frontage, with MC-scale service lanes and a shared water point. */
final class GensokyoOldCapitalDistrict {
    private GensokyoOldCapitalDistrict() {}
    record Lot(int x,int z,int width,int depth,boolean south) {}
    static final java.util.List<Lot> LOTS=java.util.List.of(
        new Lot(3544,7832,23,19,true),
        new Lot(3576,7832,23,19,true),
        new Lot(3604,7832,23,19,true),
        new Lot(3644,7832,23,19,true),
        new Lot(3676,7832,23,19,true),
        new Lot(3708,7832,19,19,true),
        new Lot(3544,7873,19,19,false),
        new Lot(3576,7873,27,19,false),
        new Lot(3604,7873,19,19,false),
        new Lot(3644,7873,23,19,false),
        new Lot(3676,7873,19,19,false),
        new Lot(3544,7896,23,19,true),
        new Lot(3576,7896,23,19,true),
        new Lot(3604,7896,23,19,true),
        new Lot(3644,7896,23,23,true),
        new Lot(3544,7940,27,19,false),
        new Lot(3576,7940,19,19,false),
        new Lot(3676,7940,23,19,false),
        new Lot(3708,7940,27,19,false),
        new Lot(3544,7972,23,23,true),
        new Lot(3644,7972,23,23,true),
        new Lot(3676,7972,23,23,true),
        new Lot(3708,7972,23,23,true),
        new Lot(3544,8008,19,19,false),
        new Lot(3604,8008,19,19,false),
        new Lot(3644,8008,27,27,false),
        new Lot(3676,8008,27,19,false),
        new Lot(3708,8008,19,19,false),
        new Lot(3776,8008,27,19,false),
        new Lot(3808,8008,19,19,false),
        new Lot(3832,8008,27,27,false),
        new Lot(3864,8008,19,19,false));

    private static boolean between(int value,int low,int high){return value>=low&&value<=high;}

    static boolean walkway(int x,int z) {
        return expandedStreet(x,z)||expandedPorch(x,z)||between(x,3760,3896)&&between(z,7856,7864)
                ||between(x,3768,3896)&&between(z,7920,7928)
                ||between(x,3848,3856)&&between(z,7864,7936)
                ||between(x,3892,3896)&&between(z,7864,7920)
                ||porch(x,z);
    }


    private static boolean expandedStreet(int x,int z) {
        return between(x,3532,3760)&&(Math.abs(z-7860)<=4||Math.abs(z-7924)<=4)
                ||between(x,3532,3896)&&Math.abs(z-8000)<=5
                ||between(z,7856,8005)&&(Math.abs(x-3536)<=3||Math.abs(x-3632)<=3||Math.abs(x-3740)<=3)
                ||between(x,3640,3700)&&between(z,7919,7939)
                ||between(x,3892,3896)&&between(z,7920,8000)
                ||between(x,3848,3856)&&between(z,7936,8000);
    }

    private static boolean expandedPorch(int x,int z) {
        for(var lot:LOTS) {
            int door=lot.x+lot.width/2,front=lot.south?lot.z+lot.depth-5:lot.z+4;
            int street=front<7900?7860:front<7970?7924:8000;
            if(Math.abs(x-door)<=2&&between(z,Math.min(front,street),Math.max(front,street)))return true;
        }
        return false;
    }

    private static boolean newLamp(int x,int z) {
        if(expandedPorch(x,z))return false;
        for(int street:new int[]{7860,7924,8000}) {
            int side=street==8000?5:4;
            if(x>=3532&&x<3750&&Math.abs(z-street)==side&&Math.floorMod(x-3540,16)==0
                    &&Math.abs(x-3632)>5&&Math.abs(x-3740)>5)return true;
        }
        return false;
    }

    private static boolean porch(int x,int z) {
        if(between(z,7851,7855))for(int door:new int[]{3785,3809,3835,3875})if(Math.abs(x-door)<=1)return true;
        if(between(z,7865,7872))for(int door:new int[]{3785,3809,3875})if(Math.abs(x-door)<=1)return true;
        if(between(z,7915,7919))for(int door:new int[]{3785,3811,3873})if(Math.abs(x-door)<=1)return true;
        if(between(z,7929,7939))for(int door:new int[]{3785,3875})if(Math.abs(x-door)<=1)return true;
        return false;
    }

    static void column(List<Span> spans,GensokyoMapData map,int x,int z) {
        int y=map.seaLevel()-400;
        boolean plaza=between(x,3828,3844)&&between(z,7898,7919);
        boolean streetLamp=newLamp(x,z);
        boolean teaRearLamp=(x==3870||x==3880)&&(z==7831||z==7959);
        if(!walkway(x,z)&&!plaza&&!teaRearLamp)return;
        spans.add(new Span(y-2,y,Blocks.STONE.defaultBlockState()));
        boolean edge=z==7856||z==7864||z==7920||z==7928||x==3848||x==3856||x==3892||x==3896;
        spans.add(new Span(y,y+1,(edge?Blocks.POLISHED_ANDESITE:Blocks.STONE_BRICKS).defaultBlockState()));
        var approach=GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.MAIN,x,z);
        int bridge=y+8;
        if(approach.distanceSquared()<=64&&approach.floor()>-400)bridge=Math.min(bridge,map.seaLevel()+approach.floor()-2);
        if(bridge>y+1)spans.add(new Span(y+1,bridge,Blocks.AIR.defaultBlockState()));
        boolean door=false;for(int d:new int[]{3785,3809,3811,3835,3873,3875})door|=Math.abs(x-d)<=2;
        boolean lamp=between(x,3760,3896)&&(z==7856||z==7864||z==7920||z==7928)&&Math.floorMod(x-3764,12)==0
                &&!door&&!between(x,3846,3858)&&!between(x,3890,3898);
        lamp|=(x==3848||x==3856||x==3892||x==3896)&&between(z,7864,7920)&&Math.floorMod(z-7864,8)==0;
        lamp|=teaRearLamp||streetLamp;
        if(expandedPorch(x,z)||approach.distanceSquared()<=100&&approach.floor()>-400)lamp=false;
        if(lamp) {
            spans.add(new Span(y+1,y+3,Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()));
            spans.add(new Span(y+3,y+4,Blocks.LANTERN.defaultBlockState()));
        }
        if(between(x,3640,3700)&&between(z,7933,7937)&&!expandedPorch(x,z)) {
            int phase=Math.floorMod(x-3642,16);
            if(phase<=6) {
                if(z==7934)spans.add(new Span(y+1,y+2,Blocks.BARREL.defaultBlockState()));
                if(phase==0||phase==6)spans.add(new Span(y+1,y+4,Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()));
                spans.add(new Span(y+4,y+5,(phase%3==0?Blocks.WHITE_WOOL:Blocks.RED_WOOL).defaultBlockState()));
            }
        }
        // A sealed, shallow common water point and seats make the side square useful in survival.
        if(Math.abs(x-3836)<=2&&Math.abs(z-7906)<=2) {
            boolean rim=Math.abs(x-3836)==2||Math.abs(z-7906)==2;
            spans.add(new Span(y-1,y,Blocks.STONE_BRICKS.defaultBlockState()));
            spans.add(new Span(y,y+1,(rim?Blocks.STONE_BRICKS:Blocks.WATER).defaultBlockState()));
        }
        if((x==3830||x==3842)&&between(z,7903,7909))
            spans.add(new Span(y+1,y+2,Blocks.SPRUCE_SLAB.defaultBlockState()));
        if((x==3830||x==3842)&&(z==7899||z==7913)) {
            spans.add(new Span(y+1,y+2,Blocks.STONE_BRICKS.defaultBlockState()));
            spans.add(new Span(y+2,y+3,Blocks.LANTERN.defaultBlockState()));
        }
    }
}

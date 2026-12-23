package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.properties.WallSide;
import java.util.List;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;

/** TH11's stone streets and tiled frontage, with MC-scale service lanes and a shared water point. */
final class GensokyoOldCapitalDistrict {
    private GensokyoOldCapitalDistrict() {}
    private static boolean between(int value,int low,int high){return value>=low&&value<=high;}
    static final List<Integer> STREETS=List.of(7860,7924,8000);
    static final int EAST_STREET=4010;
    static final int AVENUE_RADIUS=5;
    static int halfWidth(int street) { return street==8000 ? 5 : 4; }

    /** The palace approach continues south through the city, between the two rows of town houses. */
    static boolean avenue(int x,int z) {
        return Math.abs(x-GensokyoPalaceGardens.PALACE_AXIS_X)<=AVENUE_RADIUS && between(z,7834,8043);
    }

    private static boolean easternStreet(int x,int z) {
        return between(x,3896,EAST_STREET+2) && (Math.abs(z-7860)<=4 || Math.abs(z-7924)<=4 || Math.abs(z-8000)<=5)
                || Math.abs(x-EAST_STREET)<=2 && between(z,7856,8005);
    }

    // The stepped terrace links the arrival street to the parallel brewery street.
    // Distances are measured from the existing city gate on the palace route.
    static boolean terrace(int x,int z) {
        int lateral=Math.abs(x-(GensokyoOldHellTerrain.CITY_GATE.x()-4));
        int along=z-GensokyoOldHellTerrain.CITY_GATE.z();
        return along>=5 && along<=59 && lateral<=(along>=22 && along<=42 ? 8 : 4);
    }

    private static void terraceColumn(List<Span> spans,int x,int z,int y) {
        int side=x-(GensokyoOldHellTerrain.CITY_GATE.x()-4);
        int along=z-GensokyoOldHellTerrain.CITY_GATE.z();
        int halfSteps=Math.clamp(Math.min(along-15,59-along),0,6);
        int floor=y+halfSteps/2;
        int edge=along>=22 && along<=42 ? 8 : 4;
        boolean outer=Math.abs(side)==edge;
        spans.add(new Span(y-7,floor,Blocks.TUFF_BRICKS.defaultBlockState()));
        spans.add(new Span(floor,floor+1,(outer?Blocks.CHISELED_TUFF_BRICKS:Blocks.POLISHED_ANDESITE).defaultBlockState()));
        spans.add(new Span(floor+1,floor+9,Blocks.AIR.defaultBlockState()));
        if (halfSteps%2!=0) spans.add(new Span(floor+1,floor+2,Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState()));
        if (halfSteps!=6) return;
        if (outer) {
            spans.add(new Span(floor+1,floor+2,Blocks.TUFF_BRICK_WALL.defaultBlockState()
                    .setValue(WallBlock.NORTH,WallSide.LOW).setValue(WallBlock.SOUTH,WallSide.LOW)));
            if (along==21 || along==32 || along==51) {
                spans.add(new Span(floor+1,floor+3,Blocks.CHISELED_TUFF_BRICKS.defaultBlockState()));
                spans.add(new Span(floor+3,floor+4,Blocks.LANTERN.defaultBlockState()));
            }
        }
        if ((along==22 || along==42) && Math.abs(side)>=4 && Math.abs(side)<8)
            spans.add(new Span(floor+1,floor+2,Blocks.TUFF_BRICK_WALL.defaultBlockState()
                    .setValue(WallBlock.EAST,WallSide.LOW).setValue(WallBlock.WEST,WallSide.LOW)));
        if (Math.abs(side)==6 && along>=29 && along<=35)
            spans.add(new Span(floor+1,floor+2,Blocks.DARK_OAK_SLAB.defaultBlockState()));
    }

    static boolean walkway(int x,int z) {
        return terrace(x,z)||expandedStreet(x,z)||avenue(x,z)||easternStreet(x,z)||between(x,3760,3896)&&between(z,7856,7864)
                ||between(x,3768,3896)&&between(z,7920,7928)
                ||between(x,3848,3856)&&between(z,7864,7936)
                ||between(x,3892,3896)&&between(z,7864,7920)
                ||quayLane(x,z);
    }


    // Rear doors on the southern lodging row share a level path to the riverside walk.
    private static boolean quayLane(int x,int z) {
        int along=x-GensokyoOldHellTerrain.CITY_GATE.x();
        int south=z-GensokyoOldHellTerrain.CITY_GATE.z();
        return along>=-4 && along<=3 && south>=65 && south<=182 || south>=139 && south<=183 && (Math.abs(along+128)<=2 || Math.abs(along-92)<=2)
                || south>=180 && south<=183 && along>=-128 && along<=94
                || Math.abs(along+15)<=2 && south>=180 && south<=195;
    }

    private static boolean expandedStreet(int x,int z) {
        return between(x,3532,3760)&&(Math.abs(z-7860)<=4||Math.abs(z-7924)<=4)
                ||between(x,3532,3896)&&Math.abs(z-8000)<=5
                ||between(z,7856,8005)&&(Math.abs(x-3536)<=3||Math.abs(x-3632)<=3||Math.abs(x-3740)<=3)
                ||between(x,3640,3700)&&between(z,7919,7939)
                ||between(x,3892,3896)&&between(z,7920,8000)
                ||between(x,3848,3856)&&between(z,7936,8000);
    }

    static void column(List<Span> spans,GensokyoMapData map,int x,int z) {
        int y=map.seaLevel()-400;
        if (terrace(x,z)) {
            terraceColumn(spans,x,z,y);
            return;
        }
        boolean plaza=between(x,3828,3844)&&between(z,7898,7919);
        if(!walkway(x,z) && !plaza) return;
        spans.add(new Span(y-2,y,Blocks.STONE.defaultBlockState()));
        int gateZ=GensokyoOldHellTerrain.CITY_GATE.z();
        int offset=Math.min(Math.abs(z-gateZ),Math.min(Math.abs(z-gateZ-64),Math.abs(z-gateZ-140)));
        boolean edge=offset==4;
        Block streetPaving=edge ? Blocks.POLISHED_BASALT : offset==3 ? Blocks.TUFF_BRICKS :
                offset==0 ? Blocks.POLISHED_TUFF : Blocks.STONE_BRICKS;
        if (avenue(x,z)) {
            // The white axis and its dark borders repeat the palace approach in plainer stone.
            int side=Math.abs(x-GensokyoPalaceGardens.PALACE_AXIS_X);
            streetPaving=side<=1 ? (side==0 && z%8==0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.POLISHED_DIORITE)
                    : side==2 ? Blocks.POLISHED_ANDESITE : side==3 ? Blocks.POLISHED_BASALT
                    : side==4 ? Blocks.STONE_BRICKS : z%12==0 ? Blocks.OCHRE_FROGLIGHT : Blocks.TUFF_BRICKS;
        }
        spans.add(new Span(y,y+1,streetPaving.defaultBlockState()));
        var approach=GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.MAIN,x,z);
        int bridge=y+8;
        if(approach.distanceSquared()<=64&&approach.floor()>-400)bridge=Math.min(bridge,map.seaLevel()+approach.floor()-2);
        if(bridge>y+1)spans.add(new Span(y+1,bridge,Blocks.AIR.defaultBlockState()));
        // Crossing lights are flush with the pavement, leaving the shoulders for doorways.
        boolean intersection= Math.abs(x-3632)==3 || Math.abs(x-3740)==3 || Math.abs(x-3852)==4;
        boolean streetLamp=edge && !avenue(x,z) && (intersection || x==GensokyoOldHellTerrain.CITY_GATE.x()+4
                || (x<3760 || x>3947) && Math.floorMod(x-3536,10)==0);
        boolean quayLamp=(x==3756 || x==3763) && between(z,7930,8040) && z%10==0;
        if (streetLamp || quayLamp) spans.add(new Span(y,y+1,Blocks.OCHRE_FROGLIGHT.defaultBlockState()));
        if((x==3848 || x==3856 || x==3892 || x==3896) && (z==7866 || z==7918))
            spans.add(new Span(y,y+1,Blocks.OCHRE_FROGLIGHT.defaultBlockState()));
        if (between(x,3642,3696) && between(z,7933,7937)) {
            int phase=Math.floorMod(x-3642,16);
            if (phase<=6 && !GensokyoOldCapitalLandscape.doorApproach(map,x,z)) {
                // Clip whole bays at the door reservation. Keep the posts at both actual
                // ends, and omit remnants too short to hold a counter between the posts.
                int first=x, last=x;
                while (first>x-phase && !GensokyoOldCapitalLandscape.doorApproach(map,first-1,z)) first--;
                while (last<x-phase+6 && !GensokyoOldCapitalLandscape.doorApproach(map,last+1,z)) last++;
                if (last-first>=3) {
                    boolean end=x==first || x==last;
                    if (end && (z==7933 || z==7937))
                        spans.add(new Span(y+1,y+4,Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()));
                    else if (z==7934) spans.add(new Span(y+1,y+2,Blocks.BARREL.defaultBlockState()));
                    spans.add(new Span(y+4,y+5,(end || phase%3==0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL).defaultBlockState()));
                }
            }
        }
        // A lined watercourse separates the brewery stalls from the delivery lane.
        // Leave solid crossings at both ends, at the three stall aisles and across every door approach.
        int breweryX=GensokyoOldHellTerrain.CITY_GATE.x()-116;
        int channelX=x-breweryX, channelZ=z-(GensokyoOldHellTerrain.CITY_GATE.z()+71);
        if(channelX>=0 && channelX<=54 && Math.abs(channelZ)<=1) {
            boolean crossing=channelX<3 || channelX>51 || Math.floorMod(channelX-10,16)<3 || GensokyoOldCapitalLandscape.doorApproach(map,x,z);
            spans.add(new Span(y-2,y,Blocks.TUFF_BRICKS.defaultBlockState()));
            Block paving=crossing?Blocks.SPRUCE_PLANKS:channelZ==0?Blocks.WATER:Blocks.POLISHED_TUFF;
            spans.add(new Span(y,y+1,paving.defaultBlockState()));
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

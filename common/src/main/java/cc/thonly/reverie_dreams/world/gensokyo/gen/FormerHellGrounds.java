package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.rockHash;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.rockNoise;

/**
 * The punishment ground left behind when Hell moved away, in the pit under the road to the furnace.
 * The Needle Mountain (Rin's "Old Hell's Needle Mountain") stands west of the road and the former
 * Blood Pond Hell (TH17.5) lies east of it. Y values are relative to the sea.
 */
public final class FormerHellGrounds {
    /** Top water block of the pond. */
    public static final int BLOOD=-507;
    private static final int LAVA=-508, SHORE=BLOOD+1, ROAD=-480;
    private static final int HILL_X=4092, HILL_Z=7741, HILL_RX=26, HILL_RZ=24, HILL_HEIGHT=36;
    private static final int POND_X=4152, POND_Z=7804, POND_RX=40, POND_RZ=21;
    /** Old gaolers' stair from the road to the shore of the pond. */
    private static final int STAIR_X=4113, STAIR_Z=7780, STEPS=ROAD-SHORE;
    private static final int PIER_X=4146, PIER_START=7780, PIER_END=7801;
    private static final int[][] ISLETS={{4171,7806,5},{4129,7806,3},{4160,7816,3}};
    private static final int NEEDLE_CELL=4;
    /** Directions of the fissures that split the mountain from its shoulders down to the lava. */
    private static final double[] FISSURES={.15,1.2,2.25,-1.4};

    private FormerHellGrounds() {}

    /** Water inside this column belongs to the pond. Used by the client to colour it. */
    public static boolean bloodPond(double x,double z) {
        return Math.abs(x-POND_X)<POND_RX+12 && Math.abs(z-POND_Z)<POND_RZ+10 && shoreDistance(x,z)<4;
    }

    public static boolean nearBloodPond(double x,double z) {
        return Math.abs(x-POND_X)<POND_RX+24 && Math.abs(z-POND_Z)<POND_RZ+24;
    }

    public static boolean inBlood(double x,double y,double z,int sea) {
        return y<sea+BLOOD+1 && y>sea+BLOOD-9 && bloodPond(x,z);
    }

    /** Blocks from the waterline, negative over the pond. */
    private static double shoreDistance(double x,double z) {
        double d=Math.hypot((x-POND_X)/POND_RX,(z-POND_Z)/POND_RZ);
        return (d*(1+.15*rockNoise(x,z,17,701)+.06*rockNoise(x,z,6,709))-1)*25;
    }

    /** 1 at the summit, 0 at the foot of the Needle Mountain. */
    private static double hill(double x,double z) {
        double d=Math.hypot((x-HILL_X)/(double)HILL_RX,(z-HILL_Z)/(double)HILL_RZ);
        return 1-d*(1+.16*rockNoise(x,z,14,719)+.08*rockNoise(x,z,5,727));
    }

    private static int hillTop(double x,double z) {
        double height=hill(x,z);
        if (height<=0) return Integer.MIN_VALUE;
        return (int)Math.round(LAVA+HILL_HEIGHT*Math.pow(height,1.1)+4*rockNoise(x,z,6,733)*Math.min(1,height*4));
    }

    private static boolean fissure(int x,int z) {
        double dx=x-HILL_X,dz=z-HILL_Z,length=Math.hypot(dx,dz),angle=Math.atan2(dz,dx);
        if (length<5) return false;
        for (double line:FISSURES)
            if (Math.abs(Math.IEEEremainder(angle-line-.3*rockNoise(length,line*100,6,877),2*Math.PI))*length<.75) return true;
        return false;
    }

    /** Blocks from the lava, negative over it. One stream feeds a moat around the side of the mountain that faces the road. */
    private static double lavaDistance(double x,double z) {
        double distance=Double.POSITIVE_INFINITY;
        if (x>=4110 && x<=4219) distance=Math.abs(z-7758-6*Math.sin((x-4100)*.07)-2*rockNoise(x,z,9,739))-2.1;
        double dx=x-HILL_X,dz=z-HILL_Z,length=Math.hypot(dx,dz);
        double facing=length==0 ? 0 : (dx*.58+dz*.81)/length;
        double width=2.3*Math.clamp((facing+.3)*2.5,0,1);
        if (width>.6) distance=Math.min(distance,Math.abs(1-hill(x,z)-1.2)*25-width);
        return distance;
    }

    /** Level the ground around both liquids, so neither can run out over the uneven floor of the pit. */
    static int floor(double x,double z,double natural) {
        double floor=natural;
        double lava=lavaDistance(x,z);
        if (lava<=0) return LAVA;
        if (lava<10) {
            floor+=(LAVA+1+.3*lava-floor)*smooth(1-(lava-2)/8);
            if (lava<2) floor=Math.max(floor,LAVA+1);
        }
        double shore=shoreDistance(x,z);
        if (shore<=0) {
            for (var islet:ISLETS) {
                double rock=islet[2]-Math.hypot(x-islet[0],z-islet[1])+1.5*rockNoise(x,z,4,743);
                if (rock>0) return (int)Math.round(Math.min(SHORE+3,BLOOD-2+rock*1.6));
            }
            return (int)Math.round(BLOOD-1+Math.max(-5,shore*.55)+rockNoise(x,z,7,751)*Math.min(1,-shore/4));
        }
        if (shore<16) {
            floor+=(SHORE+.2*shore+rockNoise(x,z,6,757)-floor)*smooth(1-(shore-4)/12);
            if (shore<4) floor=Math.max(floor,SHORE);
        }
        return (int)Math.round(floor);
    }

    private static double smooth(double t) {
        t=Math.clamp(t,0,1);
        return t*t*(3-2*t);
    }

    /** Rock, liquids and needles. The pit above the floor is already open. */
    static void ground(List<Span> spans,int x,int z,int sea,int floor) {
        int relative=floor-sea;
        double lava=lavaDistance(x,z),shore=shoreDistance(x,z),patch=rockNoise(x,z,12,761)+.5*rockNoise(x,z,4,769);
        Block rock=patch>.25 ? Blocks.BASALT : Blocks.TUFF;
        if (shore<=0) rock=relative>BLOOD ? Blocks.BLACKSTONE
                : patch<-.45 ? Blocks.COAL_BLOCK : Blocks.NETHER_WART_BLOCK; // The black beds are the oil that seeps up there.
        else if (shore<11+4*patch) rock=shore<1.5+2*patch ? Blocks.NETHER_WART_BLOCK
                : patch>.3 ? Blocks.BLACKSTONE : Blocks.NETHERRACK;
        else if (lava>0 && lava<1.5+4*patch) rock=Blocks.MAGMA_BLOCK;
        spans.add(new Span(floor-3,floor,(shore<11 ? Blocks.BLACKSTONE : Blocks.BASALT).defaultBlockState()));
        spans.add(new Span(floor,floor+1,(lava<=0 ? Blocks.LAVA : rock).defaultBlockState()));
        if (shore<=0 && relative<BLOOD) {
            spans.add(new Span(floor+1,sea+BLOOD+1,Blocks.WATER.defaultBlockState()));
            // The glow hangs in the blood itself. Lamps on the bed showed through as pale tiles.
            if (relative<BLOOD-1 && Math.floorMod(x*17+z*11,83)==0) spans.add(new Span(sea+BLOOD-1,sea+BLOOD,glow(13,true)));
        }
        int top=sea+hillTop(x,z);
        boolean slope=hill(x,z)>0 && top>floor;
        if (slope) {
            spans.add(new Span(floor-1,top,Blocks.BASALT.defaultBlockState()));
            double stain=rockNoise(x,z,9,773)+.6*rockNoise(x,z,3,787);
            spans.add(new Span(top,top+1,(stain>.55 ? Blocks.NETHERRACK
                    : stain<-.2 ? Blocks.BASALT : Blocks.BLACKSTONE).defaultBlockState()));
            // Fissures run unbroken down the slope. Their light shows the needles against the dark of the pit.
            if (fissure(x,z)) {
                spans.add(new Span(top-3,top+1,Blocks.MAGMA_BLOCK.defaultBlockState()));
                if (rockHash(x,z,863)>.2) spans.add(new Span(top+1,top+2,glow(14,false)));
            }
        }
        needles(spans,x,z,sea,slope ? top : floor,lava);
    }

    private static void needles(List<Span> spans,int x,int z,int sea,int ground,double lava) {
        if (hill(x,z)<-.35) return;
        int cellX=Math.floorDiv(x,NEEDLE_CELL),cellZ=Math.floorDiv(z,NEEDLE_CELL);
        int best=ground;
        for (int i=cellX-1;i<=cellX+1;i++) for (int j=cellZ-1;j<=cellZ+1;j++) {
            int nx=i*NEEDLE_CELL+(int)((rockHash(i,j,797)+1)*1.99),nz=j*NEEDLE_CELL+(int)((rockHash(i,j,809)+1)*1.99);
            int offset=Math.abs(x-nx)+Math.abs(z-nz);
            double height=hill(nx,nz);
            if (offset>1 || height<-.02 || rockHash(i,j,811)<-.7 || lavaDistance(nx,nz)<2) continue;
            int length=(int)Math.round(5+9*Math.max(0,height)+2.5*(rockHash(i,j,821)+1)+(rockHash(i,j,823)>.4 ? 5 : 0));
            int base=sea+Math.max(LAVA,hillTop(nx,nz));
            if (offset==1) {
                // Only the largest needles have a flared root.
                int root=base+(int)(length*.35);
                if (length>=12 && root>best) {
                    spans.add(new Span(ground+1,root+1,shaft()));
                    best=root;
                }
                continue;
            }
            int bars=length>=12 ? 3 : 2,wall=(int)Math.round(length*.35),tip=base+length;
            if (tip-bars-wall>ground) spans.add(new Span(ground+1,tip-bars-wall+1,shaft()));
            Block upper=rockHash(i,j,827)>.55 ? Blocks.RED_NETHER_BRICK_WALL : Blocks.ANDESITE_WALL;
            spans.add(new Span(Math.max(ground+1,tip-bars-wall+1),tip-bars+1,upper.defaultBlockState()));
            spans.add(new Span(Math.max(ground+1,tip-bars+1),tip+1,Blocks.IRON_BARS.defaultBlockState()));
            return;
        }
        if (best==ground && lava>1 && hill(x,z)>.02 && rockHash(x,z,829)>.45 && !fissure(x,z))
            spans.add(new Span(ground+1,ground+(rockHash(x,z,839)>.3 ? 3 : 2),Blocks.IRON_BARS.defaultBlockState()));
    }

    private static BlockState glow(int level,boolean inWater) {
        return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL,level).setValue(LightBlock.WATERLOGGED,inWater);
    }

    private static BlockState shaft() { return Blocks.POLISHED_BASALT.defaultBlockState(); }

    /** The way down and the broken pier. Runs after the road, whose rail opens at the landing. */
    static void walks(List<Span> spans,int x,int z,int sea,java.util.function.IntUnaryOperator footing) {
        int along=x-STAIR_X+1,side=Math.abs(z-STAIR_Z);
        if (x>=STAIR_X-9 && x<STAIR_X && z>=STAIR_Z-5 && z<=STAIR_Z+3 || along>=1 && along<=STEPS && side<=3) {
            boolean landing=along<1;
            boolean edge=landing ? z==STAIR_Z+3 || x==STAIR_X-9 && z>STAIR_Z : side==3;
            // The road keeps its own surface where the landing meets it.
            if (landing && onRoad(x,z)) {
                if (z>=STAIR_Z-5 && x>STAIR_X-8) spans.add(new Span(sea+ROAD+1,sea+ROAD+4,Blocks.AIR.defaultBlockState()));
                return;
            }
            if (landing && z<STAIR_Z-2 && !edge && x==STAIR_X-1) edge=true;
            int y=sea+ROAD-Math.max(0,along-1);
            spans.add(new Span(Math.min(footing.applyAsInt(y),y-2),y,((x+z)%5==0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState()));
            BlockState step=landing || edge ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                    : Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST);
            spans.add(new Span(y,y+1,step));
            spans.add(new Span(y+1,y+5,Blocks.AIR.defaultBlockState()));
            if (edge) {
                boolean lamp=landing ? x==STAIR_X-9 && z==STAIR_Z+3 || x==STAIR_X-1 : along%8==0 || along==STEPS;
                spans.add(new Span(y+1,y+2,(lamp ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICK_WALL).defaultBlockState()));
                if (lamp) spans.add(new Span(y+2,y+3,Blocks.LANTERN.defaultBlockState()));
            }
            if (landing) corpseCart(spans,x-STAIR_X+8,z-STAIR_Z-2,y);
            return;
        }
        side=Math.abs(x-PIER_X);
        if (side>2 || z<PIER_START || z>PIER_END) return;
        int deck=sea+SHORE;
        boolean post=side==2 && (z-PIER_START)%5==0;
        if (post) {
            int height=z>=PIER_END-1 ? 3 : 1;
            spans.add(new Span(deck-7,deck+1+height,Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()));
            if (z==PIER_END-1 || (z-PIER_START)%10==0) spans.add(new Span(deck+1+height,deck+2+height,Blocks.SOUL_LANTERN.defaultBlockState()));
        } else if (side==2) {
            // Some of the chains have fallen into the pond.
            if (z<PIER_END && rockHash((z-PIER_START)/5,x,853)>-.4) spans.add(new Span(deck+1,deck+2,
                    Blocks.IRON_CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z)));
        } else if (z<PIER_END-1 && (z<PIER_START+9 || rockHash(x,z,857)<.75-.11*(z-PIER_START-9)))
            spans.add(new Span(deck,deck+1,(rockHash(x,z,859)>.2 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState()));
    }

    /** Rin's cart waits where the bodies for the furnace leave the road. */
    private static void corpseCart(List<Span> spans,int along,int across,int y) {
        // A short wooden handcart with a wide bed, side rails and visible stone wheels.
        if (along<0 || along>3 || Math.abs(across)>1) return;
        if (along>=1 && along<=2) {
            spans.add(new Span(y+1,y+2,Blocks.DARK_OAK_PLANKS.defaultBlockState()));
            if (Math.abs(across)==1)
                spans.add(new Span(y+2,y+3,Blocks.SPRUCE_FENCE.defaultBlockState()));
            if (across==0 && along==1)
                spans.add(new Span(y+2,y+3,Blocks.BONE_BLOCK.defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z)));
        }
        if (along==0 && across==0)
            spans.add(new Span(y+1,y+2,Blocks.GRINDSTONE.defaultBlockState()
                    .setValue(GrindstoneBlock.FACE,AttachFace.FLOOR).setValue(GrindstoneBlock.FACING,Direction.EAST)));
        if (along==1 && Math.abs(across)==1)
            spans.add(new Span(y+1,y+2,Blocks.POLISHED_BLACKSTONE.defaultBlockState()));
        if (along==2 && across==0)
            spans.add(new Span(y+2,y+3,Blocks.SOUL_LANTERN.defaultBlockState()));
        if (along==3 && across==0)
            spans.add(new Span(y+1,y+2,Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
                    .setValue(TrapDoorBlock.FACING,Direction.WEST).setValue(TrapDoorBlock.HALF,Half.TOP)));
    }

    private static boolean onRoad(int x,int z) {
        return GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.DESCENT,x,z).distanceSquared()<=25;
    }
}

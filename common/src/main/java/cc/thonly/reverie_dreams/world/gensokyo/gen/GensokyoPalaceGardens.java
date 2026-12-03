package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeProfile;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.rockNoise;

/** Shallow exterior landscape, authored in the fixed palace chamber, above the service galleries. */
final class GensokyoPalaceGardens {
    private static final int PALACE_WEST = 3824;
    static final int PALACE_AXIS_X = PALACE_WEST + ReactorAxis.SKYLIGHT_FLOOR.getX();
    private static final int NORTH_DOOR = 7680;
    private static final int SOUTH_DOOR = 7768;
    private static final int BASIN_Z = NORTH_DOOR - 32;
    private static final int LAWN_Z = SOUTH_DOOR + 27;
    static final int SOUTH_LIMIT = 7824;
    private static final BlockState HEDGE = Blocks.AZALEA_LEAVES.defaultBlockState()
            .setValue(LeavesBlock.PERSISTENT, true);
    private static final Map<Long,List<Span>> GROVE = grove();

    private GensokyoPalaceGardens() {}

    static void column(List<Span> spans, GensokyoMapData map, int x, int z) {
        // The palace, skylights, door blocks and the entire gallery selection are protected.
        if (z >= NORTH_DOOR && z <= SOUTH_DOOR || z < 7616 || z > SOUTH_LIMIT) return;
        int u = x - PALACE_AXIS_X;
        boolean front = z < NORTH_DOOR;
        int v = z - (front ? BASIN_Z : LAWN_Z);
        boolean apron = front && z >= 7658 && Math.abs(u) <= 96;
        boolean spur = !front && x >= 3808 && x <= PALACE_AXIS_X && Math.abs(z - 7816) <= 3;
        if (!apron && !spur && ellipse(u,v,front ? 90 : 85,front ? 31 : 28) >= 1) return;

        int grade = map.seaLevel() - 400;
        boolean path = walkway(x,z);
        int ground = grade + (front || path ? 0 : rearRelief(u,v));
        put(spans,grade-3,ground,Blocks.DIRT);
        put(spans,ground,ground+1,path ? paving(u,v,front) : Blocks.MOSS_BLOCK);
        put(spans,ground+1,Math.max(grade+8,ground+4),Blocks.AIR);
        if (path) return;
        if (front) parterre(spans,u,v,ground);
        else {
            lawn(spans,u,v,ground);
            GensokyoOldCapitalLandscape.treeColumn(spans,GROVE,grade,x,z);
        }
    }

    static boolean walkway(int x, int z) {
        int u = x - PALACE_AXIS_X;
        if (z < NORTH_DOOR) {
            int v = z - BASIN_Z;
            if (z >= 7673 && Math.abs(u) <= 96) return true;
            // The existing approach turns at the west leaf of the palace doors.
            if (x <= 3913 && Math.abs(z-7668) <= 3 || Math.abs(x-3910) <= 3 && z >= 7665) return true;
            if (Math.abs(x-3928) <= 2 && z >= 7667) return true;
            int a = Math.abs(u), b = Math.abs(v);
            int rim = Math.max(Math.max(a-9,b-6),a+b-12);
            if (rim <= 0) return false;
            return rim <= 3 || b <= 2 && a <= 66 || a <= 2
                    || Math.abs(b-15) <= 2 && a <= 58
                    || Math.abs(a-56) <= 2 && b <= 17
                    || u >= -66 && u <= -62 && v >= 0 && v <= 20;
        }
        if (z <= SOUTH_DOOR) return false;
        int v = z - LAWN_Z;
        double q = ellipse(u,v,57,18);
        double gradient = 2 * Math.hypot(u/(57.0*57),v/(18.0*18));
        return gradient > 0 && Math.abs(q-1) <= 2*gradient
                || Math.abs(u) <= 2
                || (Math.abs(x-3910)<=2 || Math.abs(x-3928)<=2) && z<=7787
                || Math.abs(z-7786)<=1 && x>=3908 && x<=3930
                || Math.abs(z-7802)<=1 && x>=3863 && x<=3920
                || Math.abs(z-7793)<=1 && x>=3919 && x<=3977
                || x>=3808 && x<=3922 && Math.abs(z-7816)<=2
                || Math.abs(u+35)<=1 && v>=2 && v<=7;
    }

    private static Block paving(int u, int v, boolean front) {
        if (front && Math.abs(v)==2 && Math.abs(u)<=55 && Math.floorMod(u,14)==0) return Blocks.SEA_LANTERN;
        if (front && (Math.abs(u)==2 || Math.abs(v)==2) && Math.abs(u)<57 && Math.abs(v)<16)
            return Blocks.SMOOTH_QUARTZ;
        if (front && v>=25 && (v==26 || v==30) && Math.abs(u)<=95)
            return Math.floorMod(u,12)==0 ? Blocks.SEA_LANTERN : Blocks.POLISHED_DIORITE;
        return front ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE;
    }

    private static void parterre(List<Span> spans, int u, int v, int y) {
        int a=Math.abs(u), b=Math.abs(v);
        int rim=Math.max(Math.max(a-9,b-6),a+b-12);
        if (rim<=0) {
            put(spans,y-2,y+1,Blocks.SMOOTH_QUARTZ);
            if (rim<0) put(spans,y,y+1,Blocks.WATER);
            else put(spans,y+1,y+2,Blocks.SMOOTH_QUARTZ_SLAB);
            if (u==0 && v==0) {
                put(spans,y,y+1,Blocks.CHISELED_QUARTZ_BLOCK);
                put(spans,y+1,y+2,Blocks.QUARTZ_PILLAR);
                put(spans,y+2,y+3,Blocks.SEA_LANTERN);
                put(spans,y+3,y+4,Blocks.SMOOTH_QUARTZ_SLAB);
            }
            return;
        }
        // Four clipped-corner beds, with a white stone curb, green ribbon and rose medallions.
        int d=Math.max(Math.max(a-52,17-a),Math.max(b-12,4-b));
        d=Math.max(d,Math.abs(a-35)+Math.abs(b-8)-20);
        if (d<=0) {
            if (d==0) put(spans,y+1,y+2,Blocks.POLISHED_DIORITE_SLAB);
            else if (d==-1) {
                if (a%10==5) put(spans,y,y+1,Blocks.SEA_LANTERN);
                spans.add(new Span(y+1,y+2,HEDGE));
            }
            else if ((a==35 || a==25 || a==45) && b==8) {
                put(spans,y,y+1,Blocks.DIRT);
                rose(spans,y);
            } else if ((Math.abs(a-35)+Math.abs(b-8))%8==2) {
                put(spans,y+1,y+2,Blocks.LILY_OF_THE_VALLEY);
            }
            return;
        }
        // Mark the west turn into the cloister with a pair of freestanding lantern piers.
        if ((u==-68 || u==-60) && v==16 || (a==12 || a==60) && b==18) {
            lanternPier(spans,y);
        } else if (b==19 && a>=29 && a<=33) {
            bench(spans,y,v<0 ? Direction.NORTH : Direction.SOUTH);
        }
    }

    private static void lawn(List<Span> spans,int u,int v,int y) {
        // Dry, open-front pet loggia approached from the west trail. Its floor is level with the trail.
        int dx=Math.abs(u+35), dz=v+2;
        if (dx<=5 && Math.abs(dz)<=3) {
            put(spans,y,y+1,Blocks.POLISHED_DIORITE);
            if (dx<=4 && Math.abs(dz)<=2) {
                if (dx==4 && Math.abs(dz)==2) {
                    put(spans,y+1,y+2,Blocks.CHISELED_STONE_BRICKS);
                    put(spans,y+2,y+4,Blocks.QUARTZ_PILLAR);
                } else if (dx<=2 && dz==-2) {
                    put(spans,y+1,y+2,Blocks.DARK_OAK_SLAB);
                }
            }
            if (Math.abs(dz)==3) put(spans,y+4,y+5,Blocks.DEEPSLATE_TILE_SLAB);
            else {
                int eave=y+4;
                put(spans,eave,eave+1,Blocks.DEEPSLATE_TILES);
                if (dz==0) put(spans,eave+1,eave+2,Blocks.DEEPSLATE_TILE_SLAB);
                if (dx==0 && dz==0) spans.add(new Span(eave-1,eave,Blocks.LANTERN.defaultBlockState()
                        .setValue(LanternBlock.HANGING,true)));
            }
            return;
        }
        // A gravel apron and two planted wings draw the rear walk towards the loggia.
        // Leave its south side open for pets and the existing transverse path.
        int side=Math.abs(u+35);
        if (side<=10 && v>=2 && v<=7) {
            if (side<=3) put(spans,y,y+1,Blocks.GRAVEL);
            else if (side>=6 && v>=3) {
                if (side==6 || side==10 || v==3 || v==7)
                    put(spans,y,y+1,Blocks.POLISHED_DIORITE);
                else {
                    put(spans,y,y+1,Blocks.MOSS_BLOCK);
                    put(spans,y+1,y+2,v==5 ? Blocks.AZURE_BLUET : Blocks.FERN);
                }
            }
            return;
        }
        // A quiet pet lawn and seats across the axis from the shelter.
        if (u>=19 && u<=45 && v>=1 && v<=12) {
            if (v==11 && u>=26 && u<=30) bench(spans,y,Direction.SOUTH);
            else if (v==11 && (u==22 || u==42)) lanternPier(spans,y);
            else if ((v==12 || u==45) && u>=34) spans.add(new Span(y+1,y+2,HEDGE));
            return;
        }
        if ((u==-11 || u==11) && (v==17 || v==-13) || u%24==0 && v==24) {
            lanternPier(spans,y);
        } else if (Math.abs(u)>62 && ellipse(u,v,79,25)<1 && rockNoise(u,v,6,653)>.2) {
            put(spans,y+1,y+2,Blocks.FERN);
        }
    }

    private static void lanternPier(List<Span> spans,int y) {
        put(spans,y+1,y+2,Blocks.CHISELED_STONE_BRICKS);
        put(spans,y+2,y+3,Blocks.DIORITE_WALL);
        put(spans,y+3,y+4,Blocks.LANTERN);
    }

    private static void bench(List<Span> spans,int y,Direction back) {
        spans.add(new Span(y+1,y+2,Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,back)));
    }

    private static void rose(List<Span> spans,int y) {
        var rose=Blocks.ROSE_BUSH.defaultBlockState();
        spans.add(new Span(y+1,y+2,rose.setValue(DoublePlantBlock.HALF,DoubleBlockHalf.LOWER)));
        spans.add(new Span(y+2,y+3,rose.setValue(DoublePlantBlock.HALF,DoubleBlockHalf.UPPER)));
    }

    private static int rearRelief(int u,int v) {
        if (Math.abs(u)<60 || ellipse(u,v,81,25)>=1) return 0;
        double edge=Math.min(1,(Math.abs(u)-60)/7.0);
        return (int)Math.round(edge*(1.5+rockNoise(u,v,10,659)));
    }

    private static Map<Long,List<Span>> grove() {
        var plantings=new ArrayList<GensokyoOldCapitalLandscape.Planting>();
        for (int[] point : List.of(new int[]{-71,-5},new int[]{-66,7},new int[]{-19,-1},
                new int[]{18,9},new int[]{64,-10},new int[]{72,4})) {
            int u=point[0],v=point[1];
            boolean cherry=u==-19 || u==64;
            plantings.add(new GensokyoOldCapitalLandscape.Planting(PALACE_AXIS_X+u,LAWN_Z+v,rearRelief(u,v),
                    cherry ? GensokyoTreeProfile.YOUNG_CHERRY : GensokyoTreeProfile.UNDERSTORY_OAK,
                    cherry ? Blocks.CHERRY_LOG : Blocks.DARK_OAK_LOG,
                    cherry ? Blocks.CHERRY_LEAVES : Blocks.DARK_OAK_LEAVES));
        }
        return GensokyoOldCapitalLandscape.trees(plantings,(plant,point)->{
            int x=plant.x()+point.x(), z=plant.z()+point.z();
            return z>SOUTH_DOOR && z<=7824 && ellipse(x-PALACE_AXIS_X,z-LAWN_Z,85,28)<1
                    && !walkway(x,z)
                    && !(Math.abs(x-(PALACE_AXIS_X-35))<=6 && Math.abs(z-(LAWN_Z-2))<=4);
        });
    }

    private static double ellipse(int x,int z,int rx,int rz) {
        return x*(double)x/(rx*rx)+z*(double)z/(rz*rz);
    }

    private static void put(List<Span> spans,int bottom,int top,Block block) {
        spans.add(new Span(bottom,top,block.defaultBlockState()));
    }
}

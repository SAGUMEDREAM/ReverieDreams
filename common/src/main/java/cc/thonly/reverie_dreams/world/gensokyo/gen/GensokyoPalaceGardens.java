package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.HashMap;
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
    private static final int WALK_RADIUS = 56;
    private static final int WALK_TOP = -11;
    private static final int WALK_BOTTOM = 21;
    static final int SOUTH_LIMIT = 7824;
    private static final BlockState HEDGE = Blocks.AZALEA_LEAVES.defaultBlockState()
            .setValue(LeavesBlock.PERSISTENT, true);
    private static final Map<Long,List<Span>> BOUNDARY_TREES = boundaryTrees();
    private static final Map<Long,List<Span>> GROVE = grove();

    private GensokyoPalaceGardens() {}

    static void column(List<Span> spans, GensokyoMapData map, int x, int z) {
        int before=spans.size();
        gardenColumn(spans,map,x,z);
        if (x<3818 || x>4022 || z<7674 || z>7774 || !BOUNDARY_TREES.containsKey(BlockPos.asLong(x,0,z))) return;
        int grade=map.seaLevel()-400;
        if (spans.size()==before) {
            put(spans,grade-4,grade,Blocks.DIRT);
            put(spans,grade,grade+1,Blocks.MOSS_BLOCK);
        }
        GensokyoOldCapitalLandscape.treeColumn(spans,BOUNDARY_TREES,grade,x,z);
    }

    // The palace selection ends inside ten tree crowns. Complete them only on its exterior.
    // Each radius describes one successive leaf layer above the trunk base.
    private static Map<Long,List<Span>> boundaryTrees() {
        var trees=new HashMap<Long,List<Span>>();
        crown(trees,3824,7678,false,2, 2,1,2,1,1,0);
        crown(trees,3903,7678,true,5, 2,3,3,2,1);
        crown(trees,3946,7678,false,2, 2,2,2,2,2,1,1,0);
        crown(trees,4015,7678,false,3, 3,2,3,2,2,1,1,0);
        crown(trees,3855,7770,false,3, 3,3,1,2,1,0);
        crown(trees,3894,7770,false,3, 3,2,2,2,1,1,0);
        crown(trees,3938,7770,false,4, 2,1,2,1,0);
        crown(trees,4016,7770,false,2, 2,1,1,0);
        crown(trees,3822,7708,true,6, 2,3,3,2,1);
        crown(trees,4018,7755,false,2, 2,1,2,1,0);
        return Map.copyOf(trees);
    }

    private static void crown(Map<Long,List<Span>> trees,int cx,int cz,boolean pale,int bottom,int... radii) {
        BlockState leaves=(pale ? Blocks.PALE_OAK_LEAVES : Blocks.SPRUCE_LEAVES)
                .defaultBlockState().setValue(LeavesBlock.PERSISTENT,true);
        for (int dx=-3;dx<=3;dx++) for (int dz=-3;dz<=3;dz++) {
            int x=cx+dx,z=cz+dz;
            if (x>=PALACE_WEST && x<=4016 && z>=NORTH_DOOR && z<=SOUTH_DOOR) continue;
            var column=new ArrayList<Span>();
            boolean trunk=dx==0 && dz==0;
            if (trunk) {
                put(column,-4,0,Blocks.DIRT);
                put(column,0,1,Blocks.MOSS_BLOCK);
                put(column,1,bottom+radii.length-2,pale ? Blocks.PALE_OAK_LOG : Blocks.SPRUCE_LOG);
            }
            for (int i=0;i<radii.length;i++) {
                int r=radii[i];
                if (trunk && i<radii.length-2) continue;
                if (Math.max(Math.abs(dx),Math.abs(dz))<=r && Math.abs(dx)+Math.abs(dz)<=r+1)
                    column.add(new Span(bottom+i,bottom+i+1,leaves));
            }
            if (!column.isEmpty()) trees.put(BlockPos.asLong(x,0,z),List.copyOf(column));
        }
    }

    private static void gardenColumn(List<Span> spans,GensokyoMapData map,int x,int z) {
        // Link the eastern street to the two south doors without crossing the palace selection.
        if (southApproach(x,z)) {
            approach(spans,map.seaLevel()-400,x,z);
            return;
        }
        // The palace, skylights, door blocks and the entire gallery selection are protected.
        if (z >= NORTH_DOOR && z <= SOUTH_DOOR || z < 7616 || z > SOUTH_LIMIT) return;
        int u = x - PALACE_AXIS_X;
        boolean front = z < NORTH_DOOR;
        int v = z - (front ? BASIN_Z : LAWN_Z);
        boolean apron = front && z >= 7658 && Math.abs(u) <= 96;
        boolean spur = !front && x >= 3808 && x <= PALACE_AXIS_X && Math.abs(z - 7816) <= 3;
        // Keep the entire rectangular promenade, including its corners, on level soil.
        boolean terrace = !front && Math.abs(u)<=60 && v>=WALK_TOP-4 && v<=WALK_BOTTOM+3;
        if (!apron && !spur && !terrace && ellipse(u,v,front ? 90 : 85,front ? 31 : 28) >= 1) return;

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

    static boolean southApproach(int x,int z) {
        return z>=7784 && z<=7856 && Math.abs(x-PALACE_AXIS_X)<=3
                || z>SOUTH_DOOR && z<=7784 && Math.abs(Math.abs(x-PALACE_AXIS_X)-9)<=3
                || Math.abs(z-7784)<=3 && Math.abs(x-PALACE_AXIS_X)<=12;
    }

    private static void approach(List<Span> spans,int y,int x,int z) {
        int axis=PALACE_AXIS_X;
        int side=Math.abs(x-axis);
        if (z<=7787) {
            int u=Math.abs(x-axis);
            side=z<7781 ? Math.abs(u-9) : Math.min(Math.abs(z-7784),z<7784 ? Math.abs(u-9) : u);
        }
        Block stone=side==3 ? Blocks.POLISHED_BLACKSTONE : side==2 ? Blocks.SMOOTH_QUARTZ
                : side==0 && z%8==0 ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.POLISHED_DIORITE;
        if (side==3 && z%8==0) stone=Blocks.SEA_LANTERN;
        put(spans,y-3,y,Blocks.TUFF_BRICKS);
        put(spans,y,y+1,stone);
        put(spans,y+1,y+8,Blocks.AIR);
    }

    static boolean walkway(int x, int z) {
        if (southApproach(x,z)) return true;
        // The clipped yews occupy small planting beds along the outer edge of the apron.
        if (z>=7676 && z<NORTH_DOOR && (Math.abs(x-3824)<=2 || Math.abs(x-3946)<=3
                || Math.abs(x-4015)<=3 || Math.abs(x-3903)<=1)) return false;
        int u = x - PALACE_AXIS_X;
        if (z < NORTH_DOOR) {
            int v = z - BASIN_Z;
            if (z >= 7673 && Math.abs(u) <= 96) return true;
            // The existing approach turns at the west leaf of the palace doors.
            if (x <= 3913 && Math.abs(z-7668) <= 3 || Math.abs(x-3910) <= 3 && z >= 7665) return true;
            if (Math.abs(x-3928) <= 2 && z >= 7667) return true;
            int a = Math.abs(u), b = Math.abs(v);
            int rim = basinRim(a,b);
            if (rim <= 0) return false;
            return rim <= 3 || b <= 2 && a <= 66 || a <= 2
                    || Math.abs(b-15) <= 2 && a <= 58
                    || Math.abs(a-56) <= 2 && b <= 17
                    || u >= -66 && u <= -62 && v >= 0 && v <= 20;
        }
        if (z <= SOUTH_DOOR) return false;
        int v = z - LAWN_Z;
        return Math.abs(promenadeEdge(u,v))<=2
                || Math.abs(v-7)<=1 && u>=-WALK_RADIUS && u<=0
                || Math.abs(v+2)<=1 && u>=0 && u<=WALK_RADIUS
                || x>=3808 && x<=3922 && Math.abs(z-7816)<=2
                || Math.abs(u+35)<=1 && v>=2 && v<=7;
    }

    private static int basinRim(int a,int b) {
        return Math.max(a-9,b-6);
    }

    private static int promenadeEdge(int u,int v) {
        return Math.max(Math.abs(u)-WALK_RADIUS,Math.max(WALK_TOP-v,v-WALK_BOTTOM));
    }

    private static Block paving(int u, int v, boolean front) {
        if (!front && Math.abs(promenadeEdge(u,v))==2) {
            boolean side = Math.abs(Math.abs(u)-WALK_RADIUS)==2;
            int along = side ? v-WALK_TOP : u;
            return along%16==0 ? Blocks.SEA_LANTERN : Blocks.POLISHED_DIORITE;
        }
        if (front && Math.abs(v)==2 && Math.abs(u)<=55 && Math.floorMod(u,14)==0) return Blocks.SEA_LANTERN;
        if (front && (Math.abs(u)==2 || Math.abs(v)==2) && Math.abs(u)<57 && Math.abs(v)<16)
            return Blocks.SMOOTH_QUARTZ;
        if (front && v>=25 && (v==26 || v==30) && Math.abs(u)<=95)
            return Math.floorMod(u,12)==0 ? Blocks.SEA_LANTERN : Blocks.POLISHED_DIORITE;
        return front ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE;
    }

    private static void parterre(List<Span> spans, int u, int v, int y) {
        int a=Math.abs(u), b=Math.abs(v);
        int rim=basinRim(a,b);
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
        // Arcades of low clipped yew and paired lamps flank the basin beyond the rose beds.
        if (a>=71 && a<=79 && b<=10 && a+b<=86) {
            if (a==71 || a==79 || b==10 || a+b==86) {
                put(spans,y,y+1,Blocks.POLISHED_DIORITE);
                spans.add(new Span(y+1,y+2,HEDGE));
            } else if (a==75 && b==5) lanternPier(spans,y);
            else if (b<=1 && a>=74 && a<=76) {
                put(spans,y,y+1,Blocks.DIRT);
                rose(spans,y);
            } else if (a==73 || a==77) put(spans,y+1,y+2,Blocks.ALLIUM);
            return;
        }
        // Flowering corners echo the white coping of the central pool.
        if (a>=12 && a<=15 && b>=10 && b<=12) {
            if (a==15 || b==12) spans.add(new Span(y+1,y+2,HEDGE));
            else put(spans,y+1,y+2,a==13 ? Blocks.PINK_TULIP : Blocks.WHITE_TULIP);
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
        // The central masonry pier divides the two banks of doors. End the median
        // short of the threshold so that either side can be approached on foot.
        if (Math.abs(u)<=3 && v>=-23 && v<=-20) {
            if (Math.abs(u)==3 || v==-23 || v==-20) {
                put(spans,y+1,y+2,Blocks.SMOOTH_QUARTZ_SLAB);
            } else if (Math.abs(u)==2) spans.add(new Span(y+1,y+2,HEDGE));
            else if (u==0) rose(spans,y);
            else put(spans,y+1,y+2,Blocks.PINK_TULIP);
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
        // Twin beds frame the south promenade. Leave the east and west cross walks open.
        int a=Math.abs(u);
        if (a>=6 && a<=14 && v>=-6 && v<=-4 || a>=6 && a<=14 && v>=2 && v<=5) {
            int edge=Math.min(a-6,14-a);
            boolean rim=edge==0 || v==-6 || v==-4 || v==2 || v==5;
            if (rim) {
                put(spans,y,y+1,Blocks.POLISHED_DIORITE);
                if (edge==0 && (v==-6 || v==5)) lanternPier(spans,y);
                else put(spans,y+1,y+2,Blocks.SMOOTH_QUARTZ_SLAB);
            } else if (a==10) {
                put(spans,y,y+1,Blocks.DIRT);
                rose(spans,y);
            } else if (a==7 || a==13) spans.add(new Span(y+1,y+2,HEDGE));
            else put(spans,y+1,y+2,v==3 ? Blocks.PINK_TULIP : Blocks.LILY_OF_THE_VALLEY);
            return;
        }
        // Paired reflecting pools between the seats and the outer walk.
        int poolX=Math.abs(a-35), poolZ=Math.abs(v-15);
        if (poolX<=12 && poolZ<=2) {
            put(spans,y-1,y+1,Blocks.SMOOTH_QUARTZ);
            if (poolX==12 || poolZ==2) {
                if (poolX%8==0) put(spans,y,y+1,Blocks.SEA_LANTERN);
                put(spans,y+1,y+2,Blocks.SMOOTH_QUARTZ_SLAB);
            } else {
                put(spans,y,y+1,Blocks.WATER);
                if (poolX==10 && poolZ==1) put(spans,y+1,y+2,Blocks.LILY_PAD);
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
        if (a==11 && (v==17 || v==-15) || u%24==0 && v==24) {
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

package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseHomeBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseShrineBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;

/** The drum square, riverside fair and neighbourhood courts share one street-relative plan. */
final class OldCapitalFestival {
    record Materials(Block lantern, Block andon, Block tea, Block cushion, Block tile, Block tileSlab,
                     Block redLog, Block redLeaves, Block goldLog, Block goldLeaves, Block indigo, Block red,
                     Block hibachi, Block snowLantern) {
        static Materials registered() {
            var red=RDWoodBlocks.IROHA_MAPLE_BUNDLE;
            var gold=RDWoodBlocks.ITAYA_MAPLE_BUNDLE;
            return new Materials(RDBlocks.CHOCHIN.asBlock(),RDBlocks.ANDON.asBlock(),RDBlocks.TEA_SET.asBlock(),
                    RDBlocks.ZABUTON.asBlock(),Blocks.DEEPSLATE_TILES,Blocks.DEEPSLATE_TILE_SLAB,
                    red.log().asBlock(),red.leaves().asBlock(),gold.log().asBlock(),gold.leaves().asBlock(),
                    RDBlocks.NOREN_INDIGO.asBlock(),RDBlocks.NOREN_RED.asBlock(),
                    RDJapaneseHomeBlocks.HIBACHI.asBlock(),RDJapaneseShrineBlocks.YUKIMI_LANTERN.asBlock());
        }
    }

    private final Materials materials;
    private final Set<Long> reserved=new HashSet<>();
    private final Set<Long> gardenPaths=new HashSet<>();
    private final Map<Long,List<Span>> columns=new HashMap<>();
    private final Map<Long,OldCapitalFrontage.Yard> yards;
    private static final Block TIMBER=Blocks.STRIPPED_DARK_OAK_LOG;
    private static final Block LACQUER=Blocks.STRIPPED_MANGROVE_LOG;

    private OldCapitalFestival(Materials materials,Map<Long,OldCapitalFrontage.Yard> yards) {
        this.materials=materials;
        this.yards=yards;
    }

    static Map<Long,List<Span>> plan(List<BoundingBox> lots,Set<Long> doors,Set<Long> exits,Set<Long> lanes,
                                     Set<Long> trees,Map<Long,OldCapitalFrontage.Yard> yards,Materials materials) {
        var fair=new OldCapitalFestival(materials,yards);
        fair.reserved.addAll(doors);
        fair.reserved.addAll(exits);
        fair.reserved.addAll(lanes);
        fair.reserved.addAll(trees);
        for (var box:lots) for (int x=box.minX();x<=box.maxX();x++)
            for (int z=box.minZ();z<=box.maxZ();z++) fair.reserved.add(key(x,z));
        fair.gardenPaths.addAll(exits);
        fair.gardenPaths.removeAll(doors);
        fair.gardenPaths.removeAll(lanes);
        for (var box:lots) for (int x=box.minX();x<=box.maxX();x++)
            for (int z=box.minZ();z<=box.maxZ();z++) fair.gardenPaths.remove(key(x,z));
        fair.drumSquare(3836,7906);
        fair.bridge();
        fair.bathCourt();
        fair.fairgrounds();
        fair.sumoCourt(3609,7959);
        fair.southGate();
        fair.snowParty();
        fair.terraceBed();
        fair.lanternStreets();
        fair.avenueLamps();
        fair.easternAlley();
        fair.laneLamps();
        fair.leanTos(lots);
        fair.gardens(lots);
        fair.sideStreets();
        fair.columns.replaceAll((cell,spans)->List.copyOf(spans));
        return Map.copyOf(fair.columns);
    }

    private static long key(int x,int z) { return BlockPos.asLong(x,0,z); }
    private void span(int x,int z,int bottom,int top,BlockState state) {
        columns.computeIfAbsent(key(x,z),ignored->new ArrayList<>()).add(new Span(bottom,top,state));
    }
    private void put(int x,int y,int z,Block block) { span(x,z,y,y+1,block.defaultBlockState()); }
    private void post(int x,int z,int bottom,int top,Block block) { span(x,z,bottom,top+1,block.defaultBlockState()); }
    private void beam(int x,int y,int z,Block block,Direction.Axis axis) {
        span(x,z,y,y+1,block.defaultBlockState().setValue(RotatedPillarBlock.AXIS,axis));
    }
    private void pendant(int x,int y,int z,int drop) {
        if (drop>1) post(x,z,y-drop+1,y-1,Blocks.IRON_CHAIN);
        span(x,z,y-drop,y-drop+1,materials.lantern.defaultBlockState().setValue(LanternBlock.HANGING,true));
    }
    private void paving(int x,int z,Block surface) {
        yards.remove(key(x,z));
        post(x,z,-3,-1,Blocks.TUFF_BRICKS);
        put(x,0,z,surface);
        post(x,z,1,5,Blocks.AIR);
    }

    private void drumSquare(int cx,int cz) {
        // Keep the original well, benches and four stone lamps underneath the raised dance floor.
        for (int u=-8;u<=8;u++) for (int v=-8;v<=8;v++) {
            int x=cx+u,z=cz+v,a=Math.abs(u),b=Math.abs(v),r=Math.max(a,b);
            if (r>=3 && r<=7) put(x,0,z,r==7 || r==3 ? Blocks.POLISHED_BLACKSTONE_BRICKS :
                    a==0 || b==0 ? Blocks.SMOOTH_SANDSTONE : Blocks.MUD_BRICKS);
            if (r<=5) {
                put(x,7,z,r==5 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
                if (r==5) {
                    int along=a==5?v:u;
                    put(x,6,z,along%2==0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
                    put(x,8,z,along%2==0 ? LACQUER : Blocks.MANGROVE_SLAB);
                    if (along%2==0) pendant(x,6,z,1);
                }
                if (r==3 && a==b) put(x,7,z,Blocks.OCHRE_FROGLIGHT);
            }
            if (a==4 && b==4) {
                post(x,z,1,2,Blocks.CHISELED_TUFF_BRICKS);
                post(x,z,3,15,LACQUER);
                for (int h:new int[]{3,6,8,14}) put(x,h,z,Blocks.POLISHED_BLACKSTONE);
            }
            if (r==4) {
                for (int h:new int[]{5,15}) beam(x,h,z,TIMBER,a==4?Direction.Axis.Z:Direction.Axis.X);
                put(x,16,z,Blocks.DARK_OAK_PLANKS);
            }
            // Broad tiled hip with half-step courses and lifted corner tiles.
            int inset=8-r, rise=inset/2;
            boolean corner=a>=7 && b>=7;
            int eave=16+rise;
            put(x,eave-1,z,r>=6 ? Blocks.DARK_OAK_PLANKS : materials.tile);
            put(x,eave,z,corner || inset%2==1 ? materials.tile : materials.tileSlab);
            if (a==b && r>0) put(x,eave+(corner || inset%2==1?1:0),z,
                    corner || inset%2==1 ? Blocks.POLISHED_BLACKSTONE_SLAB : Blocks.POLISHED_BLACKSTONE);
            if (r==6 && (a==0 || b==0 || a==b)) pendant(x,eave-1,z,3);
            if (r==5 && (a==4 || b==4)) put(x,14,z,TIMBER);
        }
        post(cx,cz,20,21,Blocks.POLISHED_BLACKSTONE);
        put(cx,22,cz,Blocks.GOLD_BLOCK);
        put(cx,23,cz,Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
        // The horizontal taiko faces both approaches. Its two hide heads share one stave shell.
        for (int dx=-2;dx<=2;dx++) for (int dz=-2;dz<=2;dz++) for (int dy=-2;dy<=2;dy++) {
            if (Math.abs(dz)+Math.abs(dy)>3) continue;
            boolean end=Math.abs(dx)==2;
            Block drum=end ? (Math.abs(dz)+Math.abs(dy)==3 ? Blocks.POLISHED_BLACKSTONE : Blocks.BONE_BLOCK)
                    : Math.abs(dx)==1 ? Blocks.DARK_OAK_PLANKS : Blocks.RED_CONCRETE;
            if (drum==Blocks.BONE_BLOCK) beam(cx+dx,11+dy,cz+dz,drum,Direction.Axis.X);
            else put(cx+dx,11+dy,cz+dz,drum);
        }
        for (int dx:new int[]{-1,1}) for (int dz=-2;dz<=2;dz++) {
            beam(cx+dx,8,cz+dz,TIMBER,Direction.Axis.Z);
            if (Math.abs(dz)==2) put(cx+dx,9,cz+dz,TIMBER);
        }
        // Climb the inside of the north-west column, with an opening in the platform.
        span(cx-3,cz-4,1,8,Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.EAST));
    }

    private void bridge() {
        for (int z:new int[]{7871,7915}) gateway(3756,z,5);
        // Side galleries sit on the level part of the stepped terrace, above the original seats.
        for (int side:new int[]{-1,1}) {
            int x=3756+side*6;
            for (int z=7884;z<=7900;z++) {
                if (z==7885 || z==7899) {
                    post(x,z,4,11,LACQUER);
                    put(x,4,z,Blocks.POLISHED_BLACKSTONE);
                }
                beam(x,10,z,TIMBER,Direction.Axis.Z);
                for (int i=-2;i<=2;i++) {
                    put(x+i,11,z,Math.abs(i)==2 ? materials.tileSlab : materials.tile);
                    if (i==0) put(x,12,z,Blocks.POLISHED_BLACKSTONE_SLAB);
                }
                if ((z-7886)%3==0 && z>7885 && z<7899) pendant(x,10,z,2);
            }
        }
        for (int z:new int[]{7885,7899}) {
            for (int u=-5;u<=5;u++) {
                beam(3756+u,10,z,LACQUER,Direction.Axis.X);
                if (u%2==0) pendant(3756+u,10,z,Math.abs(u)==2 ? 1 : 2);
            }
        }
    }

    // A roofed gate over a walk, with a ribbed paper lantern hung from the middle of its beam.
    private void gateway(int cx,int cz,int half) {
        for (int u=-half-1;u<=half+1;u++) {
            int x=cx+u;
            if (Math.abs(u)==half) {
                paving(x,cz,Blocks.CHISELED_TUFF_BRICKS);
                post(x,cz,1,14,LACQUER);
                post(x,cz,1,2,Blocks.POLISHED_BLACKSTONE_BRICKS);
                put(x,12,cz,TIMBER);
            }
            beam(x,14,cz,TIMBER,Direction.Axis.X);
            put(x,15,cz,Math.abs(u)>half ? materials.tile : materials.tileSlab);
            if (Math.abs(u)==3) pendant(x,14,cz,3);
        }
        put(cx,13,cz,Blocks.IRON_CHAIN);
        for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) {
            int x=cx+dx,z=cz+dz;
            if (dx==0 || dz==0) {
                put(x,8,z,Blocks.POLISHED_BLACKSTONE);
                put(x,12,z,Blocks.POLISHED_BLACKSTONE);
            }
            for (int h=9;h<=11;h++) put(x,h,z,
                    (dx==0 || dz==0) && h==10 ? Blocks.OCHRE_FROGLIGHT :
                            dx*dz==0 ? Blocks.RED_CONCRETE : Blocks.RED_TERRACOTTA);
        }
    }

    // The avenue ends at a gate and a forecourt. A tall stone lantern closes the view away from the palace.
    private void southGate() {
        int axis=GensokyoPalaceGardens.PALACE_AXIS_X, cz=8050;
        gateway(axis,8043,GensokyoOldCapitalDistrict.AVENUE_RADIUS+1);
        for (int u=-11;u<=11;u++) for (int v=-6;v<=6;v++) {
            int a=Math.abs(u),b=Math.abs(v),r=Math.max(a,b);
            if (a+b>14) continue;
            paving(axis+u,cz+v,a==11 || v==6 || a+b==14 ? Blocks.POLISHED_TUFF : r==3 ? Blocks.POLISHED_BASALT
                    : r<3 ? Blocks.TUFF_BRICKS : v<0 && a<=1 ? Blocks.POLISHED_DIORITE : Blocks.STONE_BRICKS);
        }
        for (int u=-2;u<=2;u++) for (int v=-2;v<=2;v++) {
            int x=axis+u,z=cz+v,r=Math.max(Math.abs(u),Math.abs(v));
            put(x,1,z,r==2 ? Blocks.POLISHED_TUFF_SLAB : Blocks.TUFF_BRICKS);
            if (r==2) continue;
            put(x,2,z,r==1 ? Blocks.TUFF_BRICK_SLAB : Blocks.CHISELED_TUFF_BRICKS);
            put(x,6,z,r==1 ? Blocks.POLISHED_TUFF_SLAB : Blocks.POLISHED_TUFF);
            put(x,9,z,r==1 ? materials.tileSlab : materials.tile);
        }
        post(axis,cz,3,5,Blocks.POLISHED_TUFF);
        post(axis,cz,7,8,Blocks.OCHRE_FROGLIGHT);
        put(axis,10,cz,Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
        for (int side:new int[]{-1,1}) {
            for (int u=6;u<=8;u++) put(axis+side*u,1,8047,Blocks.DARK_OAK_SLAB);
            put(axis+side*9,1,8047,Blocks.CHISELED_TUFF);
            put(axis+side*9,2,8047,Blocks.LANTERN);
            plant(axis+side*8,8053,true);
            // A tiled wall runs from the gate past the last house, so the city closes at the same line on both sides.
            for (int u=7;u<=23;u++) {
                int x=axis+side*u;
                paving(x,8042,Blocks.TUFF_BRICKS);
                paving(x,8043,Blocks.POLISHED_TUFF);
                put(x,1,8043,Blocks.TUFF_BRICKS);
                post(x,8043,2,3,u%4==3 ? TIMBER : Blocks.SPRUCE_PLANKS);
                put(x,4,8043,materials.tileSlab);
            }
            laneLamp(axis+side*17,8045);
        }
    }

    /**
     * The oni drink to the snow in the field beside the south gate, as their city does in TH11 stage 3.
     * Casks stand behind the great cup, and two red felt mats face it from under their parasols.
     */
    private void snowParty() {
        int cx=3893,cz=8051;
        for (int u=-9;u<=9;u++) for (int v=-6;v<=6;v++) {
            int a=Math.abs(u),b=Math.abs(v);
            if (a+b>13) continue;
            boolean aisle=v==-2 || v==-3 && a<=4 || a<=1 && v>=-2 && v<=4;
            boolean mat=a>=3 && a<=7 && v>=0 && v<=5;
            paving(cx+u,cz+v,aisle ? Blocks.POLISHED_TUFF : mat ? Blocks.SPRUCE_PLANKS : Blocks.SNOW_BLOCK);
            if (mat) put(cx+u,1,cz+v,Blocks.RED_CARPET);
        }
        for (int x=cx+9;x<=3908;x++) for (int z=cz-3;z<=cz-1;z++) paving(x,z,z==cz-2 ? Blocks.POLISHED_TUFF : Blocks.TUFF_BRICKS);
        // Casks lie in a pyramid with their heads towards the guests.
        for (int row=0;row<3;row++) for (int u=row-3;u<=3-row;u++)
            span(cx+u,cz-5,row+1,row+2,Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.SOUTH));
        for (int side:new int[]{-1,1}) {
            tea(cx+side*5,cz+3,Blocks.RED_WOOL,Blocks.RED_WOOL);
            span(cx+side*2,cz+3,1,2,materials.hibachi.defaultBlockState().trySetValue(BlockStateProperties.LIT,true));
            put(cx+side*5,1,cz-5,materials.snowLantern);
            put(cx+side*8,1,cz+5,materials.snowLantern);
        }
        greatCup(cx,cz+1);
        plant(3902,8053,true);
    }

    /** Yuugi's cup, at the size an oni would call moderate. */
    private void greatCup(int cx,int cz) {
        put(cx,1,cz,Blocks.POLISHED_BLACKSTONE);
        put(cx,2,cz,Blocks.WATER);
        for (int u=-1;u<=1;u++) for (int v=-1;v<=1;v++) {
            if (u==0 && v==0) continue;
            if (u!=0 && v!=0) span(cx+u,cz+v,2,3,Blocks.MANGROVE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP));
            else span(cx+u,cz+v,2,3,Blocks.MANGROVE_STAIRS.defaultBlockState().setValue(StairBlock.HALF,Half.TOP)
                    .setValue(StairBlock.FACING,Direction.getApproximateNearest(-u,0,-v)));
        }
    }

    /** A raised bed fills the strip between the terrace wall and the court beside it. */
    private void terraceBed() {
        for (int z=7903;z<=7917;z++) for (int x=3761;x<=3764;x++) {
            if (reserved.contains(key(x,z)) || columns.containsKey(key(x,z)) || GensokyoOldCapitalDistrict.walkway(x,z)) continue;
            boolean curb=x==3764 || z==7903 || z==7917;
            paving(x,z,Blocks.TUFF_BRICKS);
            put(x,1,z,curb ? z%7==0 ? Blocks.CHISELED_TUFF_BRICKS : Blocks.TUFF_BRICKS : Blocks.MOSS_BLOCK);
            if (curb) continue;
            int plant=Math.floorMod(x*5+z*3,7);
            if (x==3762 && (z==7906 || z==7914)) put(x,2,z,materials.snowLantern);
            else if (plant<2) put(x,2,z,plant==0 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA);
        }
    }

    private void lanternStreets() {
        int axis=GensokyoPalaceGardens.PALACE_AXIS_X;
        for (int street:new int[]{7860,7924,8000}) {
            int radius=street==8000?6:5;
            // One frame on each side of the avenue, clear of the crossing and between the posts of the corner houses.
            for (int x:new int[]{axis-12,axis+12}) if (free(x,street-radius,x,street+radius)) garland(x,street,radius,false);
            for (int start=3547;start<GensokyoOldCapitalDistrict.EAST_STREET-14;start+=22) {
                for (int x=start;x<start+12;x++) {
                    if (Math.abs(x-axis)<=27) continue;
                    if (street==7924 && x>=3640 && x<=3700) continue;
                    if (street!=8000 && (Math.abs(x-3767)<=1 || Math.abs(x-3758)<=1)) continue;
                    if (street==7924 && Math.abs(x-3836)<=5) continue;
                    if (!free(x,street-radius,x,street+radius)) continue;
                    garland(x,street,radius,false);
                    break;
                }
            }
        }
        for (int z:new int[]{7934,7949,7965,7980,7994,8010,8023}) {
            if (free(3755,z,3764,z)) garland(3759,z,4,true);
        }
    }

    // Paired lamps stand on the verges. Nothing spans the avenue, so the palace stays in view from its far end.
    private void avenueLamps() {
        int verge=GensokyoOldCapitalDistrict.AVENUE_RADIUS+1, axis=GensokyoPalaceGardens.PALACE_AXIS_X;
        for (int z=7836;z<=8036;z++) {
            if (!free(axis-verge,z,axis-verge,z) || !free(axis+verge,z,axis+verge,z)) continue;
            for (int side:new int[]{-1,1}) {
                int x=axis+side*verge;
                paving(x,z,Blocks.CHISELED_TUFF_BRICKS);
                post(x,z,1,6,LACQUER);
                put(x,1,z,Blocks.POLISHED_BLACKSTONE_BRICKS);
                put(x,7,z,materials.tile);
                put(x,8,z,Blocks.POLISHED_BLACKSTONE_SLAB);
                beam(x-side,6,z,TIMBER,Direction.Axis.X);
                put(x-side,7,z,materials.tileSlab);
                pendant(x-side,6,z,1);
            }
            z+=13;
        }
    }

    // Stone lanterns light the lanes behind the avenue rows and the quarter's outer street.
    private void laneLamps() {
        for (int z=7836;z<=8040;z+=12) for (int x:new int[]{3890,3949,4013}) laneLamp(x,z);
        for (int z:new int[]{7892,7950,7971}) for (int x=3963;x<4000;x+=12) laneLamp(x,z);
        // The south end of the cross lane passes between two back gardens, with no shop front to light it.
        for (int z:new int[]{8014,8020,8026}) for (int x:new int[]{3856,3848,3857,3847})
            if (free(x,z,x,z)) {
                laneLamp(x,z);
                break;
            }
    }

    /** Firewood and casks are kept under a lean-to where the last house of a row shows its side wall to open ground. */
    private void leanTos(List<BoundingBox> lots) {
        for (var b:lots) {
            if (b.getZSpan()!=OldCapitalRows.DEPTH || b.getXSpan()>=OldCapitalRows.CORNER) continue;
            for (int side:new int[]{-1,1}) {
                int x=side<0 ? b.minX()-1 : b.maxX()+1, z=b.minZ()+5;
                if (free(Math.min(x,x+side),z,Math.max(x,x+side),z+6)) leanTo(x,z,side);
            }
        }
    }

    private void leanTo(int wall,int start,int side) {
        for (int i=0;i<=6;i++) for (int j=0;j<=1;j++) {
            int x=wall+j*side,z=start+i;
            paving(x,z,i%3==0 ? Blocks.POLISHED_TUFF : Blocks.TUFF_BRICKS);
            span(x,z,4,5,materials.tileSlab.defaultBlockState()
                    .trySetValue(HorizontalDirectionalBlock.FACING,side<0 ? Direction.EAST : Direction.WEST));
            if (j==1 && i%6==0) post(x,z,1,3,TIMBER);
        }
        for (int i=1;i<=3;i++) for (int y=1;y<=(i==3 ? 1 : 2);y++) beam(wall,y,start+i,Blocks.SPRUCE_LOG,Direction.Axis.X);
        put(wall,1,start+4,Blocks.BARREL);
        put(wall,2,start+4,materials.andon);
        put(wall,1,start+5,Blocks.BARREL);
    }

    // The two-block alley through the eastern rows stays open from the first street to the last.
    private void easternAlley() {
        for (int z=7838;z<=8023;z++) for (int x=3973;x<=3974;x++) {
            if (GensokyoOldCapitalDistrict.walkway(x,z)) continue;
            reserved.add(key(x,z));
            gardenPaths.add(key(x,z));
            if (!columns.containsKey(key(x,z))) paving(x,z,z%4==0 ? Blocks.POLISHED_TUFF : Blocks.TUFF_BRICKS);
        }
    }

    private void laneLamp(int x,int z) {
        if (!free(x,z,x,z)) return;
        paving(x,z,Blocks.TUFF_BRICKS);
        put(x,1,z,Blocks.CHISELED_TUFF);
        put(x,2,z,Blocks.LANTERN);
    }

    private boolean free(int x0,int z0,int x1,int z1) {
        for (int x=x0;x<=x1;x++) for (int z=z0;z<=z1;z++) {
            if (reserved.contains(key(x,z)) || columns.containsKey(key(x,z))) return false;
            if (GensokyoOldCapitalDistrict.walkway(x,z) && (x==x0 && z==z0 || x==x1 && z==z1)) return false;
        }
        return true;
    }

    private void garland(int cx,int cz,int radius,boolean acrossX) {
        int height=acrossX ? 7 : 8;
        int end=acrossX ? radius+1 : radius;
        for (int u=-radius;u<=end;u++) {
            int x=cx+(acrossX?u:0), z=cz+(acrossX?0:u);
            if (u==-radius || u==end) {
                paving(x,z,Blocks.CHISELED_TUFF_BRICKS);
                post(x,z,1,height,TIMBER);
                put(x,1,z,Blocks.POLISHED_BLACKSTONE_BRICKS);
                put(x,height-1,z,LACQUER);
                put(x,height+1,z,materials.tileSlab);
            } else {
                beam(x,height,z,LACQUER,acrossX?Direction.Axis.X:Direction.Axis.Z);
                if (acrossX) {
                    int fromEnd=Math.min(radius+u,end-u);
                    if (fromEnd==1 || fromEnd==3) pendant(x,height,z,fromEnd==1 ? 1 : 2);
                } else if (u%2==0) {
                    pendant(x,height,z,u==0 ? 3 : Math.abs(u)<=3 ? 2 : 1);
                } else if (Math.abs(u)==3) {
                    span(x,z,height-1,height,(cz==8000 ? materials.indigo : materials.red).defaultBlockState()
                            .setValue(HorizontalDirectionalBlock.FACING,Direction.WEST));
                }
            }
        }
    }

    private void bathCourt() {
        // The east approach and the path between the two pools stay level with the street.
        for (int x=3806;x<=3847;x++) for (int z=7950;z<=7974;z++) {
            int dz=Math.abs(z-7961);
            Block floor=dz<2 ? Blocks.SMOOTH_STONE : dz==2 ? Blocks.POLISHED_BASALT :
                    (x-3806)%8==0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS;
            paving(x,z,z==7974 ? Blocks.POLISHED_TUFF : floor);
        }
        pool(3818,7955,7,3);
        pool(3834,7968,8,3);
        tea(3813,7968,Blocks.CYAN_WOOL);
        tea(3838,7955,Blocks.RED_WOOL);
        for (int x:new int[]{3808,3829,3845}) for (int z:new int[]{7958,7964}) {
            put(x,1,z,Blocks.CHISELED_TUFF_BRICKS);
            put(x,2,z,materials.andon);
        }
    }

    private void pool(int cx,int cz,int rx,int rz) {
        for (int u=-rx;u<=rx;u++) for (int v=-rz;v<=rz;v++) {
            int x=cx+u,z=cz+v;
            int d=Math.min(Math.min(rx-Math.abs(u),rz-Math.abs(v)),rx+rz-2-Math.abs(u)-Math.abs(v));
            if (d<0) continue;
            put(x,-1,z,Math.abs(u)==rx-3 && v==0 ? Blocks.SEA_LANTERN : Blocks.DARK_PRISMARINE);
            put(x,0,z,d==0 ? Blocks.POLISHED_TUFF : Blocks.WATER);
            if (Math.abs(v)==rz && Math.abs(u)<=rx-3) put(x,1,z,Blocks.DARK_OAK_SLAB);
        }
        for (int side:new int[]{-1,1}) {
            int x=cx+side*rx;
            post(x,cz,1,2,Blocks.CHISELED_TUFF);
            put(x,3,cz,materials.lantern);
            put(x-side,1,cz,Blocks.POLISHED_TUFF_SLAB);
            // The stone lip separates the bath from a recessed, covered steam vent.
            put(x+side,0,cz,Blocks.CAMPFIRE);
            put(x+side,1,cz,Blocks.IRON_TRAPDOOR);
        }
    }

    private void sumoCourt(int cx,int cz) {
        // A packed-earth dohyo between the longhouses. All four aisles open at street grade.
        for (int u=-9;u<=9;u++) for (int v=-8;v<=8;v++) {
            int x=cx+u,z=cz+v,a=Math.abs(u),b=Math.abs(v);
            int r2=u*u+v*v;
            Block ground=r2>=21 && r2<=30 ? Blocks.SMOOTH_SANDSTONE :
                    a==1 && b<=1 ? Blocks.WHITE_TERRACOTTA : Math.max(a,b)<=5 ? Blocks.PACKED_MUD :
                            a==6 || b==6 ? Blocks.STRIPPED_OAK_WOOD : Blocks.SPRUCE_PLANKS;
            paving(x,z,ground);
            if (a==8 && b>=2 && b<=6 || b==8 && a>=2 && a<=6) {
                put(x,1,z,Blocks.DARK_OAK_PLANKS);
                put(x,2,z,materials.cushion);
            }
            if (a==6 && b==6) {
                post(x,z,1,9,TIMBER);
                put(x,1,z,Blocks.CHISELED_TUFF_BRICKS);
                put(x,8,z,LACQUER);
            }
            if (Math.max(a,b)==6) {
                beam(x,9,z,TIMBER,a==6 ? Direction.Axis.Z : Direction.Axis.X);
                if ((a==6?b:a)%3==0 && a!=b) pendant(x,9,z,2);
            }
            if (a==5 && b==5) {
                Block tassel=u<0 ? (v<0 ? Blocks.BLUE_WOOL : Blocks.RED_WOOL)
                        : (v<0 ? Blocks.BLACK_WOOL : Blocks.WHITE_WOOL);
                post(x,z,6,9,tassel);
                put(x,8,z,Blocks.YELLOW_WOOL);
            }
            if (a<=7 && b<=7) {
                int h=10+(7-Math.max(a,b))/2;
                put(x,h-1,z,Math.max(a,b)==7 ? Blocks.BLUE_WOOL :
                        Math.max(a,b)==6 ? TIMBER : Blocks.SPRUCE_PLANKS);
                put(x,h,z,Math.max(a,b)%2==1 ? Blocks.DARK_OAK_SLAB : Blocks.DARK_OAK_PLANKS);
                if (a==b) {
                    put(x,h,z,materials.tile);
                    if (a%2==0) put(x,h+1,z,materials.tileSlab);
                }
            }
        }
    }

    private void fairgrounds() {
        // North landing, east bank of the terrace and the open space behind the brewery stalls.
        court(3744,7829,3773,7854,3758);
        for (int x=3756;x<=3760;x++) for (int z:new int[]{7828,7855})
            paving(x,z,Math.abs(x-3758)==2 ? Blocks.TUFF_BRICKS : Blocks.POLISHED_ANDESITE);
        court(3765,7866,3774,7918,3767);
        court(3641,7940,3675,7969,3658);
        // The alley through the eastern rows opens onto a shared yard between their back gardens.
        court(3950,7955,4007,7968,3973);
        stall(3750,7835,1,Blocks.RED_WOOL);
        stall(3766,7835,1,Blocks.CYAN_WOOL);
        tea(3751,7847,Blocks.BLUE_WOOL);
        tea(3766,7847,Blocks.RED_WOOL);
        tea(3771,7873,Blocks.ORANGE_WOOL);
        tea(3771,7911,Blocks.RED_WOOL);
        stall(3648,7946,1,Blocks.BLUE_WOOL);
        stall(3668,7946,1,Blocks.ORANGE_WOOL);
        stall(3648,7963,-1,Blocks.RED_WOOL);
        stall(3668,7963,-1,Blocks.GREEN_WOOL);
        for (int x:new int[]{3648,3668}) table(x,7955);
        tea(3964,7961,Blocks.BLUE_WOOL);
        table(3982,7959);
        well(3981,7965);
        stall(3996,7964,-1,Blocks.ORANGE_WOOL);
    }

    private void well(int cx,int cz) {
        for (int u=-2;u<=2;u++) for (int v=-2;v<=2;v++) {
            int x=cx+u,z=cz+v,r=Math.max(Math.abs(u),Math.abs(v));
            if (r==2) {
                if (Math.abs(u)==2 && Math.abs(v)==2) continue;
                put(x,0,z,Blocks.POLISHED_TUFF);
                continue;
            }
            if (r==0) {
                post(x,z,-2,0,Blocks.WATER);
                put(x,4,z,Blocks.IRON_CHAIN);
            } else {
                post(x,z,-2,1,Blocks.TUFF_BRICKS);
                if (Math.abs(u)==1 && v==0) post(x,z,2,4,TIMBER);
            }
            put(x,5,z,v==0 ? materials.tile : materials.tileSlab);
        }
    }

    private void court(int x0,int z0,int x1,int z1,int axis) {
        for (int x=x0;x<=x1;x++) for (int z=z0;z<=z1;z++) {
            int d=Math.abs(x-axis);
            paving(x,z,d<2 ? Blocks.POLISHED_ANDESITE : d==2 ? Blocks.TUFF_BRICKS :
                    x==x0 || x==x1 || z==z0 || z==z1 ? Blocks.POLISHED_TUFF : Blocks.PACKED_MUD);
        }
    }

    private void sideStreets() {
        // West-facing food counters opposite the bath court, and sake stands along the bridge approach.
        for (int z:new int[]{7874,7906,7941,7979}) counter(3857,z,1,z<7924);
        for (int z:new int[]{7875,7910,7949,7982}) counter(3736,z,-1,z>7924);
        for (int z:new int[]{7882,7953,7983}) counter(3636,z,1,z==7953);
        for (int z:new int[]{7876,7899,7938,7983}) gardenSeat(3847,z,-1);
        for (int z:new int[]{7891,7961}) gardenSeat(3857,z,1);
        for (int z:new int[]{7877,7909}) gardenSeat(3744,z,1);
        for (int z:new int[]{7893,7965,8014}) gardenSeat(3736,z,-1);
        for (int z:new int[]{7870,7901,7940,7969,8014}) gardenSeat(3628,z,-1);

        // Flush pairs on the curb illuminate the spaces between successive lantern frames.
        int axis=GensokyoPalaceGardens.PALACE_AXIS_X;
        for (int z:GensokyoOldCapitalDistrict.STREETS) {
            for (int x=3558;x<GensokyoOldCapitalDistrict.EAST_STREET-4;x+=22) if (Math.abs(x-axis)>27) curbLights(x,z);
            // Both sides of the avenue mirror each other.
            for (int offset:new int[]{-22,-10,10,22}) curbLights(axis+offset,z);
        }
    }

    private void curbLights(int x,int street) {
        int side=GensokyoOldCapitalDistrict.halfWidth(street);
        for (int edge:new int[]{street-side,street+side}) {
            if (!columns.containsKey(key(x,edge)) && GensokyoOldCapitalDistrict.walkway(x,edge))
                put(x,0,edge,Blocks.OCHRE_FROGLIGHT);
        }
    }

    // Only blocks below the given height are in the way. Tree crowns may reach over a low seat.
    private boolean shoulder(int start,int cz,int side,int depth,int height) {
        for (int i=0;i<depth;i++) for (int dz=-3;dz<=3;dz++) {
            int x=start+i*side,z=cz+dz;
            long cell=key(x,z);
            if (reserved.contains(cell) || GensokyoOldCapitalDistrict.walkway(x,z)
                    || columns.getOrDefault(cell,List.of()).stream().anyMatch(s->s.bottom()<height)) return false;
        }
        return true;
    }

    private void counter(int start,int cz,int side,boolean sweets) {
        if (!shoulder(start,cz,side,4,8)) return;
        for (int i=0;i<4;i++) for (int dz=-3;dz<=3;dz++) {
            int x=start+i*side,z=cz+dz;
            paving(x,z,i==0 ? Blocks.POLISHED_TUFF : Blocks.SPRUCE_PLANKS);
            if (i==0 || i==3) {
                if (Math.abs(dz)==3) post(x,z,1,4,TIMBER);
                beam(x,5,z,TIMBER,Direction.Axis.Z);
                put(x,6,z,materials.tileSlab);
            } else {
                put(x,5,z,Blocks.DARK_OAK_PLANKS);
                put(x,6,z,materials.tile);
            }
            if (i==0 && Math.abs(dz)==2) pendant(x,5,z,2);
            if (i==0 && Math.abs(dz)<=1) {
                span(x,z,4,5,(sweets?materials.red:materials.indigo).defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING,side>0 ? Direction.WEST : Direction.EAST));
            }
            if (i==1 && Math.abs(dz)<=2) {
                put(x,1,z,Blocks.DARK_OAK_PLANKS);
                if (dz==0) put(x,2,z,sweets ? Blocks.CAKE : Blocks.FLOWER_POT);
                if (dz==-2) put(x,2,z,materials.andon);
                if (dz==2) put(x,2,z,sweets ? Blocks.POTTED_FERN : Blocks.POTTED_RED_MUSHROOM);
            }
            if (i==3 && Math.abs(dz)<3) {
                put(x,1,z,Blocks.BARREL);
                if (dz%2==0) put(x,2,z,sweets ? (dz==0?Blocks.PUMPKIN:Blocks.MELON) : Blocks.BARREL);
            }
        }
    }

    private void gardenSeat(int start,int cz,int side) {
        if (!shoulder(start,cz,side,3,4)) return;
        for (int dz=-3;dz<=3;dz++) {
            int z=cz+dz,x=start+side;
            paving(start,z,Blocks.POLISHED_TUFF);
            paving(x,z,Blocks.TUFF_BRICKS);
            paving(x+side,z,Blocks.MOSS_BLOCK);
            if (Math.abs(dz)==3) {
                post(x,z,1,2,Blocks.CHISELED_TUFF_BRICKS);
                put(x,3,z,materials.andon);
            } else put(x,1,z,Blocks.DARK_OAK_SLAB);
            put(x+side,1,z,dz%2==0 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA);
        }
    }

    private void stall(int cx,int cz,int front,Block cloth) {
        for (int u=-5;u<=5;u++) for (int v=-3;v<=3;v++) {
            int x=cx+u,z=cz+front*v;
            Block fabric=Math.abs(u)%4<2 ? cloth : Blocks.WHITE_WOOL;
            put(x,Math.abs(v)<=1?6:5,z,fabric);
            if (Math.abs(v)==1) beam(x,5,z,TIMBER,Direction.Axis.X);
            if (Math.abs(v)==2 && Math.abs(u)==4) post(x,z,1,4,TIMBER);
            if (v==3 && u%3==0) pendant(x,5,z,1);
            if (v==1 && Math.abs(u)<4) {
                put(x,1,z,Blocks.SPRUCE_PLANKS);
                if (u==0) put(x,2,z,materials.tea);
                if (Math.abs(u)==3) put(x,2,z,u>0?materials.andon:Blocks.POTTED_FERN);
            }
            if (v==-2 && Math.abs(u)<=3) {
                put(x,1,z,Blocks.BARREL);
                if (u%3==0) put(x,2,z,cloth==Blocks.ORANGE_WOOL ? Blocks.PUMPKIN : Blocks.BARREL);
            }
            if (Math.abs(u)<=4 && Math.abs(v)<=2) put(x,0,z,Blocks.SPRUCE_PLANKS);
        }
    }

    private void table(int cx,int cz) {
        for (int u=-2;u<=2;u++) {
            put(cx+u,1,cz,Blocks.DARK_OAK_PLANKS);
            if (u==0) put(cx,2,cz,materials.tea);
            if (Math.abs(u)==2) put(cx+u,2,cz,materials.andon);
            if (Math.abs(u)==1) for (int side:new int[]{-1,1}) put(cx+u,1,cz+side,materials.cushion);
        }
    }

    private void tea(int cx,int cz,Block cloth) { tea(cx,cz,cloth,Blocks.WHITE_WOOL); }

    private void tea(int cx,int cz,Block cloth,Block rib) {
        table(cx,cz+1);
        post(cx,cz-1,1,5,TIMBER);
        for (int u=-3;u<=3;u++) for (int v=-3;v<=3;v++) {
            int d=Math.max(Math.abs(u),Math.abs(v));
            if (Math.abs(u)+Math.abs(v)>4) continue;
            Block stripe=(u==0 || v==0) ? rib : cloth;
            put(cx+u,d<=1?6:5,cz-1+v,stripe);
            if (d==1) put(cx+u,5,cz-1+v,cloth);
            if (d==3 && u!=0) pendant(cx+u,5,cz-1+v,1);
        }
        put(cx,7,cz-1,Blocks.DARK_OAK_SLAB);
    }

    private void gardens(List<BoundingBox> lots) {
        for (int[] p:new int[][]{{3747,7841},{3770,7840},{3761,7830},{3771,7885},{3770,7899},
                {3644,7953},{3673,7957},{3808,7953},{3824,7969},{3831,7953},{3845,7970}}) {
            plant(p[0],p[1],true);
        }
        for (int[] p:new int[][]{{3953,7964},{3969,7959},{3988,7958}}) plantNear(p[0],p[1]);
        // Choose the rear of each actual rotated lot. Only the full-size shop rows face north/south.
        for (var b:lots) {
            boolean north=b.minZ()==7866 || b.minZ()==7930 || b.minZ()==7940 || b.minZ()==8007;
            if (b.getZSpan()==OldCapitalRows.DEPTH && b.getXSpan()<OldCapitalRows.DEPTH) {
                // Between two rear doors there is room for one crown on the shared boundary.
                if (Math.floorMod(b.minX()*7+b.minZ(),3)!=0) plant(b.maxX()+1,north ? b.maxZ()+5 : b.minZ()-5,false);
                continue;
            }
            if (b.getXSpan()<19) continue;
            int z=north ? b.maxZ()+5 : b.minZ()-5;
            for (int offset:new int[]{4,7,10,14}) {
                int x=north ? b.minX()+offset : b.maxX()-offset;
                if (plant(x,z,false)) break;
            }
        }
        for (int[] p:new int[][]{{3728,7834},{3728,7848},{3731,7876},{3728,7890},{3732,7907},
                {3729,7975},{3727,7990},{3730,8014},{3733,8032},{3844,7873},{3842,7889},
                {3826,7899},{3825,7915},{3845,7916},{3783,7959},{3796,7956},{3707,7965},
                {3545,7955},{3564,7964},{3584,7956},{3607,7965},{3622,7955},{3863,7957},
                {3881,7962},
                {3950,8035},{3966,8037},{3985,8034},{4001,8036},{3890,8033},{3622,8037},{3599,8036},{3577,8037},{3709,8036}}) {
            plant(p[0],p[1],false);
        }
    }

    // Each spot grows its own branches. Where they do not fit, the tree moves a step or two along the court.
    private void plantNear(int x,int z) {
        for (int step:new int[]{0,1,-1,2,-2}) if (plant(x,z+step,true)) return;
    }

    private boolean plant(int x,int z,boolean inCourt) {
        if (z<7829 || z>(x>3896 ? 8053 : 8039) || x>GensokyoOldCapitalDistrict.EAST_STREET-5 || GensokyoOldCapitalLandscape.riverMargin(x,z)<14) return false;
        for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) {
            long cell=key(x+dx,z+dz);
            if (reserved.contains(cell) || GensokyoOldCapitalDistrict.walkway(x+dx,z+dz)) return false;
            var yard=yards.get(cell);
            if (yard!=null && (!yard.stack().isEmpty() || yard.paving()==Blocks.COBBLESTONE)) return false;
            if (columns.containsKey(cell) && !inCourt) return false;
        }
        int kind=Math.floorMod(x*31+z*7,6);
        var tree=new GensokyoOldCapitalLandscape.Planting(x,z,0,
                kind==0 ? GensokyoTreeProfile.YOUNG_ITAYA_MAPLE : GensokyoTreeProfile.YOUNG_IROHA_MAPLE,
                kind==0 ? materials.goldLog : kind==1 ? Blocks.DARK_OAK_LOG : materials.redLog,
                kind==0 ? materials.goldLeaves : kind==1 ? Blocks.AZALEA_LEAVES : materials.redLeaves);
        var crown=GensokyoOldCapitalLandscape.trees(List.of(tree),(root,p)->{
            long cell=key(root.x()+p.x(),root.z()+p.z());
            // Branches may arch over the path to a back door, above head height.
            boolean arch=p.y()>=3 && gardenPaths.contains(cell);
            if (reserved.contains(cell) && !arch || GensokyoOldCapitalDistrict.walkway(root.x()+p.x(),root.z()+p.z())) return false;
            var existing=columns.get(cell);
            return existing==null || existing.stream().noneMatch(s->!s.state().isAir() && s.top()>1);
        });
        if (!crown.containsKey(key(x,z))) return false;
        for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) {
            paving(x+dx,z+dz,Blocks.MOSS_BLOCK);
            if (dx==dz && dx!=0) put(x+dx,1,z+dz,dx>0 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA);
            if (dx==-1 && dz==1) put(x+dx,1,z+dz,materials.andon);
        }
        crown.forEach((cell,spans)->columns.computeIfAbsent(cell,ignored->new ArrayList<>()).addAll(spans));
        return true;
    }
}

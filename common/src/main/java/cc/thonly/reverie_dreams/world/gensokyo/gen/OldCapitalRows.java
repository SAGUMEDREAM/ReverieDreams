package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.ToIntFunction;

/**
 * Terraced town houses. Narrow fronts share party walls and stand on the street line,
 * lining the palace avenue, the eastern quarter, and the plainer lots and open corners of the older streets.
 */
final class OldCapitalRows {
    /** Every town house has the same depth, so both sides of a street keep one eave line. */
    static final int DEPTH=17;
    static final int CORNER=11;
    private static final Map<Integer,List<String>> FRONTS=Map.of(
            7,List.of("lattice","izakaya","dwelling"),
            9,List.of("tavern","merchant","sweets"),
            CORNER,List.of("ryotei","corner_store"));
    // Positive numbers are house widths; negative numbers leave an alley.
    private static final Map<Integer,int[]> SPLIT=Map.of(
            19,new int[]{9,-1,9}, 23,new int[]{7,9,7}, 27,new int[]{9,9,9});
    private static final Set<String> SPLIT_LOTS=Set.of("1","2","3","4","5","7","10","11","16","19","20","21","22","23",
            "28","29","31","49","50","54");
    private static final Set<String> AVENUE_LOTS=Set.of("46","48","52","55","63");
    // Three-storey corner houses mark each crossing of the avenue.
    private record Block(int start,int... fronts) {}
    private static final List<Block> AVENUE=List.of(
            new Block(7836, 7,-1,CORNER),
            new Block(7866, CORNER,7,9,-1,7,7,CORNER),
            new Block(7930, CORNER,9,7,9,-1,7,9,CORNER),
            new Block(8007, CORNER,7,-1,7,7));
    private static final int EAST_ROW=3948;
    private static final int[] EAST={9,7,9,-2,7,7,7,CORNER};
    // Open ground beside a cross lane of the older streets, from its first free block towards the next lot.
    private record Plot(int street,int side,int edge,int step) {}
    private static final List<Plot> PLOTS=List.of(
            new Plot(7860,-1,3637,1), new Plot(7860,1,3640,1), new Plot(7924,-1,3637,1),
            new Plot(8000,-1,3640,1), new Plot(8000,1,3637,1), new Plot(8000,1,3625,-1),
            new Plot(7860,-1,3735,-1), new Plot(7860,1,3732,-1), new Plot(7924,-1,3732,-1),
            new Plot(8000,-1,3732,-1), new Plot(8000,1,3733,-1), new Plot(8000,1,3848,-1));

    private OldCapitalRows() {}

    /** Replaces the lots listed above and appends the new streets. The other lots are returned unchanged. */
    static List<Anchor> build(List<Anchor> plan,SplittableRandom random,ToIntFunction<Anchor> width) {
        var result=new ArrayList<Anchor>();
        for (var lot:plan) {
            String number=number(lot);
            if (AVENUE_LOTS.contains(number)) continue;
            if (!SPLIT_LOTS.contains(number)) {
                result.add(lot);
                continue;
            }
            var rotation=Rotation.valueOf(lot.rotation());
            int w=width.applyAsInt(lot);
            row(result,lot.id().withSuffix("_"),rotation,west(lot,w),lot.pos().getZ(),lot.pos().getY(),SPLIT.get(w),
                    random,List.of(),List.of());
        }
        var model=plan.stream().filter(a->!number(a).isEmpty()).findFirst().orElseThrow();
        var ids=Identifier.fromNamespaceAndPath(model.id().getNamespace(),"old_capital_house_");
        int grade=model.pos().getY(), axis=GensokyoPalaceGardens.PALACE_AXIS_X;
        for (var block:AVENUE) {
            // Facing corners match, and the two ends of one block differ.
            var corners=corners(random);
            var west=row(result,ids.withSuffix("avenue_w"+block.start+"_"),Rotation.CLOCKWISE_90,
                    block.start,axis-7,grade,block.fronts,random,corners,List.of());
            row(result,ids.withSuffix("avenue_e"+block.start+"_"),Rotation.COUNTERCLOCKWISE_90,
                    block.start,axis+7,grade,block.fronts,random,corners,west);
        }
        for (int street:GensokyoOldCapitalDistrict.STREETS) {
            var corners=corners(random);
            var north=row(result,ids.withSuffix("east_n"+street+"_"),Rotation.CLOCKWISE_180,
                    EAST_ROW,line(street,-1),grade,EAST,random,corners,List.of());
            row(result,ids.withSuffix("east_s"+street+"_"),Rotation.NONE,
                    EAST_ROW,line(street,1),grade,EAST,random,corners,north);
        }
        // The two corner houses take turns, so one crossing never shows the same front twice in a row.
        var corners=corners(random);
        for (var plot:PLOTS) {
            infill(result,ids,plot,grade,random,corners,width);
            corners.add(corners.removeFirst());
        }
        return result;
    }

    private static int line(int street,int side) {
        return street+side*(GensokyoOldCapitalDistrict.halfWidth(street)+2);
    }

    private static int west(Anchor lot,int width) {
        return lot.rotation().equals(Rotation.NONE.name()) ? lot.pos().getX() : lot.pos().getX()-width+1;
    }

    private static List<String> corners(SplittableRandom random) {
        var corners=new ArrayList<>(FRONTS.get(CORNER));
        if (random.nextBoolean()) corners.add(corners.removeFirst());
        return corners;
    }

    /** The seeded lots leave a different gap each time, so the widest front that fits stands against the next lot. */
    private static void infill(List<Anchor> result,Identifier ids,Plot plot,int y,SplittableRandom random,
                               List<String> corners,ToIntFunction<Anchor> width) {
        var facing=plot.side<0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
        int line=line(plot.street,plot.side), gap=Integer.MAX_VALUE;
        String neighbour="";
        for (var lot:result) {
            if (number(lot).isEmpty() || lot.pos().getZ()!=line || !lot.rotation().equals(facing.name())) continue;
            int w=width.applyAsInt(lot), west=west(lot,w);
            int free=plot.step>0 ? west-plot.edge : plot.edge-west-w+1;
            if (free<0 || free>=gap) continue;
            gap=free;
            neighbour=lot.template().getPath().substring(lot.template().getPath().lastIndexOf('_')+1);
        }
        for (int w:new int[]{CORNER,9,7}) {
            if (w>=gap) continue;
            int start=plot.step>0 ? plot.edge+gap-1-w : plot.edge-gap+2;
            row(result,ids.withSuffix("corner_"+(plot.side<0?"n":"s")+plot.street+"_"+plot.edge+"_"),facing,start,line,y,
                    new int[]{w},random,corners,List.of(neighbour));
            return;
        }
    }

    /** Blocks kept open behind the back door. Town houses only have a short garden there. */
    static int rearPath(BlockPos size) { return size.getX()<=CORNER ? 4 : 8; }

    static boolean terraced(Anchor lot) {
        return lot.template().getPath().contains("/town_house_");
    }

    /** The older streets have no lit lanes behind them, so the first house of each row keeps a lantern in its yard. */
    static boolean yardLantern(Anchor lot) {
        String path=lot.id().getPath();
        return terraced(lot) && path.endsWith("_1") && !path.contains("_avenue_") && !path.contains("_east_");
    }

    static boolean replaces(Anchor lot) {
        return SPLIT_LOTS.contains(number(lot)) || AVENUE_LOTS.contains(number(lot));
    }

    private static String number(Anchor lot) {
        String path=lot.id().getPath();
        return path.startsWith("old_capital_house_") ? path.substring("old_capital_house_".length()) : "";
    }

    /**
     * {@code start} runs along the street and {@code line} is the eave line facing it.
     * Returns the kinds built, which the next row passes as {@code opposite} so that facing houses differ.
     */
    private static List<String> row(List<Anchor> result,Identifier prefix,Rotation facing,int start,int line,int y,
                                    int[] fronts,SplittableRandom random,List<String> corners,List<String> opposite) {
        var previous=new HashMap<Integer,String>();
        var kinds=new ArrayList<String>();
        int at=start, corner=0;
        for (int w:fronts) {
            if (w<0) {
                at-=w;
                continue;
            }
            String kind;
            if (w==CORNER) kind=corners.get(corner++);
            else {
                var choices=new ArrayList<>(FRONTS.get(w));
                choices.remove(previous.get(w));
                if (kinds.size()<opposite.size()) choices.remove(opposite.get(kinds.size()));
                kind=choices.get(random.nextInt(choices.size()));
                previous.put(w,kind);
            }
            int end=at+w-1;
            var pos=switch (facing) {
                case NONE -> new BlockPos(at,y,line);
                case CLOCKWISE_180 -> new BlockPos(end,y,line);
                case CLOCKWISE_90 -> new BlockPos(line,y,at);
                case COUNTERCLOCKWISE_90 -> new BlockPos(line,y,end);
            };
            kinds.add(kind);
            result.add(new Anchor(prefix.withSuffix(Integer.toString(kinds.size())),"template",
                    prefix.withPath("gensokyo/former_capital/town_house_"+kind),null,pos,facing.name(),"NONE",1,1));
            at=end+1;
        }
        return kinds;
    }
}

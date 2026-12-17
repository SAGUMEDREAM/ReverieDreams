package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.*;
import java.util.function.Function;

/** Resolve once per generator. The shared map and all non-capital anchors stay immutable. */
final class OldCapitalSettlement {
    private OldCapitalSettlement() {}

    // Each block fronts two fixed streets. The single wide bay and the pair of narrower
    // bays can trade sides. Opposing rows always leave the same five-block through lane.
    record Quarter(int west, int east, int north, int south) {
        int axis(boolean westBay) { return westBay ? west+29 : east-29; }
        boolean contains(Anchor a) {
            var p=a.pos();
            return p.getX()>=west && p.getX()<=east && (p.getZ()==north+6 || p.getZ()==south-(south==8000 ? 7 : 6));
        }
    }
    static final List<Quarter> QUARTERS=List.of(
            new Quarter(3545,3625,7860,7924), new Quarter(3644,3726,7860,7924),
            new Quarter(3545,3625,7924,8000));

    static GensokyoMapData resolve(GensokyoMapData map,long seed) {
        if (!GensokyoOldHellTerrain.enabled(map)) return map;
        var anchors=layout(map.anchors(),seed,id->BuiltInRegistryProviders.GENSOKYO_STRUCTURE_METADATA.get(id)
                .orElseThrow(()->new IllegalStateException("Missing Old Capital template "+id)).value().size());
        if (anchors==map.anchors()) return map;
        return new GensokyoMapData(map.formatVersion(),map.mapVersion(),map.id(),map.width(),map.depth(),
                map.originX(),map.originZ(),map.minY(),map.worldHeight(),map.seaLevel(),map.dirtDepth(),
                map.biomeTransition(),map.spawn(),map.biomePalette(),map.surfacePalette(),map.heights(),
                map.biomes(),map.surfaces(),anchors,map.underground(),map.roads());
    }

    static List<Anchor> layout(List<Anchor> source,long seed,Function<Identifier,BlockPos> size) {
        var result=new ArrayList<>(source);
        var lots=new ArrayList<Integer>();
        var groups=new TreeMap<String,List<Integer>>();
        for (int i=0;i<source.size();i++) {
            var a=source.get(i);
            if (!a.id().getPath().startsWith("old_capital_house_") || a.template()==null || a.scale()!=1) continue;
            lots.add(i);
            var s=size.apply(a.template());
            // Keep the spring courts and the two specialist bath-lane counters in their own districts.
            if (!a.template().getPath().contains("/former_capital/"))
                groups.computeIfAbsent(s.getX()+"x"+s.getZ(),ignored->new ArrayList<>()).add(i);
        }
        if (lots.isEmpty()) return source;
        var random=new SplittableRandom(seed ^ 0x544831315f4f4e49L);
        for (var group:groups.values()) {
            var choices=new ArrayList<>(group);
            Collections.shuffle(choices,random);
            for (int j=0;j<group.size();j++) {
                int i=group.get(j);
                var a=result.get(i);
                var template=source.get(choices.get(j)).template();
                result.set(i,withTemplate(a,template));
            }
        }
        for (var q:QUARTERS) {
            boolean westBay=random.nextBoolean();
            int axis=q.axis(westBay);
            for (boolean north:List.of(true,false)) {
                var row=new ArrayList<Integer>();
                for (int i:lots) {
                    var a=result.get(i);
                    if (q.contains(a) && (a.pos().getZ()==q.north+6)==north) row.add(i);
                }
                if (row.size()!=3) continue;
                Collections.shuffle(row,random);
                // Long lodging wings need the wider, single bay.
                row.sort(Comparator.comparingInt(i->size.apply(result.get(i).template()).getX()>23 ? 0 : 1));
                int left=axis-3, right=axis+3;
                for (int j=0;j<row.size();j++) {
                    int i=row.get(j);
                    var a=result.get(i);
                    int width=size.apply(a.template()).getX();
                    boolean west=(j==0)==westBay;
                    int start=west ? left-width+1 : right;
                    if (start<q.west || start+width-1>q.east)
                        throw new IllegalStateException("Old Capital lot overflow "+a.id()+" in "+q);
                    if (west) left=start-3; else right=start+width+2;
                    int origin=north ? start : start+width-1;
                    var pos=new BlockPos(origin,a.pos().getY(),a.pos().getZ());
                    result.set(i,new Anchor(a.id(),a.type(),a.template(),a.structure(),pos,a.rotation(),a.mirror(),a.integrity(),a.scale()));
                }
            }
        }
        for (var group:groups.values()) separateShopfronts(result,group);
        // The east eave of the south-facing corner shop needs a three-block
        // shoulder beside the seven-block palace avenue.
        for (int i:lots) {
            var a=result.get(i);
            if (!a.id().getPath().equals("old_capital_house_46") || a.pos().getZ()!=7854
                    || !a.rotation().equals("CLOCKWISE_180")) continue;
            int eave=GensokyoPalaceGardens.PALACE_AXIS_X-7;
            if (a.pos().getX()>eave) {
                var pos=new BlockPos(eave,a.pos().getY(),a.pos().getZ());
                result.set(i,new Anchor(a.id(),a.type(),a.template(),a.structure(),pos,a.rotation(),a.mirror(),a.integrity(),a.scale()));
            }
        }
        return List.copyOf(result);
    }

    // Only exchange equally sized footprints. Each swap removes a repeated frontage
    // without introducing a new pair, so the seeded order is retained elsewhere.
    private static void separateShopfronts(List<Anchor> plan,List<Integer> group) {
        for (int i:group) {
            var a=plan.get(i);
            if (!repeated(plan,group,i,a.template())) continue;
            for (int j:group) {
                var b=plan.get(j);
                if (a.template().equals(b.template()) || repeated(plan,group,i,b.template())
                        || repeated(plan,group,j,a.template())) continue;
                plan.set(i,withTemplate(a,b.template()));
                plan.set(j,withTemplate(b,a.template()));
                break;
            }
        }
    }

    private static boolean repeated(List<Anchor> plan,List<Integer> group,int index,Identifier template) {
        var origin=plan.get(index).pos();
        for (int j:group) {
            var b=plan.get(j);
            if (j!=index && b.pos().getZ()==origin.getZ() && Math.abs(b.pos().getX()-origin.getX())<=42
                    && template.equals(b.template())) return true;
        }
        return false;
    }

    private static Anchor withTemplate(Anchor a,Identifier template) {
        return new Anchor(a.id(),a.type(),template,a.structure(),a.pos(),a.rotation(),a.mirror(),a.integrity(),a.scale());
    }

    // Read the actual rotated envelopes, including eaves, before reserving the alley.
    static Set<Long> lanes(List<BoundingBox> boxes) {
        var cells=new HashSet<Long>();
        for (var q:QUARTERS) for (boolean west:List.of(true,false)) {
            int x=q.axis(west);
            if (boxes.stream().anyMatch(b->b.maxX()>=x-2 && b.minX()<=x+2
                    && b.maxZ()>q.north && b.minZ()<q.south)) continue;
            for (int z=q.north+5;z<=q.south-5;z++)
                for (int i=-2;i<=2;i++) cells.add(BlockPos.asLong(x+i,0,z));
        }
        return Set.copyOf(cells);
    }
}

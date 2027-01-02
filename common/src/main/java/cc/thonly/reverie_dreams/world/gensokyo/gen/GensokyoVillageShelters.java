package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Roofed work bays in leftover strips. The street-facing aisle is part of the reservation. */
final class GensokyoVillageShelters {
    // Leave a share of the budget for shallow bays, even on seeds with plenty of large lots.
    private record Size(int width, int depth, int cumulativeLimit) {}
    private static final List<Size> SIZES = List.of(
            new Size(5,4,24), new Size(4,3,28), new Size(3,3,32), new Size(3,2,36));
    // Long frontages go first. Smaller wings use the remaining shallow lots.
    private static final List<Size> STREET_HOUSES = List.of(
            new Size(13,7,12), new Size(11,6,20), new Size(9,5,32),
            new Size(8,6,42), new Size(7,6,52), new Size(7,5,62),
            new Size(6,5,68), new Size(5,5,74), new Size(5,4,78), new Size(4,4,82));
    private record Front(BlockPos entry, Direction facing, int steps, long order) {}

    private enum Use {
        WEAVING(Blocks.LOOM, Blocks.BLUE_WOOL, Blocks.WHITE_WOOL),
        KITCHEN(Blocks.SMOKER, Blocks.HAY_BLOCK, Blocks.PUMPKIN),
        MAPS(Blocks.CARTOGRAPHY_TABLE, Blocks.BOOKSHELF, Blocks.CHISELED_BOOKSHELF),
        REPAIR(Blocks.SMITHING_TABLE, Blocks.STRIPPED_SPRUCE_LOG, Blocks.CRAFTING_TABLE),
        BOOKS(Blocks.LECTERN, Blocks.BOOKSHELF, Blocks.BOOKSHELF),
        STORAGE(Blocks.BARREL, Blocks.COMPOSTER, Blocks.MELON);

        final Block station, left, right;
        Use(Block station, Block left, Block right) {
            this.station = station;
            this.left = left;
            this.right = right;
        }
    }

    static List<GensokyoVillageDecorations.Group> plan(ServerLevel level, GensokyoMapData map, Polygon2D village,
            List<GensokyoMapData.Anchor> houses, Map<Identifier, BoundingBox> bounds, Set<Long> blocked,
            Set<Long> reserved, long seed) {
        var lots = houses.stream().filter(h -> bounds.containsKey(h.id())).toList();
        if (lots.isEmpty()) return List.of();
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (var lot : lots) {
            var b = bounds.get(lot.id());
            minX = Math.min(minX,b.minX()-12);
            maxX = Math.max(maxX,b.maxX()+12);
            minZ = Math.min(minZ,b.minZ()-12);
            maxZ = Math.max(maxZ,b.maxZ()+12);
            // Keep clear of the whole roof and its drip line, even above empty grass.
            for (int x=b.minX()-1; x<=b.maxX()+1; x++)
                for (int z=b.minZ()-1; z<=b.maxZ()+1; z++) blocked.add(column(x,z));
        }
        int y = GensokyoVillageHeight.ground(map)+1;
        var fronts = new ArrayList<Front>();
        for (int x=minX; x<=maxX; x++) for (int z=minZ; z<=maxZ; z++) {
            if (!GensokyoVillageRoads.ordinaryRoad(map,village,x,z) || blocked.contains(column(x,z))) continue;
            for (var facing : Direction.Plane.HORIZONTAL) {
                int dx = facing.getStepX(), dz = facing.getStepZ();
                for (int step=1; step<=5; step++) {
                    int xx=x-step*dx, zz=z-step*dz;
                    if (!free(map,village,blocked,xx,zz,y)) break;
                    var entry = new BlockPos(xx,y,zz);
                    long order = RandomSupport.mixStafford13(seed ^ Mth.getSeed(GensokyoVillageHeight.seedPosition(map,entry)) ^ facing.ordinal());
                    fronts.add(new Front(entry,facing,step,order));
                }
            }
        }
        fronts.sort(Comparator.comparingLong(Front::order));
        var result = new ArrayList<GensokyoVillageDecorations.Group>();
        var uses = Use.values();
        int first = Math.floorMod(seed,uses.length);
        for (var size : SIZES) {
            for (var front : fronts) {
                if (result.size() >= size.cumulativeLimit) break;
                var origin = fit(map,village,blocked,front,size);
                if (origin == null || result.stream().anyMatch(g -> g.origin().distSqr(origin) < 24*24)) continue;
                var owner = lots.stream().min(Comparator.comparingDouble(a ->
                        bounds.get(a.id()).getCenter().distSqr(front.entry))).orElseThrow();
                var group = build(owner.id(),origin,front.facing,size,uses[(first+result.size())%uses.length]);
                result.add(group);
                GensokyoVillageFrontages.reserve(blocked,group);
                for (int step=1; step<front.steps; step++) {
                    var p = front.entry.relative(front.facing,step);
                    blocked.add(column(p.getX(),p.getZ()));
                    reserved.add(column(p.getX(),p.getZ()));
                }
            }
        }
        // Existing yards and open stalls keep first choice, including their street approaches.
        // Closed houses need their full roof silhouette, just like the main jigsaw lots.
        // Keep this extra canopy projection local: low open stalls and later yard uses
        // retain their existing reservations, while fixed trees and landmarks stay intact.
        var houseBlocked = new HashSet<>(blocked);
        houseBlocked.addAll(GensokyoVillageJigsaw.fixedColumns(level, map.anchors(), map));
        var plaza = bounds.get(Identifier.parse("reverie_dreams:human_village_dragon_statue"));
        var housesAdded = new ArrayList<GensokyoVillageDecorations.Group>();
        fronts.sort(Comparator.comparingInt(Front::steps).thenComparingLong(Front::order));
        for (var size : STREET_HOUSES) {
            int[] doors = GensokyoVillageMachiya.doors(size.width);
            for (var front : fronts) {
                if (housesAdded.size() >= size.cumulativeLimit) break;
                if (plaza != null && front.entry.distSqr(plaza.getCenter().atY(y)) < 55*55) continue;
                var origin = fit(map,village,houseBlocked,front,size);
                if (origin == null) continue;
                if (GensokyoVillageRenewal.breathingSpace(origin, seed)) continue;
                var side = front.facing.getClockWise();
                var approaches = new ArrayList<Long>();
                for (int door : doors) {
                    var start = front.entry.relative(side,door-size.width/2);
                    for (int step=1; step<=front.steps; step++) {
                        var p = start.relative(front.facing,step);
                        int x=p.getX(), z=p.getZ();
                        if (houseBlocked.contains(column(x,z))) break;
                        if (step==front.steps) {
                            if (GensokyoVillageRoads.ordinaryRoad(map,village,x,z)) approaches.add(column(x,z));
                        } else {
                            if (!free(map,village,houseBlocked,x,z,y)) break;
                            approaches.add(column(x,z));
                        }
                    }
                }
                if (approaches.size()!=doors.length*front.steps) continue;
                var owner = lots.stream().min(Comparator.comparingDouble(a ->
                        bounds.get(a.id()).getCenter().distSqr(front.entry))).orElseThrow();
                String form = GensokyoVillageRenewal.form(origin, housesAdded, seed);
                var group = GensokyoVillageMachiya.build(level,owner.id(),origin,front.facing,size.width,size.depth,front.order,form);
                housesAdded.add(group);
                GensokyoVillageFrontages.reserve(houseBlocked,group);
                houseBlocked.addAll(approaches);
                GensokyoVillageFrontages.reserve(blocked,group);
                blocked.addAll(approaches);
                reserved.addAll(approaches);
            }
        }
        result.addAll(housesAdded);
        return result;
    }

    private static long column(int x,int z) { return BlockPos.asLong(x,0,z); }

    private static boolean free(GensokyoMapData map, Polygon2D village, Set<Long> blocked, int x, int z, int y) {
        return !blocked.contains(column(x,z)) && village.contains(x,z) && map.heightAt(x,z)==y-1
                && map.surfaceStateAt(x,z).is(Blocks.GRASS_BLOCK)
                && map.roads().pavementY(x,z)==GensokyoMapData.NO_SURFACE;
    }

    private static BlockPos fit(GensokyoMapData map, Polygon2D village, Set<Long> blocked, Front front, Size size) {
        var side = front.facing.getClockWise();
        var first = front.entry.relative(side,-size.width/2);
        var last = first.relative(side,size.width-1).relative(front.facing,1-size.depth);
        int x0=Math.min(first.getX(),last.getX()), x1=Math.max(first.getX(),last.getX());
        int z0=Math.min(first.getZ(),last.getZ()), z1=Math.max(first.getZ(),last.getZ());
        if ((x0>>4)!=(x1>>4) || (z0>>4)!=(z1>>4)) return null;
        for (int x=x0; x<=x1; x++) for (int z=z0; z<=z1; z++)
            if (!free(map,village,blocked,x,z,front.entry.getY())) return null;
        for (int step=1; step<=front.steps; step++) {
            var p = front.entry.relative(front.facing,step);
            if (blocked.contains(column(p.getX(),p.getZ()))) return null;
        }
        return new BlockPos(x0,front.entry.getY(),z0);
    }

    private static GensokyoVillageDecorations.Group build(Identifier owner, BlockPos origin,
            Direction facing, Size size, Use use) {
        int width=size.width, depth=size.depth, back=depth-1, middle=width/2;
        var blocks = new LinkedHashMap<BlockPos,BlockState>();
        boolean tile = use==Use.KITCHEN || use==Use.REPAIR || use==Use.BOOKS;
        var eave = tile ? Blocks.DEEPSLATE_TILE_STAIRS : Blocks.DARK_OAK_STAIRS;
        var ridge = tile ? Blocks.DEEPSLATE_TILE_SLAB : Blocks.DARK_OAK_SLAB;
        for (int x=0; x<width; x++) for (int z=0; z<depth; z++) {
            blocks.put(origin.offset(x,-1,z),(z==0 ? Blocks.ANDESITE : Blocks.SPRUCE_PLANKS).defaultBlockState());
            var roof = z==0 ? eave.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH)
                    : depth>2 && z==back ? eave.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH)
                    : (tile ? Blocks.DEEPSLATE_TILES : Blocks.DARK_OAK_PLANKS).defaultBlockState();
            blocks.put(origin.offset(x,3,z),roof);
            // Low, uncrested roofs keep map stalls and narrow bays below overhanging foliage.
            if (width==5 && use!=Use.MAPS && z==1)
                blocks.put(origin.offset(x,4,z),ridge.defaultBlockState());
        }
        for (int x : new int[]{0,width-1}) {
            for (int y=0; y<3; y++) {
                blocks.put(origin.offset(x,y,0),Blocks.SPRUCE_FENCE.defaultBlockState());
                blocks.put(origin.offset(x,y,back),Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
            }
        }
        for (int x=1; x<width-1; x++) {
            blocks.put(origin.offset(x,2,back),Blocks.DARK_OAK_PLANKS.defaultBlockState());
            if (x!=middle) blocks.put(origin.offset(x,0,back),(x<middle ? use.left : use.right).defaultBlockState());
        }
        var station = use.station.defaultBlockState();
        if (station.hasProperty(BlockStateProperties.FACING)) station=station.setValue(BlockStateProperties.FACING,Direction.NORTH);
        if (station.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) station=station.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
        blocks.put(origin.offset(middle,0,back),station);
        // A short shop curtain leaves the central opening and both walking blocks clear.
        if (width>3) {
            var cloth = switch (use) {
                case WEAVING -> Blocks.BLUE_WOOL;
                case KITCHEN -> Blocks.RED_WOOL;
                case MAPS -> Blocks.CYAN_WOOL;
                case BOOKS -> Blocks.WHITE_WOOL;
                case REPAIR -> Blocks.DARK_OAK_PLANKS;
                case STORAGE -> Blocks.YELLOW_TERRACOTTA;
            };
            for (int x=1; x<width-1; x++)
                if (x!=middle) blocks.put(origin.offset(x,2,0),cloth.defaultBlockState());
        }
        if (depth>2) {
            blocks.put(origin.offset(0,0,1),use.left.defaultBlockState());
            blocks.put(origin.offset(width-1,0,1),use.right.defaultBlockState());
        }
        var props = blocks.entrySet().stream().map(e -> new GensokyoVillageDecorations.Prop(e.getKey(),e.getValue())).toList();
        return GensokyoVillageDecorations.orient(owner,"shelter_"+use.name().toLowerCase(Locale.ROOT),
                origin,props,width,depth,facing,false);
    }

    private GensokyoVillageShelters() {}
}

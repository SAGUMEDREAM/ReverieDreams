package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoVillageDecorations.Group;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoVillageDecorations.Prop;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoVillageFrontages.Entrance;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** North-facing 4x3 scenes. daily/name/zone/host names the use; the point is a visitor's feet. */
final class VillageDailyScenes {
    // The west grass terrace lies between the village boundary and the lower riverbank.
    private static final int BANK_REACH = 24;
    private enum Zone { SHOP, SIDE, COURT, WATER }
    private record Site(Group plot, Direction facing, int score) {}

    static List<Group> plan(ServerLevel level, GensokyoMapData map, Polygon2D village,
                            Map<Identifier, BoundingBox> bounds, Set<Long> occupied, Set<Long> passages,
                            List<Entrance> doors, Set<Long> water, Set<BlockPos> authored,
                            GensokyoVillageRiverStreet street, Map<BlockPos, BlockPos> visits) {
        var groups = new ArrayList<Group>();
        for (var entry : BuiltInRegistryProviders.GENSOKYO_STRUCTURE_METADATA.streamIdToValue()
                .sorted(Map.Entry.comparingByKey()).toList()) {
            for (var point : entry.getValue().functionPoints()) {
                if (!point.id().startsWith("daily/")) continue;
                var fields = point.id().split("/", 4);
                if (fields.length != 4 || fields[1].isBlank()) throw new IllegalArgumentException(point.id());
                var zone = Zone.valueOf(fields[2].toUpperCase(Locale.ROOT));
                var host = Identifier.parse(fields[3]);
                var box = bounds.get(host);
                if (box == null) continue;
                var entrances = doors.stream().filter(e -> e.house().equals(host)).toList();
                var site = find(map, village, occupied, host, box, zone, entrances, water, authored);
                if (site == null) continue;
                var template = level.getStructureManager().get(entry.getKey()).orElseThrow();
                var source = (StructureTemplateAccessor) template;
                var size = template.getSize();
                var seat = point.pos();
                if (size.getX()!=4 || size.getZ()!=3 || size.getY()>5 || source.reverie$getPalettes().size()!=1
                        || !source.reverie$getEntities().isEmpty() || seat.getY()!=1 || seat.getX()<1
                        || seat.getX()>2 || seat.getZ()<0 || seat.getZ()>1)
                    throw new IllegalArgumentException("Invalid village scene or visitor point " + entry.getKey());
                var origin = site.plot.origin();
                var props = new ArrayList<Prop>();
                for (var block : source.reverie$getPalettes().getFirst().blocks()) {
                    var p = block.pos();
                    if (block.nbt()!=null || p.getX()<0 || p.getX()>=4 || p.getZ()<0 || p.getZ()>=3
                            || p.getY()<0 || p.getY()>=size.getY())
                        throw new IllegalArgumentException("Invalid scene block " + entry.getKey() + " at " + p);
                    if (block.state().isAir()) continue;
                    if (p.getX()>=1 && p.getX()<=2 && p.getZ()<=1 && (p.getY()==1 || p.getY()==2))
                        throw new IllegalArgumentException("Blocked visitor aisle " + entry.getKey());
                    props.add(new Prop(origin.below().offset(p), block.state()));
                }
                var group = GensokyoVillageDecorations.orient(host, "daily_"+fields[1], origin, props, 4, 3, site.facing, false);
                groups.add(street.labelBookStall(group, site.facing));
                GensokyoVillagePiles.reserve(map, occupied, passages, group, site.facing);
                var visitor = GensokyoVillagePiles.transform(group, site.facing, seat.getX(), seat.getZ());
                var fixture = group.props().stream().filter(p -> p.pos().getY()==origin.getY())
                        .min(Comparator.comparingInt(p -> p.pos().distManhattan(visitor))).orElseThrow();
                visits.put(visitor, fixture.pos());
            }
        }
        return groups;
    }

    private static Site find(GensokyoMapData map, Polygon2D village, Set<Long> occupied, Identifier owner,
                             BoundingBox box, Zone zone, List<Entrance> doors, Set<Long> water, Set<BlockPos> authored) {
        Site best = null;
        int y = GensokyoVillageHeight.ground(map)+1;
        for (int x=box.minX()-16; x<=box.maxX()+16; x++) for (int z=box.minZ()-16; z<=box.maxZ()+16; z++) {
            if (occupied.contains(BlockPos.asLong(x,0,z))) continue;
            for (var facing : Direction.Plane.HORIZONTAL) {
                boolean turn = facing.getAxis()==Direction.Axis.X;
                var plot = new Group(owner, "candidate", new BlockPos(x,y,z), turn?3:4, turn?4:3, List.of());
                if (!GensokyoVillageFrontages.clear(map,village,occupied,plot)
                        || !GensokyoVillagePiles.access(map,village,occupied,plot,facing)) continue;
                var back = GensokyoVillagePiles.transform(plot,facing,1,2);
                int gap = Math.max(0,Math.max(box.minX()-back.getX(),back.getX()-box.maxX()))
                        + Math.max(0,Math.max(box.minZ()-back.getZ(),back.getZ()-box.maxZ()));
                int score = gap*4;
                if (zone==Zone.WATER) {
                    int bank = 1;
                    for (;bank<=BANK_REACH;bank++) {
                        var p = back.relative(facing.getOpposite(),bank);
                        if (water.contains(BlockPos.asLong(p.getX(),0,p.getZ()))
                                || map.surfaceStateAt(p.getX(),p.getZ()).is(Blocks.WATER)) break;
                        if (authored.contains(p.above()) || map.heightAt(p.getX(),p.getZ())>=y) {
                            bank = BANK_REACH+1;
                            break;
                        }
                    }
                    if (bank>BANK_REACH) continue;
                    score += bank*6;
                } else if (!doors.isEmpty()) {
                    int near = Integer.MAX_VALUE;
                    for (var door : doors) {
                        int d = door.door().distManhattan(back);
                        if (zone==Zone.SHOP && facing!=door.outward()) d+=10;
                        near = Math.min(near,d);
                    }
                    score += switch (zone) {
                        case SHOP -> near*3;
                        case SIDE -> Math.abs(near-8);
                        case COURT -> near;
                        default -> 0;
                    };
                }
                if (best==null || score<best.score) best=new Site(plot,facing,score);
            }
        }
        return best;
    }
}

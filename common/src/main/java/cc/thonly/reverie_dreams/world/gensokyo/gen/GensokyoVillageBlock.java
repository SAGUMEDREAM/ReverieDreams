package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** One authored trial block: seeded native houses around a fixed shared courtyard. */
final class GensokyoVillageBlock {
    private static final Identifier SOURCE = Identifier.parse("reverie_dreams:human_village_lot_504");
    private static final BoundingBox SITE = new BoundingBox(6943, 1048, 5159, 6974, 1096, 5183);
    private static final String COURT_MARKER = "human-village-court-504-v1";

    private GensokyoVillageBlock() {}

    private static BoundingBox site(GensokyoMapData map) {
        int y=GensokyoVillageHeight.ground(map);
        return new BoundingBox(SITE.minX(),y,SITE.minZ(),SITE.maxX(),y+48,SITE.maxZ());
    }

    static List<GensokyoMapData.Anchor> arrange(ServerLevel level, GensokyoMapData map,
            List<GensokyoMapData.Anchor> houses, Set<Long> fixed, long seed) {
        var original = houses.stream().filter(a -> SOURCE.equals(a.id())).findFirst();
        if (original.isEmpty()) return List.copyOf(houses);
        var result = new ArrayList<>(houses);
        result.remove(original.get());
        var random = RandomSource.create(Long.rotateLeft(seed * 0x9E3779B97F4A7C15L, 23)
                ^ Mth.getSeed(SITE.getCenter()));
        // shortcut: only this authored trial block; extend after its in-game density is accepted.
        boolean longhouse = random.nextBoolean();
        row(level, map, result, fixed, random, SITE.minX(), "front", longhouse);
        row(level, map, result, fixed, random, 6965, "rear", false);
        infill(level,map,result,fixed,random,"north",new BoundingBox(6954,GensokyoVillageHeight.ground(map),5160,6962,GensokyoVillageHeight.ground(map)+48,5167),Rotation.CLOCKWISE_180);
        infill(level,map,result,fixed,random,"south",new BoundingBox(6953,GensokyoVillageHeight.ground(map),5173,6960,GensokyoVillageHeight.ground(map)+48,5181),Rotation.CLOCKWISE_90);
        return List.copyOf(result);
    }

    private static void row(ServerLevel level, GensokyoMapData map, List<GensokyoMapData.Anchor> houses,
            Set<Long> fixed, RandomSource random, int x, String row, boolean longhouse) {
        int count = longhouse ? 1 : 2;
        var selected = new ArrayList<GensokyoMapData.Anchor>();
        int total = 0;
        for (int i = 0; i < count; i++) {
            var id = row.equals("front") && i == 0 ? SOURCE : Identifier.parse(SOURCE + "_" + row + "_" + i);
            var socket = new GensokyoMapData.Anchor(id, "jigsaw", null,
                    Identifier.parse("reverie_dreams:gensokyo/human_village/courtyard_homes/start"),
                    new BlockPos(x, site(map).minY()+1, SITE.maxZ()), Rotation.COUNTERCLOCKWISE_90.name(), "NONE", 1, 1);
            GensokyoMapData.Anchor chosen = null;
            // Two narrow homes total 22 frontage blocks plus a two-block gap. A longhouse uses 23.
            // Native pools still choose the templates; the block planner only constrains their fit.
            for (int attempt = 0; attempt < 256; attempt++) {
                var candidate = GensokyoVillageJigsaw.choose(level, socket, random.nextLong());
                var b = box(level, candidate);
                int length = b.maxZ()-b.minZ()+1;
                if (b.maxX()-b.minX()+1 > 10 || b.maxX()-b.minX()+1 < 8 || (longhouse ? length != 23 :
                        (length!=9 && length!=11 && length!=13) || i == 1 && total+length != 22)) continue;
                chosen = candidate;
                total += length;
                break;
            }
            if (chosen == null) throw new IllegalStateException("No native house fits trial block row: " + id);
            selected.add(chosen);
        }
        int z = SITE.minZ() + random.nextInt(25-total-2*(count-1)+1);
        for (var house : selected) {
            var b = box(level, house);
            var offset = new BlockPos(x-b.minX(), site(map).minY()-b.minY(), z-b.minZ());
            var moved = new GensokyoMapData.Anchor(house.id(), "template", house.template(), null,
                    house.pos().offset(offset), house.rotation(), "NONE", 1, 1);
            var target = box(level, moved);
            if (target.minX()<SITE.minX() || target.maxX()>SITE.maxX() || target.minZ()<SITE.minZ() || target.maxZ()>SITE.maxZ()
                    || houses.stream().anyMatch(other -> box(level, other).intersects(target)))
                throw new IllegalStateException("Trial block house overlaps or escapes its site: " + house.id());
            for (int xx=target.minX(); xx<=target.maxX(); xx++) for (int zz=target.minZ(); zz<=target.maxZ(); zz++) {
                if (fixed.contains(BlockPos.asLong(xx,0,zz)) || courtyardPath(xx,zz)
                        || map.heightAt(xx,zz)!=site(map).minY() || !map.surfaceStateAt(xx,zz).getFluidState().isEmpty()
                        || map.roads().pavementY(xx,zz)!=GensokyoMapData.NO_SURFACE)
                    throw new IllegalStateException("Trial block house hits protected terrain: " + house.id()+" at "+xx+","+zz);
            }
            houses.add(moved);
            z = target.maxZ()+3;
        }
    }

    private static void infill(ServerLevel level,GensokyoMapData map,List<GensokyoMapData.Anchor> houses,
            Set<Long> fixed,RandomSource random,String name,BoundingBox plot,Rotation rotation) {
        var id=Identifier.parse(SOURCE+"_"+name);
        var socket=new GensokyoMapData.Anchor(id,"jigsaw",null,
                Identifier.parse("reverie_dreams:gensokyo/human_village/courtyard_homes/start"),
                new BlockPos(plot.minX(),plot.minY()+1,plot.minZ()),rotation.name(),"NONE",1,1);
        for(int attempt=0;attempt<256;attempt++) {
            var candidate=GensokyoVillageJigsaw.choose(level,socket,random.nextLong());var b=box(level,candidate);
            int spareX=plot.maxX()-plot.minX()-(b.maxX()-b.minX()),spareZ=plot.maxZ()-plot.minZ()-(b.maxZ()-b.minZ());
            if(spareX<0||spareZ<0)continue;
            var offset=new BlockPos(plot.minX()+spareX-b.minX(),plot.minY()-b.minY(),plot.minZ()+random.nextInt(spareZ+1)-b.minZ());
            var moved=new GensokyoMapData.Anchor(id,"template",candidate.template(),null,candidate.pos().offset(offset),rotation.name(),"NONE",1,1);
            var target=box(level,moved);
            if(houses.stream().anyMatch(other->box(level,other).intersects(target)))continue;
            boolean blocked=false;
            for(int x=target.minX();x<=target.maxX()&&!blocked;x++)for(int z=target.minZ();z<=target.maxZ();z++)
                if(fixed.contains(BlockPos.asLong(x,0,z))||courtyardPath(x,z)||map.heightAt(x,z)!=site(map).minY()
                        ||!map.surfaceStateAt(x,z).getFluidState().isEmpty()||map.roads().pavementY(x,z)!=GensokyoMapData.NO_SURFACE){blocked=true;break;}
            if(blocked)continue;
            houses.add(moved);return;
        }
        throw new IllegalStateException("No native infill house fits trial plot "+id);
    }

    private static BoundingBox box(ServerLevel level, GensokyoMapData.Anchor house) {
        return level.getStructureManager().getOrCreate(house.template()).getBoundingBox(
                new StructurePlaceSettings().setRotation(Rotation.valueOf(house.rotation())), house.pos());
    }

    static boolean active(List<GensokyoMapData.Anchor> houses) {
        return houses.stream().anyMatch(a -> a.id().getPath().startsWith(SOURCE.getPath()+"_rear_"));
    }

    static boolean courtyardPath(int x, int z) {
        return (x>=6953 && x<=6964 && z>=5169 && z<=5171)
                || (x>=6961 && x<=6963 && z>=5169 && z<=5184);
    }

    static void reserveCourtyard(Set<Long> occupied) {
        for (int x=6953; x<=6964; x++) for (int z=5169; z<=5184; z++)
            if (courtyardPath(x,z)) occupied.add(BlockPos.asLong(x,0,z));
    }

    static void pave(ChunkAccess chunk,GensokyoMapData map) {
        int x0=Math.max(6953,chunk.getPos().getMinBlockX()), x1=Math.min(6964,chunk.getPos().getMaxBlockX());
        int z0=Math.max(5169,chunk.getPos().getMinBlockZ()), z1=Math.min(5184,chunk.getPos().getMaxBlockZ());
        if (x0>x1 || z0>z1 || GensokyoStructureChunkState.has(chunk,COURT_MARKER)) return;
        for (int x=x0; x<=x1; x++) for (int z=z0; z<=z1; z++) {
            if (!courtyardPath(x,z)) continue;
            var pos = new BlockPos(x,site(map).minY(),z);
            if (!chunk.getBlockState(pos).is(Blocks.GRASS_BLOCK) || !chunk.getBlockState(pos.above()).isAir()
                    || !chunk.getBlockState(pos.above(2)).isAir())
                throw new IllegalStateException("Shared courtyard path is obstructed at " + pos);
        }
        // Check the whole chunk portion first, so an obstruction cannot leave a half-written path.
        for (int x=x0; x<=x1; x++) for (int z=z0; z<=z1; z++)
            if (courtyardPath(x,z)) chunk.setBlockState(new BlockPos(x,site(map).minY(),z), Blocks.GRAVEL.defaultBlockState(), Block.UPDATE_NONE);
        GensokyoStructureChunkState.mark(chunk,COURT_MARKER);
        chunk.markUnsaved();
    }
}

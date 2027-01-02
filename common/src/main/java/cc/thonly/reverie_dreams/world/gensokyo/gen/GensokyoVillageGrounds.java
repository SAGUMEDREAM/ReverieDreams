package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** House aprons and door approaches share one plan with furniture and biome feature reservations. */
final class GensokyoVillageGrounds {
    private final int Y;
    private static final String MARKER="human-village-ground-v2";
    private final Map<Long,List<BlockPos>> chunks=new HashMap<>();
    private final Set<Long> columns=new HashSet<>(), passages=new HashSet<>(), tracks=new HashSet<>();

    GensokyoVillageGrounds(ServerLevel level,GensokyoMapData map,List<GensokyoMapData.Anchor> houses,
                          Map<Identifier,BoundingBox> bounds, GensokyoVillageRiverStreet street) {
        Y=GensokyoVillageHeight.ground(map);
        if(houses.isEmpty()) return;
        var village=GensokyoVillageDecorations.villageBoundary(level);
        Set<Long> occupied=new HashSet<>();
        var authored=new ArrayList<>(houses);
        for(var a:map.anchors()) if(a.template()!=null && a.id().getPath().startsWith("human_village_")) authored.add(a);
        for(var a:authored) {
            if(!houses.contains(a) && !a.template().getPath().contains("public_realm") && !a.template().getPath().contains("canal")
                    && !a.template().getPath().contains("wall") && !a.template().getPath().contains("bridge")) {
                var box=bounds.get(a.id());
                for(int x=box.minX()-2;x<=box.maxX()+2;x++) for(int z=box.minZ()-2;z<=box.maxZ()+2;z++) occupied.add(column(x,z));
            }
            var palette=((StructureTemplateAccessor)level.getStructureManager().getOrCreate(a.template())).reverie$getPalettes();
            if(palette.isEmpty()) continue;
            var rotation=Rotation.valueOf(a.rotation());
            for(var b:palette.getFirst().blocks()) {
                if(b.state().isAir()) continue;
                var p=StructureTemplate.transform(b.pos(),Mirror.valueOf(a.mirror()),rotation,BlockPos.ZERO).offset(a.pos());
                if(p.getY()>Y && p.getY()<=Y+3) occupied.add(column(p.getX(),p.getZ()));
            }
        }
        for(var a:houses) {
            var box=bounds.get(a.id());
            var rotation=Rotation.valueOf(a.rotation());
            var palette=((StructureTemplateAccessor)level.getStructureManager().getOrCreate(a.template())).reverie$getPalettes().getFirst();
            for(var b:palette.blocks()) {
                if(!(b.state().getBlock() instanceof DoorBlock) || b.state().getValue(DoorBlock.HALF)!=DoubleBlockHalf.LOWER) continue;
                var mirror=Mirror.valueOf(a.mirror());
                var p=StructureTemplate.transform(b.pos(),mirror,rotation,BlockPos.ZERO).offset(a.pos());
                if(p.getY()>Y+2) continue;
                var facing=b.state().mirror(mirror).rotate(rotation).getValue(DoorBlock.FACING);
                // Reserve both orientations; some source templates' exterior door facing is reversed.
                for(var outward:List.of(facing,facing.getOpposite())) {
                    var strip=new ArrayList<Long>();boolean road=false;
                    for(int step=1;step<=10;step++) {
                        var center=p.relative(outward,step);var side=outward.getClockWise();
                        boolean insideHouse=center.getX()>=box.minX() && center.getX()<=box.maxX()
                                && center.getZ()>=box.minZ() && center.getZ()<=box.maxZ();
                        if(!village.contains(center.getX(),center.getZ()) || (!insideHouse && occupied.contains(column(center.getX(),center.getZ())))
                                || map.heightAt(center.getX(),center.getZ())!=Y) break;
                        for(int width=-1;width<=1;width++) {
                            var q=center.relative(side,width);strip.add(column(q.getX(),q.getZ()));
                        }
                        if(map.roads().pavementY(center.getX(),center.getZ())==Y){road=true;break;}
                    }
                    if(road) for(long key:strip) {
                        var q=BlockPos.of(key);passages.add(key);add(map,occupied,q.getX(),q.getZ());
                        if(q.getX()==p.getX() || q.getZ()==p.getZ())tracks.add(key);
                    }
                }
            }
        }
        if(houses.stream().anyMatch(GensokyoVillageQuarter::house)) {
            var layout=GensokyoVillageQuarter.layout(level.getSeed(),map);
            for(int x=layout.courtX();x<=layout.courtX()+6;x++) for(int z=5238;z<=5241;z++) {
                passages.add(column(x,z));add(map,occupied,x,z);
            }
        }
        street.reserveApproach(map, bounds, columns, passages);
        for(long key:columns) {
            var p=BlockPos.of(key).atY(Y);
            chunks.computeIfAbsent(ChunkPos.containing(p).pack(),ignored->new ArrayList<>()).add(p);
        }
        chunks.replaceAll((k,v)->v.stream().sorted(Comparator.comparingLong(BlockPos::asLong)).toList());
    }

    private void add(GensokyoMapData map,Set<Long> occupied,int x,int z) {
        if(map.heightAt(x,z)==Y && map.surfaceStateAt(x,z).is(Blocks.GRASS_BLOCK) && !occupied.contains(column(x,z)))
            columns.add(column(x,z));
    }

    Set<Long> passages(){return Collections.unmodifiableSet(passages);}
    Set<Long> columns(){return Collections.unmodifiableSet(columns);}
    boolean reserved(BlockPos pos){return pos.getY()>=Y && pos.getY()<=Y+3 && columns.contains(column(pos.getX(),pos.getZ()));}

    // Furniture may still use the apron edges, never the central strip outside a door.
    boolean apronEdge(BlockPos p) {
        long key = column(p.getX(), p.getZ());
        return columns.contains(key) && !tracks.contains(key);
    }

    void generate(ChunkAccess chunk) {
        var positions=chunks.get(chunk.getPos().pack());
        if(positions==null || GensokyoStructureChunkState.has(chunk,MARKER)) return;
        for(var p:positions) {
            // Authored steps, floor tiles, plants and player blocks take precedence over a ground apron.
            if(!chunk.getBlockState(p).is(Blocks.GRASS_BLOCK) || !chunk.getBlockState(p.above()).isAir()
                    || !chunk.getBlockState(p.above(2)).isAir()) continue;
            chunk.setBlockState(p, Blocks.PACKED_MUD.defaultBlockState(), Block.UPDATE_NONE);
        }
        GensokyoStructureChunkState.mark(chunk,MARKER);chunk.markUnsaved();
    }

    private static long column(int x,int z){return BlockPos.asLong(x,0,z);}
}

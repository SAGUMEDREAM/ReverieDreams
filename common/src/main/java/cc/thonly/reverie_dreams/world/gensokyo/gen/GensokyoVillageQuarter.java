package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Authored trial quarter: native seeded houses share an alley and one useful courtyard. */
final class GensokyoVillageQuarter {
    private static final Set<String> SOURCES = Set.of("human_village_lot_522", "human_village_lot_523",
            "human_village_lot_554", "human_village_lot_582");
    private static final Identifier POOL = Identifier.parse("reverie_dreams:gensokyo/human_village/courtyard_homes/start");
    private static final String PREFIX = "human_village_quarter_";
    private static final String MARKER = "human-village-quarter-south-v1";
    private static final int MIN_X = 7014, MAX_X = 7082, MIN_Z = 5240, MAX_Z = 5262;

    private GensokyoVillageQuarter() {}

    static boolean house(GensokyoMapData.Anchor anchor) { return anchor.id().getPath().startsWith(PREFIX); }

    static List<GensokyoMapData.Anchor> arrange(ServerLevel level, GensokyoMapData map,
            List<GensokyoMapData.Anchor> houses, Set<Long> fixed, long seed) {
        long count = houses.stream().filter(a -> SOURCES.contains(a.id().getPath())).count();
        if (count == 0) return List.copyOf(houses);
        if (count != SOURCES.size()) throw new IllegalStateException("Incomplete source residential quarter");
        int originalBeds = houses.stream().filter(a -> SOURCES.contains(a.id().getPath())).mapToInt(a -> beds(level,a)).sum();
        var outside = houses.stream().filter(a -> !SOURCES.contains(a.id().getPath())).toList();
        var outsideBoxes = outside.stream().map(a -> box(level,a)).toList();
        var layout = layout(seed,map);
        var random = RandomSource.create(seed ^ 0x2F1B703583C61E49L);
        // Prefer dense, furnished native houses; bound the search independently of village area.
        List<GensokyoMapData.Anchor> best = List.of();
        int bestScore = -1;
        for (int attempt=0; attempt<256; attempt++) {
            var selected = new ArrayList<GensokyoMapData.Anchor>();
            row(level,map,fixed,selected,random,MIN_X+1,layout.courtX-2,MIN_Z,"front_west");
            row(level,map,fixed,selected,random,layout.courtX+8,MAX_X-1,MIN_Z,"front_east");
            row(level,map,fixed,selected,random,MIN_X+1,MAX_X-1,5253,"rear");
            int roofArea = selected.stream().mapToInt(a -> {
                var b=box(level,a); return b.getXSpan()*b.getZSpan();
            }).sum();
            int capacity = selected.stream().mapToInt(a -> beds(level,a)).sum();
            int variety = (int) selected.stream().map(GensokyoMapData.Anchor::template).distinct().count();
            int score = Math.min(capacity,Math.max(10,originalBeds))*10000+roofArea+variety*120;
            if(score>bestScore){best=List.copyOf(selected);bestScore=score;}
            if(selected.size()>=8 && roofArea>=1000 && capacity>=Math.max(10,originalBeds)){best=List.copyOf(selected);break;}
        }
        // A future pool edit may lower achievable density; keep its best valid layout instead of failing world creation.
        if(best.isEmpty()) throw new IllegalStateException("No native houses fit residential quarter");
        for (var a:best) {
            var b=box(level,a);
            if (outsideBoxes.stream().anyMatch(b::intersects))
                throw new IllegalStateException("Quarter hits an outside house: "+a.id());
            for(int x=b.minX();x<=b.maxX();x++) for(int z=b.minZ();z<=b.maxZ();z++)
                if(fixed.contains(BlockPos.asLong(x,0,z)) || layout.paved(x,z) || map.heightAt(x,z)!=GensokyoVillageHeight.ground(map)
                        || !map.surfaceStateAt(x,z).getFluidState().isEmpty()
                        || map.roads().pavementY(x,z)!=GensokyoMapData.NO_SURFACE)
                    throw new IllegalStateException("Quarter hits protected terrain: "+a.id()+" at "+x+","+z);
        }
        var result = new ArrayList<>(outside);
        result.addAll(best);
        return List.copyOf(result);
    }

    private static void row(ServerLevel level,GensokyoMapData map,Set<Long> fixed,
            List<GensokyoMapData.Anchor> selected,RandomSource random,
            int minX,int maxX,int z,String name) {
        int x=minX+random.nextInt(2), index=0;
        while(maxX-x+1>=9) {
            var id=Identifier.fromNamespaceAndPath("reverie_dreams",PREFIX+name+"_"+index);
            var socket=new GensokyoMapData.Anchor(id,"jigsaw",null,POOL,
                    new BlockPos(x,GensokyoVillageHeight.ground(map)+1,z),Rotation.NONE.name(),"NONE",1,1);
            GensokyoMapData.Anchor chosen=null;
            int bestScore=Integer.MIN_VALUE, valid=0;
            for(int attempt=0;attempt<128;attempt++) {
                var candidate=GensokyoVillageJigsaw.choose(level,socket,random.nextLong());
                var b=box(level,candidate);
                if(b.getXSpan()>maxX-x+1 || b.getZSpan()>10) continue;
                for(int setback=0;setback<=(z==MIN_Z?1:0);setback++) {
                    if(b.getZSpan()+setback>10) continue;
                    var offset=new BlockPos(x-b.minX(),GensokyoVillageHeight.ground(map)-b.minY(),z+setback-b.minZ());
                    var moved=new GensokyoMapData.Anchor(id,"template",candidate.template(),null,
                            candidate.pos().offset(offset),Rotation.NONE.name(),"NONE",1,1);
                    var target=box(level,moved); boolean clear=true;
                    for(int xx=target.minX();xx<=target.maxX()&&clear;xx++) for(int zz=target.minZ();zz<=target.maxZ();zz++)
                        if(fixed.contains(BlockPos.asLong(xx,0,zz)) || map.heightAt(xx,zz)!=GensokyoVillageHeight.ground(map)
                                || !map.surfaceStateAt(xx,zz).getFluidState().isEmpty()
                                || map.roads().pavementY(xx,zz)!=GensokyoMapData.NO_SURFACE){clear=false;break;}
                    if(clear){
                        int score=GensokyoVillageRenewal.preference(moved.template(),moved.pos(),selected);
                        if(score>bestScore){chosen=moved;bestScore=score;}
                        valid++;
                        break;
                    }
                }
                if(valid>=4) break;
            }
            if(chosen==null) throw new IllegalStateException("No native quarter house fits "+id);
            selected.add(chosen);
            x=box(level,chosen).maxX()+2;
            index++;
        }
    }

    private static BoundingBox box(ServerLevel level,GensokyoMapData.Anchor anchor) {
        return level.getStructureManager().getOrCreate(anchor.template()).getBoundingBox(
                new StructurePlaceSettings().setRotation(Rotation.valueOf(anchor.rotation())),anchor.pos());
    }

    private static int beds(ServerLevel level,GensokyoMapData.Anchor anchor) {
        var template=level.getStructureManager().getOrCreate(anchor.template());
        var palettes=((StructureTemplateAccessor)template).reverie$getPalettes();
        if(palettes.isEmpty()) return 0;
        return (int)palettes.getFirst().blocks().stream().filter(b -> b.state().getBlock() instanceof BedBlock
                && b.state().getValue(BedBlock.PART)==BedPart.FOOT).count();
    }

    static Layout layout(long seed,GensokyoMapData map) {
        return new Layout(7034+RandomSource.create(seed ^ 0x680193F265AB04D7L).nextInt(9),GensokyoVillageHeight.ground(map));
    }

    record Layout(int courtX,int Y) {
        boolean paved(int x,int z) {
            return x>=MIN_X && x<=MAX_X && z>=5250 && z<=5252
                    || x>=courtX && x<=courtX+6 && z>=MIN_Z && z<=5249;
        }

        void reserve(Set<Long> occupied) {
            for(int x=MIN_X;x<=MAX_X;x++) for(int z=MIN_Z;z<=5252;z++)
                if(paved(x,z)) occupied.add(BlockPos.asLong(x,0,z));
        }

        List<GensokyoVillageDecorations.Prop> props() {
            var props=new ArrayList<>(List.of(prop(1,2,RDBlocks.ANDON.asBlock(),Direction.EAST),
                    prop(1,4,RDBlocks.TSUKUBAI.asBlock(),Direction.EAST),
                    prop(1,6,RDJapaneseSet2Blocks.get(WorkshopKind.SHOP_BENCH).asBlock(),Direction.EAST),
                    prop(5,2,Blocks.WATER_CAULDRON,Direction.WEST),
                    prop(5,6,RDBlocks.WOODEN_BOX.chestBlock().asBlock(),Direction.WEST)));
            // The work bay backs onto the east edge; both courtyard mouths remain completely clear.
            for(int z:new int[]{2,5}) for(int dy=1;dy<=2;dy++)
                props.add(new GensokyoVillageDecorations.Prop(new BlockPos(courtX+6,Y+dy,MIN_Z+z),
                        Blocks.BAMBOO_FENCE.defaultBlockState()));
            for(int z=2;z<=5;z++)
                props.add(new GensokyoVillageDecorations.Prop(new BlockPos(courtX+6,Y+3,MIN_Z+z),
                        Blocks.BAMBOO_SLAB.defaultBlockState()));
            for(int z=3;z<=4;z++)
                props.add(new GensokyoVillageDecorations.Prop(new BlockPos(courtX+5,Y+3,MIN_Z+z),
                        (z==3?Blocks.WHITE_WALL_BANNER:Blocks.LIGHT_BLUE_WALL_BANNER).defaultBlockState()
                                .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST)));
            return List.copyOf(props);
        }

        private GensokyoVillageDecorations.Prop prop(int x,int z,Block block,Direction facing) {
            var state=block.defaultBlockState();
            if(state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
                state=state.setValue(BlockStateProperties.HORIZONTAL_FACING,facing);
            if(state.hasProperty(BlockStateProperties.LEVEL_CAULDRON))
                state=state.setValue(BlockStateProperties.LEVEL_CAULDRON,3);
            return new GensokyoVillageDecorations.Prop(new BlockPos(courtX+x,Y+1,MIN_Z+z),state);
        }

        void pave(ChunkAccess chunk,GensokyoMapData map) {
            int x0=Math.max(MIN_X,chunk.getPos().getMinBlockX()),x1=Math.min(MAX_X,chunk.getPos().getMaxBlockX());
            int z0=Math.max(MIN_Z,chunk.getPos().getMinBlockZ()),z1=Math.min(5252,chunk.getPos().getMaxBlockZ());
            if(x0>x1 || z0>z1 || GensokyoStructureChunkState.has(chunk,MARKER)) return;
            for(int x=x0;x<=x1;x++) for(int z=z0;z<=z1;z++) if(paved(x,z)) {
                var pos=new BlockPos(x,Y,z);var floor=chunk.getBlockState(pos);
                if(!floor.isFaceSturdy(chunk,pos,Direction.UP) || !floor.getFluidState().isEmpty()
                        || !chunk.getBlockState(pos.above()).isAir() || !chunk.getBlockState(pos.above(2)).isAir())
                    throw new IllegalStateException("Quarter alley or courtyard obstructed at "+pos);
            }
            for(var prop:props()) if(chunk.getPos().contains(prop.pos()) && !chunk.getBlockState(prop.pos()).isAir())
                throw new IllegalStateException("Quarter shared furniture obstructed at "+prop.pos());
            for(int x=x0;x<=x1;x++) for(int z=z0;z<=z1;z++) if(paved(x,z)) {
                if(map.roads().pavementY(x,z)!=GensokyoMapData.NO_SURFACE) continue;
                boolean workBay=z>=5242 && z<=5246 && (x<=courtX+1 || x>=courtX+5);
                BlockState state=(workBay?Blocks.ANDESITE:Blocks.GRAVEL).defaultBlockState();
                chunk.setBlockState(new BlockPos(x,Y,z),state,Block.UPDATE_NONE);
            }
            for(var prop:props()) if(chunk.getPos().contains(prop.pos())) {
                chunk.setBlockState(prop.pos(),prop.state(),Block.UPDATE_NONE);
                if(prop.state().getBlock() instanceof EntityBlock block) {
                    var entity=block.newBlockEntity(prop.pos(),prop.state());
                    if(entity!=null) chunk.setBlockEntity(entity);
                }
            }
            GensokyoStructureChunkState.mark(chunk,MARKER);
            chunk.markUnsaved();
        }
    }
}

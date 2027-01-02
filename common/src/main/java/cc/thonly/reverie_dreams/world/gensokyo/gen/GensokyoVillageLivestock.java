package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.phys.AABB;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Small communal livestock holdings reuse reserved yards; no buildings or streets are moved. */
public final class GensokyoVillageLivestock {
    public enum Kind { HORSE, PIG, SHEEP, COW, CHICKEN, HAY }
    public record Site(Kind kind, BlockPos origin, int width, int depth, Direction facing,
                       List<BlockPos> outerDoors, List<BlockPos> innerDoors, List<BlockPos> stock) {
        public Site { outerDoors=List.copyOf(outerDoors);innerDoors=List.copyOf(innerDoors);stock=List.copyOf(stock); }
        public String marker(){return "human-village-livestock-v1-"+origin.asLong();}
        public BlockPos point(int x,int y,int z){return transform(origin,width,depth,facing,x,y,z);}
        public boolean contains(BlockPos p){return p.getX()>=origin.getX()&&p.getX()<origin.getX()+width&&p.getZ()>=origin.getZ()&&p.getZ()<origin.getZ()+depth&&Math.abs(p.getY()-origin.getY())<6;}
    }
    record Planned(GensokyoVillageDecorations.Group original,GensokyoVillageDecorations.Group group,Site site){}
    private final ServerLevel level;
    private final List<Planned> plans;
    private final Map<BlockPos,Site> doors=new HashMap<>();

    GensokyoVillageLivestock(ServerLevel level,List<GensokyoVillageDecorations.Group> yards,List<GensokyoVillageCourtyards.Planned> homes){
        this.level=level;
        var protectedYards=new HashSet<Identifier>();homes.forEach(p->protectedYards.add(p.site().yard()));
        var candidates=new ArrayList<>(yards.stream().filter(g->!protectedYards.contains(g.house())&&!g.theme().equals("yard_tree")&&Math.min(g.width(),g.depth())>=5).toList());
        candidates.sort(Comparator.comparingLong(g->RandomSupport.mixStafford13(level.getSeed()^g.origin().asLong())));
        var selected=new ArrayList<Planned>();
        for(var kind:Kind.values())for(var old:candidates){
            if(selected.stream().anyMatch(p->p.original()==old))continue;
            var facing=entrance(old);if(facing==null)continue;
            int d=facing.getAxis()==Direction.Axis.X?old.width():old.depth();
            if(kind!=Kind.HAY&&(Math.min(old.width(),old.depth())<7||d<8))continue;
            selected.add(build(old,kind,facing));break;
        }
        plans=List.copyOf(selected);
        for(var p:plans)for(var door:allDoors(p.site())){doors.put(door,p.site());doors.put(door.above(),p.site());}
    }
    List<Planned> plans(){return plans;}
    public List<Site> sites(){return plans.stream().map(Planned::site).toList();}
    private static Direction entrance(GensokyoVillageDecorations.Group old){
        var base=new HashSet<BlockPos>();for(var p:old.props())if(p.pos().getY()==old.origin().getY())base.add(p.pos());
        for(var facing:Direction.Plane.HORIZONTAL){int w=facing.getAxis()==Direction.Axis.X?old.depth():old.width();int m=w/2;
            if(!base.contains(transform(old.origin(),old.width(),old.depth(),facing,m-1,0,0))&&!base.contains(transform(old.origin(),old.width(),old.depth(),facing,m,0,0))
                    &&base.contains(transform(old.origin(),old.width(),old.depth(),facing,m-2,0,0))&&base.contains(transform(old.origin(),old.width(),old.depth(),facing,m+1,0,0)))return facing;
        }return null;
    }
    static BlockPos transform(BlockPos o,int worldW,int worldD,Direction f,int x,int y,int z){
        return o.offset(switch(f){case EAST->worldW-1-z;case SOUTH->worldW-1-x;case WEST->z;default->x;},y,
                switch(f){case EAST->x;case SOUTH->worldD-1-z;case WEST->worldD-1-x;default->z;});
    }
    private static Planned build(GensokyoVillageDecorations.Group old,Kind kind,Direction facing){
        int w=facing.getAxis()==Direction.Axis.X?old.depth():old.width(),d=facing.getAxis()==Direction.Axis.X?old.width():old.depth(),m=w/2;
        var b=new LinkedHashMap<BlockPos,BlockState>();
        for(int x=0;x<w;x++)for(int z=0;z<d;z++)put(b,x,-1,z,(z<3||kind==Kind.HAY?Blocks.GRAVEL:kind==Kind.PIG&&x%3==1&&z%2==0?Blocks.MUD:Blocks.GRASS_BLOCK).defaultBlockState());
        if(kind==Kind.HAY){
            for(int x=1;x<w-1;x++)for(int z=3;z<d-1;z++)if((x+z)%4!=0){put(b,x,0,z,Blocks.HAY_BLOCK.defaultBlockState());if(x>1&&x<w-2&&z>d-4)put(b,x,1,z,Blocks.HAY_BLOCK.defaultBlockState());}
            for(int x:new int[]{0,w-1})for(int z:new int[]{2,d-1})for(int y=0;y<3;y++)put(b,x,y,z,Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            roof(b,w,d,2,false);
            put(b,1,0,1,Blocks.BARREL.defaultBlockState());
        }else{
            int fenceHeight=kind==Kind.HORSE||kind==Kind.CHICKEN?2:1;
            for(int x=0;x<w;x++)for(int z=0;z<d;z++)if(x==0||x==w-1||z==0||z==2||z==d-1)
                for(int y=0;y<fenceHeight;y++)put(b,x,y,z,Blocks.OAK_FENCE.defaultBlockState());
            // Solid jambs seal the diagonal gaps between thin door planes and fence posts.
            for(int x:new int[]{m-2,m+1})for(int z=0;z<=2;z++)for(int y=0;y<=2;y++)put(b,x,y,z,Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            for(int z:new int[]{0,2})for(int x:new int[]{m-1,m}){
                var door=Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH).setValue(DoorBlock.HINGE,x==m-1?DoorHingeSide.LEFT:DoorHingeSide.RIGHT);
                put(b,x,0,z,door.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));put(b,x,1,z,door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
                put(b,x,2,z,Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            // Raised supplies are only in the service strip, behind the paddock partition.
            if(1<m-2)put(b,1,0,1,Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON,3));
            if(w-2>m+1)put(b,w-2,0,1,Blocks.BARREL.defaultBlockState());
            int start=kind==Kind.HORSE?0:d-4;
            for(int x:new int[]{0,w-1})for(int z:new int[]{Math.max(3,start),d-1})for(int y=0;y<3;y++)put(b,x,y,z,Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            roof(b,w,d,start,kind==Kind.HORSE);
            if(kind==Kind.CHICKEN){
                for(int x=0;x<w;x++)for(int z=0;z<d;z++)if(!b.containsKey(new BlockPos(x,2,z)))put(b,x,2,z,Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF,Half.TOP));
                for(int x=1;x<=2;x++)put(b,x,0,d-2,Blocks.HAY_BLOCK.defaultBlockState());
            }else for(int x=2;x<w-2;x++)put(b,x,0,d-2,Blocks.YELLOW_CARPET.defaultBlockState());
        }
        // Worldgen writes without neighbor updates, so author physical fence joins explicitly.
        for(var entry:b.entrySet())if(entry.getValue().getBlock() instanceof FenceBlock){var state=entry.getValue();for(var side:Direction.Plane.HORIZONTAL){var next=b.get(entry.getKey().relative(side));boolean connected=next!=null&&(next.getBlock() instanceof FenceBlock||next.getBlock() instanceof RotatedPillarBlock||next.is(Blocks.SPRUCE_PLANKS));state=state.setValue(switch(side){case NORTH->FenceBlock.NORTH;case SOUTH->FenceBlock.SOUTH;case EAST->FenceBlock.EAST;case WEST->FenceBlock.WEST;default->throw new IllegalStateException();},connected);}entry.setValue(state);}
        var props=b.entrySet().stream().map(e->new GensokyoVillageDecorations.Prop(old.origin().offset(e.getKey()),e.getValue())).toList();
        var group=GensokyoVillageDecorations.orient(old.house(),"livestock_"+kind.name().toLowerCase(Locale.ROOT),old.origin(),props,w,d,facing,false);
        var outer=new ArrayList<BlockPos>();var inner=new ArrayList<BlockPos>();var stock=new ArrayList<BlockPos>();
        if(kind!=Kind.HAY){for(int x:new int[]{m-1,m}){outer.add(transform(old.origin(),old.width(),old.depth(),facing,x,0,0));inner.add(transform(old.origin(),old.width(),old.depth(),facing,x,0,2));}
            int count=kind==Kind.HORSE?2:kind==Kind.CHICKEN?5:3;for(int n=0;n<count;n++)stock.add(transform(old.origin(),old.width(),old.depth(),facing,2+n%(w-4),0,4+n/(w-4)));}
        return new Planned(old,group,new Site(kind,old.origin(),old.width(),old.depth(),facing,outer,inner,stock));
    }
    private static void roof(Map<BlockPos,BlockState>b,int w,int d,int start,boolean sealed){
        for(int x=0;x<w;x++){int y=x>=2&&x<w-2?4:3;for(int z=start;z<d;z++){
            put(b,x,y,z,Blocks.SPRUCE_SLAB.defaultBlockState());
            if(y==4&&(x==2||x==w-3||sealed&&(z==start||z==d-1)))put(b,x,3,z,Blocks.SPRUCE_PLANKS.defaultBlockState());
            if(sealed&&(z==start||z==d-1))put(b,x,2,z,Blocks.SPRUCE_PLANKS.defaultBlockState());
        }}
    }
    private static void put(Map<BlockPos,BlockState>b,int x,int y,int z,BlockState s){b.put(new BlockPos(x,y,z),s);}
    private static List<BlockPos> allDoors(Site s){var result=new ArrayList<>(s.outerDoors());result.addAll(s.innerDoors());return result;}
    void placed(ChunkAccess chunk,GensokyoVillageDecorations.Group group){for(var p:plans)if(p.group()==group)GensokyoStructureChunkState.mark(chunk,p.site().marker());}
    private boolean active(Site s){var c=level.getChunkSource().getChunkNow(s.origin().getX()>>4,s.origin().getZ()>>4);return c!=null&&GensokyoStructureChunkState.has(c,s.marker());}
    public boolean contains(BlockPos p){return plans.stream().anyMatch(s->s.site().kind()!=Kind.HAY&&s.site().contains(p)&&active(s.site()));}
    private boolean intactDoors(Site s){for(var p:allDoors(s))for(int y=0;y<=1;y++){var state=level.getBlockState(p.above(y));if(!state.is(Blocks.SPRUCE_DOOR)||state.getValue(DoorBlock.HALF)!=(y==0?DoubleBlockHalf.LOWER:DoubleBlockHalf.UPPER))return false;}return true;}
    public void doorOpened(BlockPos pos){var s=doors.get(pos);if(s==null||!active(s)||!intactDoors(s))return;var lower=level.getBlockState(pos).getValue(DoorBlock.HALF)==DoubleBlockHalf.UPPER?pos.below():pos;
        boolean outer=s.outerDoors().contains(lower);
        // Interlock alone is insufficient: an animal could follow a keeper into the buffer,
        // then leave when the keeper switches doors. Keep the exterior shut while occupied.
        if(outer&&bufferOccupied(s)){close(s.outerDoors());return;}
        close(outer?s.innerDoors():s.outerDoors());
    }
    private boolean bufferOccupied(Site s){
        var positions=allDoors(s);int minX=positions.stream().mapToInt(BlockPos::getX).min().orElseThrow(),maxX=positions.stream().mapToInt(BlockPos::getX).max().orElseThrow();
        int minZ=positions.stream().mapToInt(BlockPos::getZ).min().orElseThrow(),maxZ=positions.stream().mapToInt(BlockPos::getZ).max().orElseThrow();
        var box=new AABB(minX,s.origin().getY(),minZ,maxX+1,s.origin().getY()+2.5,maxZ+1);
        return !level.getEntitiesOfClass(AgeableMob.class,box,animal->animal.isAlive()).isEmpty();
    }
    private void close(List<BlockPos> positions){for(var p:positions){var state=level.getBlockState(p);((DoorBlock)state.getBlock()).setOpen(null,level,state,p,false);}}
    public UUID stockId(Site s,int slot){return UUID.nameUUIDFromBytes((level.dimension().identifier()+":"+level.getSeed()+":"+s.marker()+":"+slot).getBytes(StandardCharsets.UTF_8));}
    void tick(){int budget=4;for(var plan:plans){var s=plan.site();if(s.kind()==Kind.HAY||!active(s))continue;var chunk=level.getChunkSource().getChunkNow(s.origin().getX()>>4,s.origin().getZ()>>4);
        if(!level.isPositionEntityTicking(s.origin())||GensokyoStructureChunkState.has(chunk,s.marker()+"-stock"))continue;
        if(!intactDoors(s)||plan.group().props().stream().anyMatch(p->!p.state().isAir()&&p.pos().getY()>=s.origin().getY()&&!(p.state().getBlock() instanceof DoorBlock)&&!level.getBlockState(p.pos()).is(p.state().getBlock())))continue;
        boolean complete=true;for(int n=0;n<s.stock().size();n++){String marker=s.marker()+"-animal-"+n;if(GensokyoStructureChunkState.has(chunk,marker))continue;if(budget<=0){complete=false;continue;}
            var uuid=stockId(s,n);if(level.getEntity(uuid)!=null){GensokyoStructureChunkState.mark(chunk,marker);continue;}
            var type=switch(s.kind()){case HORSE->EntityType.HORSE;case PIG->EntityType.PIG;case COW->EntityType.COW;case SHEEP->EntityType.SHEEP;case CHICKEN->EntityType.CHICKEN;default->throw new IllegalStateException();};
            var animal=type.create(level,EntitySpawnReason.STRUCTURE);if(animal==null){complete=false;continue;}
            var p=s.stock().get(n);animal.snapTo(p.getX()+.5,p.getY()+.1,p.getZ()+.5,0,0);animal.finalizeSpawn(level,level.getCurrentDifficultyAt(p),EntitySpawnReason.STRUCTURE,null);animal.setUUID(uuid);animal.setPersistenceRequired();
            if(n==s.stock().size()-1&&animal instanceof AgeableMob ageable)ageable.setAge(-24000);
            if(level.noCollision(animal)&&level.addFreshEntity(animal)){GensokyoStructureChunkState.mark(chunk,marker);budget--;}else complete=false;
        }if(complete)GensokyoStructureChunkState.mark(chunk,s.marker()+"-stock");
    }}
}

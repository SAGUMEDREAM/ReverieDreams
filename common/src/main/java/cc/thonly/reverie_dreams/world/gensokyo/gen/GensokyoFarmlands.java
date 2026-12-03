package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.base.AbstractCropBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDCropBlocks;
import cc.thonly.reverie_dreams.block.bundle.CropBlockBundle;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoFarmlandTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/** Fixed surveyed fields, world-seeded crops, and graded approaches. Writes only during FEATURES. */
final class GensokyoFarmlands {
    private final GensokyoMapData map;
    private final boolean[] authoredColumns;
    private final int x0,z0,width,depth;
    private final byte[] kinds;
    private final short[] parcels,grades;
    private final BlockState[] crops;
    private final List<GensokyoMapData.Anchor> anchors;
    private static final String MARKER="human-farmland-v1";

    record FarmBuilding(String id,String variant,int x,int y,int z,int rotation,int width,int depth) {}
    record Layout(int x0,int z0,int width,int depth,byte[] kinds,short[] parcels,short[] grades,List<FarmBuilding> buildings) {}
    private record Cached(String key,Layout layout) {}
    private static java.lang.ref.SoftReference<Cached> cachedLayout = new java.lang.ref.SoftReference<>(null);

    private static synchronized Layout layout(ServerLevel level,GensokyoMapData map) throws IOException {
        byte[] bytes;
        try(var resource=level.getServer().getResourceManager().getResourceOrThrow(Identifier.parse("reverie_dreams:gensokyo/human_farmland.bin.gz")).open()) {
            bytes=resource.readNBytes(16_000_001);
            if(bytes.length>16_000_000)throw new IOException("Farmland resource too large");
        }
        String key=com.google.common.hash.Hashing.sha256().hashBytes(bytes)+"|"+map.mapVersion()+"|"+map.originX()+"|"+map.originZ()+"|"+map.width()+"|"+map.depth()+"|"+map.worldHeight()+"|"+map.minY()+"|"+map.seaLevel();
        Cached cached=cachedLayout.get();
        if(cached!=null&&cached.key().equals(key))return cached.layout();
        Layout result=decode(bytes,map);
        cachedLayout=new java.lang.ref.SoftReference<>(new Cached(key,result));
        return result;
    }

    static Layout decode(byte[] bytes,GensokyoMapData map) throws IOException {
        try(var in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(new ByteArrayInputStream(bytes))))) {
            if(in.readInt()!=0x52444632)throw new IOException("Invalid farmland header; regenerate the farm resource");
            int version=in.readInt(),sourceSea=in.readInt();String survey=in.readUTF();
            int x0=in.readInt(),z0=in.readInt(),width=in.readInt(),depth=in.readInt();
            if(version!=map.mapVersion())throw new IOException("Farmland plan needs regeneration for map version "+map.mapVersion()+" (plan "+version+")");
            if(width<=0||depth<=0||(long)width*depth>16_000_000||!map.contains(x0,z0)||!map.contains(x0+width-1,z0+depth-1))throw new IOException("Invalid farmland extent");
            if(!survey.equals(GensokyoFarmlandTerrain.fingerprint(map,x0,z0,width,depth)))throw new IOException("Farmland does not match current terrain/roads");
            byte[] kinds=new byte[width*depth];short[] parcels=new short[kinds.length],grades=new short[kinds.length];
            int count=in.readInt(),end=0;
            if(count<0||count>kinds.length)throw new IOException("Invalid farmland run count");
            for(int r=0;r<count;r++) {
                int start=in.readInt(),length=in.readInt(),kind=in.readUnsignedByte(),parcel=in.readUnsignedShort(),y=in.readUnsignedShort()+map.seaLevel()-sourceSea;
                if(start<end||length<=0||(long)start+length>kinds.length||kind<1||kind>7||parcel>4095||y<map.minY()+4||y>=map.minY()+map.worldHeight()-40||(kind==1&&parcel==0))throw new IOException("Invalid farmland run");
                end=start+length;Arrays.fill(kinds,start,end,(byte)kind);Arrays.fill(parcels,start,end,(short)parcel);Arrays.fill(grades,start,end,(short)y);
            }
            int buildings=in.readInt();if(buildings<0||buildings>128)throw new IOException("Invalid farm building count");
            var proposed=new ArrayList<FarmBuilding>();
            for(int b=0;b<buildings;b++) {
                String id=in.readUTF(),variant=in.readUTF();int x=in.readInt(),y=in.readInt()+map.seaLevel()-sourceSea,z=in.readInt(),rotation=in.readInt(),w=in.readInt(),d=in.readInt();
                if(!List.of("F1","F2","F3","F4","W1","W2").contains(variant)||rotation<0||rotation>3||w<1||d<1||y<map.minY()+4||y>=map.minY()+map.worldHeight()-40)throw new IOException("Invalid farm building");
                proposed.add(new FarmBuilding(id,variant,x,y,z,rotation,w,d));
            }
            if(in.read()!=-1)throw new IOException("Excess farmland data");
            return new Layout(x0,z0,width,depth,kinds,parcels,grades,List.copyOf(proposed));
        }
    }

    GensokyoFarmlands(ServerLevel level,GensokyoMapData map,Collection<BoundingBox> authored) {
        this.map=map;
        final Layout layout;
        try { layout=layout(level,map); } catch(IOException failure) { throw new IllegalStateException("Cannot load human farmland",failure); }
        x0=layout.x0();z0=layout.z0();width=layout.width();depth=layout.depth();
        // Only exclusions vary per catalogue. Never mutate shared parcel/grade arrays.
        kinds=layout.kinds().clone();parcels=layout.parcels();grades=layout.grades();
        authoredColumns=new boolean[kinds.length];
        int lowestGrade=Integer.MAX_VALUE;
        for(int i=0;i<kinds.length;i++)if(kinds[i]!=0)lowestGrade=Math.min(lowestGrade,grades[i]);
        for(var b:authored) {
            // Deep structures cannot overwrite the surveyed fields or their foundations.
            if(b.maxY()<lowestGrade-4)continue;
            int left=Math.max(0,b.minX()-2-x0),right=Math.min(width-1,b.maxX()+2-x0);
            int top=Math.max(0,b.minZ()-2-z0),bottom=Math.min(depth-1,b.maxZ()+2-z0);
            if(left<=right)for(int z=top;z<=bottom;z++)Arrays.fill(authoredColumns,left+z*width,right+z*width+1,true);
        }
        var proposed=new ArrayList<GensokyoMapData.Anchor>();
        for(var b:layout.buildings()) {
            var rot=Rotation.values()[b.rotation()];
            for(int a=0;a<b.width();a++)for(int c=0;c<b.depth();c++) {
                var p=new BlockPos(a,0,c).rotate(rot).offset(b.x(),b.y(),b.z());
                if(protectedColumn(p.getX(),p.getZ())||road(p.getX(),p.getZ()))throw new IllegalStateException("Farm building "+b.id()+" overlaps authored geometry or road at "+p);
            }
            proposed.add(new GensokyoMapData.Anchor(Identifier.parse("reverie_dreams:"+b.id()),"template",
                    Identifier.parse("reverie_dreams:gensokyo/human_village_farm_"+b.variant().toLowerCase(Locale.ROOT)),null,new BlockPos(b.x(),b.y(),b.z()),rot.name(),"NONE",1,1));
        }
        anchors=List.copyOf(proposed);
        int[] areas=new int[4096];
        for(int i=0;i<kinds.length;i++)if(kinds[i]!=0) {
            int x=x0+i%width,z=z0+i/width;
            // Paths must reach the pavement through its setback; fields still keep the full buffer.
            if(protectedColumn(x,z)||(kinds[i]!=7&&((kinds[i]==3||kinds[i]==4)
                    ?roadColumn(x,z)&&!map.surfaceStateAt(x,z).is(Blocks.GRASS_BLOCK):road(x,z))))kinds[i]=0;
            if(kinds[i]==1)areas[parcels[i]]++;
        }
        crops=allocate(level.getSeed(),areas);
    }

    List<GensokyoMapData.Anchor> anchors(){return anchors;}
    private int index(int x,int z){x-=x0;z-=z0;return x<0||z<0||x>=width||z>=depth?-1:x+z*width;}
    boolean reserved(BlockPos pos) {
        int i=index(pos.getX(),pos.getZ());return i>=0&&kinds[i]!=0&&pos.getY()>=grades[i]-4&&pos.getY()<=grades[i]+40;
    }
    boolean fieldPathAtGrade(BlockPos pos) {
        int i = index(pos.getX(), pos.getZ());
        return i >= 0 && kinds[i] == 3 && grades[i] == pos.getY();
    }
    private boolean protectedColumn(int x,int z) {
        int i=index(x,z);return i>=0&&authoredColumns[i];
    }
    private boolean road(int x,int z) {
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++) {
            if(Math.abs(dx)+Math.abs(dz)>2)continue;
            if(roadColumn(x+dx,z+dz))return true;
        }
        return false;
    }
    private boolean roadColumn(int x,int z) {
        if(map.roads().pavementY(x,z)!=Short.MIN_VALUE)return true;
        int surface=map.surfaceIndexAt(x,z);return surface>=15&&surface<=23;
    }
    void generate(ChunkAccess chunk) {
        if(GensokyoStructureChunkState.has(chunk,MARKER))return;
        int bx=chunk.getPos().getMinBlockX(),bz=chunk.getPos().getMinBlockZ();
        var p=new BlockPos.MutableBlockPos();boolean changed=false;
        for(int dz=0;dz<16;dz++)for(int dx=0;dx<16;dx++) {
            int x=bx+dx,z=bz+dz,i=index(x,z);if(i<0||kinds[i]==0)continue;
            int kind=kinds[i],y=grades[i],old=map.heightAt(x,z);changed=true;
            if(kind==7) {
                // A covered culvert changes only the subsurface. Keep pavement, shoulders and headroom intact.
                int pavement=map.roads().pavementY(x,z);if(pavement!=Short.MIN_VALUE)y=Math.min(y,pavement);
                put(chunk,p,x,y-2,z,Blocks.CLAY.defaultBlockState());put(chunk,p,x,y-1,z,Blocks.WATER.defaultBlockState());continue;
            }
            for(int yy=Math.min(old,y)-3;yy<=y;yy++)put(chunk,p,x,yy,z,Blocks.DIRT.defaultBlockState());
            for(int yy=y+1;yy<=Math.max(old+16,y+4);yy++)put(chunk,p,x,yy,z,Blocks.AIR.defaultBlockState());
            if(kind==2||kind==4) {
                int waterY=kind==4?y-1:y;
                put(chunk,p,x,waterY-1,z,Blocks.CLAY.defaultBlockState());
                put(chunk,p,x,waterY,z,Blocks.WATER.defaultBlockState());
                if(kind==4)put(chunk,p,x,y,z,Blocks.SPRUCE_PLANKS.defaultBlockState());
            }else if(kind==1) {
                put(chunk,p,x,y,z,RDBlocks.PADDY_FIELD.asBlock().defaultBlockState());put(chunk,p,x,y+1,z,crops[parcels[i]]);
            }else {
                long hash=mix(((long)(x>>2)<<32)^(z>>2));
                Block ground=kind==3?(Math.floorMod(hash,13)==0?Blocks.COBBLESTONE:Math.floorMod(hash,5)==0?Blocks.COARSE_DIRT:Blocks.DIRT_PATH)
                        :kind==6?(Math.floorMod(hash,7)==0?Blocks.COARSE_DIRT:Blocks.GRASS_BLOCK):Blocks.GRASS_BLOCK;
                put(chunk,p,x,y,z,ground.defaultBlockState());
            }
        }
        if(changed)GensokyoStructureChunkState.mark(chunk,MARKER);
    }
    private static void put(ChunkAccess chunk,BlockPos.MutableBlockPos p,int x,int y,int z,BlockState state){chunk.setBlockState(p.set(x,y,z),state,0);}

    static long mix(long v){v+=0x9e3779b97f4a7c15L;v=(v^(v>>>30))*0xbf58476d1ce4e5b9L;v=(v^(v>>>27))*0x94d049bb133111ebL;return v^(v>>>31);}
    static int[] categories(long seed,int[] areas) {
        var order=new ArrayList<Integer>();long total=0;for(int i=1;i<areas.length;i++)if(areas[i]>0){order.add(i);total+=areas[i];}
        order.sort((a,b)->{int c=Long.compareUnsigned(mix(seed^mix(a)),mix(seed^mix(b)));return c!=0?c:Integer.compare(a,b);});
        int first=boundary(order,areas,total*.70),second=boundary(order,areas,total*.95);
        var result=new int[areas.length];Arrays.fill(result,-1);
        for(int n=0;n<order.size();n++)result[order.get(n)]=n<first?0:n<second?1:2;
        return result;
    }
    private static int boundary(List<Integer> order,int[] areas,double target) {
        long sum=0;double error=target;int result=0;
        for(int i=0;i<order.size();i++){sum+=areas[order.get(i)];double next=Math.abs(sum-target);if(next<error){error=next;result=i+1;}}
        return result;
    }
    private static BlockState[] allocate(long seed,int[] areas) {
        CropBlockBundle.Entry[] mod={RDCropBlocks.CHILL,RDCropBlocks.CUCUMBER,RDCropBlocks.GRAPE,RDCropBlocks.ONION,RDCropBlocks.RED_BEANS,RDCropBlocks.TOMATO,
                RDCropBlocks.TOON,RDCropBlocks.WHITE_RADISH,RDCropBlocks.SWEET_POTATO,RDCropBlocks.BROCCOLI,RDCropBlocks.SOY_BEANS};
        Block[] vanilla={Blocks.WHEAT,Blocks.CARROTS,Blocks.POTATOES,Blocks.BEETROOTS};var result=new BlockState[areas.length];var category=categories(seed,areas);
        for(int i=1;i<areas.length;i++)if(areas[i]>0) {
            long hash=mix(seed^mix(i)^0x63726f70L),age=mix(seed^mix(i)^0x616765L);
            Block block=switch(category[i]){case 0->RDCropBlocks.RICE.getCropBlock().asBlock();case 1->mod[(int)Long.remainderUnsigned(hash,mod.length)].getCropBlock().asBlock();default->vanilla[(int)Long.remainderUnsigned(hash,vanilla.length)];};
            if(block instanceof AbstractCropBlock crop)result[i]=crop.withAge(crop.getMaxAge()-(int)Long.remainderUnsigned(age,Math.min(3,crop.getMaxAge()+1)));
            else {var crop=(CropBlock)block;result[i]=crop.getStateForAge(crop.getMaxAge()-(int)Long.remainderUnsigned(age,3));}
        }
        return result;
    }
}

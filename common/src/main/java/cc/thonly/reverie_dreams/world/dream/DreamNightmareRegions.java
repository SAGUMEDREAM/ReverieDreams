package cc.thonly.reverie_dreams.world.dream;

import net.minecraft.core.BlockPos;

/** Shared seeded region policy for hints, biomes and generation. One cell in each 5 by 4 sector. */
public final class DreamNightmareRegions {
    private DreamNightmareRegions() {}
    public static boolean cell(long seed,int cellX,int cellZ) {
        if(Math.abs((long)cellX)<=1 && Math.abs((long)cellZ)<=1)return false;
        int sx=Math.floorDiv(cellX,5),sz=Math.floorDiv(cellZ,4);
        long hash=mix(seed ^ sx*341873128712L ^ sz*132897987541L ^ 0x4E494748544D4152L);
        int chosen=(int)Math.floorMod(hash,20);
        return Math.floorMod(cellX,5)==chosen%5 && Math.floorMod(cellZ,4)==chosen/5;
    }
    public static boolean at(long seed,int x,int z) {
        return cell(seed,Math.floorDiv(x+256,512),Math.floorDiv(z+256,512));
    }
    public static BlockPos nearest(long seed,BlockPos from) {
        int cx=Math.floorDiv(from.getX()+256,512),cz=Math.floorDiv(from.getZ()+256,512);
        BlockPos best=null;double distance=Double.POSITIVE_INFINITY;
        for(int x=cx-10;x<=cx+10;x++)for(int z=cz-8;z<=cz+8;z++) {
            if(!cell(seed,x,z))continue;
            BlockPos pos=new BlockPos(x*512,128,z*512);
            double d=Math.hypot((double)pos.getX()-from.getX(),(double)pos.getZ()-from.getZ());
            if(d<distance){best=pos;distance=d;}
        }
        if(best==null)throw new IllegalStateException("No nightmare sector in bounded hint search");
        // Rank regions without building their scenes. Only resolve the winning region,
        // whose entrance is displaced from the cell centre and rotated with the court.
        return DreamArchipelagoLayout.modules(seed, DreamLandmarks.cell(best.getX()), DreamLandmarks.cell(best.getZ()))
                .stream().filter(m -> m.scene().id().equals("nightmare_sealed_court"))
                .findFirst().orElseThrow().landing();
    }
    private static long mix(long value){value=(value^value>>>30)*0xBF58476D1CE4E5B9L;value=(value^value>>>27)*0x94D049BB133111EBL;return value^value>>>31;}
}

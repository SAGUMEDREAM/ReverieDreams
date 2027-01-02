package cc.thonly.reverie_dreams.fabric.datagen;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** External MC walking access to the author's lower outer maintenance ring, without removing authored blocks. */
final class FurnaceAccessTemplate {
    private static final BlockPos ORIGIN=new BlockPos(3869,46,7665);
    private final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();
    private final Set<BlockPos> original=new HashSet<>();

    static CompoundTag create()throws IOException {
        var access=new FurnaceAccessTemplate();
        var furnace=OldHellStructureTemplates.original("nuclear_fusion_furnace");
        var palette=furnace.getListOrEmpty("palette");
        for(var value:furnace.getListOrEmpty("blocks"))if(value instanceof CompoundTag b) {
            String name=palette.getCompoundOrEmpty(b.getIntOr("state",0)).getStringOr("Name","");
            if(!List.of("minecraft:air","minecraft:cave_air","minecraft:void_air").contains(name)) {
                var p=b.getListOrEmpty("pos");access.original.add(new BlockPos(3880+p.getIntOr(0,0),48+p.getIntOr(1,0),7688+p.getIntOr(2,0)));
            }
        }
        access.build();return access.export();
    }

    private void build() {
        // Branch from the previously reached viewing platform, then turn onto a gradual outside stair.
        for(int x=3874;x<=3920;x++)for(int z=7666;z<=7670;z++)deck(x,48,z,x<3912&&(z==7666||z==7670));
        // The terrain landing owns the outside edge here. An inner bridge rail would cut
        // across both the diagonal approach and the turn toward the maintenance bridge.
        for(int x=3918;x<=3922;x++)for(int z=7668;z<=7672;z++)deck(x,48,z,false);
        for(int x=3872;x<=3876;x++)for(int z=7668;z<=7718;z++) {
            int y=48+Math.max(0,Math.min(24,(z-7670)/2));
            boolean edge=(x==3872||x==3876)&&z>=7671;
            deck(x,y,z,edge);
            if(!edge&&z>=7671&&z<7718&&Math.floorMod(z-7670,2)==1)
                set(x,y+1,z,Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
            if(z%8==6)for(int yy=48;yy<y;yy++)set(x,yy,z,Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        // Top landing; a short bridge steps over the existing low rim, then drops onto its clear walking strip.
        for(int x=3872;x<=3880;x++)for(int z=7715;z<=7721;z++) {
            // Retain the last three gradual stair rows beneath the projecting landing shoulders.
            if(x>=3873&&x<=3875&&z<7718)continue;
            deck(x,72,z,(x==3872||z==7715||z==7721)&&!(x>=3873&&x<=3875&&z==7715));
        }
        for(int x=3878;x<=3896;x++)for(int z=7716;z<=7720;z++)deck(x,72,z,z==7716||z==7720);
        for(int z=7717;z<=7719;z++) {
            set(3897,72,z,Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST));
            set(3898,71,z,Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST));
        }
        // Reinforced supports stay outside the original core and give the bridge an actual load path.
        for(int x:new int[]{3874,3888})for(int y=48;y<72;y++)set(x,y,7718,Blocks.POLISHED_BLACKSTONE_BRICKS);
        set(3879,73,7720,Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.NORTH));
        for(var p:List.of(new BlockPos(3880,49,7666),new BlockPos(3892,49,7666),new BlockPos(3904,49,7666),
                new BlockPos(3872,51,7676),new BlockPos(3872,57,7688),new BlockPos(3872,63,7700),new BlockPos(3872,69,7712),new BlockPos(3886,73,7716))) {
            set(p.getX(),p.getY(),p.getZ(),Blocks.POLISHED_BLACKSTONE_BRICKS);
            set(p.getX(),p.getY()+1,p.getZ(),Blocks.LANTERN);
        }
    }

    private void deck(int x,int y,int z,boolean rail) {
        set(x,y-1,z,Blocks.POLISHED_BLACKSTONE_BRICKS);set(x,y,z,Blocks.POLISHED_BLACKSTONE_BRICKS);
        for(int h=1;h<=4;h++)set(x,y+h,z,Blocks.AIR);
        if(rail)set(x,y+1,z,Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
    }
    private void set(int x,int y,int z,Block block){set(x,y,z,block.defaultBlockState());}
    private void set(int x,int y,int z,BlockState state) {
        var world=new BlockPos(x,y,z);
        if(!original.contains(world))blocks.put(world.subtract(ORIGIN),state);
    }
    private static ListTag pos(int x,int y,int z) {var p=new ListTag();p.add(IntTag.valueOf(x));p.add(IntTag.valueOf(y));p.add(IntTag.valueOf(z));return p;}
    private CompoundTag export()throws IOException {
        var root=new CompoundTag();var palette=new ListTag();var list=new ListTag();var indices=new LinkedHashMap<BlockState,Integer>();
        blocks.forEach((p,state)->{
            int index=indices.computeIfAbsent(state,s->{palette.add(NbtUtils.writeBlockState(s));return indices.size();});
            var entry=new CompoundTag();entry.put("pos",pos(p.getX(),p.getY(),p.getZ()));entry.putInt("state",index);
            if(state.is(Blocks.BARREL)) {
                var nbt=new CompoundTag();nbt.putString("id","minecraft:barrel");
                nbt.putString("LootTable","reverie_dreams:chest/gensokyo/furnace_walkway");entry.put("nbt",nbt);
            }
            list.add(entry);
        });
        root.putInt("DataVersion",SharedConstants.getCurrentVersion().dataVersion().version());
        root.put("size",pos(54,31,57));root.put("palette",palette);root.put("blocks",list);root.put("entities",new ListTag());
        String hash=GensokyoTemplateSources.fingerprint(root);
        var metadata=new CompoundTag();metadata.putInt("version",1);metadata.putInt("content_version",2);metadata.putInt("actors_version",1);
        metadata.putString("source_sha256",hash);metadata.putString("content_sha256",hash);metadata.put("size",pos(54,31,57));
        root.put("reverie_structure_metadata",metadata);return root;
    }
}

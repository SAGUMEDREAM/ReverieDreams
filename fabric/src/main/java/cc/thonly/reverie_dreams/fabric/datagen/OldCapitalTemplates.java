package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.block.decor.TatamiBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopCounterBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopConnections;
import net.minecraft.core.HolderLookup;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/** TH11 stage 3's tiled street frontage; room dimensions and supplies are Minecraft adaptations. */
final class OldCapitalTemplates {
    final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    final Map<BlockPos, CompoundTag> data = new LinkedHashMap<>();
    private static final int CONTENT_VERSION = 10;
    private static final int MARKET_CONTENT_VERSION = 11;
    int width=19,depth=19,height=14,wallHeight=5;

    static Map<String, CompoundTag> create(HolderLookup.Provider registries) throws IOException {
        var result = new LinkedHashMap<String,CompoundTag>();
        for (String kind : List.of("house","residence","residence_courtyard","residence_inn",
                "teahouse","workshop","market","brewery","storehouse","warehouse","longhouse","bathhouse")) {
            var b = new OldCapitalTemplates();
            b.width = switch (kind) {
                case "bathhouse", "longhouse" -> 27;
                case "house","residence","residence_inn","residence_courtyard" -> 19;
                default -> 23;
            };
            b.depth = switch (kind) {
                case "bathhouse" -> 27;
                case "brewery","warehouse","storehouse" -> 23;
                default -> 19;
            };
            b.wallHeight = switch (kind) {
                case "teahouse","residence_inn","warehouse" -> 8;
                case "residence","brewery","storehouse","bathhouse" -> 7;
                case "market","longhouse" -> 6;
                default -> 5;
            };
            b.height = switch (kind) {
                case "warehouse" -> 20;
                case "bathhouse" -> 19;
                case "brewery" -> 17;
                case "storehouse" -> 16;
                case "market","longhouse" -> 15;
                default -> 14;
            };
            OldCapitalStreetHouses.house(b,kind);
            if (!kind.equals("house")) b.furnish(switch (kind) {
                case "warehouse" -> "storehouse";
                case "market","brewery","storehouse","workshop","teahouse" -> kind;
                default -> "residence";
            }, registries);
            b.specialize(kind);
            if (kind.equals("warehouse") || kind.equals("storehouse")) OldCapitalPublicBuildings.fireproofStore(b);
            OldCapitalStreetHouses.frontage(b,kind);
            OldCapitalStreetHouses.upperFloor(b,kind);
            OldCapitalRoofs.cover(b,kind);
            result.put("old_capital_"+kind,b.export(kind.equals("market") ? MARKET_CONTENT_VERSION : CONTENT_VERSION));
        }
        var spring = new OldCapitalTemplates();
        OldCapitalPublicBuildings.springPavilion(spring);
        OldCapitalRoofs.cover(spring,"spring");
        result.put("former_capital/old_capital_spring_pavilion",spring.export());
        for (boolean kitchen : List.of(true,false)) {
            var shop = new OldCapitalTemplates();
            OldCapitalPublicBuildings.laneShop(shop,kitchen);
            OldCapitalRoofs.cover(shop,kitchen ? "grill" : "dyers");
            result.put(kitchen ? "former_capital/old_capital_grill" : "former_capital/old_capital_dyers",shop.export());
        }
        for (String kind : OldCapitalTownHouses.KINDS)
            result.put("former_capital/town_house_"+kind,OldCapitalTownHouses.build(kind).export());
        return result;
    }

    void noren(Block cloth) {
        for(int x:new int[]{width/2-5,width/2-4,width/2+4,width/2+5}) {
            set(x,3,2,Blocks.STRIPPED_DARK_OAK_LOG);
            set(x,3,1,cloth.defaultBlockState().setValue(WallBannerBlock.FACING,Direction.NORTH));
        }
    }

    void guestLoft(boolean storage) { OldCapitalInteriors.guestLoft(this, storage); }

    void bathDetails() { OldCapitalInteriors.bathDetails(this); }

    void furnish(String kind,HolderLookup.Provider registries) { OldCapitalInteriors.furnish(this, kind, registries); }

    void specialize(String kind) { OldCapitalInteriors.specialize(this, kind); }

    void bottleStand(int x,int z) { OldCapitalInteriors.bottleStand(this, x, z); }

    void workshop(int x,int y,int z,WorkshopKind kind) {set(x,y,z,RDJapaneseSet2Blocks.get(kind).asBlock());}

    void window(int x,int z,boolean alongX) {
        var screen=RDBlocks.SHOJI_PANE.asBlock().defaultBlockState()
                .setValue(BlockStateProperties.EAST,alongX).setValue(BlockStateProperties.WEST,alongX)
                .setValue(BlockStateProperties.NORTH,!alongX).setValue(BlockStateProperties.SOUTH,!alongX);
        for(int y=2;y<=3;y++) set(x,y,z,screen);
    }
    void set(int x,int y,int z,Block block){set(x,y,z,block.defaultBlockState());}
    void set(int x,int y,int z,BlockState state){blocks.put(new BlockPos(x,y,z),state);}
    static ListTag pos(int x,int y,int z){var p=new ListTag();p.add(IntTag.valueOf(x));p.add(IntTag.valueOf(y));p.add(IntTag.valueOf(z));return p;}
    private boolean hasMat(BlockPos pos, Block mat) {
        var state = blocks.get(pos);
        return state != null && state.is(mat);
    }

    private BlockState connectMat(BlockPos pos, BlockState state) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            state = state.setValue(TatamiBlock.property(side), hasMat(pos.relative(side), state.getBlock()));
        }
        for (var corner : TatamiBlock.Corner.values()) {
            state = state.setValue(corner.property, state.getValue(TatamiBlock.property(corner.first))
                    && state.getValue(TatamiBlock.property(corner.second))
                    && hasMat(pos.relative(corner.first).relative(corner.second), state.getBlock()));
        }
        return state;
    }

    private CompoundTag export() throws IOException {
        return export(CONTENT_VERSION);
    }

    private CompoundTag export(int contentVersion) throws IOException {
        if (blocks.size()!=width*height*depth) throw new IOException("Incomplete Old Capital volume");
        for (var p : blocks.keySet()) {
            if (p.getX()<0 || p.getX()>=width || p.getY()<0 || p.getY()>=height || p.getZ()<0 || p.getZ()>=depth)
                throw new IOException("Old Capital block outside template at "+p);
        }
        // Resolve the finished floor after walls and thresholds have replaced individual mats.
        blocks.replaceAll((pos, state) -> state.getBlock() instanceof TatamiBlock ? connectMat(pos, state) : state);
        // Templates bypass placement updates: resolve adjoining counters before exporting
        // so isolated worktops and the ends of serving rows retain their visible supports.
        for(var entry:blocks.entrySet())if(entry.getValue().getBlock() instanceof WorkshopCounterBlock) {
            var state=entry.getValue();
            for(int side=0;side<WorkshopConnections.DIRECTIONS.length;side++) {
                var neighbor=blocks.get(entry.getKey().relative(WorkshopConnections.DIRECTIONS[side]));
                state=state.setValue(WorkshopConnections.PROPERTIES[side],neighbor!=null&&neighbor.getBlock() instanceof WorkshopCounterBlock);
            }
            entry.setValue(state);
        }
        var root=new CompoundTag();var palette=new ListTag();var entries=new ListTag();
        var indices=new LinkedHashMap<BlockState,Integer>();
        blocks.forEach((p,state)->{
            int i=indices.computeIfAbsent(state,s->{palette.add(NbtUtils.writeBlockState(s));return indices.size();});
            var entry=new CompoundTag();entry.put("pos",pos(p.getX(),p.getY(),p.getZ()));entry.putInt("state",i);
            if(p.equals(new BlockPos(4,1,7))&&state.is(Blocks.BARREL)) {
                var data=new CompoundTag();data.putString("id","minecraft:barrel");
                data.putString("LootTable","reverie_dreams:chest/gensokyo/old_hell_supplies");entry.put("nbt",data);
            }
            if(data.containsKey(p))entry.put("nbt",data.get(p).copy());
            entries.add(entry);
        });
        root.putInt("DataVersion",SharedConstants.getCurrentVersion().dataVersion().version());
        root.put("size",pos(width,height,depth));root.put("palette",palette);root.put("blocks",entries);root.put("entities",new ListTag());
        String sourceHash=GensokyoTemplateSources.fingerprint(root);
        var metadata=new CompoundTag();metadata.putInt("version",1);metadata.putInt("content_version",contentVersion);metadata.putInt("actors_version",1);
        metadata.putString("source_sha256",sourceHash);metadata.putString("content_sha256",sourceHash);metadata.put("size",pos(width,height,depth));
        root.put("reverie_structure_metadata",metadata);
        return root;
    }
}

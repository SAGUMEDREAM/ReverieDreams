package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopDeskBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopCounterBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopConnections;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/** TH11 stage 3's tiled street frontage; room dimensions and supplies are Minecraft adaptations. */
final class OldCapitalTemplates {
    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private final Map<BlockPos, CompoundTag> data = new LinkedHashMap<>();
    private int contentVersion=5;
    private int width=19,depth=19,height=14,wallHeight=5;

    static Map<String, CompoundTag> create(HolderLookup.Provider registries) throws IOException {
        var home = new OldCapitalTemplates();
        home.house("house");
        home.frontage("house");
        var result=new LinkedHashMap<String,CompoundTag>();
        result.put("old_capital_house",home.export());
        for(String kind:List.of("residence","teahouse","workshop","storehouse")) {
            var building=new OldCapitalTemplates();
            building.width=kind.equals("residence")?19:23;
            building.depth=kind.equals("storehouse")?23:19;
            building.height=building.depth==23?16:14;
            building.house(kind);building.furnish(kind,registries);
            building.frontage(kind);
            if (kind.equals("teahouse")) building.diningGallery();
            if (kind.equals("storehouse")) building.fireproofStore();
            result.put("old_capital_"+kind,building.export());
        }
        for(String kind:List.of("market","brewery","bathhouse","longhouse","warehouse")) {
            var building=new OldCapitalTemplates();
            building.width=kind.equals("bathhouse")||kind.equals("longhouse")?27:23;
            building.depth=kind.equals("bathhouse")?27:kind.equals("brewery")||kind.equals("warehouse")?23:19;
            building.wallHeight=kind.equals("warehouse")?8:5;
            building.height=building.wallHeight+(building.depth-5)/2+3;
            building.house(kind);
            building.furnish(switch(kind) {
                case "market","brewery" -> kind;
                case "warehouse" -> "storehouse";
                default -> "residence";
            },registries);
            building.specialize(kind);
            if (kind.equals("market")) building.marketHall();
            if (kind.equals("brewery")) building.brewingRoof();
            if (kind.equals("bathhouse")) building.bathingCourt();
            if (kind.equals("warehouse")) building.fireproofStore();
            building.frontage(kind);
            result.put("old_capital_"+kind,building.export());
        }
        for(String kind:List.of("courtyard","inn")) {
            var homeVariant=new OldCapitalTemplates();
            homeVariant.house("house");
            homeVariant.furnish("residence",registries);
            if(kind.equals("courtyard"))homeVariant.courtyardHouse();
            else homeVariant.travelInn();
            result.put("old_capital_residence_"+kind,homeVariant.export());
        }
        var spring = new OldCapitalTemplates();
        spring.springPavilion();
        result.put("former_capital/old_capital_spring_pavilion",spring.export());
        for(boolean kitchen : List.of(true,false)) {
            var shop = new OldCapitalTemplates();
            shop.laneShop(kitchen);
            result.put(kitchen ? "former_capital/old_capital_grill" : "former_capital/old_capital_dyers",shop.export());
        }
        return result;
    }

    // The teahouse has a dining gallery over an open serving floor. The narrower
    // upper storey leaves a covered balcony along the street.
    private void diningGallery() {
        contentVersion=6;
        int rear = depth - 5;
        for (int x=0; x<width; x++) for (int z=1; z<depth; z++) {
            for (int y=5; y<height; y++) set(x,y,z,Blocks.AIR);
        }
        guestLoft(false);
        for (int x=2; x<width-2; x++) {
            for (int z=3; z<=rear; z++) {
                if (x>=5 && x<=6 && z>=7 && z<=10) continue;
                set(x,4,z,Blocks.SPRUCE_PLANKS);
            }
            set(x,5,3,Blocks.DARK_OAK_FENCE.defaultBlockState()
                    .setValue(FenceBlock.EAST,x<width-3).setValue(FenceBlock.WEST,x>2));
        }
        for (int x=2; x<width-2; x++) for (int z=6; z<=rear; z++) {
            if (x!=2 && x!=width-3 && z!=6 && z!=rear) continue;
            boolean post = (z==6 || z==rear) && (x-2)%6==0 || x==width-3 || x==2;
            for (int y=5; y<=8; y++) {
                Block wall = post ? Blocks.STRIPPED_SPRUCE_LOG : RDBlocks.SHIKKUI_BLOCK.asBlock();
                if (z==6 && !post && y>=6 && y<=7) wall=Blocks.SPRUCE_FENCE;
                set(x,y,z,wall);
            }
        }
        for(int y=5;y<=7;y++) set(width/2,y,6,Blocks.AIR);
        for(int x:new int[]{8,width-7}) {
            set(x,5,11,Blocks.DARK_OAK_SLAB);
            set(x,5,10,Blocks.RED_CARPET);
            set(x,5,12,Blocks.RED_CARPET);
        }
        for(int x=0;x<width;x++) for(int z=2;z<=depth-2;z++) {
            int run=Math.min(z-2,depth-2-z);
            int hip=Math.min(x,width-1-x)+2;
            run=Math.min(run,hip);
            set(x,8+run/2,z,run%2==0 ? RDBlocks.KAWARA_TILES_SLAB.asBlock() : RDBlocks.KAWARA_TILES.asBlock());
            if ((x==2 || x==width-3 || z==rear) && z>=6 && z<=rear && x>=2 && x<=width-3)
                for(int y=9;y<8+run/2;y++) set(x,y,z,Blocks.SPRUCE_PLANKS);
        }
        for(int x:new int[]{3,width-4}) {
            for(int y=5;y<=7;y++) set(x,y,3,Blocks.STRIPPED_SPRUCE_LOG);
            set(x,7,4,Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
        }
        for(int x=3;x<width-3;x++) set(x,8,4,Blocks.DARK_OAK_PLANKS);
    }

    /** Small depth lets these two businesses occupy the narrow lots along the bath lane.
     * Both sell over an open counter. A clear central aisle also serves the back workshop. */
    private void laneShop(boolean kitchen) {
        width=kitchen ? 15 : 13;
        depth=kitchen ? 11 : 10;
        height=kitchen ? 12 : 10;
        int c=width/2;
        int rear=depth-2;
        contentVersion=1;
        for(int x=0;x<width;x++) for(int z=0;z<depth;z++) {
            set(x,0,z,z<3 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS);
            for(int y=1;y<height;y++)set(x,y,z,Blocks.AIR);
            boolean end=x==1 || x==width-2;
            boolean back=z==rear;
            if((end && z>=2 && z<=rear) || (back && x>=1 && x<width-1)) {
                for(int y=1;y<=4;y++) set(x,y,z,(z==2 || end && back) ? Blocks.STRIPPED_DARK_OAK_LOG :
                        y==1 || kitchen ? Blocks.SPRUCE_PLANKS : RDBlocks.SHIKKUI_BLOCK.asBlock());
            }
            int run=Math.min(z,depth-1-z);
            int eave=kitchen?5:4;
            BlockState tile=kitchen ? (run%2==0 ? Blocks.DEEPSLATE_TILE_SLAB : Blocks.DEEPSLATE_TILES).defaultBlockState()
                    : Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,z<depth/2?Direction.SOUTH:Direction.NORTH);
            int crown=eave+(kitchen?run/2:run);
            set(x,crown,z,tile);
            if(end && z>=2 && z<=rear) for(int y=5;y<crown;y++) set(x,y,z,Blocks.DARK_OAK_PLANKS);
        }
        for(int x=1;x<=width-2;x++) set(x,4,1,Blocks.DARK_OAK_WOOD);
        for(int x:new int[]{1,width-2}) for(int y=1;y<4;y++) set(x,y,1,Blocks.STRIPPED_SPRUCE_LOG);
        for(int x=2;x<width-2;x++) {
            if(Math.abs(x-c)<=1) continue;
            workshop(x,1,2,WorkshopKind.CONNECTED_COUNTER);
            if(x%3==0) set(x,3,1,(kitchen?Blocks.RED_WALL_BANNER:Blocks.CYAN_WALL_BANNER).defaultBlockState().setValue(WallBannerBlock.FACING,Direction.NORTH));
            if(x%3==0)set(x,3,2,Blocks.STRIPPED_DARK_OAK_LOG);
        }
        for(int x:new int[]{c-2,c+2})set(x,3,1,Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
        if(kitchen) {
            for(int z=4;z<=rear-1;z++) {
                set(2,1,z,z==5?Blocks.SMOKER:Blocks.POLISHED_BLACKSTONE_BRICKS);
                set(width-3,1,z,Blocks.SPRUCE_SLAB);
            }
            for(int y=2;y<height-2;y++) set(2,y,5,Blocks.BRICKS);
            set(2,height-2,5,Blocks.BRICK_WALL);
            workshop(4,2,2,WorkshopKind.INGREDIENT_BASKET);
            set(c+3,2,2,RDBlocks.TEA_SET.asBlock());
        } else {
            for(int x=2;x<=4;x++)set(x,1,rear-1,Blocks.WATER_CAULDRON);
            set(width-3,1,rear-1,Blocks.LOOM);
            for(int x=3;x<width-3;x++){
                set(x,4,6,Blocks.STRIPPED_SPRUCE_WOOD);
                if(x<c-1 || x>c+1)set(x,3,6,(x%2==0 ? Blocks.BLUE_WALL_BANNER : Blocks.LIGHT_BLUE_WALL_BANNER).defaultBlockState()
                        .setValue(WallBannerBlock.FACING,Direction.NORTH));
                if(x<c-1 || x>c+1)set(x,3,7,Blocks.SPRUCE_PLANKS);
            }
            workshop(3,2,2,WorkshopKind.MERCHANDISE_SHELF);
        }
        set(c,1,rear,Blocks.AIR);set(c,2,rear,Blocks.AIR);
    }

    /** Roofed communal spring, with two open approaches between paired stone piers. */
    private void springPavilion() {
        contentVersion=1;
        for(int x=0;x<width;x++) for(int z=0;z<depth;z++) {
            int edge=Math.min(Math.min(x,width-1-x),Math.min(z,depth-1-z));
            for(int y=1;y<height;y++) set(x,y,z,Blocks.AIR);
            set(x,0,z,edge<=1 ? Blocks.POLISHED_TUFF : Blocks.TUFF_BRICKS);
            if(edge>=6) set(x,0,z,Blocks.PRISMARINE_BRICKS);
            if(edge==6) set(x,1,z,Blocks.POLISHED_ANDESITE);
            if(edge>6) set(x,1,z,Blocks.WATER);
            if(edge>=1 && edge<=8) {
                int y=6+edge/2;
                set(x,y,z,edge%2==0 ? Blocks.DEEPSLATE_TILE_SLAB : Blocks.DEEPSLATE_TILES);
            }
        }
        set(9,10,9,Blocks.CHISELED_TUFF_BRICKS);
        set(9,11,9,Blocks.LANTERN);
        for(int x:new int[]{3,15}) for(int z:new int[]{3,15}) {
            set(x,1,z,Blocks.CHISELED_TUFF_BRICKS);
            for(int y=2;y<=6;y++) set(x,y,z,Blocks.POLISHED_BASALT);
            set(x,7,z,Blocks.DARK_OAK_PLANKS);
        }
        for(int t=3;t<=15;t++) for(int side:new int[]{3,15}) {
            set(t,6,side,Blocks.DARK_OAK_WOOD);set(side,6,t,Blocks.DARK_OAK_WOOD);
        }
        for(int z:new int[]{3,15}) for(int x:new int[]{6,12})
            set(x,5,z,Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
        for(int z=6;z<13;z++) for(int x:new int[]{2,16}) set(x,1,z,Blocks.POLISHED_TUFF_SLAB);
    }

    private void fireproofStore() {
        contentVersion=6;
        int rear=depth-5;
        for(int x=2;x<width-2;x++) for(int z=4;z<=rear;z++) {
            if(x!=2 && x!=width-3 && z!=4 && z!=rear) continue;
            // Retain both delivery openings and their existing approach width.
            if(z==4 && Math.abs(x-width/2)<2 || z==rear && x==width-7) continue;
            for(int y=1;y<wallHeight;y++) {
                Block block=y<3 ? Blocks.TUFF_BRICKS : RDBlocks.SHIKKUI_BLOCK.asBlock();
                if((x==2 || x==width-3) && z%6==1 && y==wallHeight-1) block=Blocks.IRON_BARS;
                set(x,y,z,block);
            }
        }
        for(int xx:new int[]{width/2-2,width/2+2}) for(int y=1;y<=4;y++) set(xx,y,4,Blocks.DARK_OAK_PLANKS);
        for(int x=width/2-3;x<=width/2+3;x++) set(x,4,4,Blocks.POLISHED_TUFF);
    }

    private void brewingRoof() {
        contentVersion=6;
        // A vented timber monitor replaces the closed middle of the brewing ridge.
        for(int x=5;x<width-5;x++) for(int z=depth/2-2;z<=depth/2+2;z++) {
            boolean edge=z==depth/2-2 || z==depth/2+2;
            int old=wallHeight+Math.min(z-2,depth-3-z);
            for(int y=old;y<height;y++) set(x,y,z,Blocks.AIR);
            if(edge || x==5 || x==width-6) {
                for(int y=old;y<height-3;y++) set(x,y,z,x%3==0 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.DARK_OAK_FENCE);
            }
            set(x,height-3+(edge?0:1),z,edge ? Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING,z<depth/2?Direction.SOUTH:Direction.NORTH) : Blocks.DEEPSLATE_TILES.defaultBlockState());
        }
    }

    private void bathingCourt() {
        contentVersion=6;
        // Open the rear wet room to the cavern. Side pavilions frame the pool;
        // full-height timber screens preserve privacy between the bath and rear lane.
        int back=depth-5;
        for(int x=0;x<width;x++) for(int z=depth/2;z<depth;z++) {
            for(int y=5;y<height;y++)set(x,y,z,Blocks.AIR);
            if(x<=5 || x>=width-6) {
                int run=Math.min(x,width-1-x);
                set(x,5+run/2,z,run%2==0?RDBlocks.KAWARA_TILES_SLAB.asBlock():RDBlocks.KAWARA_TILES.asBlock());
                if((x==5 || x==width-6) && (z==depth/2 || z==back))
                    for(int y=1;y<=6;y++)set(x,y,z,Blocks.STRIPPED_SPRUCE_LOG);
            }
            if(z==back && x>5 && x<width-6) {
                for(int y=2;y<=4;y++)set(x,y,z,x%4==0?Blocks.STRIPPED_DARK_OAK_LOG:Blocks.BAMBOO_PLANKS);
                set(x,5,z,Blocks.DARK_OAK_SLAB);
            }
        }
        // Close the cut end of the remaining dry-room roof with a timber louvre.
        int z=depth/2-1;
        for(int x=0;x<width;x++) {
            int limit=wallHeight+Math.min(Math.min(z-2,depth-3-z),Math.min(x,width-1-x)+1);
            if(x>=2 && x<width-2)for(int y=5;y<limit;y++)
                set(x,y,z,(x%4==0)?Blocks.STRIPPED_SPRUCE_LOG:Blocks.SPRUCE_FENCE);
        }
    }

    // Independent market hall and open-side dye counter beneath a single lean-to.
    private void marketHall() {
        contentVersion=6;
        int split=width-9;
        for(int x=0;x<width;x++) for(int z=1;z<depth;z++)
            for(int y=5;y<height;y++) set(x,y,z,Blocks.AIR);
        for(int x=0;x<width;x++) for(int z=2;z<=depth-3;z++) {
            boolean hall=x<=split;
            int run=hall ? Math.min(x,split-x) : width-1-x;
            int base=hall?7:4;
            int y=base+run/2;
            Block tile=hall ? (run%2==0?RDBlocks.KAWARA_TILES_SLAB.asBlock():RDBlocks.KAWARA_TILES.asBlock())
                    : (run%2==0?Blocks.DARK_OAK_SLAB:Blocks.DARK_OAK_PLANKS);
            set(x,y,z,tile);
            if (x>=2 && x<=width-3 && z>=4 && z<=depth-5 &&
                    (x==2 || x==split || x==width-3 || z==4 || z==depth-5)) {
                for(int wy=5;wy<y;wy++) set(x,wy,z,wy==6 && z==4 && x%4!=0 ? Blocks.OCHRE_FROGLIGHT : Blocks.STRIPPED_SPRUCE_WOOD);
            }
        }
        // Open shutters onto the produce bench and onto the low textile stall.
        for(int x=4;x<=width-5;x++) {
            if (Math.abs(x-width/2)<=2 || x==split) continue;
            for(int y=2;y<=3;y++)set(x,y,4,Blocks.AIR);
        }
        for(int z=6;z<=depth-7;z++) {
            if (z==depth/2) continue;
            set(width-3,2,z,Blocks.AIR); set(width-3,3,z,Blocks.AIR);
        }
    }

    private void house(String kind) {
        // Explicit air removes underground fill inside the room and beneath the overhanging roof.
        int center=width/2,rear=depth-5,ridge=depth/2;
        for (int x=0; x<width; x++) for (int z=0; z<depth; z++) {
            set(x,0,z,Blocks.STONE_BRICKS);
            for (int y=1; y<height; y++) set(x,y,z,Blocks.AIR);
        }
        for (int x=2; x<=width-3; x++) for (int z=4; z<=rear; z++) {
            boolean wall=x==2||x==width-3||z==4||z==rear;
            set(x,0,z,RDBlocks.TATAMI_BLOCK.asBlock());
            if (wall) for(int y=1;y<=wallHeight;y++) set(x,y,z,RDBlocks.SHIKKUI_BLOCK.asBlock());
        }
        for (int x:new int[]{2,center-2,center+2,width-3}) for(int z:new int[]{4,rear})
            for(int y=1;y<=wallHeight;y++) set(x,y,z,Blocks.STRIPPED_DARK_OAK_LOG);
        for(int z:new int[]{4,ridge,rear}) for(int x:new int[]{2,width-3})
            for(int y=1;y<=wallHeight;y++) set(x,y,z,Blocks.STRIPPED_DARK_OAK_LOG);
        for(int x=2;x<=width-3;x++) for(int z:new int[]{4,rear})
            set(x,wallHeight,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
        for(int z=4;z<=rear;z++) for(int x:new int[]{2,width-3})
            set(x,wallHeight,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z));
        for(int x:new int[]{4,5,6,width-7,width-6,width-5}) for(int z:new int[]{4,rear}) window(x,z,true);
        for(int z:new int[]{6,7,rear-3,rear-2}) for(int x:new int[]{2,width-3}) window(x,z,false);
        for(int x=center-1;x<=center+1;x++) for(int y=1;y<=3;y++) set(x,y,4,Blocks.AIR);
        for(int x=center-1;x<=center+1;x++) for(int z=0;z<=3;z++) set(x,0,z,Blocks.SPRUCE_PLANKS);
        buildRoof(kind);
        // Supported warm lights and a clear three-block entrance keep the room useful in survival.
        for(int x:new int[]{center-3,center+3}) {
            set(x,1,3,Blocks.STRIPPED_DARK_OAK_LOG);set(x,2,3,Blocks.LANTERN);
        }
        set(5,1,10,RDBlocks.ANDON.asBlock());set(13,1,10,RDBlocks.ANDON.asBlock());
        for(int x=7;x<=11;x++) set(x,1,11,Blocks.SPRUCE_SLAB);
        set(4,1,12,Blocks.CRAFTING_TABLE);set(14,1,12,Blocks.BARREL);
        set(4,1,7,Blocks.BARREL);
        for(int z=7;z<=9;z++) set(14,1,z,Blocks.WHITE_CARPET);
    }

    /** A short hip, a street-facing gable and a row of narrow gables have different
     * load-bearing ends. Fill only the wall plane under each roof, leaving the loft usable. */
    private void buildRoof(String kind) {
        int rear=depth-5;
        boolean cross=kind.equals("workshop") || kind.equals("storehouse") || kind.equals("warehouse");
        boolean hip=kind.equals("house") || kind.equals("teahouse") || kind.equals("bathhouse");
        boolean doubleGable=kind.equals("longhouse") || kind.equals("market");
        for(int x=0;x<width;x++) for(int z=2;z<=depth-3;z++) {
            int side=Math.min(x,width-1-x);
            int end=Math.min(z-2,depth-3-z);
            int run=end;
            Direction pitch=z<depth/2 ? Direction.SOUTH : Direction.NORTH;
            boolean ridge=z==depth/2;
            if(cross || doubleGable) {
                int left=0,right=width-1;
                if(doubleGable) {
                    if(x<width/2) right=width/2;
                    else left=width/2;
                }
                run=Math.min(x-left,right-x);
                pitch=x-left<right-x ? Direction.EAST : Direction.WEST;
                ridge=Math.abs(x-left-(right-x))<=1;
            } else if(hip && side+1<end) {
                run=side+1;
                pitch=x<width/2 ? Direction.EAST : Direction.WEST;
                ridge=false;
            }
            // The wider kura has shallower tiled pitches so its crown fits its original cave envelope.
            int rise=cross ? run/2 : run;
            int y=wallHeight+rise;
            BlockState tile=RDBlocks.KAWARA_TILES_STAIRS.asBlock().defaultBlockState().setValue(StairBlock.FACING,pitch);
            if(cross && run%2==1)
                tile=RDBlocks.KAWARA_TILES.asBlock().defaultBlockState();
            else if(ridge || cross)
                tile=RDBlocks.KAWARA_TILES_SLAB.asBlock().defaultBlockState();
            set(x,y,z,tile);
            if(x>=2 && x<=width-3 && z>=4 && z<=rear &&
                    (x==2 || x==width-3 || z==4 || z==rear)) {
                boolean sideWall=x==2 || x==width-3;
                int along=sideWall ? z-depth/2 : x-width/2;
                for(int yy=wallHeight+1;yy<y;yy++) {
                    if(Math.abs(along)==1 && yy<=wallHeight+2 && y>=wallHeight+3) {
                        set(x,yy,z,Blocks.OCHRE_FROGLIGHT.defaultBlockState());
                    } else {
                        boolean timber=along%5==0 || yy==wallHeight+3;
                        set(x,yy,z,timber ? Blocks.STRIPPED_DARK_OAK_LOG : RDBlocks.SHIKKUI_BLOCK.asBlock());
                    }
                }
            }
        }
    }

    /** Street furniture and a veranda sit inside the NBT's apron, clear of the three-wide doorway. */
    private void frontage(String kind) {
        int c=width/2,rear=depth-5;
        for(int x=2;x<width-2;x++)for(int z=2;z<=3;z++)set(x,0,z,Blocks.SPRUCE_PLANKS);
        for(int z=rear+1;z<depth;z++)
            for(int x=2;x<width-2;x++)set(x,0,z,z==depth-2?Blocks.TUFF_BRICKS:Blocks.GRAVEL);
        // Rear delivery threshold is intentionally offset from the main door.
        int service=width-7;
        for(int y=1;y<=2;y++)set(service,y,rear,Blocks.AIR);
        set(service,0,rear,Blocks.STRIPPED_SPRUCE_WOOD);
        for(int x:new int[]{3,width-4}) {
            for(int y=1;y<=4;y++)set(x,y,2,Blocks.STRIPPED_SPRUCE_LOG);
        }
        for(int x=2;x<=width-3;x++) {
            set(x,4,2,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
            set(x,4,1,RDBlocks.KAWARA_TILES_STAIRS.asBlock().defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
            set(x,5,3,RDBlocks.KAWARA_TILES_SLAB.asBlock());
        }
        for(int x:new int[]{c-3,c+3}) {
            set(x,1,3,Blocks.AIR);set(x,2,3,Blocks.AIR);
            set(x,3,2,Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
        }
        switch(kind) {
            case "house" -> {
                workshop(4,1,3,WorkshopKind.SHOP_BENCH);
                set(width-5,1,3,Blocks.POTTED_FERN);
                workshop(4,1,9,WorkshopKind.FUMIZUKUE);
                workshop(4,2,9,WorkshopKind.SUZURI);
            }
            case "residence" -> {
                workshop(4,1,3,WorkshopKind.FLOWER_VASE);
                guestLoft(false);
            }
            case "workshop" -> {
                for(int x=4;x<=7;x++) workshop(x,1,3,WorkshopKind.CONNECTED_COUNTER);
                workshop(5,2,3,WorkshopKind.HERB_DRYING_TRAY);
                workshop(7,2,3,WorkshopKind.INGREDIENT_BASKET);
                workshop(width-6,1,rear-1,WorkshopKind.MEDICINE_JAR_RACK);
            }
            case "storehouse","warehouse" -> {
                for(int x=4;x<=6;x++)set(x,1,2,Blocks.BARREL);
                set(5,2,2,Blocks.BARREL);
                guestLoft(true);
            }
            case "teahouse" -> {
                noren(Blocks.RED_WALL_BANNER);
                workshop(4,1,2,WorkshopKind.SHOP_BENCH);
                set(width-6,1,3,Blocks.SMOOTH_STONE);
                set(width-6,2,3,RDBlocks.TEA_SET.asBlock());
            }
            case "brewery" -> {
                for(int x=4;x<=6;x++)workshop(x,1,2,WorkshopKind.SAKE_CASK_RACK);
                for(int x=c-2;x<=c+2;x++)set(x,3,4,Blocks.PURPLE_WALL_BANNER.defaultBlockState()
                        .setValue(WallBannerBlock.FACING,Direction.NORTH));
                for(int x=c-2;x<=c+2;x++)set(x,3,5,Blocks.DARK_OAK_LOG.defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
                set(width-8,1,10,Blocks.WATER_CAULDRON);
                set(width-8,1,11,Blocks.CAULDRON);
            }
            case "market" -> {
                for(int x:new int[]{2,width-3}) {
                    set(x,3,0,Blocks.STRIPPED_DARK_OAK_WOOD);
                    set(x,3,1,Blocks.STRIPPED_DARK_OAK_WOOD);
                    set(x,2,0,Blocks.YELLOW_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING,Direction.WEST));
                    set(x+1,2,0,Blocks.DARK_OAK_PLANKS);
                }
                noren(Blocks.GREEN_WALL_BANNER);
                for(int x=4;x<=7;x++)workshop(x,1,2,WorkshopKind.CONNECTED_COUNTER);
                workshop(4,2,2,WorkshopKind.INGREDIENT_BASKET);
                workshop(7,2,2,WorkshopKind.BOOK_STACK);
                for(int x=width-8;x<=width-5;x++)workshop(x,1,2,WorkshopKind.MERCHANDISE_SHELF);
            }
            case "longhouse" -> {
                // Two additional room doors open onto the common gallery.
                for(int door:new int[]{6,width-7})for(int y=1;y<=3;y++)set(door,y,4,Blocks.AIR);
                for(int x:new int[]{11,width-12})workshop(x,1,3,WorkshopKind.SHOP_BENCH);
                for(int x:new int[]{6,12,20})set(x,1,rear-1,Blocks.RED_CARPET);
            }
            case "bathhouse" -> {noren(Blocks.CYAN_WALL_BANNER);bathDetails();}
        }
    }

    private void courtyardHouse() {
        // The main wing follows the west boundary. The shorter street wing encloses a dry court.
        for(int x=0;x<width;x++)for(int z=0;z<depth;z++)
            for(int y=5;y<height;y++)set(x,y,z,Blocks.AIR);
        for(int x=10;x<=16;x++)for(int z=9;z<=14;z++) {
            for(int y=1;y<=4;y++)set(x,y,z,Blocks.AIR);
            set(x,0,z,Blocks.GRAVEL);
        }
        for(int z=9;z<=14;z++)for(int y=1;y<=5;y++)
            set(10,y,z,z==9 || z==14 ? Blocks.STRIPPED_SPRUCE_LOG : RDBlocks.SHIKKUI_BLOCK.asBlock());
        for(int x=10;x<=16;x++)for(int y=1;y<=4;y++)
            set(x,y,9,x==10 || x==16 ? Blocks.STRIPPED_SPRUCE_LOG : RDBlocks.SHIKKUI_BLOCK.asBlock());
        for(int y=1;y<=2;y++) {set(10,y,11,Blocks.AIR);set(13,y,9,Blocks.AIR);}
        window(15,9,true);
        // Two real roof volumes meet over the shared wall.
        for(int x=0;x<=11;x++)for(int z=2;z<=16;z++) {
            int rise=Math.min(x,11-x);
            set(x,5+rise,z,RDBlocks.KAWARA_TILES_STAIRS.asBlock().defaultBlockState()
                    .setValue(StairBlock.FACING,x<6 ? Direction.EAST : Direction.WEST));
            if((z==4||z==14)&&x>=2&&x<=10)for(int y=5;y<5+rise;y++)
                set(x,y,z,x==5 ? Blocks.STRIPPED_SPRUCE_LOG : RDBlocks.SHIKKUI_BLOCK.asBlock());
        }
        for(int x=10;x<=18;x++)for(int z=2;z<=10;z++) {
            int rise=Math.min(z-2,10-z);
            set(x,4+rise,z,RDBlocks.KAWARA_TILES_STAIRS.asBlock().defaultBlockState()
                    .setValue(StairBlock.FACING,z<=6 ? Direction.SOUTH : Direction.NORTH));
            if(x==16 && z>=4 && z<=9)for(int y=5;y<4+rise;y++)set(x,y,z,RDBlocks.SHIKKUI_BLOCK.asBlock());
        }
        for(int z=4;z<=14;z++)for(int y=5;y<=6;y++)set(2,y,z,Blocks.SPRUCE_PLANKS);
        for(int x=10;x<=16;x++)set(x,5,4,Blocks.STRIPPED_DARK_OAK_WOOD);
        for(int z=10;z<=13;z++) {
            set(11,0,z,Blocks.SPRUCE_PLANKS);
            set(16,1,z,Blocks.POLISHED_TUFF);
        }
        for(int x=14;x<=15;x++){
            set(x,0,12,Blocks.MOSS_BLOCK);set(x,1,12,Blocks.AZALEA);
        }
        set(14,1,10,Blocks.WATER_CAULDRON);
        set(15,1,13,Blocks.STONE_BRICKS);set(15,2,13,Blocks.LANTERN);
        frontage("courtyard");

    }

    private void travelInn() {
        for(int x=0;x<width;x++)for(int z=0;z<depth;z++)for(int y=5;y<height;y++)set(x,y,z,Blocks.AIR);
        // Recess the sleeping storey behind the gallery and its lean-to eaves.
        for(int x=2;x<width-2;x++)for(int z=5;z<=14;z++) {
            if(x!=2 && x!=width-3 && z!=5 && z!=14)continue;
            for(int y=5;y<=7;y++)set(x,y,z,x==2||x==width-3||x==width/2 ?
                    Blocks.STRIPPED_SPRUCE_LOG : RDBlocks.SHIKKUI_BLOCK.asBlock());
            if((z==5||z==14) && (x==5||x==6||x==12||x==13))set(x,6,z,Blocks.OCHRE_FROGLIGHT);
        }
        for(int x=0;x<width;x++)for(int z=3;z<=16;z++) {
            int slope=Math.min(z-3,16-z);
            var tile=RDBlocks.KAWARA_TILES_STAIRS.asBlock().defaultBlockState()
                    .setValue(StairBlock.FACING,z<10?Direction.SOUTH:Direction.NORTH);
            set(x,7+slope,z,tile);
            if((x==2||x==width-3)&&z>=5&&z<=14)for(int y=8;y<7+slope;y++)
                set(x,y,z,z%5==0?Blocks.STRIPPED_SPRUCE_LOG:RDBlocks.SHIKKUI_BLOCK.asBlock());
        }
        for(int x=3;x<=15;x++)for(int z=6;z<=13;z++)
            if(x<5 || x>6 || z>=11)set(x,4,z,Blocks.SPRUCE_PLANKS);
        guestLoft(false);
        for(int z=8;z<=12;z++)if(z!=9 && z!=10)
            for(int y=5;y<=7;y++)set(11,y,z,RDBlocks.SHIKKUI_BLOCK.asBlock());
        for(int x:new int[]{9,13}) {
            for(int z=10;z<=12;z++)set(x,5,z,z==12 ? Blocks.WHITE_CARPET : Blocks.BLUE_CARPET);
        }
        workshop(11,1,7,WorkshopKind.CONNECTED_COUNTER);
        workshop(12,1,7,WorkshopKind.CONNECTED_COUNTER);
        workshop(12,2,7,WorkshopKind.BOOK_STACK);
        frontage("inn");
        noren(Blocks.BLUE_WALL_BANNER);
    }

    private void noren(Block cloth) {
        for(int x:new int[]{width/2-5,width/2-4,width/2+4,width/2+5}) {
            set(x,3,2,Blocks.STRIPPED_DARK_OAK_LOG);
            set(x,3,1,cloth.defaultBlockState().setValue(WallBannerBlock.FACING,Direction.NORTH));
        }
    }

    private void guestLoft(boolean storage) {
        int rear=depth-5;
        // A two-wide flight in the west aisle climbs towards the back. The stairwell remains open.
        for(int z=6;z<=rear-2;z++)for(int x=5;x<width-4;x++) {
            if(x<=6 && z<11)continue;
            set(x,4,z,Blocks.SPRUCE_PLANKS);
        }
        for(int step=0;step<4;step++)for(int x=5;x<=6;x++){
            int z=7+step;
            for(int y=1;y<=step;y++)set(x,y,z,Blocks.SPRUCE_PLANKS);
            set(x,step+1,z,Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
            for(int y=step+2;y<=step+3;y++)set(x,y,z,Blocks.AIR);
        }
        for(int x=8;x<=width-6;x++)set(x,5,6,Blocks.SPRUCE_FENCE.defaultBlockState()
                .setValue(BlockStateProperties.EAST,x<width-6).setValue(BlockStateProperties.WEST,x>8));
        for(int x:new int[]{8,width-6}) {
            set(x,5,rear-3,storage?Blocks.BARREL:Blocks.BLUE_CARPET);
            set(x,5,rear-4,storage?Blocks.BARREL:Blocks.WHITE_CARPET);
        }
        set(width-6,5,8,RDBlocks.ANDON.asBlock());
    }

    private void bathDetails() {
        int c=width/2;
        // Offset dressing screens frame the dry entrance, leaving two side aisles beside the stone bath.
        for(int x:new int[]{5,6,7,width-8,width-7,width-6}) {
            set(x,1,7,Blocks.SPRUCE_PLANKS);
            set(x,2,7,Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN,true));
        }
        for(int x:new int[]{c-4,c+4}) {
            set(x,1,5,Blocks.BARREL);set(x,2,5,Blocks.WHITE_CARPET);
            set(x,1,8,Blocks.SMOOTH_STONE_SLAB);
        }
        for(int x=c-2;x<=c+2;x++) {
            set(x,1,8,Blocks.SMOOTH_STONE_SLAB);
            set(x,1,10,Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH).setValue(StairBlock.WATERLOGGED,true));

        }
        for(int x:new int[]{8,width-9}) {
            set(x,2,depth-8,Blocks.POLISHED_ANDESITE);
            set(x,3,depth-8,Blocks.LANTERN);
        }
    }

    private void furnish(String kind,HolderLookup.Provider registries) {
        int c=width/2,rear=depth-5;
        for(int x=3;x<width-3;x++)for(int z=5;z<rear;z++)for(int y=1;y<=2;y++)set(x,y,z,Blocks.AIR);
        set(4,1,7,Blocks.BARREL);
        var barrel=new CompoundTag();barrel.putString("id","minecraft:barrel");
        String provisions=switch(kind) {
            case "residence" -> "rest";
            case "market" -> "teahouse";
            case "brewery" -> "storehouse";
            default -> kind;
        };
        barrel.putString("LootTable","reverie_dreams:chest/gensokyo/old_capital_"+provisions);
        data.put(new BlockPos(4,1,7),barrel);
        set(width-5,1,rear-2,RDBlocks.ANDON.asBlock());
        switch(kind) {
            case "residence" -> {
                for(int z=8;z<=10;z++)set(width-5,1,z,Blocks.WHITE_CARPET);
                workshop(5,1,rear-2,WorkshopKind.FUMIZUKUE);
                set(5,1,rear-2,RDJapaneseSet2Blocks.get(WorkshopKind.FUMIZUKUE).asBlock().defaultBlockState()
                        .setValue(WorkshopDeskBlock.ACCESSORY,WorkshopDeskBlock.Accessory.INKSTONE));
                workshop(7,1,rear-2,WorkshopKind.BOOK_BOX);
                workshop(c,1,10,WorkshopKind.SHOP_BENCH);
                for(int x=c-1;x<=c+1;x++)set(x,1,8,Blocks.SPRUCE_SLAB);
            }
            case "teahouse" -> {
                // A wider open serving frontage and actual sitting furniture distinguish this lot.
                for(int x=c-3;x<=c+3;x++)for(int y=1;y<=3;y++)set(x,y,4,Blocks.AIR);
                for(int x=5;x<=8;x++)workshop(x,1,6,WorkshopKind.CONNECTED_COUNTER);
                set(6,2,6,RDBlocks.TEA_SET.asBlock());
                workshop(4,1,rear-1,WorkshopKind.SAKE_CASK_RACK);
                for(int x:new int[]{c-2,c+4}) {
                    for(int z=9;z<=11;z++)workshop(x,1,z,WorkshopKind.FUMIZUKUE);
                    workshop(x-2,1,10,WorkshopKind.SHOP_BENCH);
                    workshop(x+2,1,10,WorkshopKind.SHOP_BENCH);
                }
                for(int x=4;x<=width-5;x++)set(x,4,3,Blocks.RED_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING,Direction.NORTH));
                // The wall behind each banner is solid; the opening below remains three blocks high.
                for(int x=3;x<=width-4;x++)set(x,5,3,Blocks.STRIPPED_DARK_OAK_LOG);
            }
            case "workshop" -> {
                workshop(5,1,10,WorkshopKind.STONE_MILL);
                workshop(7,1,12,WorkshopKind.CONNECTED_COUNTER);workshop(7,2,12,WorkshopKind.YAGEN);
                workshop(width-6,1,12,WorkshopKind.MEDICINE_CABINET);
                workshop(width-6,1,8,WorkshopKind.INGREDIENT_BASKET);
                set(5,1,rear-1,Blocks.CRAFTING_TABLE);
                set(c,1,12,Blocks.SPRUCE_SLAB);workshop(c,1,10,WorkshopKind.SHOP_BENCH);
            }
            case "storehouse" -> {
                for(int z:new int[]{9,13,16})for(int x:new int[]{4,5,width-6,width-5}) {
                    set(x,1,z,Blocks.BARREL);set(x,2,z,Blocks.BARREL);
                }
                workshop(c,1,15,WorkshopKind.MERCHANDISE_SHELF);
                for(int z=7;z<=rear-1;z++)set(c,0,z,Blocks.SPRUCE_PLANKS);
                for(int z:new int[]{7,15}) {
                    for(int x=2;x<=width-3;x++)set(x,4,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
                    set(c,3,z,Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
                }
            }
        }
        var content=new WrittenBookContent(Filterable.passThrough("地下行路"),"路线记录",0,List.of(
                Filterable.passThrough(Component.literal("旧都\n\n主街与南街相通，东侧的石路通往地灵殿。茶间有食物，作业间可磨粉；储物间有行路物资。")),
                Filterable.passThrough(Component.literal("继续下行\n\n从地灵殿大厅的下行口进入地下，经过灼热地狱遗址，沿有护栏的路抵达炉区。炉区外接步道通向原炉体的下层平台。")),
                Filterable.passThrough(Component.literal("此处街屋用途、物资与步道为 Minecraft 游玩适配；并非原作中具名的店铺或剧情。"))),true);
        set(width-5,1,6,Blocks.LECTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LecternBlock.HAS_BOOK,true));
        var lectern=new CompoundTag();lectern.putString("id","minecraft:lectern");
        // Datagen runs before item component binding, so encode the component without constructing an ItemStack.
        var book=new CompoundTag();book.putString("id","minecraft:written_book");book.putInt("count",1);
        var components=new CompoundTag();components.put("minecraft:written_book_content",
                WrittenBookContent.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE),content).getOrThrow());
        book.put("components",components);lectern.put("Book",book);
        data.put(new BlockPos(width-5,1,6),lectern);
    }

    private void specialize(String kind) {
        int c=width/2,rear=depth-5;
        if(kind.equals("market")) {
            for(int x=c-6;x<=c+6;x++)for(int y=1;y<=3;y++)set(x,y,4,Blocks.AIR);
            for(int x=c-7;x<=c+7;x++)for(int z=1;z<=4;z++)set(x,4,z,(x%3==0?Blocks.YELLOW_WOOL:Blocks.GREEN_WOOL));
            for(int x:new int[]{c-7,c+7})for(int y=1;y<=3;y++)set(x,y,1,Blocks.STRIPPED_DARK_OAK_LOG);
            // Left: a produce bar with visible stock, room to serve behind it, and high hanging light.
            for(int z=7;z<=11;z++)workshop(8,1,z,WorkshopKind.CONNECTED_COUNTER);
            set(8,2,7,Blocks.PUMPKIN);workshop(8,2,9,WorkshopKind.INGREDIENT_BASKET);set(8,2,11,Blocks.MELON);
            for(int x=4;x<=6;x++)workshop(x,1,12,WorkshopKind.MERCHANDISE_SHELF);
            set(5,2,12,Blocks.HAY_BLOCK);
            // Right: cloth bolts hang above an indigo mat; the third stall sells paper and books.
            for(int z=8;z<=12;z++) {
                set(18,1,z,(z%2==0?Blocks.BLUE_WOOL:Blocks.CYAN_WOOL));
                set(18,2,z,(z%2==0?Blocks.WHITE_WOOL:Blocks.BLUE_WOOL));
            }
            for(int x=14;x<=16;x++)workshop(x,1,8,WorkshopKind.CONNECTED_COUNTER);
            workshop(14,2,8,WorkshopKind.BOOK_BOX);workshop(16,2,8,WorkshopKind.BOOK_STACK);
            for(int x=13;x<=16;x++)set(x,1,11,Blocks.BLUE_CARPET);
            for(int x:new int[]{8,17}) {
                for(int y=1;y<=4;y++)set(x,y,13,Blocks.STRIPPED_SPRUCE_LOG);
                set(x,4,12,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z));
                set(x,3,12,Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
            }
        } else if(kind.equals("brewery")) {
            // Deliveries enter at the front, passing a bottling bench and two broad timber vats.
            for(int x=13;x<=17;x++)workshop(x,1,8,WorkshopKind.CONNECTED_COUNTER);
            bottleStand(14,8);bottleStand(16,8);
            for(int[] vat:List.of(new int[]{6,11},new int[]{14,14})) {
                int vx=vat[0],vz=vat[1];
                for(int x=vx-1;x<=vx+1;x++)for(int z=vz-1;z<=vz+1;z++) {
                    set(x,0,z,Blocks.POLISHED_ANDESITE);
                    set(x,1,z,x==vx&&z==vz ? Blocks.WATER : Blocks.STRIPPED_SPRUCE_LOG);
                }
                set(vx,2,vz-1,Blocks.SPRUCE_SLAB);
            }
            for(int x=4;x<=8;x+=2)workshop(x,1,rear-2,WorkshopKind.SAKE_CASK_RACK);
            workshop(5,1,8,WorkshopKind.STONE_MILL);
            for(int z=6;z<=rear-1;z++)set(c,0,z,Blocks.POLISHED_ANDESITE);
            for(int x=3;x<width-3;x++)set(x,4,3,Blocks.PURPLE_WOOL);
        } else if(kind.equals("bathhouse")) {
            for(int x=3;x<width-3;x++)for(int z=6;z<rear;z++)for(int y=1;y<=2;y++){set(x,y,z,Blocks.AIR);data.remove(new BlockPos(x,y,z));}
            for(int x=6;x<=width-7;x++)for(int z=9;z<=rear-3;z++) {
                boolean rim=x==6||x==width-7||z==9||z==rear-3;
                set(x,0,z,Blocks.STONE_BRICKS);set(x,1,z,rim?Blocks.SMOOTH_STONE:Blocks.WATER);
            }
            for(int z=8;z<=rear-2;z+=3)for(int x:new int[]{4,width-5})workshop(x,1,z,WorkshopKind.SHOP_BENCH);
            for(int x=4;x<width-4;x+=6){set(x,1,6,Blocks.STRIPPED_DARK_OAK_LOG);set(x,2,6,Blocks.LANTERN);}
        } else if(kind.equals("longhouse")) {
            for(int x:new int[]{6,12,20}) {
                for(int z=rear-4;z<rear;z++)set(x,1,z,Blocks.WHITE_CARPET);
                workshop(x,1,rear-5,WorkshopKind.BOOK_BOX);
            }
            for(int x:new int[]{9,17})for(int z=9;z<rear;z++)for(int y=1;y<=3;y++)set(x,y,z,RDBlocks.SHOJI_PANE.asBlock().defaultBlockState()
                    .setValue(BlockStateProperties.NORTH,true).setValue(BlockStateProperties.SOUTH,true)
                    .setValue(BlockStateProperties.EAST,false).setValue(BlockStateProperties.WEST,false));
        } else if(kind.equals("warehouse")) {
            for(int x:new int[]{4,width-5})for(int z=7;z<=rear-1;z+=3)for(int y=1;y<=3;y++)set(x,y,z,Blocks.BARREL);
            for(int z:new int[]{7,13,rear-1})for(int x=2;x<=width-3;x++)set(x,6,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
        }
    }

    private void bottleStand(int x,int z) {
        var state=Blocks.BREWING_STAND.defaultBlockState();
        var items=new ListTag();
        for(int slot=0;slot<3;slot++) {
            state=state.setValue(BrewingStandBlock.HAS_BOTTLE[slot],true);
            // Populate the actual inventory so the stand retains its visible bottles on a server tick.
            var bottle=new CompoundTag();
            bottle.putByte("Slot",(byte)slot);bottle.putString("id","minecraft:potion");bottle.putInt("count",1);
            var potion=new CompoundTag();potion.putString("potion","minecraft:water");
            var components=new CompoundTag();components.put("minecraft:potion_contents",potion);
            bottle.put("components",components);items.add(bottle);
        }
        set(x,2,z,state);
        var stand=new CompoundTag();stand.putString("id","minecraft:brewing_stand");stand.put("Items",items);
        data.put(new BlockPos(x,2,z),stand);
    }

    private void workshop(int x,int y,int z,WorkshopKind kind) {set(x,y,z,RDJapaneseSet2Blocks.get(kind).asBlock());}

    private void window(int x,int z,boolean alongX) {
        var screen=RDBlocks.SHOJI_PANE.asBlock().defaultBlockState()
                .setValue(BlockStateProperties.EAST,alongX).setValue(BlockStateProperties.WEST,alongX)
                .setValue(BlockStateProperties.NORTH,!alongX).setValue(BlockStateProperties.SOUTH,!alongX);
        for(int y=2;y<=3;y++) set(x,y,z,screen);
    }
    private void set(int x,int y,int z,Block block){set(x,y,z,block.defaultBlockState());}
    private void set(int x,int y,int z,BlockState state){blocks.put(new BlockPos(x,y,z),state);}
    private static ListTag pos(int x,int y,int z){var p=new ListTag();p.add(IntTag.valueOf(x));p.add(IntTag.valueOf(y));p.add(IntTag.valueOf(z));return p;}
    private CompoundTag export() throws IOException {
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
        String sourceHash=GensokyoStructureTemplateProvider.fingerprint(root);
        var metadata=new CompoundTag();metadata.putInt("version",1);metadata.putInt("content_version",contentVersion);metadata.putInt("actors_version",1);
        metadata.putString("source_sha256",sourceHash);metadata.putString("content_sha256",sourceHash);metadata.put("size",pos(width,height,depth));
        root.put("reverie_structure_metadata",metadata);
        return root;
    }
}

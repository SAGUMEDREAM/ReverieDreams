package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomSupport;

import java.util.LinkedHashMap;
import java.util.Map;

/** Street houses and paired workshops with a shared ridge and separate entrances. */
final class GensokyoVillageMachiya {
    private enum Trade {
        DYER(Blocks.LOOM, Blocks.BLUE_WOOL, Blocks.CYAN_TERRACOTTA),
        BINDER(Blocks.LECTERN, Blocks.BOOKSHELF, Blocks.BROWN_TERRACOTTA),
        COOK(Blocks.SMOKER, Blocks.PUMPKIN, Blocks.RED_TERRACOTTA),
        CARPENTER(Blocks.CRAFTING_TABLE, Blocks.STRIPPED_OAK_LOG, Blocks.GREEN_TERRACOTTA),
        MERCHANT(Blocks.BARREL, Blocks.BARREL, Blocks.YELLOW_TERRACOTTA),
        SCRIBE(Blocks.CARTOGRAPHY_TABLE, Blocks.BOOKSHELF, Blocks.WHITE_TERRACOTTA);

        final Block work, goods, fascia;
        Trade(Block work, Block goods, Block fascia) {
            this.work = work;
            this.goods = goods;
            this.fascia = fascia;
        }
    }

    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private final BlockPos origin;
    private final int width, depth, front;
    private final Block post, boards;
    private final long variant;

    private GensokyoVillageMachiya(BlockPos origin, int width, int depth, long variant) {
        this.origin = origin;
        this.width = width;
        this.depth = depth;
        this.front = depth >= 5 ? 1 : 0;
        this.variant = variant;
        post = (variant & 1) == 0 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.STRIPPED_SPRUCE_LOG;
        boards = (variant & 2) == 0 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS;
    }

    static int[] doors(int width) {
        return width >= 9 ? new int[]{width/4, width-1-width/4} : new int[]{width/2};
    }

    static GensokyoVillageDecorations.Group build(Identifier owner, BlockPos origin, Direction facing,
            int width, int depth, long order) {
        var house = new GensokyoVillageMachiya(origin,width,depth,RandomSupport.mixStafford13(order));
        var trades = Trade.values();
        int first = Math.floorMod(house.variant,trades.length);
        int[] doors = doors(width);
        int split = width/2;
        house.room(0, doors.length == 2 ? split : width-1, doors[0], trades[first]);
        if (doors.length == 2) {
            int next = (first + 1 + Math.floorMod(house.variant >>> 8,trades.length-1)) % trades.length;
            house.room(split,width-1,doors[1],trades[next]);
        }
        house.roof();
        var props = house.blocks.entrySet().stream()
                .map(e -> new GensokyoVillageDecorations.Prop(e.getKey(),e.getValue())).toList();
        String theme = doors.length == 2 ? "machiya_pair" : width == 4 ? "machiya_annex" : "machiya_shop";
        return GensokyoVillageDecorations.orient(owner,theme,origin,props,width,depth,facing,false);
    }

    private void room(int left, int right, int door, Trade trade) {
        int back = depth-1;
        var paper = RDBlocks.SHOJI_PANE.asBlock().defaultBlockState()
                .setValue(BlockStateProperties.WEST,true).setValue(BlockStateProperties.EAST,true);
        for (int x=left; x<=right; x++) {
            boolean edge = x==left || x==right;
            for (int z=0; z<=back; z++) {
                boolean sill = z < front || (z==front && x==door);
                put(x,-1,z,sill ? Blocks.ANDESITE : edge || z==front || z==back ? Blocks.STONE_BRICKS : Blocks.SPRUCE_PLANKS);
                if (edge) {
                    boolean pillar = z==0 || z==back || z==front || z==depth/2;
                    put(x,0,z,pillar ? post : boards);
                    put(x,1,z,pillar ? post : Blocks.WHITE_TERRACOTTA);
                    put(x,2,z,pillar ? post : boards);
                }
            }
            if (edge) continue;
            put(x,0,back,boards);
            if (x==door) blocks.put(origin.offset(x,1,back),paper);
            else put(x,1,back,Blocks.WHITE_TERRACOTTA);
            put(x,2,back,boards);
            put(x,2,front,boards);
            if (x==door) {
                var panel = RDBlocks.FUSUMA_DOOR.asBlock().defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
                blocks.put(origin.offset(x,0,front),panel.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.LOWER));
                blocks.put(origin.offset(x,1,front),panel.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER));
            } else {
                put(x,0,front,boards);
                // A pane disconnects when its door neighbour updates. Upright shutters
                // sit flush with the closed door and keep their shape as it swings.
                var shutter = Blocks.BIRCH_TRAPDOOR.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                        .setValue(BlockStateProperties.OPEN, true);
                blocks.put(origin.offset(x,1,front),shutter);
            }
            if (front==1 && x!=door) put(x,2,0,trade.fascia);
        }
        // Keep a straight clear aisle from the sliding door to the rear screen.
        int counter = door > left+1 ? left+1 : right-1;
        var station = trade.work.defaultBlockState();
        if (station.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
            station=station.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
        if (station.hasProperty(BlockStateProperties.FACING))
            station=station.setValue(BlockStateProperties.FACING,Direction.NORTH);
        blocks.put(origin.offset(counter,0,back-1),station);
        int shelf = counter==left+1 ? right-1 : left+1;
        if (shelf==door) {
            put(counter,0,front+1,Blocks.SPRUCE_PLANKS);
            put(counter,1,front+1,RDBlocks.ANDON.asBlock());
        } else {
            put(shelf,0,back-1,trade.goods);
            put(shelf,1,back-1,RDBlocks.ANDON.asBlock());
            if (front==1) put(shelf,0,0,(variant & 4)==0 ? Blocks.BARREL : Blocks.SPRUCE_SLAB);
        }
    }

    // The eaves and solid deck at +3 form a complete roof even without the raised ridge.
    static GensokyoVillageDecorations.Group fitCanopy(ChunkAccess chunk, GensokyoVillageDecorations.Group group) {
        if (!group.theme().startsWith("machiya_")) return group;
        int ridge = group.origin().getY() + 4;
        boolean low = false;
        for (var prop : group.props()) {
            if (prop.pos().getY() != ridge) continue;
            var state = chunk.getBlockState(prop.pos());
            if (state.isAir()) continue;
            if (!state.is(BlockTags.LEAVES) || !state.hasProperty(BlockStateProperties.PERSISTENT)
                    || state.getValue(BlockStateProperties.PERSISTENT) || !state.getFluidState().isEmpty()) return group;
            low = true;
        }
        if (!low) return group;
        return new GensokyoVillageDecorations.Group(group.house(), group.theme(), group.origin(),
                group.width(), group.depth(), group.props().stream().filter(p -> p.pos().getY() != ridge).toList());
    }

    private void roof() {
        boolean tile = (variant & 8)==0 || width>=9;
        var stair = (tile ? Blocks.DEEPSLATE_TILE_STAIRS : Blocks.DARK_OAK_STAIRS).defaultBlockState();
        Block cap = tile ? Blocks.DEEPSLATE_TILE_SLAB : Blocks.DARK_OAK_SLAB;
        Block solid = tile ? Blocks.DEEPSLATE_TILES : Blocks.DARK_OAK_PLANKS;
        for (int x=0; x<width; x++) for (int z=0; z<depth; z++) {
            int rise = Math.min(z,depth-1-z);
            Direction uphill = z < depth/2 ? Direction.SOUTH : Direction.NORTH;
            if (rise==0) {
                blocks.put(origin.offset(x,3,z),stair.setValue(BlockStateProperties.HORIZONTAL_FACING,uphill));
            } else {
                put(x,3,z,solid);
                if (depth>=5 && rise==1)
                    blocks.put(origin.offset(x,4,z),stair.setValue(BlockStateProperties.HORIZONTAL_FACING,uphill));
                else put(x,4,z,depth==4 ? cap : solid);
            }
        }
    }

    private void put(int x, int y, int z, Block block) {
        blocks.put(origin.offset(x,y,z),block.defaultBlockState());
    }
}

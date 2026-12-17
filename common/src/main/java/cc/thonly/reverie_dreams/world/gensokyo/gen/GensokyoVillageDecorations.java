package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopBenchBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopCounterBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopConnections;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.io.IOException;
import java.util.*;

/** Seeded outdoor groups, planned once from the selected houses and written after authored blocks. */
final class GensokyoVillageDecorations {
    private static final String MARKER = "human-village-yards-v1";
    private final Map<Long, List<Group>> chunks = new TreeMap<>();
    private final boolean trialBlock;
    private final GensokyoVillageQuarter.Layout quarter;
    private final GensokyoMapData map;
    private final ServerLevel level;
    private final HolderLookup.Provider registries;
    private final GensokyoVillageGrounds grounds;
    private final Polygon2D village;
    private List<Group> yards=List.of();
    private GensokyoVillageFrontages.Plan frontagePlan;
    private final Set<Long> yardColumns=new HashSet<>();

    record Prop(BlockPos pos, BlockState state, List<String> inscription) {
        Prop(BlockPos pos, BlockState state) { this(pos, state, List.of()); }
    }
    record Group(Identifier house, String theme, BlockPos origin, int width, int depth, List<Prop> props) {
        Group { props=connect(props); }
    }

    private static List<Prop> connect(List<Prop> props) {
        var states=new HashMap<BlockPos,BlockState>();
        for(var p:props)states.put(p.pos(),p.state());
        return props.stream().map(p->{
            var state=p.state();
            boolean bench=state.getBlock() instanceof WorkshopBenchBlock;
            if(bench || state.getBlock() instanceof WorkshopCounterBlock) {
                for(int i=0;i<4;i++) {
                    var direction=WorkshopConnections.DIRECTIONS[i];var next=states.get(p.pos().relative(direction));
                    boolean joined=next!=null && (bench
                            ? next.getBlock() instanceof WorkshopBenchBlock
                                && direction.getAxis()!=state.getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis()
                                && next.getValue(BlockStateProperties.HORIZONTAL_FACING)==state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                            : next.getBlock() instanceof WorkshopCounterBlock);
                    state=state.setValue(WorkshopConnections.PROPERTIES[i],joined);
                }
            }
            return new Prop(p.pos(),state,p.inscription());
        }).toList();
    }

    GensokyoVillageDecorations(ServerLevel level, GensokyoMapData map,
                               List<GensokyoMapData.Anchor> houses, Map<Identifier, BoundingBox> bounds) {
        this.map = map;
        this.level = level;
        this.registries = level.registryAccess();
        village = villageBoundary(level);
        trialBlock = GensokyoVillageBlock.active(houses);
        quarter = houses.stream().anyMatch(GensokyoVillageQuarter::house) ? GensokyoVillageQuarter.layout(level.getSeed(),map) : null;
        var street = GensokyoVillageRiverStreet.load(level);
        grounds=new GensokyoVillageGrounds(level,map,houses,bounds,street);
        if (houses.isEmpty()) return;
        Set<Long> reserved = new HashSet<>();
        if (trialBlock) GensokyoVillageBlock.reserveCourtyard(reserved);
        if (quarter != null) quarter.reserve(reserved);
        frontagePlan=GensokyoVillageFrontages.plan(level,map,houses,bounds,village,grounds.passages(),reserved,street);
        yardColumns.addAll(frontagePlan.passages());
        for(var group:frontagePlan.groups()) register(group);
        yards=GensokyoVillageYards.plan(map,village,houses,bounds,frontagePlan.occupied(),frontagePlan.passages(),level.getSeed());
        for(var yard:yards) register(yard);
        chunks.replaceAll((key,value) -> List.copyOf(value));
        // Planning-only projections are discarded; runtime retains just the sparse groups.
    }

    private void register(Group group) {
        chunks.computeIfAbsent(ChunkPos.containing(group.origin()).pack(),ignored->new ArrayList<>()).add(group);
        for(int x=0;x<group.width();x++)for(int z=0;z<group.depth();z++)
            yardColumns.add(column(group.origin().getX()+x,group.origin().getZ()+z));
    }
    GensokyoVillageFrontages.Plan frontages(){return frontagePlan;}
    List<Group> groups() { return chunks.values().stream().flatMap(List::stream).toList(); }
    GensokyoVillageGrounds grounds(){return grounds;}
    List<Group> yards(){return yards;}
    boolean reserved(BlockPos pos){return grounds.reserved(pos) || (pos.getY()>=GensokyoVillageHeight.ground(map) && pos.getY()<=GensokyoVillageHeight.ground(map)+5 && yardColumns.contains(column(pos.getX(),pos.getZ())));}

    static Group orient(Identifier house,String theme,BlockPos origin,List<Prop> props,
                                int width,int depth,Direction facing,boolean flip) {
        Rotation rotation=switch(facing){case EAST->Rotation.CLOCKWISE_90;case SOUTH->Rotation.CLOCKWISE_180;
            case WEST->Rotation.COUNTERCLOCKWISE_90;default->Rotation.NONE;};
        var moved=props.stream().map(prop->{
            int x=prop.pos.getX()-origin.getX(),z=prop.pos.getZ()-origin.getZ();if(flip)x=width-1-x;
            int xx=switch(facing){case EAST->depth-1-z;case SOUTH->width-1-x;case WEST->z;default->x;};
            int zz=switch(facing){case EAST->x;case SOUTH->depth-1-z;case WEST->width-1-x;default->z;};
            return new Prop(new BlockPos(origin.getX()+xx,prop.pos.getY(),origin.getZ()+zz),prop.state.mirror(flip?Mirror.FRONT_BACK:Mirror.NONE).rotate(rotation),prop.inscription());
        }).toList();
        boolean turn=facing.getAxis()==Direction.Axis.X;
        return new Group(house,theme,origin,turn?depth:width,turn?width:depth,moved);
    }

    private static long column(int x, int z) { return BlockPos.asLong(x,0,z); }

    void generate(ChunkAccess chunk) {
        if (trialBlock) GensokyoVillageBlock.pave(chunk,map);
        if (quarter != null) quarter.pave(chunk,map);
        grounds.generate(chunk);
        GensokyoVillageRoads.generate(map, village, chunk);
        var groups = chunks.get(chunk.getPos().pack());
        if (groups==null || GensokyoStructureChunkState.has(chunk,MARKER)) return;
        for (var group : groups) {
            if (!available(chunk,group)) continue;
            for (var prop : group.props) {
                chunk.setBlockState(prop.pos,prop.state,Block.UPDATE_NONE);
                if (prop.state.getBlock() instanceof EntityBlock block) {
                    var entity=block.newBlockEntity(prop.pos,prop.state);
                    if (entity instanceof Container container) stock(group, prop, container);
                    if (entity instanceof SignBlockEntity sign && !prop.inscription().isEmpty()) {
                        var text = new SignText();
                        for (int line = 0; line < prop.inscription().size(); line++)
                            text = text.setMessage(line, Component.literal(prop.inscription().get(line)));
                        // Worldgen block entities are unattached. The interactive setter sends a level update.
                        var tag = new CompoundTag();
                        tag.put("front_text", SignText.DIRECT_CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), text).getOrThrow());
                        tag.putBoolean("is_waxed", true);
                        sign.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
                    }
                    if (entity!=null) chunk.setBlockEntity(entity);
                }
            }
        }
        GensokyoStructureChunkState.mark(chunk,MARKER);
        chunk.markUnsaved();
    }

    private void stock(Group group, Prop prop, Container container) {
        var table = VillageSupplies.table(group, prop);
        if (table == null) return;
        long seed = (level.getSeed() ^ net.minecraft.util.Mth.getSeed(prop.pos())) | 1L;
        if (container instanceof RandomizableContainerBlockEntity barrel) {
            barrel.setLootTable(table, seed);
        } else {
            // Workshop displays and wooden boxes persist items, not deferred loot keys.
            var params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(prop.pos()))
                    .create(LootContextParamSets.CHEST);
            level.getServer().reloadableRegistries().getLootTable(table).fill(container, params, seed);
        }
    }

    private boolean available(ChunkAccess chunk, Group group) {
        // Recheck the entire group before writing, including biome features generated this time.
        var p=new BlockPos.MutableBlockPos();
        int y=group.origin.getY();
        for (int x=0;x<group.width;x++) for (int z=0;z<group.depth;z++) {
            p.set(group.origin.getX()+x,y-1,group.origin.getZ()+z);
            var floor=chunk.getBlockState(p);
            if (!floor.isFaceSturdy(chunk,p,Direction.UP) || !floor.getFluidState().isEmpty()) return false;
            for (int dy=0;dy<2;dy++) {
                p.setY(y+dy);
                if (!chunk.getBlockState(p).isAir()) return false;
            }
        }
        for(var prop:group.props) {
            var current=chunk.getBlockState(prop.pos);
            if(prop.pos.getY()<y) {
                if(!current.is(Blocks.GRASS_BLOCK) && !current.is(Blocks.DIRT) && !current.is(Blocks.COARSE_DIRT)
                        && !(current.is(Blocks.GRAVEL) && grounds.columns().contains(column(prop.pos.getX(),prop.pos.getZ())))) return false;
            } else if(!current.isAir()) return false;
        }
        return true;
    }

    static Polygon2D villageBoundary(ServerLevel level) {
        // Use authored geometry without the spawn policy's 32-block buffer or user policy edits.
        try (var reader=level.getServer().getResourceManager().getResourceOrThrow(Identifier.parse("reverie_dreams:regions.json")).openAsReader()) {
            for (var entry : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("regions")) {
                var region=entry.getAsJsonObject();
                if (!"human_village".equals(region.get("id").getAsString())) continue;
                var vertices=region.getAsJsonArray("vertices");double[] xs=new double[vertices.size()],zs=new double[vertices.size()];
                for (int i=0;i<xs.length;i++) {xs[i]=vertices.get(i).getAsJsonArray().get(0).getAsDouble();zs[i]=vertices.get(i).getAsJsonArray().get(1).getAsDouble();}
                return new Polygon2D(xs,zs,0);
            }
            throw new IllegalStateException("Missing authored human village boundary");
        } catch (IOException e) { throw new IllegalStateException("Cannot load village decoration boundary",e); }
    }
}

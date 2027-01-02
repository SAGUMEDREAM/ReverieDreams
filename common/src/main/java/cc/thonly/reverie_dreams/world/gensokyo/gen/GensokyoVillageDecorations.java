package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopBenchBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopCounterBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopConnections;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import cc.thonly.reverie_dreams.world.settlement.HumanDoorPassage;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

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
    private List<Group> streetlights = List.of();
    private final Map<Long, List<Group>> lightChunks = new TreeMap<>();
    private List<GensokyoVillageCommons.Planned> commons = List.of();
    private final Map<BlockPos, Prop> yardVisits = new LinkedHashMap<>();
    private List<GensokyoVillageCourtyards.Planned> courtyards = List.of();
    private List<GensokyoVillageWallMarkets.Planned> wallMarkets = List.of();
    private GensokyoVillageLivestock livestock;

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
        for(var yard:yards) { register(yard); registerYardVisits(yard); }
        streetlights = GensokyoVillageStreetlights.plan(map, village, houses, bounds,
                frontagePlan.occupied(), frontagePlan.passages(), level.getSeed());
        for (var light : streetlights) {
            lightChunks.computeIfAbsent(ChunkPos.containing(light.origin()).pack(), ignored -> new ArrayList<>()).add(light);
            for (var prop : light.props()) yardColumns.add(column(prop.pos().getX(), prop.pos().getZ()));
        }
        commons = GensokyoVillageCommons.plan(map, village, houses, bounds, frontagePlan.occupied(),
                frontagePlan.passages(), streetlights, level.getSeed());
        for (var space : commons) {
            register(space.group());
            for (var p : space.site().access()) yardColumns.add(column(p.getX(), p.getZ()));
        }
        courtyards = GensokyoVillageCourtyards.plan(level, map, houses, bounds, frontagePlan, yards, groups(), streetlights, level.getSeed());
        var extraOccupied = new HashSet<>(frontagePlan.occupied());
        extraOccupied.addAll(yardColumns);
        for(var space:commons) GensokyoVillageFrontages.reserve(extraOccupied,space.group());
        for(var light:streetlights)for(var prop:light.props())for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)
            extraOccupied.add(column(prop.pos().getX()+dx,prop.pos().getZ()+dz));
        for(var yard:courtyards)for(var p:yard.site().access()){extraOccupied.add(column(p.getX(),p.getZ()));yardColumns.add(column(p.getX(),p.getZ()));}
        wallMarkets = GensokyoVillageWallMarkets.plan(level,map,village,houses,bounds,extraOccupied,frontagePlan.passages(),level.getSeed());
        for(var market:wallMarkets){register(market.group());for(var p:market.site().access())yardColumns.add(column(p.getX(),p.getZ()));}
        extraOccupied.addAll(yardColumns);
        for (var market : wallMarkets) GensokyoVillageFrontages.reserve(extraOccupied, market.group());
        for (var stand : GensokyoVillageFrontages.sideStands(frontagePlan, map, village, extraOccupied, level.getSeed()))
            register(stand);
        extraOccupied.addAll(grounds.columns());
        for (var shelter : GensokyoVillageShelters.plan(level, map, village, houses, bounds, extraOccupied, yardColumns, level.getSeed()))
            register(shelter);
        livestock = new GensokyoVillageLivestock(level,yards,courtyards);
        for(var pen:livestock.plans()) {
            chunks.get(ChunkPos.containing(pen.original().origin()).pack()).replaceAll(g->g==pen.original()?pen.group():g);
            yardVisits.keySet().removeIf(pen.site()::contains);
        }
        yards=yards.stream().map(g->livestock.plans().stream().filter(p->p.original()==g).map(GensokyoVillageLivestock.Planned::group).findFirst().orElse(g)).toList();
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
    List<BlockPos> streetlights(){return streetlights.stream().map(g -> g.props().getFirst().pos()).toList();}
    List<GensokyoVillageCommons.Site> commons(){return commons.stream().map(GensokyoVillageCommons.Planned::site).toList();}
    private void registerYardVisits(Group yard) {
        var states = new HashMap<BlockPos, BlockState>();
        for (var prop : yard.props()) states.put(prop.pos(), prop.state());
        int added = 0;
        for (var fixture : yard.props()) {
            var state = fixture.state();
            if (fixture.pos().getY() != yard.origin().getY()
                    || !(state.getBlock() instanceof WorkshopBenchBlock || state.is(Blocks.BARREL)
                    || state.is(Blocks.WATER_CAULDRON) || state.is(Blocks.COMPOSTER) || state.is(Blocks.CRAFTING_TABLE))) continue;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                var stop = fixture.pos().relative(direction);
                if (stop.getX() < yard.origin().getX() || stop.getX() >= yard.origin().getX() + yard.width()
                        || stop.getZ() < yard.origin().getZ() || stop.getZ() >= yard.origin().getZ() + yard.depth()
                        || states.containsKey(stop) || states.containsKey(stop.above()) || yardVisits.containsKey(stop)) continue;
                yardVisits.put(stop, fixture);
                if (++added == 2) return;
                break;
            }
        }
    }

    List<GensokyoVillageCourtyards.Site> courtyards(){return courtyards.stream().map(GensokyoVillageCourtyards.Planned::site).toList();}
    List<GensokyoVillageWallMarkets.Site> wallMarkets(){return wallMarkets.stream().map(GensokyoVillageWallMarkets.Planned::site).toList();}
    List<GensokyoVillageLivestock.Site> livestock(){return livestock==null?List.of():livestock.sites();}
    void tickLivestock(){if(livestock!=null)livestock.tick();}
    boolean livestockPenAt(BlockPos p){return livestock!=null&&livestock.contains(p);}
    void livestockDoorOpened(BlockPos p){if(livestock!=null)livestock.doorOpened(p);}
    Map<BlockPos,BlockPos> marketPosts(){
        var result=new LinkedHashMap<BlockPos,BlockPos>();if(frontagePlan!=null)result.putAll(frontagePlan.marketPosts());
        for(var market:wallMarkets){var p=market.site().workstation();var chunk=level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4);
            var fixture=market.group().props().stream().filter(prop->prop.pos().equals(p)).findFirst().orElseThrow();
            if(chunk!=null&&chunk.getBlockState(p).is(fixture.state().getBlock()))result.put(p,market.site().operator());
        }return Map.copyOf(result);
    }
    Map<BlockPos,BlockPos> householdVisits(BlockPos bed){
        if(bed==null)return Map.of();
        var bedChunk=level.getChunkSource().getChunkNow(bed.getX()>>4,bed.getZ()>>4);
        if(bedChunk==null||!(bedChunk.getBlockState(bed).getBlock() instanceof BedBlock))return Map.of();
        var result=new LinkedHashMap<BlockPos,BlockPos>();var usable=visits();
        for(var yard:courtyards){if(yard.homes().stream().noneMatch(box->box.isInside(bed))||!active(yard))continue;
            var site=yard.site();for(var visit:usable.entrySet()){var p=visit.getKey();if(p.getX()>=site.origin().getX()&&p.getX()<site.origin().getX()+site.width()&&p.getZ()>=site.origin().getZ()&&p.getZ()<site.origin().getZ()+site.depth())result.put(p,visit.getValue());}
            // The clear space inside the gate also serves yards without a bench.
            if(result.isEmpty()){
                var stop=site.entrance().getFirst().relative(site.gateFacing().getOpposite(),2);
                if(HumanDoorPassage.standable(level,stop))result.put(stop,yard.supports().getFirst().pos());
            }
        }return Map.copyOf(result);
    }
    private boolean active(GensokyoVillageCourtyards.Planned yard){
        var o=yard.site().origin();var chunk=level.getChunkSource().getChunkNow(o.getX()>>4,o.getZ()>>4);
        return chunk!=null&&yard.supports().stream().allMatch(p->chunk.getBlockState(p.pos()).is(p.state().getBlock()))
                &&yard.additions().stream().allMatch(p->chunk.getBlockState(p.pos()).equals(p.state()));
    }

    Map<BlockPos,BlockPos> visits() {
        var result = new LinkedHashMap<BlockPos,BlockPos>();
        if (frontagePlan != null) result.putAll(frontagePlan.visits());
        // Existing planted/work yards become usable daily destinations without changing their geometry.
        for (var visit : yardVisits.entrySet()) {
            var fixture = visit.getValue();
            var chunk = level.getChunkSource().getChunkNow(fixture.pos().getX() >> 4, fixture.pos().getZ() >> 4);
            if (chunk != null && chunk.getBlockState(fixture.pos()).is(fixture.state().getBlock())
                    && HumanDoorPassage.standable(level, visit.getKey()))
                result.put(visit.getKey(), fixture.pos());
        }
        for (var space : commons) for (var visit : space.visits().entrySet()) {
            var chunk = level.getChunkSource().getChunkNow(visit.getValue().getX() >> 4, visit.getValue().getZ() >> 4);
            if (chunk == null) continue;
            var fixture = space.group().props().stream().filter(p -> p.pos().equals(visit.getValue())).findFirst().orElseThrow();
            if (chunk.getBlockState(fixture.pos()).is(fixture.state().getBlock())) result.put(visit.getKey(),visit.getValue());
        }
        return Map.copyOf(result);
    }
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
        generateLights(chunk);
        var groups = chunks.get(chunk.getPos().pack());
        if (groups==null || GensokyoStructureChunkState.has(chunk,MARKER)) { generateCourtyardGates(chunk); return; }
        for (var planned : groups) {
            var group = GensokyoVillageMachiya.fitCanopy(chunk, planned);
            if (!available(chunk,group)) continue;
            for (var prop : group.props) {
                chunk.setBlockState(prop.pos,prop.state,Block.UPDATE_NONE);
                if (prop.state.getBlock() instanceof EntityBlock block) {
                    var entity=block.newBlockEntity(prop.pos,prop.state);
                    if (entity instanceof Container container) stock(group, prop, container);
                    if (entity instanceof SignBlockEntity sign) inscribe(sign,prop,registries);
                    if (entity!=null) chunk.setBlockEntity(entity);
                }
            }
            if(livestock!=null)livestock.placed(chunk,group);
        }
        GensokyoStructureChunkState.mark(chunk,MARKER);
        chunk.markUnsaved();
        generateCourtyardGates(chunk);
    }

    static void inscribe(SignBlockEntity sign, Prop prop, HolderLookup.Provider registries) {
        if (prop.inscription().isEmpty()) return;
        var text = new SignText();
        for (int line = 0; line < prop.inscription().size(); line++)
            text = text.setMessage(line, Component.literal(prop.inscription().get(line)));
        // Worldgen block entities are unattached. The interactive setter sends a level update.
        var tag = new CompoundTag();
        tag.put("front_text", SignText.DIRECT_CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), text).getOrThrow());
        tag.putBoolean("is_waxed", true);
        sign.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
    }

    private void generateCourtyardGates(ChunkAccess chunk){
        String marker="human-village-household-gates-v1";
        var local=courtyards.stream().filter(y->ChunkPos.containing(y.site().origin()).equals(chunk.getPos())).toList();
        if(local.isEmpty()||GensokyoStructureChunkState.has(chunk,marker))return;
        for(var yard:local){
            if(yard.supports().stream().anyMatch(p->!chunk.getBlockState(p.pos()).is(p.state().getBlock()))
                    ||yard.additions().stream().anyMatch(p->!chunk.getBlockState(p.pos()).isAir())
                    ||yard.site().entrance().stream().anyMatch(p->!HumanDoorPassage.standable(chunk,p)))continue;
            for(var p:yard.additions())chunk.setBlockState(p.pos(),p.state(),Block.UPDATE_NONE);
        }
        GensokyoStructureChunkState.mark(chunk,marker);chunk.markUnsaved();
    }

    private void stock(Group group, Prop prop, Container container) {
        var table = VillageSupplies.table(group, prop);
        if (table == null) return;
        long seed = (level.getSeed() ^ Mth.getSeed(prop.pos())) | 1L;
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

    private void generateLights(ChunkAccess chunk) {
        String marker = "human-village-streetlights-v1";
        var groups = lightChunks.get(chunk.getPos().pack());
        if (groups == null || GensokyoStructureChunkState.has(chunk, marker)) return;
        for (var group : groups) {
            if (!available(chunk, group)) continue;
            for (var prop : group.props()) chunk.setBlockState(prop.pos(), prop.state(), Block.UPDATE_NONE);
        }
        GensokyoStructureChunkState.mark(chunk, marker);
        chunk.markUnsaved();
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
                        && !(current.is(Blocks.PACKED_MUD) && grounds.apronEdge(prop.pos))) return false;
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

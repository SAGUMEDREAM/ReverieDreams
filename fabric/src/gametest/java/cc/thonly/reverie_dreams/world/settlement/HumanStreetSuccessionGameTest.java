package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoMapInstaller;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import eu.pb4.sgui.impl.virtual.merchant.VirtualMerchantScreenHandler;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

/** Generated-map enrollment and real inventories, without register/install fixture shortcuts. */
public final class HumanStreetSuccessionGameTest {
    @GameTest(setupTicks = 10, maxTicks = 12000)
    public void generatedStreetAcceptsNewIdentitiesAndConservesShopAndDeceasedCarriersCargo(GameTestHelper helper) {
        var level = generatedLevel(helper);
        helper.assertTrue(level != null && level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator, "real Gensokyo dimension");
        var generator = (GensokyoChunkGenerator) level.getChunkSource().getGenerator();
        var prepared = generator.prepareAuthoredStructures(level);
        // This runner advances thousands of ticks/second; world preparation uses wall-clock I/O.
        // Complete fixture setup before counting the behaviour deadline.
        prepared.orTimeout(90, TimeUnit.SECONDS).join();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        level.getServer().clockManager().setTotalTicks(clock, 6000);
        HumanEntity[] owner = {null}, carrier = {null};
        UUID[] oldOwner = {null}, oldCarrier = {null};
        CompoundTag[] unloadedNeighbour = {null};
        BlockPos[] supply = {null};
        HumanVillageShop.Locations[] shop = {null};
        var forced = new ArrayList<ChunkPos>();
        ServerPlayer[] visitor = {null};
        helper.onEachTick(() -> {
            level.getServer().clockManager().setTotalTicks(clock, 6000);
            if (level.getGameTime() % 2000 == 0) {
                var street = HumanVillageStreet.existing(level);
                System.out.println("GENERATED_STREET_PROGRESS tick=" + level.getGameTime()
                        + " status=" + (street == null ? "no street" : street.status())
                        + " owner=" + (owner[0] == null ? "none" : owner[0].position())
                        + " carrier=" + (carrier[0] == null ? "none" : carrier[0].position())
                        + " arrivals=" + (HumanStreetArrivals.existing(level) == null ? "none" : HumanStreetArrivals.existing(level).status()));
            }
        });
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(prepared.isDone(), "authored catalogue ready"))
                .thenExecute(() -> {
                    var structures = prepared.join();
                    var homes = structures.bounds().values().stream().map(box -> structures.humanResidence(box.getCenter()).orElse(null))
                            .filter(Objects::nonNull).distinct().toList();
                    var chosen = homes.stream().filter(a -> HumanVillageShop.locations(a).isPresent())
                            .max(Comparator.comparingLong(a -> homes.stream().filter(h -> h.pos().distSqr(a.pos()) < 32 * 32).count())).orElseThrow();
                    BlockPos center = HumanVillageShop.locations(chosen).orElseThrow().post();
                    // Only a disposable native fixture force-loads these chunks. Production arrivals never do.
                    for (int x = (center.getX() - 64) >> 4; x <= (center.getX() + 64) >> 4; x++)
                        for (int z = (center.getZ() - 64) >> 4; z <= (center.getZ() + 64) >> 4; z++) {
                            level.setChunkForced(x, z, true); level.getChunk(x, z);
                            forced.add(new ChunkPos(x, z));
                        }
                    System.out.println("GENERATED_STREET_LOCATION anchor=" + chosen.id() + " center=" + center);
                    visitor[0] = helper.makeMockServerPlayerInLevel();
                    visitor[0].teleportTo(level, center.getX() + 12.5, center.getY() + 2, center.getZ() + .5, Set.of(), 0, 0, false);
                    GensokyoMapInstaller.refresh(level.getServer());
                }).thenWaitUntil(() -> {
                    var street = HumanVillageStreet.existing(level);
                    helper.assertTrue(street != null && street.residents().size() == 6, "six ordinary generated residents enroll naturally: "
                            + (street == null ? "street not yet registered" : street.residents()));
                    var binding = level.getDataStorage().get(HumanVillageShop.State.TYPE).binding();
                    shop[0] = binding.locations();
                    owner[0] = (HumanEntity) level.getEntity(binding.resident());
                    carrier[0] = (HumanEntity) level.getEntity(street.carrier().id());
                    helper.assertTrue(owner[0] != null && carrier[0] != null, "original owner and carrier loaded");
                    for (var member : street.residents()) {
                        helper.assertTrue(prepared.join().humanResidenceAt(member.home()), "each home has generated residential provenance");
                        helper.assertTrue(!prepared.join().fixedHumanBuildingAt(member.home()), "fixed landmarks never enrolled");
                    }
                }).thenExecute(() -> {
                    // Any loaded corner shop may win natural enrollment. Follow the actual shop,
                    // including its complete path-search margin, rather than the survey's first candidate.
                    BlockPos center = shop[0].post();
                    for (int x = (center.getX() - 64) >> 4; x <= (center.getX() + 64) >> 4; x++)
                        for (int z = (center.getZ() - 64) >> 4; z <= (center.getZ() + 64) >> 4; z++) {
                            level.setChunkForced(x, z, true); level.getChunk(x, z);
                            var chunk = new ChunkPos(x, z);
                            if (!forced.contains(chunk)) forced.add(chunk);
                        }
                    visitor[0].teleportTo(level, center.getX() + 12.5, center.getY() + 2, center.getZ() + .5, Set.of(), 0, 0, false);
                    System.out.println("GENERATED_ACTUAL_SHOP center=" + center);
                }).thenWaitUntil(() -> {
                    var street = HumanVillageStreet.existing(level);
                    for (var member : street.residents()) {
                        var human = (HumanEntity) level.getEntity(member.id());
                        helper.assertTrue(human != null && member.post() != null, "each naturally enrolled neighbour finds a daytime destination: " + member.slot());
                    }
                    helper.assertTrue(street.residents().stream().map(HumanVillageStreet.Resident::post).distinct().count() == 6, "six separate day destinations");
                    helper.assertTrue(near(owner[0], shop[0].post()), "generated owner physically opens shop");
                }).thenExecute(() -> {
                    System.out.println("GENERATED_SIX_RESIDENTS_PROOF " + HumanVillageStreet.existing(level).residents());
                    var goods = box(level, shop[0].goods()); goods.clearContent();
                    outer: for (int distance = 12; distance >= 8; distance--) for (var direction : Direction.Plane.HORIZONTAL) {
                        BlockPos chest = shop[0].post().relative(direction, distance), approach = chest.relative(direction.getClockWise());
                        if (!HumanResidenceGoal.loadedStand(level, chest) || !HumanResidenceGoal.loadedStand(level, approach)
                                || prepared.join().humanResidenceAt(chest) || approach.distSqr(carrier[0].residenceBed()) > 46 * 46) continue;
                        var original = level.getBlockState(chest);
                        level.setBlockAndUpdate(chest, Blocks.BARREL.defaultBlockState());
                        if (!traceRoute(level, carrier[0], HumanDoorPassage.standingNode(level, carrier[0].residenceBed()), approach)
                                || !traceRoute(level, carrier[0], approach, shop[0].post())) {
                            level.setBlockAndUpdate(chest, original); continue;
                        }
                        if (HumanVillageStreet.bindSupply(level, chest, approach)) { supply[0] = chest; break outer; }
                    }
                    helper.assertTrue(supply[0] != null, "real supply box binds from a safe street position");
                    System.out.println("GENERATED_SUPPLY chest=" + supply[0] + " stand=" + HumanVillageStreet.existing(level).supply().approach());
                    traceRoute(level, carrier[0], HumanDoorPassage.standingNode(level, carrier[0].residenceBed()), HumanVillageStreet.existing(level).supply().approach());
                    for (var direction : Direction.Plane.HORIZONTAL) {
                        var target = shop[0].goods().relative(direction);
                        if (HumanResidenceGoal.loadedStand(level, target))
                            traceRoute(level, carrier[0], HumanVillageStreet.existing(level).supply().approach(), target);
                    }
                    box(level, supply[0]).setItem(0, new ItemStack(Items.BOOK, 3));
                }).thenWaitUntil(() -> helper.assertTrue(data(level).haul(carrier[0].getUUID()) != null
                        && data(level).haul(carrier[0].getUUID()).cargo().getCount() == 3,
                        "original carrier physically picks up all three books: " + HumanVillageStreet.existing(level).status()))
                .thenExecute(() -> {
                    HumanVillageStreet.pause(level, true);
                    oldOwner[0] = owner[0].getUUID(); oldCarrier[0] = carrier[0].getUUID();
                    carrier[0].hurtServer(level, level.damageSources().generic(), 10000);
                    helper.assertTrue(HumanVillageStreet.existing(level).carrier().deceased(), "carrier is confirmed dead");
                    long due = HumanStreetArrivals.existing(level).due();
                    helper.assertTrue(due == level.getGameTime() + 2400, "first death starts the full 2400-tick cooldown");
                    var source = box(level, supply[0]);
                    for (int slot = 0; slot < source.getContainerSize(); slot++) source.setItem(slot, new ItemStack(Items.STONE, 64));
                    var trade = data(level).trade(oldOwner[0]);
                    helper.assertTrue(data(level).repriceTrade(oldOwner[0], trade, new ItemStack(RDItems.COPPER_COIN.asItem(), 13)),
                            "custom quote installed before owner death");
                    box(level, shop[0].goods()).setItem(0, new ItemStack(Items.BOOK, 2));
                    box(level, shop[0].till()).setItem(0, new ItemStack(RDItems.COPPER_COIN.asItem(), 11));
                    owner[0].hurtServer(level, level.damageSources().generic(), 10000);
                    helper.assertTrue(HumanStreetArrivals.existing(level).due() == due, "second death does not postpone first arrival");
                    HumanStreetArrivals.tick(level);
                    helper.assertTrue(HumanVillageStreet.existing(level).resident(oldOwner[0]).deceased(), "cooldown does not resurrect an owner");
                    makeDueAndReload(level);
                }).thenWaitUntil(() -> {
                    var binding = level.getDataStorage().get(HumanVillageShop.State.TYPE).binding();
                    helper.assertFalse(binding.resident().equals(oldOwner[0]), "new owner arrives with a new UUID: " + HumanStreetArrivals.existing(level).status());
                    owner[0] = (HumanEntity) level.getEntity(binding.resident());
                    helper.assertTrue(owner[0] != null && owner[0].isAlive(), "replacement exists once");
                    var trade = data(level).trade(owner[0].getUUID());
                    helper.assertTrue(trade != null && trade.payment().getCount() == 13, "custom price survives owner death and SavedData roundtrip");
                    helper.assertTrue(box(level, shop[0].goods()).getItem(0).getCount() == 2
                            && box(level, shop[0].till()).getItem(0).getCount() == 11, "succession neither seeds stock nor resets till");
                    helper.assertTrue(HumanStreetArrivals.existing(level).point() != null
                            && !prepared.join().humanResidenceAt(HumanStreetArrivals.existing(level).point()), "default arrival point lies outdoors beyond generated homes");
                    helper.assertTrue(HumanStreetArrivals.existing(level).departed().stream().anyMatch(r -> r.id().equals(oldOwner[0]) && r.deceased()), "old owner remains a departed identity");
                }).thenWaitUntil(() -> helper.assertTrue(near(owner[0], shop[0].post()), "new owner physically walks from perimeter to original counter"))
                .thenExecute(() -> {
                    var player = visitor[0];
                    player.teleportTo(level, shop[0].post().getX() + .5, shop[0].post().getY(), shop[0].post().getZ() - .5, Set.of(), 0, 0, false);
                    helper.assertTrue(owner[0].settlementTradeSession().open(owner[0], player), "new owner opens the existing player trade");
                    var menu = (VirtualMerchantScreenHandler) player.containerMenu;
                    menu.getSlot(0).setByPlayer(new ItemStack(RDItems.COPPER_COIN.asItem(), 13));
                    player.connection.handleContainerClick(new ServerboundContainerClickPacket(menu.containerId, menu.getStateId(), (short) 2, (byte) 0,
                            ContainerInput.PICKUP, new Int2ObjectOpenHashMap<HashedStack>(), HashedStack.EMPTY));
                    helper.assertTrue(menu.getCarried().is(Items.BOOK) && box(level, shop[0].goods()).getItem(0).getCount() == 1
                            && box(level, shop[0].till()).getItem(0).getCount() == 24, "replacement sells exactly one book for thirteen real coins");
                    menu.setCarried(ItemStack.EMPTY); owner[0].settlementTradeSession().close();
                    makeDueAndReload(level);
                }).thenIdle(180).thenExecute(() -> {
                    helper.assertTrue(HumanVillageStreet.existing(level).carrier().id().equals(oldCarrier[0])
                            && HumanVillageStreet.existing(level).carrier().deceased(), "full source blocks carrier succession");
                    helper.assertTrue(data(level).haul(oldCarrier[0]).cargo().getCount() == 3, "blocked recovery retains all three in escrow");
                    box(level, supply[0]).setItem(0, ItemStack.EMPTY);
                }).thenWaitUntil(() -> {
                    var member = HumanVillageStreet.existing(level).carrier();
                    helper.assertFalse(member.id().equals(oldCarrier[0]), "new carrier arrives after exact recovery: " + HumanStreetArrivals.existing(level).status());
                    carrier[0] = (HumanEntity) level.getEntity(member.id());
                    helper.assertTrue(carrier[0] != null && data(level).haul(oldCarrier[0]) == null
                            && box(level, supply[0]).getItem(0).getCount() == 3, "three books returned once before replacement");
                    helper.assertTrue(HumanStreetArrivals.existing(level).departed().size() == 2, "both deaths stay in history");
                }).thenExecute(() -> {
                    makeDueAndReload(level);
                    HumanStreetArrivals.tick(level);
                    helper.assertTrue(HumanVillageStreet.existing(level).residents().size() == 6, "repeated arrival ticks and reload keep six identities");
                    var member = HumanVillageStreet.existing(level).residents().stream().filter(r -> r.slot() == 2).findFirst().orElseThrow();
                    var human = (HumanEntity) level.getEntity(member.id());
                    var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess()); human.save(out);
                    human.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                    unloadedNeighbour[0] = out.buildResult();
                    HumanStreetArrivals.tick(level);
                    helper.assertFalse(HumanVillageStreet.existing(level).resident(member.id()).deceased(), "unload never becomes a vacancy");
                }).thenIdle(5).thenExecute(() -> {
                    var restored = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.LOAD);
                    restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), unloadedNeighbour[0]));
                    helper.assertTrue(level.addFreshEntity(restored), "unloaded living neighbour returns with the same UUID");
                    box(level, shop[0].goods()).clearContent(); HumanVillageStreet.pause(level, false);
                }).thenWaitUntil(() -> helper.assertTrue(box(level, shop[0].goods()).getItem(0).is(Items.BOOK)
                        && box(level, shop[0].goods()).getItem(0).getCount() == 3
                        && data(level).haul(carrier[0].getUUID()) == null, "successor physically picks up and delivers the recovered three books"))
                .thenExecute(() -> {
                    var receipts = data(level).haulReceipts();
                    helper.assertTrue(receipts.stream().filter(r -> r.resident().equals(oldCarrier[0]) && r.action().equals("returned_to_source")).count() == 1, "old cargo has exactly one return receipt");
                    System.out.println("GENERATED_SUCCESSION_PROOF six=true owner=" + owner[0].getUUID() + " carrier=" + carrier[0].getUUID()
                            + " oldOwner=" + oldOwner[0] + " oldCarrier=" + oldCarrier[0] + " cargo=3 till=24 archive=2 receipts=" + receipts);
                    for (var member : HumanVillageStreet.existing(level).residents())
                        ((HumanEntity) level.getEntity(member.id())).hurtServer(level, level.damageSources().generic(), 10000);
                    helper.assertTrue(HumanVillageStreet.existing(level).residents().stream().allMatch(HumanVillageStreet.Resident::deceased), "all six original slots can be empty at once");
                    makeDueAndReload(level);
                }).thenWaitUntil(() -> helper.assertTrue(HumanVillageStreet.existing(level).residents().stream().filter(r -> !r.deceased()).count() == 1,
                        "server-level arrival timer still works with zero original residents alive: " + HumanStreetArrivals.existing(level).status()))
                .thenExecute(() -> {
                    System.out.println("GENERATED_ALL_DEAD_SUCCESSION_PROOF alive=1 departed=" + HumanStreetArrivals.existing(level).departed().size());
                    for (var chunk : forced) level.setChunkForced(chunk.x(), chunk.z(), false);
                }).thenSucceed();
    }

    @GameTest(setupTicks = 1)
    public void allFiftyThreeVariantsRetainSaveIndicesAndReviewedArmModels(GameTestHelper helper) {
        helper.assertTrue(MobSkinTypes.HUMAN_VARIANTS.size() == 53, "five original plus forty-eight reviewed skins");
        var level = helper.getLevel();
        for (int variant = 0; variant < 53; variant++) {
            var human = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.LOAD); human.setVariant(variant);
            var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess()); human.save(out);
            var restored = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.LOAD);
            restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
            helper.assertTrue(restored.variant() == variant && restored.getSkinType() == MobSkinTypes.HUMAN_VARIANTS.get(variant), "variant survives save: " + variant);
            helper.assertTrue(restored.getSkinType().isSlim() == (variant != 2), "Alex/Steve mapping preserved: " + variant);
        }
        helper.succeed();
    }

    @GameTest(setupTicks = 10)
    public void arrivalSafetyRejectsHazardsAndDoesNotLoadDistantChunks(GameTestHelper helper) {
        var level = helper.getLevel();
        var point = helper.absolutePos(new BlockPos(2, 3, 2));
        for (BlockPos pos : BlockPos.betweenClosed(point.offset(-1, -1, -1), point.offset(1, 1, 1)))
            level.setBlockAndUpdate(pos, pos.getY() < point.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        helper.assertTrue(HumanStreetArrivals.safeArrival(level, point), "loaded stone-floor arrival is safe");
        for (var hazard : List.of(Blocks.FIRE, Blocks.LAVA, Blocks.CACTUS, Blocks.SWEET_BERRY_BUSH, Blocks.WITHER_ROSE)) {
            level.setBlock(point.east(), hazard.defaultBlockState(), 2);
            helper.assertFalse(HumanStreetArrivals.safeArrival(level, point), "nearby hazard rejected: " + hazard);
        }
        level.setBlock(point.east(), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(point.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
        helper.assertFalse(HumanStreetArrivals.safeArrival(level, point), "damaging floor rejected");
        var far = point.offset(100000, 0, 100000);
        helper.assertTrue(level.getChunkSource().getChunkNow(far.getX() >> 4, far.getZ() >> 4) == null, "distant chunk starts unloaded");
        helper.assertFalse(HumanStreetArrivals.safeArrival(level, far), "unloaded arrival rejected");
        helper.assertTrue(level.getChunkSource().getChunkNow(far.getX() >> 4, far.getZ() >> 4) == null, "checking arrival never loads a chunk");
        helper.succeed();
    }

    private static boolean near(HumanEntity human, BlockPos position) { return human.position().distanceToSqr(Vec3.atBottomCenterOf(position)) < 1; }

    private static boolean traceRoute(ServerLevel level, HumanEntity human, BlockPos from, BlockPos to) {
        var evaluator = new HumanWalkNodeEvaluator();
        evaluator.setCanPassDoors(true); evaluator.setCanOpenDoors(true); evaluator.searchStart = from;
        BlockPos min = new BlockPos(Math.min(from.getX(), human.getBlockX()) - 8, Math.min(from.getY(), human.getBlockY()) - 8, Math.min(from.getZ(), human.getBlockZ()) - 8);
        BlockPos max = new BlockPos(Math.max(from.getX(), human.getBlockX()) + 8, Math.max(from.getY(), human.getBlockY()) + 8, Math.max(from.getZ(), human.getBlockZ()) + 8);
        min = new BlockPos(Math.min(min.getX(), to.getX() - 8), Math.min(min.getY(), to.getY() - 8), Math.min(min.getZ(), to.getZ() - 8));
        max = new BlockPos(Math.max(max.getX(), to.getX() + 8), Math.max(max.getY(), to.getY() + 8), Math.max(max.getZ(), to.getZ() + 8));
        var path = new PathFinder(evaluator, 512).findPath(
                new PathNavigationRegion(level, min, max), human, Set.of(to), 64, 0, 1);
        System.out.println("GENERATED_ROUTE_DIAGNOSTIC from=" + from + " to=" + to + " path="
                + (path == null ? "null" : "reaches=" + path.canReach() + ",end=" + path.getEndNode() + ",nodes=" + path.getNodeCount()));
        return path != null && path.canReach();
    }

    /** Vanilla GameTest deliberately omits datapack dimensions; restore only this disposable fixture's real dimension. */
    @SuppressWarnings("unchecked")
    private static ServerLevel generatedLevel(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var existing = server.getLevel(RDBuiltinLevels.GENSOKYO);
        if (existing != null) return existing;
        try (var reader = server.getResourceManager().getResourceOrThrow(Identifier.parse("reverie_dreams:dimension/gensokyo.json")).openAsReader()) {
            var stem = LevelStem.CODEC.parse(
                    server.registryAccess().createSerializationContext(JsonOps.INSTANCE),
                    JsonParser.parseReader(reader)).getOrThrow();
            var storage = MinecraftServer.class.getDeclaredField("storageSource"); storage.setAccessible(true);
            var executor = MinecraftServer.class.getDeclaredField("executor"); executor.setAccessible(true);
            var levels = MinecraftServer.class.getDeclaredField("levels"); levels.setAccessible(true);
            var world = server.getWorldData();
            var level = new ServerLevel(server, (Executor) executor.get(server),
                    (LevelStorageSource.LevelStorageAccess) storage.get(server),
                    new DerivedLevelData(world, world.overworldData()), RDBuiltinLevels.GENSOKYO,
                    stem, false, BiomeManager.obfuscateSeed(server.getWorldGenSettings().options().seed()), List.of(), false);
            ((Map<ResourceKey<Level>, ServerLevel>) levels.get(server)).put(RDBuiltinLevels.GENSOKYO, level);
            server.getPlayerList().addWorldborderListener(level);
            return level;
        } catch (ReflectiveOperationException | IOException error) {
            throw new IllegalStateException("Cannot initialize disposable generated dimension", error);
        }
    }
    private static RandomizableContainerBlockEntity box(ServerLevel level, BlockPos position) { return (RandomizableContainerBlockEntity) level.getBlockEntity(position); }
    private static SettlementPilotData data(ServerLevel level) { return SettlementPilotData.getOrCreate(level); }
    private static void makeDueAndReload(ServerLevel level) {
        CompoundTag tag = (CompoundTag) HumanStreetArrivals.State.CODEC.encodeStart(NbtOps.INSTANCE, HumanStreetArrivals.existing(level)).getOrThrow();
        tag.putLong("due", level.getGameTime());
        level.getDataStorage().set(HumanStreetArrivals.State.TYPE, HumanStreetArrivals.State.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());
        level.getDataStorage().set(HumanVillageStreet.State.TYPE, HumanVillageStreet.State.CODEC.parse(NbtOps.INSTANCE,
                HumanVillageStreet.State.CODEC.encodeStart(NbtOps.INSTANCE, HumanVillageStreet.existing(level)).getOrThrow()).getOrThrow());
        level.getDataStorage().set(HumanVillageShop.State.TYPE, HumanVillageShop.State.CODEC.parse(NbtOps.INSTANCE,
                HumanVillageShop.State.CODEC.encodeStart(NbtOps.INSTANCE, level.getDataStorage().get(HumanVillageShop.State.TYPE)).getOrThrow()).getOrThrow());
        level.getDataStorage().set(SettlementPilotData.TYPE, SettlementPilotData.CODEC.parse(NbtOps.INSTANCE,
                SettlementPilotData.CODEC.encodeStart(NbtOps.INSTANCE, data(level)).getOrThrow()).getOrThrow());
    }
}

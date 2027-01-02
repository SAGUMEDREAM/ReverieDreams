package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.gensokyo.gen.HumanResidenceSpawns;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class HumanRoutineGameTest {
    private void set(GameTestHelper helper, BlockPos pos, BlockState state) {
        helper.getLevel().setBlock(helper.absolutePos(pos), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private void floor(GameTestHelper helper, int y, int width, int depth) {
        for (int x = 0; x < width; x++) for (int z = 0; z < depth; z++) set(helper, new BlockPos(x, y, z), Blocks.STONE.defaultBlockState());
    }

    private void door(GameTestHelper helper, BlockPos pos) {
        var state = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
        set(helper, pos, state.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(helper, pos.above(), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    @GameTest(setupTicks = 10, maxTicks = 2200)
    public void upstairsResidentWalksDownThroughRealDoorReturnsToSleepAndWakes(GameTestHelper helper) {
        floor(helper, 20, 20, 12);
        for (int x = 6; x <= 11; x++) for (int z = 1; z < 10; z++) set(helper, new BlockPos(x, 24, z), Blocks.OAK_PLANKS.defaultBlockState());
        for (int i = 0; i < 4; i++) {
            for (int y = 21; y < 21 + i; y++) set(helper, new BlockPos(2 + i, y, 3), Blocks.STONE.defaultBlockState());
            set(helper, new BlockPos(2 + i, 21 + i, 3), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        }
        for (int z = 0; z < 12; z++) for (int y = 21; y <= 26; y++) set(helper, new BlockPos(12, y, z), Blocks.STONE.defaultBlockState());
        door(helper, new BlockPos(12, 21, 3));
        door(helper, new BlockPos(12, 23, 7));
        var bed = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        set(helper, new BlockPos(9, 25, 6), bed.setValue(BedBlock.PART, BedPart.FOOT));
        set(helper, new BlockPos(10, 25, 6), bed.setValue(BedBlock.PART, BedPart.HEAD));
        set(helper, new BlockPos(17, 21, 3), Blocks.CRAFTING_TABLE.defaultBlockState());
        var level = helper.getLevel();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long originalClock = level.getOverworldClockTime();
        level.getServer().clockManager().setTotalTicks(clock, 6000);
        var human = helper.spawn(RDEntityTypes.HUMAN.get(), new BlockPos(10, 26, 6));
        BlockPos head = helper.absolutePos(new BlockPos(10, 25, 6));
        BlockPos post = helper.absolutePos(new BlockPos(16, 21, 3));
        human.setResidenceBed(head);
        human.setResidencePost(post, true);
        BlockPos realOrigin = helper.absolutePos(new BlockPos(0, 140, 0));
        Identifier realId = Identifier.parse("reverie_dreams:gensokyo/human_village_house_a");
        var realTemplate = level.getStructureManager().get(realId).orElseThrow();
        var realBlocks = ((StructureTemplateAccessor) realTemplate).reverie$getPalettes().getFirst().blocks();
        for (var block : realBlocks) level.setBlock(realOrigin.offset(block.pos()), block.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        BlockPos realHead = HumanResidenceSpawns.beds(realId, realBlocks, realOrigin).getFirst().head();
        var realHuman = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
        realHuman.snapTo(realHead.getX() + .5, realHead.getY() + .5625, realHead.getZ() + .5);
        realHuman.setResidenceBed(realHead);
        level.addFreshEntity(realHuman);
        var shutters = realBlocks.stream().filter(block -> block.state().getBlock() instanceof DoorBlock
                        && block.state().getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER)
                .map(block -> realOrigin.offset(block.pos())).filter(pos -> !HumanDoorPassage.isPassage(level, pos)).toList();
        helper.onEachTick(() -> {
            if (helper.getTick() % 100 != 0) return;
            var path = realHuman.getNavigation().getPath();
            System.out.println("HUMAN_WALK_DETAIL pos=" + realHuman.position().subtract(Vec3.atLowerCornerOf(realOrigin))
                    + " post=" + (realHuman.residencePost() == null ? "none" : realHuman.residencePost().subtract(realOrigin))
                    + " state=" + realHuman.residenceActivity() + " next="
                    + (path == null || path.isDone() ? "none" : path.getNextNodePos().subtract(realOrigin)));
        });
        helper.assertTrue(HumanDoorPassage.isPassage(level, helper.absolutePos(new BlockPos(12, 21, 3))), "front door has two floor-level landings");
        helper.assertFalse(HumanDoorPassage.isPassage(level, helper.absolutePos(new BlockPos(12, 23, 7))), "window shutter is not a passage");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(near(human, post), "walked down stairs to the saved workstation post: " + human.position() + " " + human.residenceActivity()))
                .thenWaitUntil(() -> helper.assertTrue(realHuman.residencePost() != null
                                && realHuman.residencePost().getY() < realHead.getY() - 2 && near(realHuman, realHuman.residencePost()),
                        "original house_a resident discovers a ground-floor post and walks downstairs: " + realHuman.position() + " " + realHuman.residenceActivity()))
                .thenExecute(() -> {
                    helper.assertFalse(level.getBlockState(helper.absolutePos(new BlockPos(12, 23, 7))).getValue(DoorBlock.OPEN), "decorative window stays closed");
                    level.getServer().clockManager().setTotalTicks(clock, 16000);
                })
                .thenWaitUntil(() -> helper.assertTrue(human.isSleeping() && human.getSleepingPos().filter(head::equals).isPresent(), "walked upstairs and slept in its own bed: " + human.position() + " " + human.residenceActivity()))
                .thenWaitUntil(() -> helper.assertTrue(realHuman.isSleeping() && realHuman.getSleepingPos().filter(realHead::equals).isPresent(),
                        "original house_a resident physically returns to its upstairs bed: " + realHuman.position() + " " + realHuman.residenceActivity()))
                .thenExecute(() -> {
                    var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
                    helper.assertTrue(human.save(output), "resident persists its post");
                    var restored = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.LOAD);
                    restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
                    helper.assertTrue(post.equals(restored.residencePost()) && restored.residencePostIsWorkstation(), "saved workstation survives loading");
                    level.getServer().clockManager().setTotalTicks(clock, 30000);
                })
                .thenWaitUntil(() -> helper.assertTrue(!human.isSleeping() && near(human, post), "wakes and commutes again the next day"))
                .thenWaitUntil(() -> helper.assertTrue(!realHuman.isSleeping() && near(realHuman, realHuman.residencePost()), "original house_a commutes again the next day"))
                .thenIdle(35)
                .thenExecute(() -> {
                    helper.assertFalse(level.getBlockState(helper.absolutePos(new BlockPos(12, 23, 7))).getValue(DoorBlock.OPEN), "window still unchanged after both directions");
                    helper.assertFalse(level.getBlockState(helper.absolutePos(new BlockPos(12, 21, 3))).getValue(DoorBlock.OPEN), "resident closes its own front door after passing");
                    for (BlockPos shutter : shutters) helper.assertFalse(level.getBlockState(shutter).getValue(DoorBlock.OPEN), "original decorative shutter stays closed at " + shutter.subtract(realOrigin));
                    level.getServer().clockManager().setTotalTicks(clock, originalClock);
                    human.discard();
                    realHuman.discard();
                }).thenSucceed();
    }

    private static boolean near(HumanEntity human, BlockPos pos) {
        return Math.abs(human.getX() - pos.getX() - .5) < .8 && Math.abs(human.getZ() - pos.getZ() - .5) < .8
                && Math.abs(human.getY() - pos.getY()) < .8;
    }

    @GameTest(setupTicks = 10, maxTicks = 200)
    public void residentsShareOneSearchPerDimensionTick(GameTestHelper helper) {
        floor(helper, 60, 10, 8);
        var first = helper.spawn(RDEntityTypes.HUMAN.get(), new BlockPos(1, 61, 1));
        var second = helper.spawn(RDEntityTypes.HUMAN.get(), new BlockPos(1, 61, 5));
        first.setNoAi(true); second.setNoAi(true);
        var level = helper.getLevel();
        var firstNav = (SettlementGroundNavigation) first.getNavigation();
        var secondNav = (SettlementGroundNavigation) second.getNavigation();
        BlockPos target = helper.absolutePos(new BlockPos(7, 61, 3));
        long[] acceptedAt = {-1};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(firstNav.findResidencePath(level, List.of(target), null).result()
                        == SettlementGroundNavigation.StartResult.STARTED, "first resident receives a search slot"))
                .thenExecute(() -> {
                    acceptedAt[0] = level.getGameTime();
                    helper.assertTrue(secondNav.findResidencePath(level, List.of(target), null).result()
                            == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED, "a second resident cannot search in the same tick");
                })
                .thenWaitUntil(() -> helper.assertTrue(secondNav.findResidencePath(level, List.of(target), null).result()
                        == SettlementGroundNavigation.StartResult.STARTED, "waiting resident receives a later slot"))
                .thenExecute(() -> {
                    helper.assertTrue(level.getGameTime() > acceptedAt[0], "search quota refills in a later tick");
                    first.discard(); second.discard();
                }).thenSucceed();
    }

    @GameTest(setupTicks = 10, maxTicks = 100)
    public void windowAndOneWayDropNeverBecomeACommuteShortcut(GameTestHelper helper) {
        floor(helper, 40, 12, 10);
        for (int x = 1; x < 5; x++) for (int z = 1; z < 9; z++) set(helper, new BlockPos(x, 44, z), Blocks.STONE.defaultBlockState());
        var human = helper.spawn(RDEntityTypes.HUMAN.get(), new BlockPos(3, 45, 4));
        human.setNoAi(true);
        var navigation = (SettlementGroundNavigation) human.getNavigation();
        helper.startSequence().thenWaitUntil(() -> {
            var result = navigation.findResidencePath(helper.getLevel(), List.of(helper.absolutePos(new BlockPos(8, 41, 4))), null);
            helper.assertTrue(result.result() != SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED, "path budget eventually granted");
            helper.assertTrue(result.result() == SettlementGroundNavigation.StartResult.UNAVAILABLE, "a four-block drop is not a usable commute route");
        }).thenExecute(human::discard).thenSucceed();
    }

    @GameTest(setupTicks = 10, maxTicks = 2600)
    public void authoredUpstairsBedsHaveBidirectionalGroundFloorRoutes(GameTestHelper helper) {
        var level = helper.getLevel();
        List<Identifier> templates = level.getStructureManager().listTemplates().filter(id -> id.getNamespace().equals("reverie_dreams")
                && id.getPath().startsWith("gensokyo/human_village_")).sorted().toList();
        List<String> failures = new ArrayList<>();
        List<Long> searches = new ArrayList<>();
        int[] index = {0}, bedIndex = {0}, checked = {0};
        List<HumanResidenceSpawns.Bed>[] beds = new List[]{List.of()};
        List<HumanResidenceGoal.Site>[] posts = new List[]{List.of()};
        int[] postIndex = {0};
        boolean[] reverse = {false};
        HumanEntity[] human = {null};
        BlockPos origin = helper.absolutePos(new BlockPos(0, 80, 0));
        long[] readyAt = {0};
        var ownedChunks = new ArrayList<ChunkPos>();
        for (int x = (origin.getX() - 24) >> 4; x <= (origin.getX() + 76) >> 4; x++)
            for (int z = (origin.getZ() - 24) >> 4; z <= (origin.getZ() + 78) >> 4; z++)
                if (level.setChunkForced(x, z, true)) ownedChunks.add(new ChunkPos(x, z));
        helper.onEachTick(() -> {
            if (index[0] >= templates.size()) return;
            if (beds[0].isEmpty()) {
                var template = level.getStructureManager().get(templates.get(index[0])).orElseThrow();
                var blocks = ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst().blocks();
                var allBeds = HumanResidenceSpawns.beds(templates.get(index[0]), blocks, origin);
                beds[0] = allBeds.stream().filter(b -> b.head().getY() > origin.getY() + 3).toList();
                if (beds[0].isEmpty()) { index[0]++; return; }
                for (int x = -2; x < 52; x++) for (int z = -2; z < 54; z++) for (int y = 0; y < 24; y++)
                    level.setBlock(origin.offset(x, y, z), y == 0 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                for (var block : blocks) level.setBlock(origin.offset(block.pos()), block.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                bedIndex[0] = 0;
                readyAt[0] = level.getGameTime() + 30;
            }
            if (level.getGameTime() < readyAt[0]) return;
            if (human[0] == null) {
                var bed = beds[0].get(bedIndex[0]);
                human[0] = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
                human[0].snapTo(bed.head().getX() + .5, bed.head().getY() + .5625, bed.head().getZ() + .5);
                human[0].setNoAi(true);
                level.addFreshEntity(human[0]);
                posts[0] = HumanResidenceGoal.survey(level, bed.head(), 0).stream().filter(site -> site.position().getY() < bed.head().getY() - 2).toList();
                postIndex[0] = 0; reverse[0] = false;
            }
            boolean finished = false, success = false;
            if (postIndex[0] >= posts[0].size()) finished = true;
            else {
                var nav = (SettlementGroundNavigation) human[0].getNavigation();
                var post = posts[0].get(postIndex[0]).position();
                var bed = beds[0].get(bedIndex[0]);
                long searchStarted = System.nanoTime();
                var search = reverse[0] ? nav.findResidencePath(level, SettlementBed.humanApproaches(level, bed.head()), post)
                        : nav.findResidencePath(level, List.of(post), null);
                if (search.path() != null) searches.add(System.nanoTime() - searchStarted);
                if (search.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) return;
                if (search.result() == SettlementGroundNavigation.StartResult.STARTED) {
                    if (reverse[0]) { finished = true; success = true; } else reverse[0] = true;
                } else {
                    System.out.println("HUMAN_ROUTE_DETAIL " + templates.get(index[0]) + " bed=" + bed.head().subtract(origin)
                            + " post=" + post.subtract(origin) + " reverse=" + reverse[0]
                            + " partial=" + (search.path() == null ? "none" : search.path().getNodePos(search.path().getNodeCount() - 1).subtract(origin)));
                    postIndex[0]++; reverse[0] = false;
                }
            }
            if (finished) {
                String row = templates.get(index[0]) + " bed=" + beds[0].get(bedIndex[0]).head().subtract(origin) + " candidates=" + posts[0].size() + " two_way=" + success;
                System.out.println("HUMAN_ROUTE_AUDIT " + row);
                if (!success) failures.add(row);
                if (!success && !posts[0].isEmpty()) {
                    var evaluator = new WalkNodeEvaluator();
                    evaluator.setCanOpenDoors(true); evaluator.setCanPassDoors(true);
                    var targets = new HashSet<BlockPos>();
                    posts[0].forEach(site -> targets.add(site.position()));
                    var ordinary = new PathFinder(evaluator, 1536).findPath(
                            new PathNavigationRegion(level, origin.offset(-8, -8, -8), origin.offset(60, 32, 62)), human[0], targets, 64, 0, 1);
                    System.out.println("HUMAN_VANILLA_COMPARE " + templates.get(index[0]) + " canReach=" + (ordinary != null && ordinary.canReach()));
                    if (bedIndex[0] == 0) {
                        var diagnostic = new HumanWalkNodeEvaluator();
                        diagnostic.setCanOpenDoors(true); diagnostic.setCanPassDoors(true);
                        diagnostic.prepare(new PathNavigationRegion(level, origin.offset(-8, -8, -8), origin.offset(60, 32, 62)), human[0]);
                        var template = level.getStructureManager().get(templates.get(index[0])).orElseThrow();
                        var blocks = ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst().blocks();
                        for (var block : blocks) if (block.state().getBlock() instanceof StairBlock) {
                            BlockPos pos = origin.offset(block.pos()).above();
                            diagnostic.searchStart = pos;
                            var node = diagnostic.getStart();
                            var neighbors = new Node[32];
                            int count = diagnostic.getNeighbors(neighbors, node);
                            var adjacent = new ArrayList<BlockPos>();
                            for (int i = 0; i < count; i++) adjacent.add(new BlockPos(neighbors[i].x, neighbors[i].y, neighbors[i].z).subtract(origin));
                            System.out.println("HUMAN_STAIR_DETAIL " + templates.get(index[0]) + " pos=" + pos.subtract(origin) + " type=" + node.type + " neighbors=" + adjacent);
                        }
                        if (templates.get(index[0]).getPath().endsWith("geidontei")) for (int z = 5; z <= 11; z++) for (int x = 6; x <= 9; x++) {
                            BlockPos pos = origin.offset(x, 7, z);
                            diagnostic.searchStart = pos;
                            var node = diagnostic.getStart();
                            var neighbors = new Node[32];
                            int count = diagnostic.getNeighbors(neighbors, node);
                            var adjacent = new ArrayList<BlockPos>();
                            for (int i = 0; i < count; i++) adjacent.add(new BlockPos(neighbors[i].x, neighbors[i].y, neighbors[i].z).subtract(origin));
                            System.out.println("HUMAN_ROOM_DETAIL " + pos.subtract(origin) + " type=" + node.type + " neighbors=" + adjacent);
                        }
                        diagnostic.done();
                    }
                }
                human[0].discard(); human[0] = null; checked[0]++;
                if (++bedIndex[0] == beds[0].size()) { beds[0] = List.of(); index[0]++; }
            }
        });
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(index[0] == templates.size(), "all authored templates examined"))
                .thenExecute(() -> {
                    // Parallel fixtures share X/Z chunks. This throwaway server owns their lifetime.
                    searches.sort(Long::compareTo);
                    if (!searches.isEmpty()) System.out.println("HUMAN_SEARCH_TIMING samples=" + searches.size()
                            + " median_ms=" + searches.get(searches.size() / 2) / 1_000_000.0
                            + " p95_ms=" + searches.get((searches.size() - 1) * 95 / 100) / 1_000_000.0
                            + " max_ms=" + searches.getLast() / 1_000_000.0);
                    helper.assertTrue(checked[0] >= 20, "real upstairs beds checked: " + checked[0]);
                    helper.assertTrue(failures.isEmpty(), "unreachable authored beds: " + failures);
                }).thenSucceed();
    }
}

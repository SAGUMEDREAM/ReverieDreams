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
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/** Reproductions for upstairs starts and wall-mounted shelf shortcuts reported by the player. */
public final class HumanNavigationGameTest {
    @GameTest(setupTicks = 10, maxTicks = 400)
    public void residentOpensBothVillageDoorsInEachDirection(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(0, 60, 0));
        loadArea(helper, origin);
        var template = level.getStructureManager().get(Identifier.parse("reverie_dreams:gensokyo/human_village_gate")).orElseThrow();
        var blocks = ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst().blocks();
        for (var block : blocks) level.setBlock(origin.offset(block.pos()), block.state(),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        var inside = origin.offset(0, 1, 13);
        var outside = origin.offset(10, 1, 13);
        var human = helper.spawn(RDEntityTypes.HUMAN.get(), new Vec3(.5, 61, 13.5));
        human.removeAllGoals(goal -> true);
        var nav = (SettlementGroundNavigation) human.getNavigation();
        nav.beginPilotControl();
        var sequence = helper.startSequence();
        for (var target : List.of(outside, inside)) {
            sequence.thenWaitUntil(() -> {
                var search = nav.findResidencePath(level, List.of(target), null);
                helper.assertTrue(search.result() == SettlementGroundNavigation.StartResult.STARTED, "route through gate");
                nav.followResidencePath(search.path());
            });
            for (int x : target.equals(outside) ? List.of(3, 7) : List.of(7, 3)) {
                sequence.thenWaitUntil(() -> helper.assertTrue(IntStream.rangeClosed(12, 14)
                        .anyMatch(z -> level.getBlockState(origin.offset(x, 1, z)).getValue(DoorBlock.OPEN)),
                        "resident opens gate at " + x));
            }
            sequence.thenWaitUntil(() -> helper.assertTrue(human.blockPosition().equals(target), "walked through both doors"));
            sequence.thenWaitUntil(() -> {
                for (int x : List.of(3, 7)) for (int z = 12; z <= 14; z++)
                    helper.assertTrue(!level.getBlockState(origin.offset(x, 1, z)).getValue(DoorBlock.OPEN),
                            "closed door after crossing");
            });
        }
        sequence.thenExecute(human::discard).thenSucceed();
    }

    @GameTest(setupTicks = 10, maxTicks = 180)
    public void thinFloorNodeUsesTheSameHeightForWalkingAndArrival(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(0, 180, 0));
        loadArea(helper, origin);
        for (int x = 0; x < 10; x++) for (int z = 0; z < 3; z++) {
            level.setBlock(origin.offset(x, 0, z), Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.setBlock(origin.offset(x, 1, z), Blocks.BAMBOO_MOSAIC_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        var human = helper.spawn(RDEntityTypes.HUMAN.get(), new Vec3(1.5, 181.5, 1.5));
        human.removeAllGoals(goal -> true);
        var nav = (SettlementGroundNavigation) human.getNavigation();
        nav.beginPilotControl();
        BlockPos target = origin.offset(8, 2, 1);
        helper.startSequence().thenWaitUntil(() -> {
            var search = nav.findResidencePath(level, List.of(target), null);
            helper.assertTrue(search.result() != SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED, "wait for search slot");
            helper.assertTrue(search.result() == SettlementGroundNavigation.StartResult.STARTED, "thin floor path exists");
            // A cancelled previous route may already have spent its waypoint timeout.
            // The replacement route must still physically reach its destination.
            try {
                var timer = PathNavigation.class.getDeclaredField("timeoutTimer");
                timer.setAccessible(true);
                timer.setLong(nav, 100_000L);
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("Previous-route timeout fixture", error);
            }
            nav.followResidencePath(search.path());
        }).thenWaitUntil(() -> helper.assertTrue(human.position().distanceToSqr(new Vec3(target.getX() + .5, target.getY() - .5, target.getZ() + .5)) < .5,
                "resident crosses thin-floor nodes without false height stalls: " + human.position()))
                .thenExecute(() -> {
                    human.discard();
                }).thenSucceed();
    }

    // Three residents share the bounded post-survey queue before starting their actual commute.
    @GameTest(setupTicks = 10, maxTicks = 1200)
    public void reloadedResidentsWithUpstairsPostsActuallyWalkDownstairs(GameTestHelper helper) {
        var level = helper.getLevel();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long originalTime = level.getOverworldClockTime();
        level.getServer().clockManager().setTotalTicks(clock, 6000);
        List<HumanEntity> residents = new ArrayList<>();
        List<BlockPos> origins = new ArrayList<>();
        boolean[] arrived = new boolean[3];
        String[] names = {"house_a", "house_c", "kirisame_family"};
        BlockPos[] starts = {new BlockPos(6, 7, 8), new BlockPos(4, 6, 10), new BlockPos(8, 7, 8)};
        BlockPos[] upstairsPosts = {new BlockPos(7, 7, 9), new BlockPos(6, 7, 6), new BlockPos(8, 7, 8)};
        for (int i = 0; i < names.length; i++) {
            BlockPos origin = helper.absolutePos(new BlockPos(0, 80 + 40 * i, 0));
            loadArea(helper, origin);
            origins.add(origin);
            Identifier id = Identifier.parse("reverie_dreams:gensokyo/human_village_" + names[i]);
            var template = level.getStructureManager().get(id).orElseThrow();
            var blocks = ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst().blocks();
            for (int x = -4; x < 24; x++) for (int z = -4; z < 28; z++)
                level.setBlock(origin.offset(x, 0, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            for (var block : blocks) level.setBlock(origin.offset(block.pos()), block.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            BlockPos bed = HumanResidenceSpawns.beds(id, blocks, origin).getFirst().head();
            var human = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
            BlockPos start = origin.offset(starts[i]);
            BlockPos standing = HumanDoorPassage.standingNode(level, start);
            helper.assertTrue(standing != null, "upper room start has standing room: " + names[i]);
            human.snapTo(start.getX() + .5, WalkNodeEvaluator.getFloorLevel(level, standing), start.getZ() + .5);
            human.setResidenceBed(bed);
            human.setResidencePost(origin.offset(upstairsPosts[i]), i < 2);
            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            helper.assertTrue(human.save(saved), "save the existing upstairs activity post");
            var restored = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.LOAD);
            restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
            human = restored;
            helper.assertTrue(human.residencePost().equals(origin.offset(upstairsPosts[i])), "upstairs post survives loading before its routine reassesses it");
            level.addFreshEntity(human);
            residents.add(human);
        }
        helper.onEachTick(() -> {
            if (helper.getTick() % (Boolean.getBoolean("reverie.navigation.trace") ? 10 : 50) != 0) return;
            for (int i = 0; i < residents.size(); i++) {
                HumanEntity human = residents.get(i);
                var path = human.getNavigation().getPath();
                System.out.println("HUMAN_ROOM_WALK " + names[i] + " tick=" + helper.getTick()
                        + " pos=" + human.position().subtract(Vec3.atLowerCornerOf(origins.get(i)))
                        + " state=" + human.residenceActivity() + " post=" + (human.residencePost() == null ? "none" : human.residencePost().subtract(origins.get(i)))
                        + " bed=" + human.residenceBed().subtract(origins.get(i))
                        + " next=" + (path == null || path.isDone() ? "none" : path.getNextNodePos().subtract(origins.get(i)))
                        + " collision=" + human.horizontalCollision + " ground=" + human.onGround()
                        + " wanted=" + human.getMoveControl().getWantedX() + "," + human.getMoveControl().getWantedY() + "," + human.getMoveControl().getWantedZ()
                        + " nodeFloor=" + (path == null || path.isDone() ? "none" : HumanDoorPassage.floorLevel(level,path.getNextNodePos()))
                        + " pathIndex=" + (path == null ? "none" : path.getNextNodeIndex()+"/"+path.getNodeCount()));
            }
        });
        helper.startSequence().thenWaitUntil(() -> {
            for (int i = 0; i < residents.size(); i++) {
                var human = residents.get(i);
                // Completion is per resident: reaching the post must remain proven after leisure begins.
                arrived[i] |= human.residencePost() != null && human.residencePost().getY() <= human.residenceBed().getY() - 3
                        && human.position().distanceToSqr(Vec3.atBottomCenterOf(human.residencePost())) < 2;
            }
            for (int i = 0; i < residents.size(); i++) {
                var human = residents.get(i);
                helper.assertTrue(arrived[i],
                        names[i] + " must physically reach a lower-floor post from the upper room: " + human.position() + " " + human.residenceActivity());
            }
        }).thenExecute(() -> {
            residents.forEach(HumanEntity::discard);
            level.getServer().clockManager().setTotalTicks(clock, originalTime);
        }).thenSucceed();
    }

    @GameTest(setupTicks = 10, maxTicks = 150)
    public void shelfTrimNeverBecomesAFloatingWalkwayAndOpenLaneIsPreferred(GameTestHelper helper) {
        var level = helper.getLevel();
        // The street must see the sky rather than sit under another test's stacked house.
        BlockPos origin = helper.absolutePos(new BlockPos(96, 40, 0));
        loadArea(helper, origin);
        for (int x = 0; x <= 6; x++) for (int z = 0; z <= 14; z++) {
            level.setBlock(origin.offset(x, 0, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (x == 0) for (int y = 1; y <= 4; y++) level.setBlock(origin.offset(x, y, z), Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        for (int z = 2; z <= 12; z++) level.setBlock(origin.offset(1, 1, z),
                Blocks.DARK_OAK_SHELF.defaultBlockState().setValue(ShelfBlock.FACING, Direction.EAST), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        var human = helper.spawn(RDEntityTypes.HUMAN.get(), new BlockPos(97, 41, 0));
        human.setNoAi(true);
        var nav = (SettlementGroundNavigation) human.getNavigation();
        helper.startSequence().thenWaitUntil(() -> {
            var search = nav.findResidencePath(level, List.of(origin.offset(1, 1, 14)), null);
            helper.assertTrue(search.result() != SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED, "wait for bounded search slot");
            helper.assertTrue(search.result() == SettlementGroundNavigation.StartResult.STARTED, "open street route is reachable");
            for (int i = 0; i < search.path().getNodeCount(); i++) {
                BlockPos node = search.path().getNodePos(i).subtract(origin);
                helper.assertFalse(node.getX() == 1 && node.getY() > 1 && node.getZ() >= 2 && node.getZ() <= 12,
                        "shelf tops have no support beneath the resident's feet: " + node);
                if (node.getZ() >= 3 && node.getZ() <= 11)
                    helper.assertTrue(node.getX() >= 2, "route should use the open lane instead of skimming decorative trim: " + node);
            }
        }).thenExecute(() -> {
            for (int z = 2; z <= 12; z++) level.setBlock(origin.offset(1, 1, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }).thenWaitUntil(() -> {
            var search = nav.findResidencePath(level, List.of(origin.offset(1, 1, 14)), null);
            helper.assertTrue(search.result() != SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED, "wait for the plain-wall search slot");
            helper.assertTrue(search.result() == SettlementGroundNavigation.StartResult.STARTED, "plain wall still leaves a street route");
            for (int i = 0; i < search.path().getNodeCount(); i++) {
                BlockPos node = search.path().getNodePos(i).subtract(origin);
                if (node.getZ() >= 3 && node.getZ() <= 11)
                    helper.assertTrue(node.getX() >= 2, "prefer clearance even when the wall-side tile is technically walkable: " + node);
            }
        }).thenExecute(() -> {
            human.discard();
        }).thenSucceed();
    }

    private static void loadArea(GameTestHelper helper, BlockPos origin) {
        var level = helper.getLevel();
        // Parallel fixtures overlap in X/Z. Keep their chunks ticking until this throwaway server exits.
        for (int x = (origin.getX() - 24) >> 4; x <= (origin.getX() + 48) >> 4; x++)
            for (int z = (origin.getZ() - 24) >> 4; z <= (origin.getZ() + 48) >> 4; z++)
                level.setChunkForced(x, z, true);
    }
}

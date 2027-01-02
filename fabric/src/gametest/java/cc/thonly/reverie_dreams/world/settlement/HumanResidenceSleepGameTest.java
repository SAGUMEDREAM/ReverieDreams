package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class HumanResidenceSleepGameTest {
    @GameTest(setupTicks = 5, maxTicks = 60)
    public void residentToolsCoverEveryProfession(GameTestHelper helper) {
        for (var job : HumanEconomyData.Profession.values()) {
            for (int i = 0; i < 3; i++) {
                var id = new UUID(0, 256L * i + job.ordinal());
                var tool = HumanEconomy.toolFor(job, id);
                helper.assertTrue(tool != Items.AIR && tool == HumanEconomy.toolFor(job, id), "stable tool for " + job);
            }
        }
        var human = helper.spawn(RDEntityTypes.HUMAN.get(), new BlockPos(1, 2, 1));
        human.showFarmTool(true);
        human.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
        helper.assertTrue(human.workTool().isEmpty() && human.getMainHandItem().is(Items.APPLE), "real hand takes precedence");
        human.showFarmTool(false);
        human.discard();
        helper.succeed();
    }

    @GameTest(setupTicks = 5, maxTicks = 220)
    public void farmWalkMatchesPlayerPace(GameTestHelper helper) {
        var level = helper.getLevel();
        // Keep the full lane away from neighbouring test structures and their cleanup bounds.
        var origin = helper.absolutePos(new BlockPos(96, 60, 0));
        for (int x = -16; x <= 48; x += 16) for (int z = -16; z <= 16; z += 16)
            level.setChunkForced((origin.getX() + x) >> 4, (origin.getZ() + z) >> 4, true);
        for (int x = 0; x <= 30; x++) for (int z = 0; z < 3; z++)
            level.setBlockAndUpdate(origin.offset(x, 0, z), Blocks.STONE.defaultBlockState());
        var human = helper.spawn(RDEntityTypes.HUMAN.get(), new Vec3(97.5, 61, 1.5));
        human.removeAllGoals(goal -> true);
        var nav = (SettlementGroundNavigation) human.getNavigation();
        nav.beginPilotControl();
        var start = new long[1];
        helper.startSequence().thenWaitUntil(() -> {
            var result = nav.findResidencePath(level, List.of(origin.offset(28, 1, 1)), null);
            helper.assertTrue(result.result() == SettlementGroundNavigation.StartResult.STARTED, "farm road available");
            nav.followFarmPath(result.path());
            human.showFarmTool(true);
            helper.assertTrue(human.showsFarmTool() && human.getMainHandItem().isEmpty(), "display hoe without giving loot");
        }).thenWaitUntil(() -> {
            helper.assertTrue(human.getX() >= origin.getX() + 5, "past acceleration");
            start[0] = level.getGameTime();
        }).thenWaitUntil(() -> helper.assertTrue(human.getX() >= origin.getX() + 25, "walk twenty blocks: " + human.position()
                        + " alive=" + human.isAlive() + " navigationDone=" + nav.isDone() + " collision=" + human.horizontalCollision))
                .thenExecute(() -> {
                    long ticks = level.getGameTime() - start[0];
                    helper.assertTrue(ticks >= 89 && ticks <= 98, "20 blocks at walking speed took " + ticks + " ticks");
                    human.showFarmTool(false);
                    helper.assertFalse(human.showsFarmTool(), "put hoe away after work");
                    human.discard();
                }).thenSucceed();
    }

    @GameTest(setupTicks = 5, maxTicks = 240)
    public void dawnWakesBeforeWorkAndDaytimeRestDoesNotSleep(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.assertTrue(level.dimension().equals(Level.OVERWORLD), "resident is tested in the main world");
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++)
            helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        var bed = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
        helper.setBlock(new BlockPos(3, 1, 3), bed.setValue(BedBlock.PART, BedPart.FOOT));
        helper.setBlock(new BlockPos(3, 1, 4), bed.setValue(BedBlock.PART, BedPart.HEAD));
        var human = helper.spawn(RDEntityTypes.HUMAN.get(), new BlockPos(4, 1, 4));
        var head = helper.absolutePos(new BlockPos(3, 1, 4));
        human.setResidenceBed(head);
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long original = level.getOverworldClockTime();
        HumanEntity[] loaded = {null};
        var settlement = Identifier.parse("reverie_dreams:sleep_regression");
        var post = Identifier.parse("reverie_dreams:post");
        var role = Identifier.parse("reverie_dreams:resident");
        level.getServer().clockManager().setTotalTicks(clock, 13000);
        helper.startSequence()
                .thenIdle(8)
                .thenExecute(() -> {
                    helper.assertFalse(human.isSleeping(), "sunset leaves time to gather");
                    helper.assertTrue(HumanResidenceGoal.isGatheringTime(HumanResidenceGoal.routine(human),
                            level.getOverworldClockTime()), "evening gathering");
                    level.getServer().clockManager().setTotalTicks(clock, 1000);
                })
                .thenIdle(4)
                .thenExecute(() -> {
                    helper.assertTrue(HumanResidenceGoal.routine(human).isWorking(level.getOverworldClockTime()), "day resumes work");
                    helper.assertFalse(human.residenceActivity().contains("gathering"), "evening activity interrupted");
                    var fisher = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
                    fisher.setUUID(new UUID(0, 65536 + HumanEconomyData.Profession.FISHER.ordinal()));
                    fisher.snapTo(head.getX() + .5, head.getY(), head.getZ() + .5);
                    fisher.setResidenceBed(head);
                    fisher.setResidencePost(head, false);
                    level.getDataStorage().computeIfAbsent(HumanEconomyData.TYPE).enroll(fisher.getUUID(), head, level.getGameTime());
                    fisher.setResidenceActivity("daytime_activity");
                    helper.assertTrue(fisher.economy().workTool() == Items.FISHING_ROD, "outdoor fisher takes out rod");
                    fisher.planResidenceLeisure(head, 0, 0);
                    helper.assertTrue(fisher.economy().workTool() == Items.AIR, "indoor leisure hides tool");
                    fisher.planResidenceLeisure(null, 0, 0);
                    fisher.setResidenceActivity("gathering");
                    helper.assertTrue(fisher.economy().workTool() == Items.AIR, "no rod at gatherings");
                    fisher.setResidenceActivity("at_workstation");
                    level.getServer().clockManager().setTotalTicks(clock, 16000);
                    helper.assertTrue(fisher.economy().workTool() == Items.AIR, "end of shift hides tool");
                    fisher.discard();
                })
                .thenWaitUntil(() -> helper.assertTrue(human.isSleeping(), "resident goes to bed at night"))
                .thenExecute(() -> level.getServer().clockManager().setTotalTicks(clock, 24000))
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertFalse(HumanResidenceGoal.routine(human).isWorking(level.getOverworldClockTime()), "work has not started");
                    helper.assertFalse(human.isSleeping(), "sunrise wakes the resident before work");
                    helper.assertFalse(level.getBlockState(head).getValue(BedBlock.OCCUPIED), "waking releases the bed");
                })
                .thenIdle(30)
                .thenExecute(() -> {
                    helper.assertFalse(human.isSleeping(), "off-duty resident does not immediately sleep again");
                    level.getServer().clockManager().setTotalTicks(clock, 24000L + HumanResidenceGoal.routine(human).workEnd());
                    human.snapTo(head.getX() + .5, head.getY() + .5625, head.getZ() + .5);
                })
                .thenIdle(15)
                .thenExecute(() -> {
                    helper.assertFalse(HumanResidenceGoal.routine(human).isWorking(level.getOverworldClockTime()), "shift has ended");
                    helper.assertFalse(human.isSleeping(), "early return stays awake in daylight");
                    level.getServer().clockManager().setTotalTicks(clock, 42000);
                })
                .thenWaitUntil(() -> helper.assertTrue(human.isSleeping(), "resident still sleeps on the following night"))
                .thenExecute(() -> {
                    var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
                    helper.assertTrue(human.save(output), "sleeping resident is saved");
                    human.discard();
                    loaded[0] = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.LOAD);
                    loaded[0].load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
                    helper.assertTrue(loaded[0].isSleeping(), "sleeping state survives reload");
                    level.getServer().clockManager().setTotalTicks(clock, 54000);
                    level.addFreshEntity(loaded[0]);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertFalse(loaded[0].isSleeping(), "a sleeper loaded at noon is recovered");
                    var data = SettlementPilotData.getOrCreate(level);
                    data.putLayout(settlement, new SettlementPilotData.Layout(
                            Map.of(post, helper.absolutePos(new BlockPos(6, 1, 4))),
                            Map.of(role, new SettlementPilotData.Duty(SettlementPilotData.Behavior.HOLD_POST, List.of(post))),
                            Map.of(role, new SettlementPilotData.Routine(1000, 12000, null))));
                    helper.assertTrue(SettlementPilotData.assign(loaded[0], settlement, role, head), "resident receives an explicit duty");
                    level.getServer().clockManager().setTotalTicks(clock, 64000);
                })
                .thenWaitUntil(() -> helper.assertTrue(loaded[0].isSleeping(), "assigned resident still sleeps at night"))
                .thenExecute(() -> level.getServer().clockManager().setTotalTicks(clock, 72000))
                .thenIdle(3)
                .thenExecute(() -> helper.assertFalse(loaded[0].isSleeping(), "assigned resident also wakes at sunrise"))
                .thenIdle(30)
                .thenExecute(() -> {
                    helper.assertFalse(loaded[0].isSleeping(), "assigned resident cannot sleep again before work");
                    SettlementPilotData.unassign(loaded[0]);
                    SettlementPilotData.getOrCreate(level).removeLayout(settlement);
                    level.getServer().clockManager().setTotalTicks(clock, original);
                    loaded[0].discard();
                }).thenSucceed();
    }
}

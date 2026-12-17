package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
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

import java.util.List;
import java.util.Map;

public final class HumanResidenceSleepGameTest {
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
                    level.getServer().clockManager().setTotalTicks(clock, 35950);
                    human.snapTo(head.getX() + .5, head.getY() + .5625, head.getZ() + .5);
                })
                .thenIdle(15)
                .thenExecute(() -> {
                    helper.assertFalse(HumanResidenceGoal.routine(human).isWorking(level.getOverworldClockTime()), "resident has returned before sunset");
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
                    level.getServer().clockManager().setTotalTicks(clock, 61000);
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

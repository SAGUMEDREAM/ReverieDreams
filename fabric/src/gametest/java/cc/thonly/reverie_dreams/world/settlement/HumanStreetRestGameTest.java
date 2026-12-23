package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;

public final class HumanStreetRestGameTest {
    @GameTest(setupTicks = 5, maxTicks = 3600)
    public void homelessResidentRestsWithoutBedAndWakesAtDawn(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) {
            helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            if (x == 0 || z == 0 || x == 7 || z == 7)
                for (int y = 1; y < 4; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        }
        var level = helper.getLevel();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long original = level.getOverworldClockTime();
        var human = helper.spawn(RDEntityTypes.HUMAN.get(), new BlockPos(4, 1, 4));
        // Keep this integration fixture on safe ground; mixed choices are checked separately below.
        human.removeAllGoals(goal -> !(goal instanceof HumanStreetRestGoal));
        human.getRandom().setSeed(42);
        level.getServer().clockManager().setTotalTicks(clock, 16000);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> choicesRespectHomesDangerAndGround(helper))
                .thenWaitUntil(() -> helper.assertTrue(human.getPose() == Pose.SLEEPING,
                        "homeless resident eventually chooses street rest: " + human.residenceActivity()
                                + " pos=" + human.position() + " ground=" + human.onGround()
                                + " safe=" + HumanStreetRestGoal.safeGround(human, level)))
                .thenExecute(() -> {
                    helper.assertTrue(human.residenceBed() == null, "rest does not claim a residence");
                    helper.assertTrue(human.getSleepingPos().isEmpty(), "rest never invents a bed position");
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    helper.assertTrue(human.getPose() == Pose.SLEEPING, "rest survives vanilla missing-bed checks");
                    helper.assertTrue(Math.abs(human.getY() - helper.absolutePos(new BlockPos(4, 1, 4)).getY()) < .1,
                            "resident stays on the street rather than floating at mattress height");
                    level.getServer().clockManager().setTotalTicks(clock, 24000);
                })
                .thenIdle(5)
                .thenExecute(() -> helper.assertTrue(human.getPose() == Pose.STANDING, "sunrise wakes the street sleeper"))
                .thenIdle(30)
                .thenExecute(() -> {
                    helper.assertTrue(human.getPose() == Pose.STANDING, "daylight cannot restart street sleep");
                    human.discard();
                    level.getServer().clockManager().setTotalTicks(clock, original);
                }).thenSucceed();
    }

    private void choicesRespectHomesDangerAndGround(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++)
            helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        HumanEntity human = helper.spawn(RDEntityTypes.HUMAN.get(), new BlockPos(4, 1, 4));
        human.setNoAi(true);
        human.setOnGround(true);
        var level = helper.getLevel();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long original = level.getOverworldClockTime();
        level.getServer().clockManager().setTotalTicks(clock, 16000);
        helper.assertTrue(HumanStreetRestGoal.safeGround(human, level), "fixture has safe ground");
        boolean rests = false, wanders = false;
        for (int seed = 0; seed < 32; seed++) {
            human.getRandom().setSeed(seed);
            boolean choice = new HumanStreetRestGoal(human).canUse();
            rests |= choice;
            wanders |= !choice;
        }
        helper.assertTrue(rests && wanders, "night choices include rest and wandering");
        var rest = new HumanStreetRestGoal(human);
        rest.start();
        human.hurtTime = 10;
        helper.assertFalse(rest.canContinueToUse(), "injury interrupts rest");
        rest.stop();
        helper.assertTrue(human.getPose() == Pose.STANDING, "interruption restores standing pose");
        human.hurtTime = 0;
        human.setResidenceBed(helper.absolutePos(new BlockPos(2, 1, 2)));
        helper.assertTrue(HumanStreetRestGoal.hasNoHome(human, level), "a destroyed bed counts as no home");
        var bed = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
        helper.setBlock(new BlockPos(2, 1, 3), bed.setValue(BedBlock.PART, BedPart.FOOT));
        helper.setBlock(new BlockPos(2, 1, 2), bed.setValue(BedBlock.PART, BedPart.HEAD));
        helper.assertFalse(HumanStreetRestGoal.hasNoHome(human, level), "valid home excludes street sleep");
        helper.setBlock(new BlockPos(2, 1, 2), bed.setValue(BedBlock.PART, BedPart.HEAD).setValue(BedBlock.OCCUPIED, true));
        helper.assertFalse(HumanStreetRestGoal.hasNoHome(human, level), "temporary occupancy does not remove a home");
        helper.setBlock(new BlockPos(3, 0, 4), Blocks.MAGMA_BLOCK);
        helper.assertFalse(HumanStreetRestGoal.safeGround(human, level), "damaging ground rejects sleep");
        level.getServer().clockManager().setTotalTicks(clock, original);
        human.discard();
        helper.setBlock(new BlockPos(3, 0, 4), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.AIR);
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.AIR);
    }
}

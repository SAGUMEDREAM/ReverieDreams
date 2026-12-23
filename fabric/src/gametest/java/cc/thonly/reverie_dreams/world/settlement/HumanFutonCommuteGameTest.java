package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseLivingBlocks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.gensokyo.gen.HumanResidenceSpawns;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class HumanFutonCommuteGameTest {
    @GameTest(setupTicks = 10, maxTicks = 3000)
    public void groundFloorResidentsActuallyLeaveTheirFutons(GameTestHelper helper) {
        var level = helper.getLevel();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long original = level.getOverworldClockTime();
        level.getServer().clockManager().setTotalTicks(clock, 6000);
        var residents = new ArrayList<HumanEntity>();
        for (int room = 0; room < 2; room++) {
            BlockPos origin = helper.absolutePos(new BlockPos(room * 32, 40, 0));
            for (int cx = (origin.getX() - 24) >> 4; cx <= (origin.getX() + 36) >> 4; cx++)
                for (int cz = (origin.getZ() - 24) >> 4; cz <= (origin.getZ() + 36) >> 4; cz++)
                    level.setChunkForced(cx, cz, true);
            for (int x = -10; x <= 16; x++) for (int z = -10; z <= 16; z++) {
                level.setBlock(origin.offset(x, 0, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                if (x >= 0 && x <= 8 && z >= 0 && z <= 8) {
                    for (int y = 1; y <= 4; y++) {
                        boolean wall = x == 0 || x == 8 || z == 0 || z == 8;
                        level.setBlock(origin.offset(x, y, z), (wall || y == 4 ? Blocks.OAK_PLANKS : Blocks.AIR).defaultBlockState(),
                                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
            var door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
            level.setBlock(origin.offset(4, 1, 8), room == 0 ? Blocks.AIR.defaultBlockState()
                    : door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_ALL);
            level.setBlock(origin.offset(4, 2, 8), room == 0 ? Blocks.AIR.defaultBlockState()
                    : door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
            var bed = RDJapaneseLivingBlocks.FUTON.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.NORTH);
            BlockPos head = origin.offset(3, 1, 2);
            level.setBlock(head, bed.setValue(net.minecraft.world.level.block.BedBlock.PART, BedPart.HEAD), Block.UPDATE_ALL);
            level.setBlock(head.south(), bed.setValue(net.minecraft.world.level.block.BedBlock.PART, BedPart.FOOT), Block.UPDATE_ALL);
            if (room == 1) level.setBlock(origin.offset(4, 1, 11), Blocks.CRAFTING_TABLE.defaultBlockState(), Block.UPDATE_ALL);
            var human = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
            double surface = level.getBlockState(head).getCollisionShape(level, head).max(Direction.Axis.Y);
            human.snapTo(head.getX() + .5, head.getY() + surface, head.getZ() + .5);
            human.setResidenceBed(head);
            level.addFreshEntity(human);
            residents.add(human);
        }
        String[] sources = {"house_b", "d_work_live"};
        int fixture = 0;
        for (String source : sources) for (Rotation rotation : List.of(Rotation.NONE, Rotation.CLOCKWISE_90)) {
            BlockPos origin = helper.absolutePos(new BlockPos(96 + fixture++ * 96, 40, 0));
            var id = Identifier.parse("reverie_dreams:gensokyo/human_village_" + source);
            var template = level.getStructureManager().get(id).orElseThrow();
            var blocks = ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst().blocks();
            for (int cx = (origin.getX() - 40) >> 4; cx <= (origin.getX() + 48) >> 4; cx++)
                for (int cz = (origin.getZ() - 40) >> 4; cz <= (origin.getZ() + 48) >> 4; cz++)
                    level.setChunkForced(cx, cz, true);
            for (int x = -32; x <= 40; x++) for (int z = -32; z <= 40; z++)
                level.setBlock(origin.offset(x, 0, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            for (var block : blocks)
                level.setBlock(origin.offset(block.pos().rotate(rotation)), block.state().rotate(rotation),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            var beds = HumanResidenceSpawns.beds(id, blocks, BlockPos.ZERO);
            int lowest = beds.stream().mapToInt(b -> b.head().getY()).min().orElseThrow();
            for (var bed : beds.stream().filter(b -> b.head().getY() == lowest).limit(2).toList()) {
                BlockPos head = origin.offset(bed.head().rotate(rotation));
                var human = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
                double surface = level.getBlockState(head).getCollisionShape(level, head).max(Direction.Axis.Y);
                human.snapTo(head.getX() + .5, head.getY() + surface, head.getZ() + .5);
                human.setResidenceBed(head);
                level.addFreshEntity(human);
                residents.add(human);
                System.out.println("FUTON_SOURCE source=" + source + " rotation=" + rotation
                        + " resident=" + (residents.size() - 1) + " bed=" + head);
            }
        }
        boolean[] departed = new boolean[residents.size()];
        helper.onEachTick(() -> {
            for (int i = 0; i < residents.size(); i++) {
                var human = residents.get(i);
                if (!departed[i] && !human.isSleeping() && human.residencePost() != null
                        && level.canSeeSky(human.blockPosition())
                        && human.position().distanceToSqr(Vec3.atBottomCenterOf(human.residencePost())) < 2) {
                    departed[i] = true;
                    System.out.println("FUTON_DEPARTED resident=" + i + " tick=" + helper.getTick()
                            + " pos=" + human.position() + " post=" + human.residencePost());
                }
            }
            if (helper.getTick() % 100 != 0) return;
            for (int i = 0; i < residents.size(); i++) {
                var human = residents.get(i);
                var path = human.getNavigation().getPath();
                System.out.println("FUTON_COMMUTE room=" + i + " tick=" + helper.getTick()
                        + " pos=" + human.position() + " state=" + human.residenceActivity()
                        + " post=" + human.residencePost() + " ground=" + human.onGround()
                        + " path=" + (path == null || path.isDone() ? "none" : path.getNextNodePos()));
            }
        });
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(
                        !HumanResidenceGoal.survey(level, residents.getFirst().residenceBed(), 0).isEmpty(),
                        "a ground-floor house with an open doorway still has outdoor activity sites"))
                .thenWaitUntil(() -> {
            for (int i = 0; i < residents.size(); i++) {
                var human = residents.get(i);
                helper.assertTrue(departed[i],
                        "resident " + i + " must physically leave its futon room: "
                                + human.residenceActivity() + " " + human.position());
            }
        }).thenExecute(() -> level.getServer().clockManager().setTotalTicks(clock, 16000))
                .thenWaitUntil(() -> {
                    for (int i = 0; i < residents.size(); i++) {
                        var human = residents.get(i);
                        helper.assertTrue(human.isSleeping()
                                        && human.getSleepingPos().filter(human.residenceBed()::equals).isPresent(),
                                "resident " + i + " physically returns to its own bed at night: " + human.residenceActivity());
                    }
                }).thenExecute(() -> {
                    java.util.Arrays.fill(departed, false);
                    level.getServer().clockManager().setTotalTicks(clock, 30000);
                })
                .thenWaitUntil(() -> {
                    for (int i = 0; i < residents.size(); i++) {
                        var human = residents.get(i);
                        helper.assertTrue(departed[i],
                                "resident " + i + " wakes and commutes again after a full night");
                    }
        }).thenExecute(() -> {
            residents.forEach(HumanEntity::discard);
            level.getServer().clockManager().setTotalTicks(clock, original);
        }).thenSucceed();
    }
}

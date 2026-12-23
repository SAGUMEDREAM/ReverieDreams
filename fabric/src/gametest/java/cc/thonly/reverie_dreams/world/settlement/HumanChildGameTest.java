package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoStructureChunkState;
import cc.thonly.reverie_dreams.world.gensokyo.gen.HumanResidenceChildren;
import cc.thonly.reverie_dreams.world.gensokyo.gen.HumanResidenceSpawns;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class HumanChildGameTest {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }

    @GameTest(setupTicks = 10)
    public void childStateSurvivesSaveWithoutChangingRegistrationOrAdultScale(GameTestHelper helper) {
        verifyState(helper.getLevel()); helper.succeed();
    }

    public static Map<String, Object> verifyState(ServerLevel level) {
        var human = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
        check(human != null && !human.isChild(), "old/default residents remain adults");
        human.getAttribute(Attributes.SCALE).setBaseValue(.8);
        var parents = List.of(UUID.randomUUID(), UUID.randomUUID());
        var family = new HumanFamily(UUID.randomUUID(), new BlockPos(3, 101, 4), parents);
        human.setChild(true); human.setFamily(family);
        for (int i = 0; i < 5; i++) human.setChild(true);
        check(Math.abs(human.getScale() - .8 * HumanEntity.CHILD_SCALE_FACTOR) < .001, "idempotent multiplicative child scale preserves customized adult base");
        check(human.getAge() == 0 && !human.isBaby(), "childhood is independent of vanilla growing age and baby model");
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        check(human.save(out), "child saves");
        var saved = out.buildResult();
        var loaded = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.LOAD);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        check(loaded.getType() == human.getType() && loaded.getUUID().equals(human.getUUID()), "same entity registration and stable identity");
        check(loaded.isChild() && family.equals(loaded.family()), "child status and real guardians survive reload");
        check(Math.abs(loaded.getScale() - .8 * HumanEntity.CHILD_SCALE_FACTOR) < .001, "reload applies the scale once");
        check(!loaded.economy().enrolled() && !new HumanFarmGoal(loaded).canUse()
                && !new SettlementDutyGoal(loaded).canUse(), "no adult economy or work goals");
        loaded.setTarget(human); check(loaded.getTarget() == null, "child cannot acquire a combat target");
        loaded.setChild(false);
        check(Math.abs(loaded.getScale() - .8) < .001 && !loaded.isChild(), "turning the flag off restores the original adult scale");
        saved.remove("HumanChild"); saved.remove("HumanFamily");
        var old = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.LOAD);
        old.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        check(!old.isChild() && old.family() == null && Math.abs(old.getScale() - .8) < .001, "legacy save defaults to an adult");
        return Map.of("saveReload", true, "legacyAdult", true, "noGrowthAge", true, "idempotentScale", true, "adultBase", .8);
    }

    @GameTest(setupTicks = 10)
    public void oldAdultMarkerGainsChildrenOnceAndNeverReplacesDeadChildren(GameTestHelper helper) {
        verifyBirth(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 3)), "normal"); helper.succeed();
    }
    @GameTest(setupTicks = 10)
    public void movedGuardianCannotRepopulateTheOldHouse(GameTestHelper helper) {
        verifyBirth(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 3)), "moved"); helper.succeed();
    }
    @GameTest(setupTicks = 10)
    public void tamedGuardianAndRemovedBedDoNotCreateChildren(GameTestHelper helper) {
        verifyBirth(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 3)), "tamed"); helper.succeed();
    }
    @GameTest(setupTicks = 10)
    public void removedBedFinishesItsIndependentChildMarkers(GameTestHelper helper) {
        verifyBirth(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 3)), "removed"); helper.succeed();
    }

    @GameTest(setupTicks = 10)
    public void deadGuardianIsNeverReplacedToCreateChildren(GameTestHelper helper) {
        verifyBirth(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 3)), "dead"); helper.succeed();
    }

    public static Map<String, Object> verifyBirth(ServerLevel level, BlockPos head, String mode) {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            level.setBlock(head.offset(x, -1, z), Blocks.STONE.defaultBlockState(), flags);
            for (int y = 0; y <= 3; y++) level.setBlock(head.offset(x, y, z), Blocks.AIR.defaultBlockState(), flags);
        }
        var state = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        level.setBlock(head.west(), state.setValue(BedBlock.PART, BedPart.FOOT), flags);
        level.setBlock(head, state.setValue(BedBlock.PART, BedPart.HEAD), flags);
        var plain = new HumanResidenceSpawns.Bed(head, head.west(), Direction.EAST);
        var chunk = level.getChunkAt(head);
        check(HumanResidenceSpawns.place(level, chunk, plain), "fixture creates its original adult");
        var adult = (HumanEntity) level.getEntity(plain.residentId(level.getSeed(), level.dimension().identifier()));
        check(adult != null && !adult.isChild(), "original adult exists");
        adult.setNoAi(true);
        var plan = new HumanResidenceChildren.Plan(head, List.of(head), 2);
        var bed = new HumanResidenceSpawns.Bed(head, head.west(), Direction.EAST, null, plan);
        check(!HumanResidenceSpawns.done(chunk, bed), "legacy adult marker does not suppress the new child pass");
        if (mode.equals("moved")) adult.setResidenceBed(head.offset(30, 0, 0));
        if (mode.equals("tamed")) {
            adult.setOwnerUuid(new UUID(0, 128099));
            check(adult.isTame(), "resident taming fixture must establish actual owner UUID");
        }
        if (mode.equals("dead")) {
            level.getDataStorage().computeIfAbsent(HumanEconomyData.TYPE).enroll(adult.getUUID(), head, level.getGameTime());
            adult.kill(level);
        }
        if (mode.equals("removed")) {
            level.setBlock(head, Blocks.AIR.defaultBlockState(), flags);
            level.setBlock(head.west(), Blocks.AIR.defaultBlockState(), flags);
        }
        check(HumanResidenceSpawns.place(level, chunk, bed), "independent children pass completes");
        check(HumanResidenceSpawns.done(chunk, bed), "adult and child marker ownership both finish");
        UUID id0 = plan.childId(level.getSeed(), level.dimension().identifier(), 0);
        UUID id1 = plan.childId(level.getSeed(), level.dimension().identifier(), 1);
        if (mode.equals("normal")) {
            var child0 = (HumanEntity) level.getEntity(id0);
            var child1 = (HumanEntity) level.getEntity(id1);
            check(child0 != null && child1 != null && child0.isChild() && child1.isChild(), "two added children do not replace the adult");
            check(level.getEntity(adult.getUUID()) == adult && child0.getType() == adult.getType(), "same adult and same entity type");
            check(child0.family().guardians().equals(List.of(adult.getUUID())) && child0.residenceBed() == null, "actual guardian, no borrowed adult bed ownership");
            child0.snapTo(head.getX()+2.5, head.getY(), head.getZ()+2.5, 0, 0);
            check(HumanResidenceSpawns.place(level, chunk, bed) && level.getEntity(id0) == child0, "movement does not duplicate the child");
            child1.kill(level);
            check(HumanResidenceSpawns.place(level, chunk, bed)
                    && (level.getEntity(id1) == null || !level.getEntity(id1).isAlive()), "death never repopulates the child");
            var serialized = net.minecraft.world.level.chunk.storage.SerializableChunkData.copyOf(level, chunk).write();
            var markerCount = serialized.getListOrEmpty("reverie_dreams:gensokyo_structures").stream()
                    .filter(t -> t.asString().orElse("").startsWith("human_child_v1:" + head.getX()+","+head.getY()+","+head.getZ()+":")).count();
            check(markerCount == 2, "real chunk serialization retains both permanent birth markers");
            child0.discard();
        } else {
            check(level.getEntity(id0) == null && level.getEntity(id1) == null, "moved/tamed guardians and demolished homes cannot cause births");
        }
        check(GensokyoStructureChunkState.has(chunk, plain.marker()), "the original adult death/move marker remains");
        adult.discard();
        return Map.of("case", mode, "stableAdult", true, "completedChildrenMarkers", true, "births", mode.equals("normal") ? 2 : 0);
    }
}

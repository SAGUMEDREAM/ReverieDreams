package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoStructureChunkState;
import cc.thonly.reverie_dreams.world.gensokyo.gen.HumanResidenceSpawns;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

public final class HumanResidenceGameTest {
    @GameTest(setupTicks = 10)
    public void allVariantsAndResidenceSurviveEntitySaveAndLoad(GameTestHelper helper) {
        var level = helper.getLevel();
        for (int variant = 0; variant < MobSkinTypes.HUMAN_VARIANTS.size(); variant++) {
            HumanEntity human = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
            human.setVariant(variant);
            human.setResidenceBed(helper.absolutePos(new BlockPos(2, 1, 3)));
            human.finalizeSpawn(level, level.getCurrentDifficultyAt(human.residenceBed()), EntitySpawnReason.STRUCTURE, null);
            var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            helper.assertTrue(human.save(out), "human serializes");
            HumanEntity loaded = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.LOAD);
            loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
            helper.assertTrue(loaded.variant() == variant, "variant survives reload and finalizeSpawn");
            helper.assertTrue(loaded.getSkinType() == MobSkinTypes.HUMAN_VARIANTS.get(variant), "skin agrees with variant");
            helper.assertTrue(loaded.getSkinType().isSlim() == (variant != 2 && variant != 4), "original arm width retained");
            helper.assertTrue(loaded.residenceBed().equals(human.residenceBed()) && loaded.isPersistenceRequired(), "home and persistence survive");
            helper.assertTrue(loaded.getUUID().equals(human.getUUID()), "entity identity survives");
        }
        helper.succeed();
    }

    private HumanResidenceSpawns.Bed bed(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        var state = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        helper.setBlock(new BlockPos(2, 1, 3), state.setValue(BedBlock.PART, BedPart.FOOT));
        helper.setBlock(new BlockPos(3, 1, 3), state.setValue(BedBlock.PART, BedPart.HEAD));
        return new HumanResidenceSpawns.Bed(helper.absolutePos(new BlockPos(3, 1, 3)), helper.absolutePos(new BlockPos(2, 1, 3)), Direction.EAST);
    }

    @GameTest(setupTicks = 10)
    public void bedPlacesOnceAndDoesNotReplaceMovedOrDeadResidents(GameTestHelper helper) {
        var bed = bed(helper);
        var level = helper.getLevel();
        var chunk = level.getChunkAt(bed.head());
        var id = bed.residentId(level.getSeed(), level.dimension().identifier());
        helper.assertTrue(HumanResidenceSpawns.place(level, chunk, bed), "place a resident at a complete bed");
        var resident = (HumanEntity) level.getEntity(id);
        helper.assertTrue(resident != null, "the stable resident is added");
        helper.assertTrue(resident.residenceBed().equals(bed.head()), "the assigned home is the bed head");
        helper.assertTrue(resident.getY() > bed.head().getY() && level.noCollision(resident), "standing body is above mattress, collision free");
        resident.snapTo(bed.head().getX() + 2, resident.getY(), bed.head().getZ());
        helper.assertTrue(HumanResidenceSpawns.place(level, chunk, bed), "repeat after movement is idempotent");
        helper.assertTrue(level.getEntity(id) == resident, "same entity after repeat");
        resident.kill(level);
        helper.assertTrue(HumanResidenceSpawns.place(level, chunk, bed), "death does not turn bed into a spawner");
        helper.assertTrue(level.getEntity(id) == null || !level.getEntity(id).isAlive(), "no replacement after death");
        helper.assertTrue(GensokyoStructureChunkState.has(chunk, bed.marker()), "chunk holds durable per-bed marker");
        var serialized = SerializableChunkData.copyOf(level, chunk).write();
        helper.assertTrue(serialized.getListOrEmpty("reverie_dreams:gensokyo_structures").stream()
                .anyMatch(t -> t.asString().orElse("").equals(bed.marker())), "real chunk write includes resident marker");
        var parsed = SerializableChunkData.parse(level, level.palettedContainerFactory(), serialized);
        var restored = new CompoundTag();
        GensokyoStructureChunkState.write(parsed, restored);
        helper.assertTrue(restored.getListOrEmpty("reverie_dreams:gensokyo_structures").equals(
                serialized.getListOrEmpty("reverie_dreams:gensokyo_structures")), "chunk parse retains marker for reload");
        helper.succeed();
    }

    @GameTest(setupTicks = 10)
    public void blockedBedDefersAndMissingBedIsNotRecreated(GameTestHelper helper) {
        var bed = bed(helper);
        var level = helper.getLevel();
        var chunk = level.getChunkAt(bed.head());
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.STONE);
        helper.assertFalse(HumanResidenceSpawns.place(level, chunk, bed), "blocked standing body defers placement");
        helper.assertFalse(GensokyoStructureChunkState.has(chunk, bed.marker()), "blocked placement is not marked complete");
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.AIR);
        helper.assertTrue(HumanResidenceSpawns.place(level, chunk, bed), "can retry after clearing obstruction");
        var id = bed.residentId(level.getSeed(), level.dimension().identifier());
        level.getEntity(id).discard();
        GensokyoStructureChunkState.markers(chunk).remove(bed.marker());
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.AIR);
        helper.assertTrue(HumanResidenceSpawns.place(level, chunk, bed), "removed authored bed is skipped");
        helper.assertTrue(level.getEntity(id) == null, "no population from removed bed");
        helper.succeed();
    }

    @GameTest(setupTicks = 10, maxTicks = 200)
    public void originalHumanTemplatesHaveSafeBedPlacement(GameTestHelper helper) {
        var level = helper.getLevel();
        var manager = level.getStructureManager();
        var center = helper.absolutePos(new BlockPos(3, 3, 3));
        int checked = 0;
        for (var templateId : manager.listTemplates().filter(id -> id.getNamespace().equals("reverie_dreams")
                && id.getPath().startsWith("gensokyo/human_village_")).sorted().toList()) {
            var template = manager.get(templateId).orElseThrow();
            var blocks = ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst().blocks();
            for (var sourceBed : HumanResidenceSpawns.beds(templateId, blocks, BlockPos.ZERO)) {
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = -2; y <= 3; y++)
                    level.setBlock(center.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                for (var block : blocks) {
                    var offset = block.pos().subtract(sourceBed.head());
                    if (Math.abs(offset.getX()) <= 2 && Math.abs(offset.getZ()) <= 2 && offset.getY() >= -2 && offset.getY() <= 3)
                        level.setBlock(center.offset(offset), block.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                var actual = new HumanResidenceSpawns.Bed(center, center.offset(sourceBed.foot().subtract(sourceBed.head())), sourceBed.facing());
                var chunk = level.getChunkAt(center);
                GensokyoStructureChunkState.markers(chunk).remove(actual.marker());
                helper.assertTrue(HumanResidenceSpawns.place(level, chunk, actual), "safe authored bed: " + templateId + " " + sourceBed.head());
                var resident = level.getEntity(actual.residentId(level.getSeed(), level.dimension().identifier()));
                helper.assertTrue(resident instanceof HumanEntity, "resident exists at authored bed");
                resident.discard();
                checked++;
            }
        }
        helper.assertTrue(checked >= 80, "all current authored human bed heads were checked: " + checked);
        helper.succeed();
    }
}

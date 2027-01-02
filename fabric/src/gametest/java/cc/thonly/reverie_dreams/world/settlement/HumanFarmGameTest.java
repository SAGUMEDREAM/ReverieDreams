package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.ai.work.FarmTransaction;
import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.inventory.NPCWorkInventory;
import cc.thonly.reverie_dreams.registry.content.block.RDCropBlocks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoFarmField;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.ToIntFunction;

public final class HumanFarmGameTest {
    @GameTest
    public void riceGrowerWaitsForRiceWithoutRescanningWheat(GameTestHelper helper) {
        var cache = new HumanFarmAssignments();
        var economy = new HumanEconomyData();
        var farmer = UUID.randomUUID();
        economy.enroll(farmer, BlockPos.ZERO, 0, HumanEconomyData.Profession.RICE_GROWER);
        var checks = new AtomicInteger();
        ToIntFunction<BlockPos> household = home -> {
            checks.incrementAndGet();
            return -1;
        };
        var wheat = List.of(new GensokyoFarmField(1, BlockPos.ZERO, 256, Blocks.WHEAT));
        helper.assertTrue(cache.lookup(farmer, 0, economy, wheat, household) == null
                && cache.lookup(farmer, 0, economy, wheat, household) == null && checks.get() == 1,
                "no rice means a cached miss");
        var rice = new GensokyoFarmField(2, BlockPos.ZERO.east(), 256, RDCropBlocks.RICE.getCropBlock().asBlock());
        var assignment = cache.lookup(farmer, 0, economy, List.of(wheat.getFirst(), rice), household);
        helper.assertTrue(assignment != null && assignment.field() == rice && checks.get() == 2,
                "new rice field invalidates the miss on the same day");
        helper.succeed();
    }

    @GameTest
    public void ripeCropHarvestCommitsReplantAndDeliversRealDrops(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos cropPos = helper.absolutePos(new BlockPos(2, 2, 2));
        var mature = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7);
        var young = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 0);
        level.setBlock(cropPos.below(), Blocks.FARMLAND.defaultBlockState(), 3);
        level.setBlock(cropPos, mature, 3);
        var inventory = new SimpleContainer(24);
        inventory.setItem(0, new ItemStack(Items.WHEAT_SEEDS));
        var drops = Block.getDrops(mature, level, cropPos,
                level.getBlockEntity(cropPos), null, ItemStack.EMPTY);
        AtomicBoolean committed = new AtomicBoolean();
        var result = FarmTransaction.harvest(mature, young, new ItemStack(Items.WHEAT_SEEDS), inventory, drops,
                (old, next) -> {
                    if (!level.getBlockState(cropPos).equals(old) || !next.canSurvive(level, cropPos)) return false;
                    committed.set(level.setBlockAndUpdate(cropPos, next));
                    return committed.get();
                },
                stack -> NPCWorkInventory.insert(inventory, stack));
        helper.assertTrue(result == FarmTransaction.Result.SUCCESS && committed.get(), "mature crop transaction commits");
        helper.assertTrue(level.getBlockState(cropPos).getValue(CropBlock.AGE) == 0, "same crop is replanted at age zero");
        helper.assertTrue(NPCWorkInventory.count(inventory, stack -> stack.is(Items.WHEAT)) >= 1,
                "real wheat loot enters resident cargo");
        helper.succeed();
    }

    @GameTest
    public void farmTransactionWithoutOwnedOrDroppedSeedNeverChangesTheCrop(GameTestHelper helper) {
        var mature = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7);
        var inventory = new SimpleContainer(24);
        AtomicBoolean committed = new AtomicBoolean();
        var result = FarmTransaction.harvest(mature, Blocks.WHEAT.defaultBlockState(),
                new ItemStack(Items.WHEAT_SEEDS), inventory, List.of(),
                (old, next) -> { committed.set(true); return true; }, stack -> {});
        helper.assertTrue(result == FarmTransaction.Result.NO_SEED, "no seed is an explicit refusal");
        helper.assertFalse(committed.get(), "world mutation does not run before a seed is reserved");
        helper.succeed();
    }

    @GameTest
    public void fieldCropMustMatchStableAgriculturalProfession(GameTestHelper helper) {
        helper.assertTrue(HumanFarmGoal.matches(HumanEconomyData.Profession.GROWER, Blocks.CARROTS),
                "vegetable grower is assigned carrot parcels");
        helper.assertTrue(HumanFarmGoal.matches(HumanEconomyData.Profession.FARMER, Blocks.WHEAT),
                "grain farmer is assigned wheat parcels");
        helper.assertFalse(HumanFarmGoal.matches(HumanEconomyData.Profession.FARMER, Blocks.CARROTS),
                "grain farmer is not sent to a carrot parcel");
        helper.succeed();
    }

    @GameTest
    public void physicalFarmWorkCanPayWageWithoutDuplicatingVirtualCropStock(GameTestHelper helper) {
        var data = new HumanEconomyData();
        var id = new UUID(0, 6016);
        long now = 2400;
        var account = data.enroll(id, new BlockPos(0, 0, 0), now - HumanEconomyData.WORK_INTERVAL);
        int initialCoins = account.coins();
        helper.assertTrue(data.work(id, now, false), "physical farm labor advances its wage interval");
        helper.assertTrue(account.stock(HumanCommodity.CARROT) == 0,
                "physical harvest is not duplicated as abstract carrot production");
        helper.assertTrue(account.coins() == initialCoins + HumanEconomyData.WAGE,
                "the configured treasury wage remains available");
        helper.assertTrue(data.work(id, now + HumanEconomyData.WORK_INTERVAL),
                "non-physical professions retain the existing virtual production API");
        helper.assertTrue(account.stock(HumanCommodity.CARROT) == 3,
                "the legacy production path still produces its configured output");
        helper.succeed();
    }

    @GameTest
    public void assignedFarmParcelSurvivesResidentSaveAndLoad(GameTestHelper helper) {
        var human = helper.spawn(RDEntityTypes.HUMAN.get(), new BlockPos(1, 2, 1));
        human.setFarmParcel(317);
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        helper.assertTrue(human.save(output), "resident snapshot is writable");
        HumanEntity restored = RDEntityTypes.HUMAN.get().create(helper.getLevel(), EntitySpawnReason.LOAD);
        helper.assertTrue(restored != null, "resident instance can be restored");
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
        helper.assertTrue(restored.farmParcel() == 317, "stable field assignment survives NBT round-trip");
        human.discard();
        restored.discard();
        helper.succeed();
    }
}

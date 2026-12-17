package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class HumanEconomyGameTest {
    @GameTest(setupTicks = 10, maxTicks = 1600)
    public void hungryResidentPhysicallyBuysAndEatsWhilePlayerStockAndMoneyStayIsolated(GameTestHelper helper) {
        var level = helper.getLevel(); var origin = helper.absolutePos(new BlockPos(0, 60, 0));
        for (int x = (origin.getX() - 24) >> 4; x <= (origin.getX() + 40) >> 4; x++)
            for (int z = (origin.getZ() - 24) >> 4; z <= (origin.getZ() + 40) >> 4; z++) {
                level.setChunkForced(x, z, true); level.getChunk(x, z);
            }
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int x = -6; x <= 25; x++) for (int z = -6; z <= 18; z++)
            level.setBlock(origin.offset(x, 0, z), Blocks.STONE.defaultBlockState(), flags);
        var sellerBed = origin.offset(3, 1, 2); var buyerBed = origin.offset(16, 1, 2);
        bed(helper, sellerBed); bed(helper, buyerBed);
        var post = origin.offset(3, 1, 7);
        var goods = post.east(); var till = post.north();
        level.setBlock(goods, Blocks.BARREL.defaultBlockState(), flags);
        level.setBlock(till, Blocks.BARREL.defaultBlockState(), flags);
        var seller = person(helper, new UUID(0, 6016), sellerBed, post);
        var buyer = person(helper, new UUID(0, 6001), buyerBed, origin.offset(16, 1, 7));
        helper.assertTrue(HumanVillageShop.install(level, seller, new HumanVillageShop.Locations(post, goods, till)), "existing player shop installs");
        var playerGoods = (RandomizableContainerBlockEntity) level.getBlockEntity(goods);
        var playerTill = (RandomizableContainerBlockEntity) level.getBlockEntity(till);
        playerTill.setItem(0, new ItemStack(Items.DIAMOND, 7));
        var data = level.getDataStorage().computeIfAbsent(HumanEconomyData.TYPE);
        long start = level.getGameTime();
        data.enroll(seller.getUUID(), sellerBed, start - 2400);
        data.enroll(buyer.getUUID(), buyerBed, start);
        helper.assertTrue(data.work(seller.getUUID(), start), "grower produces three real household carrots");
        data.consume(buyer.getUUID(), HumanCommodity.BREAD, start); data.consume(buyer.getUUID(), HumanCommodity.BREAD, start);
        buyer.getFoodData().setNutrition(0); buyer.getFoodData().setSaturation(0);
        int beforeCoins = data.account(buyer.getUUID()).coins();
        var clock = level.dimensionType().defaultClock().orElseThrow(); long originalTime = level.getOverworldClockTime();
        level.getServer().clockManager().setTotalTicks(clock, 6000);
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertTrue(data.sequence() == 1, "autonomous scheduler finds a real seller, walks and commits once");
        }).thenExecute(() -> {
            helper.assertTrue(HumanEconomy.canHandoff(seller, buyer), "goods transfer only face to face, never through a wall or floor");
            helper.assertTrue(data.account(buyer.getUUID()).coins() < beforeCoins, "buyer actually pays from own wallet");
            helper.assertTrue(data.account(seller.getUUID()).stock(HumanCommodity.CARROT) == 2, "seller keeps subsistence reserve");
            helper.assertTrue(data.account(buyer.getUUID()).trust(seller.getUUID()) > 0, "trade creates persistent social memory");
            helper.assertTrue(playerGoods.getItem(0).is(Items.BOOK) && playerGoods.getItem(0).getCount() == 8
                    && playerTill.getItem(0).is(Items.DIAMOND) && playerTill.getItem(0).getCount() == 7,
                    "NPC food trade never touches player's book stock or physical payment storage");
        }).thenWaitUntil(() -> helper.assertTrue(buyer.getFoodData().getNutrition() > 0, "a starving resident can finish procurement and actually eat the purchased food"))
                .thenExecute(() -> {
                    var tag = HumanEconomyData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
                    var restored = HumanEconomyData.CODEC.parse(JsonOps.INSTANCE, tag).getOrThrow();
                    level.getDataStorage().set(HumanEconomyData.TYPE, restored);
                    helper.assertTrue(restored.totalMoney() == HumanEconomyData.INITIAL_MONEY && restored.sequence() == 1,
                            "both wallets, stock, tax and receipt survive one authoritative save");
                    int money = restored.account(buyer.getUUID()).coins();
                    restored.enroll(buyer.getUUID(), buyerBed, level.getGameTime());
                    helper.assertTrue(restored.account(buyer.getUUID()).coins() == money, "reload cannot reissue a starter grant");
                    var foodOutput = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
                    buyer.getFoodData().addAdditionalSaveData(foodOutput);
                    int nutrition = buyer.getFoodData().getNutrition();
                    buyer.getFoodData().setNutrition(1);
                    buyer.getFoodData().readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), foodOutput.buildResult()));
                    helper.assertTrue(buyer.getFoodData().getNutrition() == nutrition, "existing nutrition save survives reload");
                    level.getServer().clockManager().setTotalTicks(clock, 13000);
                }).thenIdle(120).thenExecute(() -> {
                    var restored = HumanEconomy.existing(level);
                    helper.assertTrue(restored.sequence() == 1 && restored.totalMoney() == HumanEconomyData.INITIAL_MONEY,
                            "closing time and loaded-save reconciliation cannot replay the transaction");
                    helper.assertTrue(playerGoods.getItem(0).getCount() == 8 && playerTill.getItem(0).getCount() == 7,
                            "player shop remains isolated after autonomous trade and reload");
                    seller.discard(); buyer.discard();
                    level.getServer().clockManager().setTotalTicks(clock, originalTime);
                }).thenSucceed();
    }
    private static HumanEntity person(GameTestHelper helper, UUID id, BlockPos home, BlockPos post) {
        var level = helper.getLevel(); var human = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
        human.setUUID(id); human.setResidenceBed(home); human.setResidencePost(post, false);
        human.snapTo(Vec3.atBottomCenterOf(post)); level.addFreshEntity(human); return human;
    }
    private static void bed(GameTestHelper helper, BlockPos head) {
        var level = helper.getLevel(); int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        var state = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
        level.setBlock(head, state.setValue(BedBlock.PART, BedPart.HEAD), flags);
        level.setBlock(head.south(), state.setValue(BedBlock.PART, BedPart.FOOT), flags);
    }
}

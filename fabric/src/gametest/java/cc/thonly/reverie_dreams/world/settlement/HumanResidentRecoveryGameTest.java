package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class HumanResidentRecoveryGameTest {
    @GameTest(setupTicks = 5, maxTicks = 80)
    public void staleInTransitQuoteIsRefreshedAndCommittedOnlyOnce(GameTestHelper helper) {
        var level = helper.getLevel();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long originalClock = level.getOverworldClockTime();
        level.getServer().clockManager().setTotalTicks(clock, 6000);
        var origin = helper.absolutePos(new BlockPos(0, 40, 0));
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int x = 0; x < 12; x++) for (int z = 0; z < 8; z++)
            level.setBlock(origin.offset(x, 0, z), Blocks.STONE.defaultBlockState(), flags);

        HumanEntity seller = person(level, new UUID(0, 6016), origin.offset(3, 1, 3));
        HumanEntity buyer = person(level, new UUID(0, 6001), origin.offset(5, 1, 3));
        var data = level.getDataStorage().computeIfAbsent(HumanEconomyData.TYPE);
        long now = level.getGameTime();
        var sellerAccount = data.enroll(seller.getUUID(), seller.blockPosition(), now - 2400);
        data.enroll(buyer.getUUID(), buyer.blockPosition(), now);
        helper.assertTrue(data.work(seller.getUUID(), now), "seller starts with real carrot stock");
        var stale = data.quote(seller.getUUID(), buyer.getUUID(), HumanCommodity.CARROT, 20, now);
        helper.assertTrue(stale != null, "initial in-transit quote exists");

        helper.assertTrue(data.consume(seller.getUUID(), HumanCommodity.BREAD, now),
                "daily food use changes the seller account revision while the buyer is travelling");
        var visit = new HumanEconomy.Visit(stale, seller.getUUID(), buyer.getUUID());
        seller.economy().beginVisit(visit, buyer);
        seller.economy().complete(level, buyer, stale, now + 1);

        helper.assertTrue(data.sequence() == 1, "a fresh quote commits exactly one real trade");
        helper.assertTrue(sellerAccount.stock(HumanCommodity.CARROT) == 2, "seller keeps the subsistence reserve");
        helper.assertTrue(data.account(buyer.getUUID()).stock(HumanCommodity.CARROT) == 1,
                "buyer receives exactly one item");
        helper.assertTrue(seller.economy().visit() == null && buyer.economy().visit() == null,
                "both sides leave the completed visit");

        HumanEntity emptySeller = person(level, new UUID(0, 6032), origin.offset(3, 1, 6));
        HumanEntity secondBuyer = person(level, new UUID(0, 6002), origin.offset(5, 1, 6));
        var emptyAccount = data.enroll(emptySeller.getUUID(), emptySeller.blockPosition(), now - 2400);
        data.enroll(secondBuyer.getUUID(), secondBuyer.blockPosition(), now);
        helper.assertTrue(data.work(emptySeller.getUUID(), now), "second seller produces independent stock");
        var unavailableQuote = data.quote(emptySeller.getUUID(), secondBuyer.getUUID(), HumanCommodity.CARROT, 20, now);
        helper.assertTrue(unavailableQuote != null, "second trip initially has a quote");
        helper.assertTrue(data.consume(emptySeller.getUUID(), HumanCommodity.CARROT, now),
                "the last saleable crop is consumed before handoff");
        var cancelled = new HumanEconomy.Visit(unavailableQuote, emptySeller.getUUID(), secondBuyer.getUUID());
        emptySeller.economy().beginVisit(cancelled, secondBuyer);
        int coinsBefore = data.account(secondBuyer.getUUID()).coins();
        emptySeller.economy().complete(level, secondBuyer, unavailableQuote, now + 2);
        helper.assertTrue(data.sequence() == 1, "unavailable stock cannot create another receipt");
        helper.assertTrue(data.account(secondBuyer.getUUID()).coins() == coinsBefore,
                "cancelled visit cannot debit the buyer");
        helper.assertTrue(emptySeller.economy().visit() == null && secondBuyer.economy().visit() == null,
                "an unavailable quote releases both residents");

        seller.discard();
        buyer.discard();
        emptySeller.discard();
        secondBuyer.discard();
        level.getServer().clockManager().setTotalTicks(clock, originalClock);
        helper.succeed();
    }

    private static HumanEntity person(ServerLevel level, UUID id, BlockPos position) {
        HumanEntity human = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
        human.setUUID(id);
        human.setResidenceBed(position.below());
        human.setResidencePost(position, false);
        human.snapTo(Vec3.atBottomCenterOf(position));
        level.addFreshEntity(human);
        return human;
    }
}

package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class NetherworldGateGameTest {
    @GameTest
    public void droppedItemsAlsoCross(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var source = server.getLevel(RDBuiltinLevels.NETHERWORLD);
        var home = GensokyoWorlds.getLevel(server);
        var gate = NetherworldGate.GATE;
        source.getChunkAt(gate);
        var item = new ItemEntity(source, gate.getX() + .5, gate.getY(), gate.getZ() + .5,
                new ItemStack(Items.DIAMOND, 3));
        item.setNoGravity(true);
        source.addFreshEntity(item);
        var id = item.getUUID();
        try {
            touch(source, gate, item);
            item.tick();
            var arrived = home.getEntity(id);
            test.assertTrue(arrived instanceof ItemEntity dropped && dropped.getItem().is(Items.DIAMOND)
                    && dropped.getItem().getCount() == 3, "non-living traveler retains its item stack");
            test.assertTrue(source.getEntity(id) == null && arrived.isOnPortalCooldown(), "item is moved once with cooldown");
        } finally {
            for (var level : new ServerLevel[]{source, home}) {
                var traveler = level.getEntity(id);
                if (traveler != null) traveler.discard();
            }
        }
        test.succeed();
    }

    @GameTest(maxTicks = 400)
    public void pigRoundTripPreservesDataAndCooldown(GameTestHelper test) {
        var home = GensokyoWorlds.getLevel(test.getLevel().getServer());
        var netherworld = test.getLevel().getServer().getLevel(RDBuiltinLevels.NETHERWORLD);
        test.assertTrue(home != null && netherworld != null, "both real dimensions exist");
        var entrance = NetherworldGate.entrance(home).orElseThrow();
        home.getChunkAt(entrance.threshold());
        var pig = EntityType.PIG.create(home, EntitySpawnReason.COMMAND);
        pig.setNoAi(true);
        pig.setNoGravity(true);
        pig.setCustomName(Component.literal("Gate traveler"));
        pig.setAge(-1200);
        pig.setHealth(7);
        pig.setPos(Vec3.atBottomCenterOf(entrance.threshold()));
        home.addFreshEntity(pig);
        var id = pig.getUUID();
        touch(home, entrance.threshold(), pig);
        test.assertTrue(pig.portalProcess != null, "contact registers the native portal processor");
        test.assertTrue(NetherworldGate.destination(home, pig, entrance.threshold()) != null,
                "the actual Netherworld landing fits the pig");
        pig.tick();
        // Cold destination chunks become visible to the entity index on subsequent server ticks.
        test.startSequence().thenWaitUntil(() -> {
            test.assertTrue(netherworld.getEntity(id) instanceof Pig && home.getEntity(id) == null,
                    "pig crosses to Netherworld exactly once");
        }).thenExecute(() -> {
            var arrived = (Pig) netherworld.getEntity(id);
            test.assertTrue(arrived.getHealth() == 7 && arrived.isBaby()
                    && arrived.getName().getString().equals("Gate traveler"), "entity data survives dimension copying");
            test.assertTrue(arrived.isOnPortalCooldown() && arrived.fallDistance == 0
                    && arrived.getDeltaMovement().lengthSqr() == 0, "arrival resets fall and motion and applies cooldown");
            test.assertTrue(netherworld.noCollision(arrived) && arrived.distanceToSqr(Vec3.atBottomCenterOf(NetherworldGate.ARRIVAL)) < 25,
                    "arrival fits the pig beside the actual destination gate");
            arrived.setPos(Vec3.atBottomCenterOf(NetherworldGate.GATE));
            touch(netherworld, NetherworldGate.GATE, arrived);
            arrived.tick();
            test.assertTrue(netherworld.getEntity(id) == arrived, "cooldown prevents an immediate bounce back");
            arrived.setPortalCooldown(0);
            touch(netherworld, NetherworldGate.GATE, arrived);
            arrived.tick();
        }).thenWaitUntil(() -> {
            var returned = home.getEntity(id);
            test.assertTrue(returned instanceof Pig && netherworld.getEntity(id) == null, "pig returns to Gensokyo");
        }).thenExecute(() -> {
            var returned = home.getEntity(id);
            test.assertTrue(returned.isOnPortalCooldown() && home.noCollision(returned)
                    && returned.distanceToSqr(Vec3.atBottomCenterOf(entrance.landing())) < 64, "return uses the real safe landing");
            returned.discard();
        }).thenSucceed();
    }

    @GameTest
    public void decorativeBlocksAndPlayersDoNotAutoTravel(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(2, 3, 2));
        test.setBlock(new BlockPos(2, 3, 2), RDBlocks.NETHERWORLD_BARRIER.asBlock());
        var pig = test.spawnWithNoFreeWill(EntityType.PIG, 2, 3, 2);
        touch(level, pos, pig);
        test.assertTrue(pig.portalProcess == null && NetherworldGate.destination(level, pig, pos) == null,
                "a decorative barrier outside the architectural gates cannot transport entities");
        var netherworld = level.getServer().getLevel(RDBuiltinLevels.NETHERWORLD);
        var player = test.makeMockServerPlayerInLevel();
        touch(netherworld, NetherworldGate.GATE, player);
        test.assertTrue(player.portalProcess == null
                && NetherworldGate.destination(netherworld, player, NetherworldGate.GATE) == null,
                "player contact retains deliberate right-click travel");
        test.succeed();
    }

    private static void touch(ServerLevel level, BlockPos pos, Entity entity) {
        level.getBlockState(pos).entityInside(level, pos, entity, InsideBlockEffectApplier.NOOP, true);
    }
}

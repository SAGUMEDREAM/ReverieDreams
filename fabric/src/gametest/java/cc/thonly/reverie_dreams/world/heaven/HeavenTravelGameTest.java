package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.block.entity.BoardGameBlockEntity;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

public final class HeavenTravelGameTest {
    @GameTest(maxTicks = 400)
    public void meadowSites(GameTestHelper test) {
        var world = test.getLevel().getServer().getLevel(RDBuiltinLevels.HEAVEN);
        test.assertTrue(world != null, "heaven present in the registry");
        var table = new BlockPos(-40, HeavenTerrain.MEADOW + 2, 112);
        test.assertTrue(world.getBlockState(table).is(RDBlocks.GO_BOARD.asBlock())
                && world.getBlockState(table).canSurvive(world, table)
                && world.getBlockEntity(table) instanceof BoardGameBlockEntity, "playable Go board with support");
        for (int offset = -5; offset <= 5; offset++) {
            for (var pos : List.of(new BlockPos(40 + offset, HeavenTerrain.MEADOW, 136),
                    new BlockPos(40, HeavenTerrain.MEADOW, 136 + offset))) {
                test.assertTrue(world.getBlockState(pos).isFaceSturdy(world, pos, Direction.UP)
                        && world.isEmptyBlock(pos.above()) && world.isEmptyBlock(pos.above(2)), "open pavilion " + pos);
            }
        }
        test.succeed();
    }

    @GameTest(maxTicks = 400)
    public void summitRoundTrip(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var mountain = GensokyoWorlds.getLevel(server);
        var heaven = server.getLevel(RDBuiltinLevels.HEAVEN);
        test.assertTrue(mountain != null && heaven != null, "both travel dimensions are loaded");
        var summit = HeavenTravel.summit(mountain, null);
        test.assertTrue(summit != null, "authored Youkai Mountain landmark");
        var player = test.makeMockServerPlayerInLevel();
        var other = test.makeMockServerPlayerInLevel();
        try {
            stand(test, player, mountain, summit);
            var travel = HeavenTravel.of(player);
            // An ordinary visitor does not change dimensions. Releasing shift cancels progress.
            hold(player, 0, 50, false);
            hold(player, 50, 30, true);
            hold(player, 80, 1, false);
            hold(player, 81, 39, true);
            test.assertTrue(player.level() == mountain && travel.returnPoint(player) == null, "needs 40 continuous ticks");
            HeavenTravel.tick(player, 120);
            test.assertTrue(player.level() == heaven && player.blockPosition().distSqr(HeavenTravel.ARRIVAL) <= 6
                    && player.isOnPortalCooldown() && player.getDirection() == Direction.SOUTH,
                    "arrival outside the return current facing uphill");
            var back = travel.returnPoint(player);
            test.assertTrue(back != null && back.dimension().equals(mountain.dimension()), "remember actual origin");
            var encoded = HeavenTravel.CODEC.encodeStart(JsonOps.INSTANCE, travel).getOrThrow();
            var restored = HeavenTravel.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
            test.assertTrue(back.equals(restored.returnPoint(player)) && restored.returnPoint(other) == null,
                    "personal return survives save/load and does not leak to a second player");

            stand(test, player, heaven, HeavenTravel.CURRENT);
            player.setPortalCooldown(60);
            hold(player, 121, 45, true);
            test.assertTrue(player.level() == heaven, "no return while cooling down");
            player.setPortalCooldown(0);
            // Simulate a build obstructing the original exit while the traveler is away.
            var exit = back.pos();
            var old = mountain.getBlockState(exit);
            try {
                mountain.setBlock(exit, Blocks.STONE.defaultBlockState(), 2);
                hold(player, 166, 40, true);
                test.assertTrue(player.level() == mountain && player.blockPosition().distSqr(exit) <= 6
                        && !player.blockPosition().equals(exit) && mountain.noCollision(player)
                        && !mountain.containsAnyLiquid(player.getBoundingBox()), "safe alternative on the same slope");
            } finally {
                mountain.setBlock(exit, old, 2);
            }
            test.assertTrue(travel.returnPoint(player) == null && player.isOnPortalCooldown(),
                    "return consumed only after landing");
        } finally {
            server.getPlayerList().remove(player);
            server.getPlayerList().remove(other);
        }
        test.succeed();
    }

    @GameTest(maxTicks = 400)
    public void fallingAndUnrecordedVisitor(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var heaven = server.getLevel(RDBuiltinLevels.HEAVEN);
        var mountain = GensokyoWorlds.getLevel(server);
        var player = test.makeMockServerPlayerInLevel();
        try {
            stand(test, player, heaven, HeavenTravel.ARRIVAL);
            player.setPos(.5, 16, 4.5);
            player.setOnGround(false);
            player.fallDistance = 97;
            player.setDeltaMovement(new Vec3(0, -3, 0));
            player.setPortalCooldown(60);
            HeavenTravel.tick(player);
            test.assertTrue(player.level() == heaven && player.blockPosition().distSqr(HeavenTravel.ARRIVAL) <= 6
                    && player.fallDistance == 0 && player.getDeltaMovement().lengthSqr() == 0,
                    "fall rescued before void damage even during portal cooldown");
            stand(test, player, heaven, HeavenTravel.CURRENT);
            hold(player, 0, 40, true);
            test.assertTrue(player.level() == mountain
                    && player.blockPosition().distSqr(HeavenTravel.summit(mountain, null)) < 144,
                    "visitors without a departure record can get back to the mountain");
        } finally {
            server.getPlayerList().remove(player);
        }
        test.succeed();
    }

    private static void stand(GameTestHelper test, ServerPlayer player, ServerLevel level, BlockPos point) {
        player.setGameMode(GameType.SURVIVAL);
        player.noPhysics = false;
        var landing = DreamTravel.findSafeLanding(player, level, point, 1).orElseThrow();
        test.assertTrue(player.teleportTo(level, landing.x, landing.y, landing.z, EnumSet.noneOf(Relative.class),
                0, 0, true), "place mock player on real terrain");
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.setOnGround(true);
        player.setPortalCooldown(0);
    }

    private static void hold(ServerPlayer player, int start, int ticks, boolean sneak) {
        player.setShiftKeyDown(sneak);
        for (int i = 0; i < ticks; i++) HeavenTravel.tick(player, start + i);
    }
}

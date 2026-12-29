package cc.thonly.reverie_dreams.world.gensokyo.gate;

import cc.thonly.reverie_dreams.block.decor.shrine.BoundaryStatueBlock;
import cc.thonly.reverie_dreams.entity.misc.GapPortalEntity;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseShrineBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;

public final class BoundaryGateGameTest {
    @GameTest(maxTicks = 400)
    public void gateTravel(GameTestHelper h) {
        ServerLevel home = h.getLevel();
        var server = home.getServer();
        var land = GensokyoWorlds.getLevel(server);
        h.assertTrue(land != null && land != home, "standalone Gensokyo");
        var shrine = Torii.hakurei(land);
        h.assertTrue(shrine != null && shrine.intact(land), "authored Hakurei torii " + shrine);
        var previousStatue = land.getBlockState(shrine.shrineStatue());
        var oldSpawn = home.getRespawnData();
        var a = h.makeMockServerPlayerInLevel();
        var b = h.makeMockServerPlayerInLevel();
        var friend = h.makeMockServerPlayerInLevel();
        try {
            for (var player : new ServerPlayer[]{a, b, friend}) {
                player.setGameMode(GameType.SURVIVAL);
                player.getAbilities().instabuild = false;
                player.noPhysics = false;
            }
            var center = h.absolutePos(new BlockPos(1, 16, 1));
            var first = placeTorii(h, center, Rotation.CLOCKWISE_90, false);
            var second = placeTorii(h, center.east(48), Rotation.NONE, true);
            int row = 1;
            for (Rotation rotation : Rotation.values()) {
                if (rotation != Rotation.CLOCKWISE_90) placeTorii(h, center.north(48 * row), rotation, false);
                if (rotation != Rotation.NONE) placeTorii(h, center.north(48 * row).east(48), rotation, true);
                row++;
            }
            var fox = first.across(-3);
            var other = second.across(-3);
            var middle = Vec3.atBottomCenterOf(first.center());
            var paper = new ItemStack(RDItems.BOUNDARY_OFUDA.asItem());
            useOfuda(a, first.center(), paper);
            h.assertTrue(paper.getCount() == 1 && !ShrineTravel.of(a).crossedTorii(a), "locked ofuda costs nothing");
            h.assertTrue(!first.crossed(middle.add(0, 0, 1), middle.add(0, 0, .2))
                    && !first.crossed(middle.add(2, 0, 1), middle.add(2, 0, -1))
                    && !first.crossed(middle.add(0, 4, 1), middle.add(0, 4, -1)),
                    "standing nearby, walking around a pillar and flying over the opening are not crossings");
            var coin = new ItemStack(RDItems.COPPER_COIN.asItem(), 2);
            var ingot = new ItemStack(Items.COPPER_INGOT, 2);
            approach(a, first, -1);
            approach(friend, first, -1);
            approach(b, second, -1);
            tap(a, fox, ItemStack.EMPTY);
            h.assertTrue(!home.getBlockState(fox).getValue(BoundaryStatueBlock.LIT), "empty hand cannot unlock");
            home.setBlock(first.center().above(5), Blocks.AIR.defaultBlockState(), 3);
            tap(a, fox, coin);
            h.assertTrue(coin.getCount() == 2, "broken frame consumes nothing");
            home.setBlock(first.center().above(5), Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState(), 3);
            tap(a, fox, coin);
            tap(a, fox, coin);
            tap(b, other, ingot);
            h.assertTrue(coin.getCount() == 1 && ingot.getCount() == 1, "pay once at each statue");
            BoundaryGates.tick(server);
            h.assertTrue(a.level() == home && b.level() == home, "opening alone does not teleport");
            home.setBlock(first.center().above(), Blocks.STONE.defaultBlockState(), 3);
            approach(a, first, 1);
            BoundaryGates.tick(server);
            h.assertTrue(a.level() == home, "blocking the passage immediately closes an open gate");
            home.setBlock(first.center().above(), Blocks.AIR.defaultBlockState(), 3);
            approach(a, first, -1);
            tap(a, fox, ItemStack.EMPTY);
            BoundaryGates.tick(server);
            approach(a, first, 1);
            approach(friend, first, 1);
            approach(b, second, 1);
            BoundaryGates.tick(server);
            h.assertTrue(a.level() == land && b.level() == land && friend.level() == land, "shared and rotated gates");
            h.assertTrue(a.position().distanceToSqr(shrine.center().getCenter()) < 16, "lands in courtyard");
            h.assertTrue(land.getBlockState(shrine.shrineStatue()).is(RDJapaneseShrineBlocks.BOUNDARY_STATUE.asBlock()),
                    "return statue present");
            var data = home.getDataStorage().computeIfAbsent(ShrineTravel.TYPE);
            var saved = ShrineTravel.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
            var restored = ShrineTravel.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
            var legacy = saved.deepCopy().getAsJsonObject();
            legacy.remove("visited");
            legacy.remove("crossed");
            h.assertTrue(ShrineTravel.CODEC.parse(JsonOps.INSTANCE, legacy).getOrThrow().crossedTorii(a),
                    "old pending gate returns prove previous crossing");
            h.assertTrue(restored.hasVisited(friend, Level.OVERWORLD) && !restored.hasVisited(friend, Level.END),
                    "dimension event tracked actual journey only");
            h.assertTrue(restored.leave(friend, home) && near(friend, first), "follower has independent saved return");
            approach(a, shrine, 1);
            approach(b, shrine, 1);
            tap(a, shrine.shrineStatue(), ItemStack.EMPTY);
            BoundaryGates.tick(server);
            approach(a, shrine, -1);
            approach(b, shrine, -1);
            BoundaryGates.tick(server);
            h.assertTrue(a.level() == home && b.level() == home && near(a, first) && near(b, second),
                    "one return opening resolves two different origins");
            approach(a, first, -1);
            tap(a, fox, ItemStack.EMPTY);
            BoundaryGates.tick(server);
            approach(a, first, 1);
            BoundaryGates.tick(server);
            h.assertTrue(a.level() == land, "reopen without offering");
            home.setBlock(fox, Blocks.AIR.defaultBlockState(), 3);
            land.setBlock(shrine.shrineStatue(), Blocks.AIR.defaultBlockState(), 3);
            var safe = second.center().south(22);
            platform(home, safe);
            a.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(Level.OVERWORLD, safe, 0, 0), true), false);
            approach(a, shrine, 1);
            tap(a, shrine.across(-3).above(), ItemStack.EMPTY);
            BoundaryGates.tick(server);
            approach(a, shrine, -1);
            BoundaryGates.tick(server);
            h.assertTrue(a.level() == home && a.blockPosition().equals(safe), "missing statues use pillar and personal spawn");
            var blocked = safe.east(40);
            home.setRespawnData(LevelData.RespawnData.of(Level.OVERWORLD, blocked, 0, 0));
            b.setRespawnPosition(null, false);
            approach(b, second, -1);
            tap(b, other, ItemStack.EMPTY);
            BoundaryGates.tick(server);
            approach(b, second, 1);
            BoundaryGates.tick(server);
            h.assertTrue(b.level() == land, "another trip");
            h.assertTrue(land.isEmptyBlock(shrine.shrineStatue()), "a mined statue is not duplicated");
            home.setBlock(other, Blocks.AIR.defaultBlockState(), 3);
            for (var p : BlockPos.betweenClosed(blocked.offset(-9, -3, -9), blocked.offset(9, 5, 9)))
                home.setBlock(p, Blocks.STONE.defaultBlockState(), 3);
            h.assertTrue(!data.leave(b, home) && b.level() == land, "no safe spawn leaves player in place");
            home.setRespawnData(LevelData.RespawnData.of(Level.OVERWORLD, safe, 0, 0));
            h.assertTrue(data.leave(b, home) && b.blockPosition().equals(safe), "public spawn fallback");
            h.assertTrue(data.crossedTorii(a) && data.hasVisited(a, land.dimension()), "unlock survives return");
            var visitor = h.makeMockServerPlayerInLevel();
            try {
                visitor.setGameMode(GameType.SURVIVAL);
                visitor.noPhysics = false;
                var pos = first.center();
                visitor.setPos(Vec3.atBottomCenterOf(pos));
                h.assertTrue(!data.hasVisited(visitor, land.dimension()) && data.hasVisited(visitor, home.dimension()),
                        "new player can still travel locally");
                var ball = new GapPortalEntity(home, land.dimension(), shrine.center(), "test");
                ball.setPos(visitor.position());
                for (int i = 0; i < 12; i++) ball.tick();
                h.assertTrue(visitor.level() == home, "another player's gap ball cannot unlock a dimension");
                data.visit(visitor, land.dimension());
                h.assertTrue(!data.crossedTorii(visitor), "a visit alone does not unlock ofuda");
                a.setPos(visitor.position());
                a.setPortalCooldown(0);
                useOfuda(a, pos, paper);
                h.assertTrue(paper.isEmpty(), "unlocked ofuda consumed once");
                var portals = home.getEntitiesOfClass(GapPortalEntity.class, a.getBoundingBox().inflate(2));
                h.assertTrue(portals.size() == 1, "one near rift");
                for (int i = 0; i < 12; i++) portals.getFirst().tick();
                h.assertTrue(a.level() == land && a.blockPosition().distSqr(shrine.center()) < 64,
                        "ofuda reaches Hakurei Shrine");
                h.assertTrue(visitor.level() == home, "visitor cannot follow through shared ofuda");
                ball.tick();
                h.assertTrue(visitor.level() == land, "existing ball works after personal visit");
            } finally {
                server.getPlayerList().remove(visitor);
            }
            h.succeed();
        } finally {
            home.setRespawnData(oldSpawn);
            land.setBlock(shrine.shrineStatue(), previousStatue, 3);
            for (var player : new ServerPlayer[]{a, b, friend}) server.getPlayerList().remove(player);
        }
    }

    private static void useOfuda(ServerPlayer player, BlockPos pos, ItemStack paper) {
        player.setItemInHand(InteractionHand.MAIN_HAND, paper);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
        paper.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    private static boolean near(ServerPlayer player, Torii gate) {
        return player.blockPosition().distSqr(gate.center()) <= 16;
    }

    private static void approach(ServerPlayer player, Torii gate, int side) {
        Vec3 pos = Vec3.atBottomCenterOf(gate.center().relative(gate.normal(), side));
        player.setPos(pos.x, pos.y, pos.z);
    }

    private static void tap(ServerPlayer player, BlockPos pos, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BoundaryGates.interact(player, InteractionHand.MAIN_HAND, pos, Direction.UP);
    }

    private static void platform(ServerLevel level, BlockPos center) {
        for (var pos : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, 6, 4))) {
            level.setBlock(pos, (pos.getY() < center.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 3);
        }
    }

    private static Torii placeTorii(GameTestHelper h, BlockPos center, Rotation rotation, boolean outerShrine) {
        ServerLevel level = h.getLevel();
        platform(level, center);
        var id = Identifier.parse(outerShrine ? "reverie_dreams:outer_shrine" : "reverie_dreams:abandoned_torii");
        var template = level.getStructureManager().get(id).orElseThrow();
        var pivot = outerShrine ? new BlockPos(23, 1, 9) : new BlockPos(1, 1, 4);
        var origin = center.subtract(pivot);
        var settings = new StructurePlaceSettings().setRotationPivot(pivot).setRotation(rotation).setIgnoreEntities(true);
        h.assertTrue(template.placeInWorld(level, origin, origin, settings, level.getRandom(), 2),
                "placed " + id + " " + rotation);
        var gate = new Torii(center, rotation.rotate(outerShrine ? Direction.EAST : Direction.WEST), false);
        var pos = gate.across(-3);
        var statue = level.getBlockState(pos);
        h.assertTrue(statue.is(RDJapaneseShrineBlocks.BOUNDARY_STATUE.asBlock())
                && !statue.getValue(BoundaryStatueBlock.LIT)
                && statue.getValue(BoundaryStatueBlock.FACING) == gate.normal()
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP),
                "one unlit statue beside the post, grounded and facing out " + rotation);
        int count = 0;
        for (var block : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, 8, 4))) {
            if (level.getBlockState(block).is(RDJapaneseShrineBlocks.BOUNDARY_STATUE.asBlock())) count++;
        }
        var found = Torii.near(level, pos);
        h.assertTrue(count == 1 && found != null && found.center().equals(center), "unique usable gate " + rotation);
        return gate;
    }
}

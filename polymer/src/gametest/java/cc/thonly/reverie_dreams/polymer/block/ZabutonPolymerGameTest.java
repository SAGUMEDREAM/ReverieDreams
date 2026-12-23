package cc.thonly.reverie_dreams.polymer.block;

import cc.thonly.reverie_dreams.block.base.SeatBlock;
import cc.thonly.reverie_dreams.block.decor.ZabutonBlock;
import cc.thonly.reverie_dreams.entity.CushionSeatEntity;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.core.impl.interfaces.EntityAttachedPacket;
import eu.pb4.polymer.virtualentity.api.attachment.BlockBoundAttachment;
import eu.pb4.polymer.virtualentity.api.elements.InteractionElement;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Runs with the base Fabric mod and Polymer patch loaded together, not with native-only mocks. */
public final class ZabutonPolymerGameTest {
    @GameTest public void pistonMoveUsesCurrentAttachmentPosition(GameTestHelper helper) {
        var world = helper.getLevel();
        var block = (ZabutonBlock) BuiltInRegistries.BLOCK.getValue(
                Identifier.fromNamespaceAndPath("reverie_dreams", "blue_zabuton"));
        var source = helper.absolutePos(new BlockPos(3, 3, 3));
        var destination = source.east();
        var slab = Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        world.setBlock(source.below(), slab, Block.UPDATE_ALL);
        world.setBlock(destination.below(), slab, Block.UPDATE_ALL);
        world.setBlock(source, block.defaultBlockState().setValue(ZabutonBlock.SUPPORT, ZabutonBlock.Support.HALF), Block.UPDATE_ALL);
        world.setBlock(source.west(), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
        world.setBlock(source.west(2), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(world.getBlockState(destination).is(block), "piston moved cushion onto destination slab");
            var player = helper.makeMockServerPlayerInLevel();
            try {
                player.setGameMode(GameType.SURVIVAL);
                player.setPos(destination.getX() + .5, destination.getY() + .8, destination.getZ() + .5);
                player.setXRot(90); player.setYRot(0);
                var attachment = BlockBoundAttachment.get(world, destination);
                helper.assertTrue(attachment != null, "moved cushion has an attached model");
                var area = attachment.holder().getElements().stream().filter(InteractionElement.class::isInstance)
                        .map(InteractionElement.class::cast).findFirst().orElseThrow();
                area.getInteractionHandler(player).interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO, false);
                helper.assertTrue(player.getVehicle() instanceof CushionSeatEntity seat && seat.seatBlockPos().equals(destination),
                        "moved cushion seats at new host, not constructor position");
                var seat = player.getVehicle();
                player.stopRiding();
                seat.discard();
                helper.succeed();
            } finally {
                player.stopRiding();
                world.getServer().getPlayerList().remove(player);
            }
        });
    }

    @GameTest public void loweredInteractionCollisionAndSeating(GameTestHelper helper) {
        var world = helper.getLevel();
        var block = (ZabutonBlock) BuiltInRegistries.BLOCK.getValue(
                Identifier.fromNamespaceAndPath("reverie_dreams", "blue_zabuton"));
        var player = helper.makeMockServerPlayerInLevel();
        var host = helper.absolutePos(new BlockPos(3, 3, 3));
        try {
            for (var support : ZabutonBlock.Support.values()) {
                world.setBlock(host, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                world.setBlock(host.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                world.setBlock(host.below(2), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                var base = switch (support) {
                    case FLOOR -> Blocks.STONE.defaultBlockState();
                    case HALF -> Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
                    case BED -> Blocks.RED_BED.defaultBlockState();
                    case BELOW -> Blocks.WHITE_WALL_BANNER.defaultBlockState();
                };
                world.setBlock(host.below().south(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                if (support == ZabutonBlock.Support.BED)
                    world.setBlock(host.below().north(), base.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
                world.setBlock(host.below(), base, Block.UPDATE_CLIENTS);
                var state = block.defaultBlockState().setValue(ZabutonBlock.SUPPORT, support);
                world.setBlock(host, state, Block.UPDATE_ALL);
                helper.assertTrue(state.canSurvive(world, host), "valid support " + support);
                player.setGameMode(GameType.SURVIVAL);
                player.setPos(host.getX() + .5, host.getY() + .8, host.getZ() + .5);
                player.setXRot(90); player.setYRot(0);
                var attachment = BlockBoundAttachment.get(world, host);
                helper.assertTrue(attachment != null, "factory holder exists " + support);
                var interactions = attachment.holder().getElements().stream().filter(InteractionElement.class::isInstance)
                        .map(InteractionElement.class::cast).toList();
                if (support == ZabutonBlock.Support.FLOOR) {
                    helper.assertTrue(interactions.isEmpty(), "floor keeps native block selection");
                    helper.assertTrue(!state.getCollisionShape(world, host, CollisionContext.of(player)).isEmpty(), "floor carpet collision");
                    helper.assertTrue(SeatBlock.sit(state, world, host, player), "floor seats normally");
                } else {
                    helper.assertTrue(state.getCollisionShape(world, host, CollisionContext.of(player)).isEmpty(), "Polymer player host collision is air");
                    helper.assertTrue(interactions.size() == 1, "exactly one lowered interaction");
                    var area = interactions.getFirst();
                    helper.assertTrue(Math.abs(area.getCurrentPos().y - (host.getY() + support.offsetY())) < 1e-8, "interaction has true surface height");
                    area.getInteractionHandler(player).interact(player, InteractionHand.MAIN_HAND, new Vec3(10000, 10000, 10000), false);
                    helper.assertTrue(player.getVehicle() instanceof CushionSeatEntity, "validated ray seats " + support);
                    area.getInteractionHandler(player).interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO, false);
                    helper.assertTrue(player.isPassenger(), "duplicate packet does not eject");
                    helper.assertTrue(attachment.holder().getElements().stream().filter(InteractionElement.class::isInstance).count() == 1,
                            "occupied update does not duplicate interaction");
                }
                var seat = (CushionSeatEntity) player.getVehicle();
                helper.assertTrue(seat.seatBlockPos().equals(host), "seat retains actual host");
                helper.assertTrue(Math.abs(seat.getY() - (host.getY() + block.seatHeight(state))) < 1e-8, "seat height matches visual");
                helper.assertTrue(seat.getPassengerRidingPosition(player).equals(seat.position()), "no chair lift");
                var proxy = PolymerEntity.get(seat);
                helper.assertTrue(proxy != null && proxy.getPolymerEntityType(null) == EntityType.BLOCK_DISPLAY, "standard vanilla seat proxy");
                var spawn = EntityAttachedPacket.set(new ClientboundAddEntityPacket(seat.getId(), seat.getUUID(),
                        seat.getX(), seat.getY(), seat.getZ(), 0, 0, seat.getType(), 0, Vec3.ZERO, 0), seat);
                var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
                try {
                    PacketContext.runWithContext(player.connection, () -> ClientboundAddEntityPacket.STREAM_CODEC.encode(buffer, spawn));
                    var decoded = ClientboundAddEntityPacket.STREAM_CODEC.decode(buffer);
                    helper.assertTrue(decoded.getType() == EntityType.BLOCK_DISPLAY, "encoded spawn uses vanilla type");
                    helper.assertTrue(decoded.getId() == seat.getId() && Math.abs(decoded.getY() - seat.getY()) < 1e-8,
                            "encoded spawn preserves id and lowered height");
                } finally { buffer.release(); }
                var passengerBuffer = new FriendlyByteBuf(Unpooled.buffer());
                try {
                    ClientboundSetPassengersPacket.STREAM_CODEC.encode(passengerBuffer, new ClientboundSetPassengersPacket(seat));
                    var decoded = ClientboundSetPassengersPacket.STREAM_CODEC.decode(passengerBuffer);
                    helper.assertTrue(decoded.getVehicle() == seat.getId() && decoded.getPassengers().length == 1
                            && decoded.getPassengers()[0] == player.getId(), "passenger packet refers to same seat id");
                } finally { passengerBuffer.release(); }
                player.stopRiding();
                seat.discard();
                helper.assertFalse(world.getBlockState(host).getValue(SeatBlock.OCCUPIED), "dismount clears host");
                if (support != ZabutonBlock.Support.FLOOR) {
                    var area = interactions.getFirst();
                    player.setPos(host.getX() + 20, host.getY() + .8, host.getZ() + .5);
                    area.getInteractionHandler(player).attack(player);
                    helper.assertTrue(world.getBlockState(host).is(block), "out-of-range attack rejected");
                    player.setPos(host.getX() + .5, host.getY() + .8, host.getZ() + .5);
                    world.setBlock(host.above(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                    area.getInteractionHandler(player).attack(player);
                    helper.assertTrue(world.getBlockState(host).is(block), "occluded attack rejected");
                    world.setBlock(host.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    player.setGameMode(GameType.ADVENTURE);
                    area.getInteractionHandler(player).attack(player);
                    helper.assertTrue(world.getBlockState(host).is(block), "adventure attack rejected");
                    player.setGameMode(GameType.SURVIVAL);
                    area.getInteractionHandler(player).attack(player);
                    helper.assertTrue(world.getBlockState(host).isAir(), "attack removes only cushion");
                    helper.assertTrue(world.getBlockState(host.below()).is(base.getBlock()), "support remains intact");
                    area.getInteractionHandler(player).interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO, false);
                    helper.assertFalse(player.isPassenger(), "stale interaction rejected");
                }
            }
            helper.succeed();
        } finally {
            player.stopRiding();
            world.getServer().getPlayerList().remove(player);
        }
    }
}

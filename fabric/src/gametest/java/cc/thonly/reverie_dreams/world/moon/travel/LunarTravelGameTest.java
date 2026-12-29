package cc.thonly.reverie_dreams.world.moon.travel;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarkKeys;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.api.entity.BedBlockEntityDreamPillow;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

public class LunarTravelGameTest {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    @GameTest(maxTicks = 600)
    public void lunarTravel(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var moon = server.getLevel(RDBuiltinLevels.THE_MOON);
        var dream = server.getLevel(RDBuiltinLevels.DREAM_WORLD);
        var land = GensokyoWorlds.getLevel(server);
        var site = LunarRoutes.coast(moon);
        var p = h.makeMockServerPlayerInLevel();
        boolean returning = false;
        try {
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().instabuild = false;
            p.noPhysics = false;
            h.assertTrue(site != null && dream != null && land != null, "three worlds loaded");
            h.assertTrue(LunarRoutes.surface(p, land, LunarRoutes.LAKE), "Misty Lake");
            h.assertTrue(LunarRoutes.surface(p, moon, LunarRoutes.tide(site)), "lunar sea " + LunarRoutes.tide(site));
            h.assertTrue(LunarRoutes.surface(p, land, LunarRoutes.LAKE), "lake return");
            var lab = GensokyoLandmarkKeys.HOUSE_OF_ETERNITY.identifier();
            var erin = ReverieDreams.id("erin");
            var reisen = ReverieDreams.id("reisen");
            p.setItemInHand(HAND, new ItemStack(Items.PAPER));
            h.assertTrue(!LaunchResearch.interact(p, reisen, lab) && LaunchResearch.interact(p, erin, lab), "paper");
            p.setItemInHand(HAND, new ItemStack(RDItems.LUNAR_SIGNAL_COIL.asItem()));
            h.assertTrue(LaunchResearch.interact(p, reisen, lab), "coil");
            p.setItemInHand(HAND, new ItemStack(RDItems.LUNAR_POWER_CELL.asItem()));
            h.assertTrue(LaunchResearch.interact(p, erin, lab) && p.getInventory().contains(new ItemStack(RDItems.LANDER_PLANS.asItem())), "plans");
            var pad = LunarRoutes.LAKE.above(18).east(16);
            BlockPos.betweenClosed(pad.offset(-5,-1,-5),pad.offset(5,-1,5))
                    .forEach(pos -> land.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
            var bed = pad.west(4);
            land.setBlock(bed.south(), Blocks.RED_BED.defaultBlockState().setValue(BedBlock.PART, BedPart.FOOT), 2);
            land.setBlock(bed, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD), 2);
            ((BedBlockEntityDreamPillow) land.getBlockEntity(bed)).reverie_dreams$setHasDreamPillow(true);
            LunarRoutes.move(p, land, Vec3.atBottomCenterOf(bed.above()), 0);
            p.startSleeping(bed);
            p.stopSleeping();
            h.assertTrue(p.level() == dream, "Gensokyo dream entry");
            var hall = DreamCorridor.locate(dream);
            h.assertTrue(hall != null, "sanctuary");
            for (int x = -6; x <= -4; x++) {
                walk(h, p, dream, hall.at(x, 9, -9), hall.at(x, 9, -21));
                walk(h, p, dream, hall.at(x, 9, -21), hall.at(x, 9, -9));
            }
            for (int i = 0; i < 3; i++) {
                var pos = hall.seal(i);
                LunarRoutes.move(p, dream, Vec3.atBottomCenterOf(pos.above()), 0);
                h.assertTrue(LunarRoutes.touchSeal(p, HAND, pos, Direction.UP).consumesAction(), "seal " + i + " at " + pos);
            }
            h.assertTrue(p.entityTags().contains("reverie_dreams.lunar_seal.3"), "three seals");
            h.assertTrue(dream.getBlockState(hall.gate().below()).is(Blocks.SMOOTH_QUARTZ), "bridge deck");
            LunarRoutes.move(p, dream, Vec3.atBottomCenterOf(hall.gate()), 0);
            p.setPortalCooldown(0);
            p.setShiftKeyDown(true);
            for (int tick = 0; tick < 20; tick += 5) LunarRoutes.visit(p, moon, site, tick);
            h.assertTrue(p.level() == dream, "hold for one second");
            LunarRoutes.visit(p, moon, site, 20);
            h.assertTrue(p.level() == moon, "moon road");
            p.setPortalCooldown(0);
            p.setShiftKeyDown(true);
            for (int tick = 25; tick <= 45; tick += 5) LunarRoutes.visit(p, moon, site, tick);
            p.setShiftKeyDown(false);
            h.assertTrue(p.level() == dream, "return bridge");
            p.setItemInHand(HAND, new ItemStack(Items.DIAMOND));
            p.giveExperienceLevels(7);
            int xp = p.experienceLevel;
            p.hasChangedDimension();
            p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
            p.getAbilities().invulnerable = false;
            p.invulnerableTime = 0;
            h.assertTrue(p.hurtServer(dream, dream.damageSources().generic(), 200), "lethal hit accepted");
            h.assertTrue(p.level() == land && p.blockPosition().distSqr(bed) < 30 && p.getHealth() == 6
                    && p.experienceLevel == xp && p.getMainHandItem().is(Items.DIAMOND), "wake without loss " + p.level() + " " + p.position() + " hp=" + p.getHealth() + " xp=" + p.experienceLevel);
            var craft = LunarLander.parked(land, pad);
            h.assertTrue(craft != null && land.addFreshEntity(craft), "launch pad");
            fly(p, craft);
            h.assertTrue(p.level() == moon, "rocket outbound");
            p.hasChangedDimension();
            p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
            // The first visit creates chunks synchronously. Entity tracking starts on subsequent ticks.
            moon.getChunkSource().addTicketWithRadius(net.minecraft.server.level.TicketType.PORTAL, p.chunkPosition(), 3);
            h.runAfterDelay(65, () -> {
                try {
                    var parked = moon.getEntitiesOfClass(LunarLander.class, p.getBoundingBox().inflate(8));
                    h.assertTrue(parked.size() == 1, "parked on moon " + p.position());
                    // Mock players may not tick with the server player list.
                    for (int tick = 0; tick < 60; tick++) p.baseTick();
                    fly(p, parked.getFirst());
                    h.assertTrue(p.level() == land && p.blockPosition().distSqr(pad) < 64,
                            "rocket return " + p.level() + " " + p.position() + " expected " + pad);
                    h.succeed();
                } finally {
                    server.getPlayerList().remove(p);
                }
            });
            returning = true;
        } finally {
            if (!returning) server.getPlayerList().remove(p);
        }
    }

    private static void walk(GameTestHelper h, ServerPlayer player, net.minecraft.server.level.ServerLevel level,
                             BlockPos from, BlockPos to) {
        var start = Vec3.atBottomCenterOf(from);
        var end = Vec3.atBottomCenterOf(to);
        level.getChunkAt(from);
        level.getChunkAt(to);
        h.assertTrue(!level.isEmptyBlock(from.below()) && !level.isEmptyBlock(to.below()), "bridge supports " + from + " to " + to);
        LunarRoutes.move(player, level, start, 0);
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        player.noPhysics = false;
        player.setOnGround(true);
        var step = end.subtract(start).normalize().scale(1.0 / 16).add(0, -.15, 0);
        for (int i = 0; i < 192; i++) {
            player.move(net.minecraft.world.entity.MoverType.SELF, step);
            h.assertTrue(Math.abs(player.getY() - start.y) < .001, "bridge floor at " + player.position());
        }
        h.assertTrue(player.position().distanceToSqr(end) < .001, "bridge blocked at " + player.position());
        System.out.println("Lunar corridor walked " + start + " -> " + player.position());
    }

    @GameTest(maxTicks = 400)
    public void reflectedMoon(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var moon = server.getLevel(RDBuiltinLevels.THE_MOON);
        var site = LunarRoutes.coast(moon);
        var land = GensokyoWorlds.getLevel(server);
        var clock = h.getLevel().dimensionType().defaultClock().orElseThrow();
        long before = h.getLevel().getOverworldClockTime();
        server.clockManager().setTotalTicks(clock, 18000);
        h.startSequence().thenIdle(10).thenExecute(() -> {
            var p = h.makeMockServerPlayerInLevel();
            try {
                p.setGameMode(GameType.SURVIVAL);
                h.assertTrue(LunarRoutes.fullMoon(land), "full moon over open lake");
                dive(p, land, LunarRoutes.LAKE);
                for (int i = 0; i < 60; i += 5) LunarRoutes.visit(p, moon, site, i);
                h.assertTrue(p.level() == land, "do not depart early");
                LunarRoutes.visit(p, moon, site, 60);
                h.assertTrue(p.level() == moon, "full moon crossing " + p.position() + " underwater=" + p.isUnderWater() + " feet=" + land.getBlockState(p.blockPosition()) + " head=" + land.getBlockState(p.blockPosition().above()));
                server.clockManager().setTotalTicks(clock, 30000);
                dive(p, moon, LunarRoutes.tide(site));
                for (int i = 65; i <= 125; i += 5) LunarRoutes.visit(p, moon, site, i);
                h.assertTrue(p.level() == land, "daylight return");
            } finally {
                server.clockManager().setTotalTicks(clock, before);
                server.getPlayerList().remove(p);
            }
        }).thenSucceed();
    }

    private static void dive(ServerPlayer p, net.minecraft.server.level.ServerLevel level, BlockPos center) {
        for (int x : new int[]{-2,2}) for (int z : new int[]{-2,2}) level.getChunkAt(center.offset(x,0,z));
        LunarRoutes.move(p, level, Vec3.atBottomCenterOf(center.below(2)), 0);
        p.hasChangedDimension();
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        p.baseTick();
        p.baseTick();
        p.setPortalCooldown(0);
    }

    private static void fly(ServerPlayer pilot, LunarLander rocket) {
        pilot.setItemInHand(HAND, new ItemStack(Items.GUNPOWDER));
        rocket.interact(pilot, HAND, Vec3.ZERO);
        rocket.interact(pilot, HAND, Vec3.ZERO);
        if (pilot.getVehicle() != rocket) throw new AssertionError("unable to board " + pilot.level());
        pilot.setLastClientInput(new Input(false,false,false,false,true,false,false));
        double start = rocket.getY();
        rocket.tick();
        if (rocket.getY() <= start) throw new AssertionError("no lift " + rocket.position()
                + " input " + pilot.getLastClientInput() + " pad " + rocket.level().getBlockState(rocket.blockPosition().below()));
        for (int t = 1; t < 56 && !rocket.isRemoved(); t++) rocket.tick();
    }
}

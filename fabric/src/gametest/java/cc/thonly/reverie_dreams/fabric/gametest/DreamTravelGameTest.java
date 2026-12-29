package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.api.entity.BedBlockEntityDreamPillow;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamArchipelagoLayout;
import cc.thonly.reverie_dreams.world.dream.DreamSleepAnchor;
import cc.thonly.reverie_dreams.world.dream.DreamStationAccess;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashMap;
import net.minecraft.world.level.block.state.BlockState;

public final class DreamTravelGameTest {
    @GameTest(maxTicks = 400)
    public void bedsPersistenceAndBlockedTravel(GameTestHelper h) {
        ServerLevel overworld = h.getLevel();
        h.assertTrue(overworld.dimension().equals(Level.OVERWORLD), "test runs in the overworld");
        ServerLevel dream = overworld.getServer().getLevel(RDBuiltinLevels.DREAM_WORLD);
        h.assertTrue(dream != null, "native dream dimension is registered");
        var oldSpawn = overworld.getRespawnData();
        var a = h.makeMockServerPlayerInLevel();
        var b = h.makeMockServerPlayerInLevel();
        var restored = h.makeMockServerPlayerInLevel();
        try {
            BlockPos first = h.absolutePos(new BlockPos(1, 3, 1));
            BlockPos second = first.offset(20, 0, 0);
            BlockPos dreamBed = new BlockPos(48, 140, 48);
            bed(overworld, first, false);
            bed(overworld, second, true);
            bed(dream, dreamBed, false);
            a.setGameMode(GameType.SURVIVAL);
            fitPillow(h, a, overworld, first, true);
            sleepAndWake(a, overworld, first);
            sleepAndWake(b, overworld, second);
            h.assertTrue(a.level() == dream && b.level() == dream, "pillow beds enter the actual dream dimension");
            fitPillow(h, a, dream, dreamBed, false);
            var aa = (DreamSleepAnchor) a;
            var ba = (DreamSleepAnchor) b;
            h.assertTrue(aa.reverie_dreams$getDreamEntryBed().equals(GlobalPos.of(Level.OVERWORLD, first)), "first entry bed recorded");
            h.assertTrue(ba.reverie_dreams$getDreamEntryBed().equals(GlobalPos.of(Level.OVERWORLD, second)), "second player's entry bed is independent");

            a.startSleeping(dreamBed);
            h.assertTrue(aa.reverie_dreams$getDreamSleepAnchor().equals(dreamBed), "dream bed still records the spool anchor");
            var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, overworld.registryAccess());
            a.saveWithoutId(output);
            var saved = output.buildResult();
            aa.reverie_dreams$setDreamEntryBed(null);
            aa.reverie_dreams$setDreamSleepAnchor(null);
            a.load(TagValueInput.create(ProblemReporter.DISCARDING, overworld.registryAccess(), saved));
            h.assertTrue(a.level() == dream && !a.isSleeping(), "loading a saved sleeper wakes locally without changing dimension");
            h.assertTrue(aa.reverie_dreams$getDreamEntryBed().pos().equals(first)
                    && aa.reverie_dreams$getDreamSleepAnchor().equals(dreamBed), "both distinct anchors survive real player save/load");
            restored.restoreFrom(a, false);
            h.assertTrue(((DreamSleepAnchor) restored).reverie_dreams$getDreamEntryBed().equals(aa.reverie_dreams$getDreamEntryBed())
                    && ((DreamSleepAnchor) restored).reverie_dreams$getDreamSleepAnchor().equals(dreamBed), "respawn copy preserves both anchors");

            a.fallDistance = 100;
            a.setDeltaMovement(0, -3, 0);
            sleepAndWake(a, dream, dreamBed);
            h.assertTrue(a.level() == overworld && a.position().distanceTo(Vec3.atCenterOf(first)) < 5, "waking returns to actual entry bed");
            h.assertTrue(a.fallDistance == 0 && a.getDeltaMovement().lengthSqr() == 0, "return clears carried fall damage and motion");
            h.assertTrue(aa.reverie_dreams$getDreamSleepAnchor().equals(dreamBed), "return does not overwrite spool anchor with a real-world bed");
            sleepAndWake(b, dream, dreamBed);
            h.assertTrue(b.level() == overworld && b.position().distanceTo(Vec3.atCenterOf(second)) < 5, "second player returns to their own bed");

            a.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(Level.OVERWORLD, second, 0, 0), false), false);
            overworld.setBlock(first, Blocks.AIR.defaultBlockState(), 3);
            overworld.setBlock(first.south(), Blocks.AIR.defaultBlockState(), 3);
            travelTo(a, dream, dreamBed.above());
            sleepAndWake(a, dream, dreamBed);
            h.assertTrue(a.level() == overworld && a.position().distanceTo(Vec3.atCenterOf(second)) < 5, "destroyed entry bed falls back to personal overworld spawn");

            bed(overworld, first, true);
            solid(overworld, first.offset(-4, -3, -4), first.offset(4, 5, 4));
            placeBed(overworld, first, true);
            travelTo(a, dream, dreamBed.above());
            sleepAndWake(a, dream, dreamBed);
            h.assertTrue(a.level() == overworld && a.position().distanceTo(Vec3.atCenterOf(second)) < 5, "sealed entry bed also falls back safely");

            BlockPos fallback = second.offset(20, 0, 0);
            platform(overworld, fallback);
            overworld.setRespawnData(LevelData.RespawnData.of(Level.OVERWORLD, fallback, 0, 0));
            a.setRespawnPosition(null, false);
            travelTo(a, dream, dreamBed.above());
            sleepAndWake(a, dream, dreamBed);
            h.assertTrue(a.level() == overworld && a.position().distanceTo(Vec3.atCenterOf(fallback)) < 10, "missing or blocked personal bed falls back to checked global spawn");

            solid(overworld, fallback.offset(-9, -3, -9), fallback.offset(9, 5, 9));
            travelTo(a, dream, dreamBed.above());
            sleepAndWake(a, dream, dreamBed);
            h.assertTrue(a.level() == dream, "when all return landings are obstructed, stay in the dream");

            var legacy = saved.copy();
            legacy.remove("ReverieDreamEntryBed");
            a.load(TagValueInput.create(ProblemReporter.DISCARDING, overworld.registryAccess(), legacy));
            h.assertTrue(aa.reverie_dreams$getDreamEntryBed() == null
                    && aa.reverie_dreams$getDreamSleepAnchor().equals(dreamBed), "old saves without entry bed still load the existing spool anchor");

            BlockPos dry = second.offset(0, 0, 20);
            platform(overworld, dry);
            h.assertTrue(DreamTravel.findSafeLanding(a, overworld, dry, 0).isPresent(), "supported empty landing is accepted");
            for (int y = -2; y <= 4; y++) overworld.setBlock(dry.above(y), Blocks.WATER.defaultBlockState(), 3);
            h.assertTrue(DreamTravel.findSafeLanding(a, overworld, dry, 0).isEmpty(), "water column is not a dry return landing");

            BlockPos arrival = DreamArchipelagoLayout.stationLanding(0, 0);
            var originals = new HashMap<BlockPos, BlockState>();
            for (var pos : BlockPos.betweenClosed(arrival.offset(-2, -1, -2), arrival.offset(2, 0, 2))) {
                originals.put(pos.immutable(), dream.getBlockState(pos));
            }
            try {
                dream.setBlock(arrival.below(), Blocks.AIR.defaultBlockState(), 3);
                var nearby = DreamStationAccess.findArrival(dream).orElseThrow();
                h.assertTrue(!nearby.equals(arrival) && nearby.distSqr(arrival) <= 8
                                && DreamStationAccess.isUsableLanding(dream, nearby),
                        "a missing lodestone allows a nearby checked landing without replacing it");
                h.assertTrue(dream.getBlockState(arrival.below()).isAir(), "player edits remain intact");
                dream.setBlock(arrival.below(), originals.get(arrival.below()), 3);
                dream.setBlock(arrival, Blocks.STONE.defaultBlockState(), 3);
                travelTo(b, overworld, second.above());
                sleepAndWake(b, overworld, second);
                h.assertTrue(b.level() == dream && !b.blockPosition().equals(arrival)
                                && DreamStationAccess.isUsableLanding(dream, b.blockPosition()),
                        "a single obstruction permits a safe detour");
                travelTo(b, overworld, second.above());
                solid(dream, arrival.offset(-2, 0, -2), arrival.offset(2, 0, 2));
                var previous = ba.reverie_dreams$getDreamEntryBed();
                sleepAndWake(b, overworld, second);
                h.assertTrue(b.level() == overworld && ba.reverie_dreams$getDreamEntryBed().equals(previous),
                        "blocked station refuses entry without heightmap fallback or overwriting the entry record");
            } finally {
                originals.forEach((pos, state) -> dream.setBlock(pos, state, 3));
            }
            h.succeed();
        } finally {
            overworld.setRespawnData(oldSpawn);
            for (var player : new ServerPlayer[]{a, b, restored}) overworld.getServer().getPlayerList().remove(player);
        }
    }

    private static void fitPillow(GameTestHelper h, ServerPlayer player, ServerLevel level, BlockPos head, boolean allowed) {
        travelTo(player, level, head.above());
        var pillow = RDItems.DREAM_PILLOW.toStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, pillow);
        player.setShiftKeyDown(true);
        try {
            var hit = new BlockHitResult(Vec3.atCenterOf(head.south()), Direction.UP, head.south(), false);
            pillow.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            h.assertTrue(pillow.isEmpty() == allowed && ((BedBlockEntityDreamPillow) level.getBlockEntity(head))
                    .reverie_dreams$hasDreamPillow() == allowed, "pillow installation and consumption agree in " + level.dimension());
        } finally {
            player.setShiftKeyDown(false);
        }
    }

    private static void sleepAndWake(ServerPlayer player, ServerLevel level, BlockPos head) {
        travelTo(player, level, head.above());
        player.startSleeping(head);
        player.stopSleeping();
    }

    private static void travelTo(ServerPlayer player, ServerLevel level, BlockPos pos) {
        player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                EnumSet.noneOf(Relative.class), 0, 0, true);
    }

    private static void bed(ServerLevel level, BlockPos head, boolean pillow) {
        platform(level, head);
        placeBed(level, head, pillow);
    }

    private static void platform(ServerLevel level, BlockPos center) {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            BlockPos floor = center.offset(x, -1, z);
            level.getChunkAt(floor);
            level.setBlock(floor, Blocks.STONE.defaultBlockState(), 3);
            for (int y = 1; y <= 5; y++) level.setBlock(floor.above(y), Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private static void placeBed(ServerLevel level, BlockPos head, boolean pillow) {
        var state = Blocks.PINK_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
        level.setBlock(head.south(), state.setValue(BedBlock.PART, BedPart.FOOT), 3);
        level.setBlock(head, state.setValue(BedBlock.PART, BedPart.HEAD), 3);
        if (pillow) ((BedBlockEntityDreamPillow) level.getBlockEntity(head)).reverie_dreams$setHasDreamPillow(true);
    }

    private static void solid(ServerLevel level, BlockPos min, BlockPos max) {
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
    }
}

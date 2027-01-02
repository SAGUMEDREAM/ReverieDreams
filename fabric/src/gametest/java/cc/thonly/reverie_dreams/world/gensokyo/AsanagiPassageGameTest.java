package cc.thonly.reverie_dreams.world.gensokyo;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class AsanagiPassageGameTest {
    @GameTest(padding = 140, maxTicks = 400)
    public void authoredLandingsSupportSafeRoundTripAndRejectSealedOrWrongWorldUse(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(4, 5, 4)).subtract(AsanagiMeetings.CAVERN_LANDING);
        var frame = new GensokyoMapData.Anchor(AsanagiMeetings.ANCHOR, "template", AsanagiMeetings.TEMPLATE, null,
                origin, "NONE", "NONE", 1, 1);
        var top = AsanagiMeetings.world(frame, AsanagiMeetings.SURFACE_LANDING);
        var bottom = AsanagiMeetings.world(frame, AsanagiMeetings.CAVERN_LANDING);
        for (var point : new BlockPos[]{top, bottom}) {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                int cx = (point.getX() >> 4) + x, cz = (point.getZ() >> 4) + z;
                level.getChunk(cx, cz); level.setChunkForced(cx, cz, true);
            }
        }
        AsanagiTerrainFixture.place(level, "surface", top);
        AsanagiTerrainFixture.place(level, "cavern", bottom);
        h.runAfterDelay(5, () -> {
            var player = h.makeMockServerPlayerInLevel();
            try {
                player.setGameMode(GameType.SURVIVAL);
                player.setPos(Vec3.atBottomCenterOf(top));
                h.assertTrue(AsanagiPassage.travel(player, frame, true), "authored lower landing accepts real player dimensions");
                h.assertTrue(player.position().distanceToSqr(Vec3.atBottomCenterOf(bottom)) < 4
                        && level.noCollision(player) && !level.containsAnyLiquid(player.getBoundingBox()), "safe dry underground arrival");
                h.assertTrue(AsanagiPassage.travel(player, frame, false), "return to authored surface landing");
                h.assertTrue(player.position().distanceToSqr(Vec3.atBottomCenterOf(top)) < 4, "surface return, not a remote/global spawn");
                player.setShiftKeyDown(true);
                h.assertTrue(AsanagiPassage.use(player, InteractionHand.MAIN_HAND, top.below(), Direction.UP) == InteractionResult.PASS,
                        "public interaction refuses the GameTest overworld even with the right gesture");
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = -2; y <= 4; y++)
                    level.setBlock(bottom.offset(x, y, z), Blocks.STONE.defaultBlockState(), 2);
                var before = player.position();
                h.assertFalse(AsanagiPassage.travel(player, frame, true), "sealed arrival does not manufacture a hole");
                h.assertTrue(player.position().equals(before) && level.getBlockState(bottom).is(Blocks.STONE), "failure neither moves player nor edits blocks");
            } finally { level.getServer().getPlayerList().remove(player); }
            h.succeed();
        });
    }
}

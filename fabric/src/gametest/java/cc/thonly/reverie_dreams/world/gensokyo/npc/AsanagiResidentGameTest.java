package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class AsanagiResidentGameTest {
    @GameTest(padding = 96, maxTicks = 400)
    public void fourAuthoredMountainMeetingsAndEarlierThirtyNineSites(GameTestHelper h) {
        new ResidentStationExpansionGameTest().verifyAsanagiAndExistingScenes(h);
    }
}

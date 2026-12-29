package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import java.io.IOException;

/** Only the separate restart test mod registers these cases. Both JVMs use the same fresh world. */
public final class ResidentRestartGameTest {
    private static RestartPhase phase() {
        return RestartPhase.valueOf(System.getProperty("rd.restart.phase", ""));
    }

    @GameTest
    public void sharedReward(GameTestHelper test) {
        new ResidentPrototypeGameTest().sharedRewardSurvivesServerProcessRestart(test, phase());
    }

    @GameTest(maxTicks = 200)
    public void settlement(GameTestHelper test) {
        new ResidentPrototypeGameTest().settlementSurvivesServerProcessRestart(test, phase());
    }

    @GameTest(padding = 12, maxTicks = 850)
    public void challenge(GameTestHelper test) throws IOException {
        new ChallengeRecoveryGameTest().challengeSurvivesServerProcessRestart(test, phase());
    }
}

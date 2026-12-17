package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapLoader;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.List;

public final class FarmlandRecoveryGameTest {
    @GameTest
    public void bundledFarmCatalogueLoadsForTheCurrentMapAndRemainsStable(GameTestHelper helper) {
        var map = GensokyoMapLoader.get(GensokyoChunkGenerator.DEFAULT_MAP);
        var first = new GensokyoFarmlands(helper.getLevel(), map, List.of()).farmFields();
        helper.assertTrue(!first.isEmpty(), "Current map must expose real farm parcels, not the disabled fallback");
        helper.assertTrue(first.stream().allMatch(field -> field.parcel() > 0 && field.area() > 0
                && field.crop() != null && map.contains(field.center().getX(), field.center().getZ())),
                "Every catalogue entry has a usable crop, positive area and an in-map center");
        var second = new GensokyoFarmlands(helper.getLevel(), map, List.of()).farmFields();
        helper.assertTrue(first.equals(second), "Cached catalogue keeps seed-specific assignments stable");
        helper.succeed();
    }
}

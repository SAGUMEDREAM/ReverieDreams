package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Items;

import java.util.EnumSet;

public final class HeavenFaunaGameTest {
    @GameTest(maxTicks = 400)
    public void speciesAndRefuges(GameTestHelper test) {
        var level = test.getLevel().getServer().getLevel(RDBuiltinLevels.HEAVEN);
        var found = EnumSet.noneOf(HeavenSpecies.class);
        var random = RandomSource.create(425);
        for (int x = -1280; x <= 1280; x += 27) {
            for (int z = -1280; z <= 1280; z += 19) {
                var terrain = HeavenTerrain.sample(level.getSeed(), x, z);
                var kind = HeavenEcology.pick(terrain, random);
                if (kind.hostile()) {
                    test.assertTrue(switch (terrain.region()) {
                        case FLOWER_MEADOW, PEACH_GROVE, MIRROR_LAKE -> false;
                        default -> true;
                    }, "civilian habitat " + kind);
                }
                if (kind == HeavenSpecies.RAIJU) test.assertTrue(terrain.solid()
                        && terrain.region() == HeavenTerrain.Region.THUNDERHEAD, "thunder island required");
                found.add(kind);
            }
        }
        test.assertTrue(found.equals(EnumSet.allOf(HeavenSpecies.class)), "reachable habitats " + found);
        for (var pos : new BlockPos[]{HeavenTravel.ARRIVAL, new BlockPos(-40, 147, 112),
                new BlockPos(57, 142, 138), new BlockPos(-67, 146, 136)}) {
            level.getChunkAt(pos);
            test.assertTrue(!HeavenEcology.danger(level, pos), "sheltered " + pos);
        }
        for (var kind : HeavenSpecies.values()) {
            var type = RDEntityTypes.HEAVEN_FAUNA.get(kind).value();
            var mob = type.create(level, EntitySpawnReason.COMMAND);
            test.assertTrue(mob != null && mob.species == kind && mob.getMaxHealth() == kind.health
                    && type.getCategory() == kind.category(), "registration and attributes " + kind);
            test.assertTrue(!mob.isFood(Items.CARROT.getDefaultInstance())
                    && mob.isFood(RDItems.CELESTIAL_PEACH.toStack()) == (kind == HeavenSpecies.HARE), "diet " + kind);
            if (kind == HeavenSpecies.HARE) {
                var child = mob.getBreedOffspring(level, mob);
                test.assertTrue(child != null && child.getType() == type && child.isPersistenceRequired(), "hare litter");
            }
        }
        test.succeed();
    }
}

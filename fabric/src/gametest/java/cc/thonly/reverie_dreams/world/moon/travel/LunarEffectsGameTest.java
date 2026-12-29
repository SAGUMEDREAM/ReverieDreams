package cc.thonly.reverie_dreams.world.moon.travel;

import cc.thonly.reverie_dreams.fabric.gametest.EffectConnection;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;

public final class LunarEffectsGameTest {
    @GameTest
    public void oneRingAndPrivateHints(GameTestHelper test) {
        var level = test.getLevel();
        var server = level.getServer();
        var dream = server.getLevel(RDBuiltinLevels.DREAM_WORLD);
        var moon = server.getLevel(RDBuiltinLevels.THE_MOON);
        var site = LunarRoutes.coast(moon);
        var hall = DreamCorridor.locate(dream);
        var first = new EffectConnection();
        var second = new EffectConnection();
        var a = first.join(level, "MoonA");
        var b = second.join(level, "MoonB");
        try {
            for (var player : List.of(a, b)) {
                test.assertTrue(LunarRoutes.move(player, dream, Vec3.atBottomCenterOf(hall.gate()), 0), "arrive at gate");
                player.setPortalCooldown(0);
                player.setShiftKeyDown(true);
            }
            b.addTag("reverie_dreams.lunar_seal.1");
            for (int tick : List.of(0, 10)) {
                first.particles.clear();
                second.particles.clear();
                var rings = new HashSet<GlobalPos>();
                LunarRoutes.visit(a, moon, site, tick, rings);
                LunarRoutes.visit(b, moon, site, tick, rings);
                check(test, first, hall.seal(0));
                check(test, second, hall.seal(1));
            }
            a.addTag("reverie_dreams.lunar_seal.3");
            b.addTag("reverie_dreams.lunar_seal.3");
            b.setPortalCooldown(100);
            for (int tick = 15; tick <= 30; tick += 5) {
                var rings = new HashSet<GlobalPos>();
                LunarRoutes.visit(a, moon, site, tick, rings);
                LunarRoutes.visit(b, moon, site, tick, rings);
                test.assertTrue(b.level() == dream && (tick == 30 ? a.level() == moon : a.level() == dream),
                        "independent dwell and cooldown at tick " + tick);
            }
            test.succeed();
        } finally {
            server.getPlayerList().remove(a);
            server.getPlayerList().remove(b);
        }
    }

    private static void check(GameTestHelper test, EffectConnection connection, BlockPos seal) {
        var rods = connection.particles.stream().filter(p -> p.getParticle() == ParticleTypes.END_ROD).toList();
        test.assertTrue(rods.stream().filter(p -> p.getCount() == 1).count() == 16, "one ring per viewer");
        test.assertTrue(rods.size() == 17 && rods.stream().anyMatch(p -> p.getCount() == 4
                && p.getX() == seal.getX() + .5 && p.getY() == seal.getY() + 1.1
                && p.getZ() == seal.getZ() + .5), "only own seal highlighted");
    }
}

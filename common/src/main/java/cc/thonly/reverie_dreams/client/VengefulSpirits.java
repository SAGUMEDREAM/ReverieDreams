package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;

/** Vengeful spirits left in the former Hell drift up through the old punishment ground. */
public final class VengefulSpirits {
    private static final float CHANCE=.4f;
    private static final int RADIUS=22, BELOW=14, ABOVE=9;

    private VengefulSpirits() {}

    public static void initialize() {
        ClientTickEvent.CLIENT_POST.register(VengefulSpirits::tick);
    }

    private static void tick(Minecraft client) {
        var level=client.level;
        var camera=client.getCameraEntity();
        if (level==null || camera==null || client.isPaused() || !GensokyoWorlds.isGensokyo(level)) return;
        var random=level.getRandom();
        float warmth=GensokyoOldHellTerrain.prisonWarmth(camera.getX(),camera.getY(),camera.getZ(),level.getSeaLevel());
        if (warmth==0 || random.nextFloat()>CHANCE) return;
        double x=camera.getX()+(random.nextDouble()*2-1)*RADIUS;
        double y=camera.getEyeY()-BELOW+random.nextDouble()*(ABOVE+BELOW);
        double z=camera.getZ()+(random.nextDouble()*2-1)*RADIUS;
        if (level.getBlockState(BlockPos.containing(x,y,z)).isAir())
            level.addParticle(ParticleTypes.SOUL,x,y,z,(random.nextDouble()-.5)*.02,.03,(random.nextDouble()-.5)*.02);
    }
}

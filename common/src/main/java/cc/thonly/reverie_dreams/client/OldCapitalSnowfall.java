package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltInDimensionTypes;
import cc.thonly.reverie_dreams.world.gensokyo.gen.OldCapitalSnow;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.LightLayer;

/** Snow drifts down over the Old Capital's streets. Nothing falls beneath roofs, eaves or trees. Unlit flakes would show as black specks. */
public final class OldCapitalSnowfall {
    private static final int FLAKES=28;
    private static final int RADIUS=18, BELOW=4, ABOVE=14, SHELTER=26, LIT=4;

    private OldCapitalSnowfall() {}

    public static void initialize() {
        ClientTickEvent.CLIENT_POST.register(OldCapitalSnowfall::tick);
    }

    private static void tick(Minecraft client) {
        var level=client.level;
        var camera=client.getCameraEntity();
        if (level==null || camera==null || client.isPaused()
                || !level.dimensionTypeRegistration().is(RDBuiltInDimensionTypes.GENSOKYO)
                && !level.dimensionTypeRegistration().is(RDBuiltInDimensionTypes.GENSOKYO_OVERWORLD)) return;
        double height=camera.getY()-OldCapitalSnow.street(level.getSeaLevel());
        double cover=OldCapitalSnow.cover(camera.getX(),camera.getZ());
        if (cover==0 || height<-8 || height>56) return;
        var random=level.getRandom();
        var pos=new BlockPos.MutableBlockPos();
        for (int i=0;i<FLAKES*cover;i++) {
            double x=camera.getX()+(random.nextDouble()*2-1)*RADIUS;
            double y=camera.getEyeY()-BELOW+random.nextDouble()*(ABOVE+BELOW);
            double z=camera.getZ()+(random.nextDouble()*2-1)*RADIUS;
            if (level.getBrightness(LightLayer.BLOCK,pos.set(x,y,z))>=LIT && open(level,pos))
                level.addParticle(ParticleTypes.SNOWFLAKE,x,y,z,-.015,-.05,.01);
        }
    }

    private static boolean open(ClientLevel level,BlockPos.MutableBlockPos pos) {
        for (int i=0;i<SHELTER;i++,pos.move(0,1,0)) if (!level.getBlockState(pos).isAir()) return false;
        return true;
    }
}

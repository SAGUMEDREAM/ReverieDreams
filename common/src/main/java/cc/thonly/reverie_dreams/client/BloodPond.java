package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.FormerHellGrounds;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.material.FogType;

/** The former Blood Pond Hell holds ordinary water. Its colour, underwater fog and drifting motes exist only on the client. */
public final class BloodPond {
    private static final int BLOOD=0x9C0B12;
    private static final int MOTES=5, RADIUS=14, HEIGHT=9;

    private BloodPond() {}

    public static void initialize() {
        ClientTickEvent.CLIENT_POST.register(BloodPond::tick);
    }

    /** Called for every water surface while chunks are built, on worker threads as well. */
    public static int tint(int biomeColor,double x,double z) {
        if (!FormerHellGrounds.bloodPond(x,z)) return biomeColor;
        var level=Minecraft.getInstance().level;
        return level!=null && GensokyoWorlds.isGensokyo(level) ? BLOOD : biomeColor;
    }

    /** The surface sky must stay hidden from inside the pond as it is in the cave above it. */
    static boolean submerged(Minecraft client,CameraRenderState camera) {
        var pos=camera.pos;
        return camera.fogType==FogType.WATER && client.level!=null && GensokyoWorlds.isGensokyo(client.level)
                && FormerHellGrounds.inBlood(pos.x,pos.y,pos.z,client.level.getSeaLevel());
    }

    static void extractFog(CameraRenderState camera) { camera.fogData.color.set(.15f,.008f,.014f,1f); }

    private static void tick(Minecraft client) {
        var level=client.level;
        var camera=client.getCameraEntity();
        if (level==null || camera==null || client.isPaused()
                || !FormerHellGrounds.nearBloodPond(camera.getX(),camera.getZ()) || !GensokyoWorlds.isGensokyo(level)) return;
        double surface=level.getSeaLevel()+FormerHellGrounds.BLOOD+1;
        if (camera.getY()<surface-9 || camera.getY()>surface+30) return;
        var random=level.getRandom();
        for (int i=0;i<MOTES;i++) {
            double x=camera.getX()+(random.nextDouble()*2-1)*RADIUS,z=camera.getZ()+(random.nextDouble()*2-1)*RADIUS;
            double y=surface+random.nextDouble()*HEIGHT;
            if (FormerHellGrounds.bloodPond(x,z) && level.getBlockState(BlockPos.containing(x,y,z)).isAir())
                level.addParticle(ParticleTypes.CRIMSON_SPORE,x,y,z,0,0,0);
        }
    }
}

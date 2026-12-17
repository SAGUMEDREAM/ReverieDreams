package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;

/** Local TH11 first-stage wind; reuses vanilla air audio without imposing a gameplay hazard. */
public final class WindCaveAmbience {
    private static WindLoop wind;

    private WindCaveAmbience() {}

    static boolean contains(int sea,double x,double y,double z) {
        if(Math.abs(x-3424.5)>7||z<8536||z>=8640)return false;
        int floor=sea+(int)Math.floor(43+(8656-Math.floor(z))*(-51.0/128));
        return y>=floor+.4&&y<floor+9;
    }

    public static void tick(Minecraft client) {
        var player=client.player;var level=client.level;
        boolean inside=player!=null&&level!=null&&GensokyoWorlds.isGensokyo(level)
                &&contains(level.getSeaLevel(),player.getX(),player.getY(),player.getZ())
                &&level.getBlockState(new BlockPos(3424,level.getSeaLevel()
                    +(int)Math.floor(43+(8656-player.blockPosition().getZ())*(-51.0/128)),player.blockPosition().getZ()))
                    .is(Blocks.COBBLESTONE_STAIRS);
        if(!inside||wind!=null&&(wind.player!=player||wind.level!=level||wind.isStopped()))reset();
        if(inside&&level.getGameTime()%20==0&&wind!=null&&!client.getSoundManager().isActive(wind))reset();
        if(inside&&wind==null&&level.getGameTime()%20==0) {
            wind=new WindLoop(player,level);
            if(client.getSoundManager().play(wind)==SoundEngine.PlayResult.NOT_STARTED)reset();
        }
    }

    public static void reset() {
        if(wind!=null){wind.finish();Minecraft.getInstance().getSoundManager().stop(wind);wind=null;}
    }

    private static final class WindLoop extends AbstractTickableSoundInstance {
        private final LocalPlayer player;
        private final ClientLevel level;
        private int age;

        private WindLoop(LocalPlayer player,ClientLevel level) {
            super(SoundEvents.BREEZE_WHIRL,SoundSource.AMBIENT,SoundInstance.createUnseededRandom());
            this.player=player;this.level=level;this.looping=true;this.relative=true;
            this.attenuation=SoundInstance.Attenuation.NONE;this.pitch=.7f;this.volume=.01f;
        }

        public void tick() {
            var client=Minecraft.getInstance();
            if(client.player!=player||client.level!=level||player.isRemoved()
                    ||!contains(level.getSeaLevel(),player.getX(),player.getY(),player.getZ())){stop();return;}
            age++;
            volume=.24f*Math.min(1,age/30f)*( .9f+.1f*(float)Math.sin(age/32.0));
        }

        private void finish(){stop();}
    }
}

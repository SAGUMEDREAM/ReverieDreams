package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.tag.RDBlockTags;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Quiet, independently staggered tool sounds; walking, resting and failed harvests stay silent. */
public final class HumanWorkSounds {
    private final HumanEntity human;
    private long nextSound;
    public HumanWorkSounds(HumanEntity human){this.human=human;}
    public void tick(){
        if(!ready()||!(human.residenceActivity().equals("at_workstation")
                ||human.residenceActivity().equals("job_processing"))||!human.residencePostIsWorkstation())return;
        var post=human.residencePost();if(post==null||human.distanceToSqr(Vec3.atBottomCenterOf(post))>2.25)return;
        var level=(ServerLevel)human.level();boolean fixture=false;
        for(var side:Direction.Plane.HORIZONTAL)for(int dy=-1;dy<=1;dy++){
            var p=post.relative(side).above(dy);var chunk=level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4);
            if(chunk!=null&&chunk.getBlockState(p).is(RDBlockTags.RESIDENT_WORKSTATIONS))fixture=true;
        }
        if(fixture)play();
    }
    public void harvested(){if(ready())play();}
    private boolean ready(){return human.level() instanceof ServerLevel level&&human.isAlive()&&!human.isSilent()
            &&!human.isSleeping()&&!human.isTame()&&!human.isPassenger()&&!human.isLeashed()
            &&!human.isOnFire()
            &&human.hurtTime==0&&human.getTarget()==null&&!human.settlementTradeSession().isActive()
            &&HumanResidenceGoal.routine(human).isWorking(level.getOverworldClockTime());}
    private void play(){
        var level=(ServerLevel)human.level();long now=level.getGameTime();
        if(nextSound==0){nextSound=now+40+human.getRandom().nextInt(161);return;}
        if(now<nextSound)return;
        nextSound=now+160+human.getRandom().nextInt(241);
        var data=HumanEconomy.existing(level);var account=data==null?null:data.account(human.getUUID());if(account==null)return;
        level.playSound(null,human.blockPosition(),sound(account.profession()),SoundSource.NEUTRAL,.35f,.9f+human.getRandom().nextFloat()*.2f);
    }
    static SoundEvent sound(HumanEconomyData.Profession profession){return switch(profession){
        case GROWER,FARMER,RICE_GROWER,BEAN_GROWER->SoundEvents.VILLAGER_WORK_FARMER;
        case SHEPHERD,SPINNER->SoundEvents.VILLAGER_WORK_SHEPHERD;
        case SCRIBE,PAPERMAKER->SoundEvents.VILLAGER_WORK_LIBRARIAN;
        case BAKER,TOFU_MAKER->SoundEvents.VILLAGER_WORK_BUTCHER;
        case TANNER->SoundEvents.VILLAGER_WORK_LEATHERWORKER;
        case FISHER->SoundEvents.VILLAGER_WORK_FISHERMAN;
        case HUNTER->SoundEvents.VILLAGER_WORK_FLETCHER;
        default->SoundEvents.VILLAGER_WORK_TOOLSMITH;
    };}
}

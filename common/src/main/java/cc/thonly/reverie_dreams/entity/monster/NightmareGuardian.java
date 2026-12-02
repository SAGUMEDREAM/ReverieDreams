package cc.thonly.reverie_dreams.entity.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A stationary local sentry. Cover cancels a volley; leaving its home radius ends the encounter. */
public final class NightmareGuardian extends Skeleton {
    public static final int CHARGE_TICKS=30, VOLLEY_TICKS=18, RECOVERY_TICKS=60;
    private BlockPos home;
    private int attackTick;

    public NightmareGuardian(EntityType<? extends Skeleton> type,Level level) {
        super(type,level);
        setPersistenceRequired();
        setCanPickUpLoot(false);
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.BOW));
        setDropChance(EquipmentSlot.MAINHAND,0);
        setCustomName(Component.translatable("entity.reverie_dreams.nightmare_guardian"));
        setCustomNameVisible(true);
    }
    public static AttributeSupplier.Builder createGuardianAttributes(){return Skeleton.createAttributes()
            .add(Attributes.MAX_HEALTH,16).add(Attributes.MOVEMENT_SPEED,0.18).add(Attributes.FOLLOW_RANGE,18);}
    @Override protected void registerGoals(){goalSelector.addGoal(0,new FloatGoal(this));}
    @Override public void reassessWeaponGoal(){}
    public void setHome(BlockPos home){this.home=home.immutable();}
    public BlockPos home(){return home==null?blockPosition():home;}
    public int attackTick(){return attackTick;}

    @Override protected void customServerAiStep(ServerLevel level) {
        if(home==null)home=blockPosition();
        getNavigation().stop();
        var target=level.players().stream().filter(p->p.isAlive()&&!p.isSpectator()&&!p.getAbilities().instabuild
                &&p.distanceToSqr(home.getCenter())<=18*18 && distanceToSqr(p)<=18*18)
                .min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if(target==null || !getSensing().hasLineOfSight(target)) {
            attackTick=0;stopUsingItem();setAggressive(false);return;
        }
        getLookControl().setLookAt(target,30,30);
        if(attackTick<CHARGE_TICKS) {
            setAggressive(true);
            if(attackTick==0){startUsingItem(InteractionHand.MAIN_HAND);playSound(SoundEvents.AMETHYST_BLOCK_RESONATE,0.7f,0.7f);}
            if(attackTick%5==0)level.sendParticles(ParticleTypes.SOUL,getX(),getY()+1.1,getZ(),3,.25,.35,.25,.01);
        } else if(attackTick<CHARGE_TICKS+VOLLEY_TICKS) {
            if((attackTick-CHARGE_TICKS)%6==0)performRangedAttack(target,0.5f);
            stopUsingItem();
        } else {stopUsingItem();setAggressive(false);}
        attackTick=(attackTick+1)%(CHARGE_TICKS+VOLLEY_TICKS+RECOVERY_TICKS);
    }
    @Override protected void addAdditionalSaveData(ValueOutput output){super.addAdditionalSaveData(output);output.store("NightmareHome",BlockPos.CODEC,home());}
    @Override protected void readAdditionalSaveData(ValueInput input){super.readAdditionalSaveData(input);home=input.read("NightmareHome",BlockPos.CODEC).orElse(blockPosition());attackTick=0;}
}

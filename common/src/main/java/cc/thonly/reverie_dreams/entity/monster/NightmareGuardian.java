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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.UUID;

/** A stationary local sentry. Cover cancels a volley; leaving its home radius ends the encounter. */
public final class NightmareGuardian extends Skeleton {
    public static final int CHARGE_TICKS=30, VOLLEY_TICKS=18, RECOVERY_TICKS=60;
    private BlockPos home;
    private int attackTick;
    private UUID markedPlayer;
    private Vec3 footprint;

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
                &&p.distanceToSqr(home.getCenter())<=18*18 && distanceToSqr(p)<=18*18
                && (attackTick == 0 || p.getUUID().equals(markedPlayer))
                && getSensing().hasLineOfSight(p))
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if(target==null) {
            attackTick=0;stopUsingItem();setAggressive(false);return;
        }
        getLookControl().setLookAt(target,30,30);
        if(attackTick<CHARGE_TICKS) {
            setAggressive(true);
            if(attackTick==0) {
                markedPlayer = target.getUUID();
                footprint = target.position();
                target.sendOverlayMessage(Component.translatable("message.reverie_dreams.dream.volley"));
                startUsingItem(InteractionHand.MAIN_HAND);
                playSound(SoundEvents.AMETHYST_BLOCK_RESONATE,0.7f,0.7f);
            }
            if(attackTick%5==0) {
                level.sendParticles(ParticleTypes.SOUL,getX(),getY()+1.1,getZ(),3,.25,.35,.25,.01);
                markFootprint(level);
            }
        } else if(attackTick<CHARGE_TICKS+VOLLEY_TICKS) {
            int volley = attackTick - CHARGE_TICKS;
            if (volley == 0 || volley == 6) {
                markFootprint(level);
                performRangedAttack(target,0.5f);
            } else if (volley == 12) {
                var arrow = getArrow(new ItemStack(Items.ARROW), .5f, getMainHandItem());
                var aim = footprint.add(0, .8, 0).subtract(arrow.position());
                Projectile.spawnProjectileUsingShoot(arrow,level,getMainHandItem(),
                        aim.x,aim.y + aim.horizontalDistance() * .2,aim.z,1.6f,1f);
                playSound(SoundEvents.SKELETON_SHOOT,1f,1.25f);
            }
            stopUsingItem();
        } else {stopUsingItem();setAggressive(false);}
        attackTick=(attackTick+1)%(CHARGE_TICKS+VOLLEY_TICKS+RECOVERY_TICKS);
    }
    private void markFootprint(ServerLevel level) {
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, footprint.x, footprint.y + .12,
                footprint.z, 8, .27, .02, .27, .005);
    }
    @Override protected void addAdditionalSaveData(ValueOutput output){super.addAdditionalSaveData(output);output.store("NightmareHome",BlockPos.CODEC,home());}
    @Override protected void readAdditionalSaveData(ValueInput input){super.readAdditionalSaveData(input);home=input.read("NightmareHome",BlockPos.CODEC).orElse(blockPosition());attackTick=0;}
}

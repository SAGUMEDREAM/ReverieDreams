package cc.thonly.reverie_dreams.entity.elemental;

import cc.thonly.reverie_dreams.api.entity.type.ElementalMob;
import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.entity.npc.KeepInventoryTypes;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

public class FireElementalEntity extends BaseNPCLikeEntity implements ElementalMob {
    public int aTick = 10;

    public FireElementalEntity(EntityType<? extends TamableAnimal> entityType, Level world) {
        super(entityType, world, MobSkinTypes.FIRE_ELEMENTAL);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));

        this.goalSelector.addGoal(7, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));

        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 16.0f));
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, BaseNPCLikeEntity.class, 8.0f));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, false));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public boolean hurtServer(ServerLevel world, DamageSource source, float amount) {
        DamageSources damageSources = world.damageSources();
        if (source.type().equals(damageSources.inFire().type())) {
            return false;
        }
        return super.hurtServer(world, source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        Level world = this.level();
        if (!world.isClientSide() && world instanceof ServerLevel serverWorld) {
            this.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 3 * 20));
            this.setRemainingFireTicks(20);
            if (this.aTick > 10) {
                boolean bl1 = this.isInWater();
                boolean bl2 = serverWorld.getFluidState(this.blockPosition()).is(Fluids.LAVA) ||
                        serverWorld.getBlockState(this.blockPosition()).is(Blocks.FIRE);

                if (bl1) {
                    this.addEffect(new MobEffectInstance(MobEffects.WITHER, 3 * 20));
                    this.addEffect(new MobEffectInstance(MobEffects.POISON, 3 * 20));
                }
                if (bl2) {
                    this.addEffect(new MobEffectInstance(MobEffects.SPEED, 3 * 20));
                    this.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 3 * 20));
                    this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 3 * 20));
                }
                this.aTick = -1;
            }

            this.aTick++;
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel world, Entity target) {
        if (target instanceof LivingEntity) {
            target.setRemainingFireTicks(20 * 3);
        }
        return super.doHurtTarget(world, target);
    }

    public static AttributeSupplier.Builder createLivingAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_KNOCKBACK, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.1)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.TEMPT_RANGE, 10.0)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 2.5);
    }

    @Override
    public Boolean canPickItem() {
        return false;
    }

    @Override
    public KeepInventoryTypes getKeepInventoryType() {
        return KeepInventoryTypes.NOT_DROP_ANY;
    }
}

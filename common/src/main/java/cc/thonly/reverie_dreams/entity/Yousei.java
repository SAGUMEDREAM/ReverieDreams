package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.api.entity.type.DanmakuShooter;
import cc.thonly.reverie_dreams.api.entity.type.FriendlyFaction;
import cc.thonly.reverie_dreams.api.entity.type.VariantData;
import cc.thonly.reverie_dreams.api.entity.type.YouseiType;
import cc.thonly.reverie_dreams.entity.ai.goal.DanmakuGoal;
import cc.thonly.reverie_dreams.entity.ai.goal.SmartFlyGoal;
import cc.thonly.reverie_dreams.entity.ai.goal.UniversalLivingAngerGoal;
import cc.thonly.reverie_dreams.entity.npc.BaseYousei;
import cc.thonly.reverie_dreams.entity.npc.KeepInventoryTypes;
import cc.thonly.reverie_dreams.entity.variant.GensokyoFairyActions;
import cc.thonly.reverie_dreams.entity.variant.GensokyoFairyEntity;
import cc.thonly.reverie_dreams.entity.variant.YouseiVariant;
import cc.thonly.reverie_dreams.registry.content.variant.YouseiVariants;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.server.DelayedTask;
import cc.thonly.reverie_dreams.util.entity.EntityHelper;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;

@Setter
@Getter
public class Yousei extends BaseYousei implements Leashable, FriendlyFaction, VariantData, YouseiType, GensokyoFairyEntity {
    private final GensokyoFairyActions fairyActions = new GensokyoFairyActions();

    @Override public GensokyoFairyActions fairyActions() { return this.fairyActions; }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private YouseiVariant variant = null;

    public Yousei(EntityType<? extends TamableAnimal> entityType, Level world) {
        super(entityType,
                world,
                (
                        YouseiVariants.isEmpty()
                                ? (BuiltInRegistryProviders.YOUSEI_VARIANT.getAny().isPresent() ? BuiltInRegistryProviders.YOUSEI_VARIANT.getAny().get().value().getSkinType() : YouseiVariants.BLUE.getSkinType())
                                : Objects.requireNonNull(YouseiVariants.random()).getSkinType()
                )
       );
        this.xpReward = 5;
        this.variant = YouseiVariants.getFromSkinType(this.getSkinType());
        this.enableFairyFlight();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        GensokyoFairyActions.registerControllers(this, controllers);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();

        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new DanmakuGoal(this, (self, target, world) -> {
            ItemStack stack = DanmakuTypes.random(DanmakuTypes.FIREBALL_GLOWY).create();
            final MinecraftServer server = world.getServer();
            final float[] pitchYaw = DanmakuShooter.getPitchYaw(self, target);

            DelayedTask.repeat(server, 1, 0.3f, () -> {
                DanmakuShooter.spawn(world, self, stack, pitchYaw[0], pitchYaw[1] - 15.0f, 0.5f, 5.0f, 0.2f);
                DanmakuShooter.spawn(world, self, stack, pitchYaw[0], pitchYaw[1], 0.5f, 5.0f, 0.2f);
                DanmakuShooter.spawn(world, self, stack, pitchYaw[0], pitchYaw[1] + 15.0f, 0.5f, 5.0f, 0.2f);
                DanmakuShooter.soundDefault(this);
            });
        }));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 6.0f));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Mob.class, 6.0f));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.goalSelector.addGoal(8, new SmartFlyGoal(this, 1.2));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(3, new UniversalLivingAngerGoal<>(this, false));

        EntityHelper.registerHostilityAllRabbit(this, this.targetSelector);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide()) {
            this.setSkinType(this.variant != null ? this.variant.getSkinType() : YouseiVariants.BLUE.getSkinType());
        }
        super.tick();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 vec3d = getDeltaMovement();
        if (!onGround() && vec3d.y < 0.0 && !(moveControl.getWantedY() < getY())) {
            setDeltaMovement(vec3d.multiply(1.0, 0.6, 1.0));
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput view) {
        super.readAdditionalSaveData(view);
        String youseiVariantId = view.getStringOr("YouseiVariant", YouseiVariants.DEFAULT_ID.toString());
        Identifier variantId = Identifier.parse(youseiVariantId);
        this.variant = BuiltInRegistryProviders.YOUSEI_VARIANT.getValue(variantId);
        if (this.variant != null) {
            this.setSkinType(this.variant.getSkinType());
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput view) {
        super.addAdditionalSaveData(view);
        view.putString("YouseiVariant", this.variant.getId().toString());
    }

    @Override
    public Boolean canPickItem() {
        return false;
    }

    @Override
    public KeepInventoryTypes getKeepInventoryType() {
        return KeepInventoryTypes.NOT_DROP_ANY;
    }

    @Override
    public String getFactionId() {
        return "mob";
    }

    @Override
    public void setVariantData(Identifier id) {
        this.variant = BuiltInRegistryProviders.YOUSEI_VARIANT.getValue(id);
        if (this.variant != null) {
            this.setSkinType(this.variant.getSkinType());
        }
    }

    @Override
    public Identifier getVariantData() {
        return this.variant.getId();
    }

    @Override
    public boolean requiresCustomPersistence() {
        return false;
    }

}

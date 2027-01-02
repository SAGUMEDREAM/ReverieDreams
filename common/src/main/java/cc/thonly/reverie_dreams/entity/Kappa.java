package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.api.entity.type.FriendlyFaction;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.world.gensokyo.npc.KappaSettlement;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementLife;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class Kappa extends PathfinderMob implements GeoEntity, FriendlyFaction {
    private static final EntityDataAccessor<Integer> OUTFIT = SynchedEntityData.defineId(Kappa.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> RESTING = SynchedEntityData.defineId(Kappa.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CARGO = SynchedEntityData.defineId(Kappa.class, EntityDataSerializers.BOOLEAN);
    private static final KappaProfession[] JOBS = KappaProfession.values();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final KappaRoutine routine = new KappaRoutine(this);
    private final KappaDefence defence = new KappaDefence(this);
    private @Nullable BlockPos post;
    private boolean caveWorker;
    private int listening;

    public Kappa(EntityType<? extends Kappa> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0);
        setPathfindingMalus(PathType.WATER_BORDER, 0);
        moveControl = new SmoothSwimmingMoveControl(this, 80, 30, .27F, 1, false);
        if (!level.isClientSide()) dress(KappaProfession.roll(random.nextInt(100)), random.nextInt(4));
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ARMOR, 2)
                .add(Attributes.MOVEMENT_SPEED, .26).add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(OUTFIT, 0);
        data.define(RESTING, false);
        data.define(CARGO, false);
    }

    @Override protected PathNavigation createNavigation(Level level) { return new AmphibiousPathNavigation(this, level); }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public String getFactionId() { return "reverie_dreams:kappa"; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override protected void travelInWater(Vec3 input, double gravity, boolean falling, double previousY) {
        moveRelative(getSpeed(), input);
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(.87));
    }

    public KappaProfession job() { return JOBS[entityData.get(OUTFIT) / 4]; }
    public int style() { return entityData.get(OUTFIT) % 4; }
    public @Nullable BlockPos post() { return post; }
    boolean caveWorker() { return caveWorker; }
    @Override protected boolean canRide(Entity vehicle) {
        return !(caveWorker && vehicle instanceof Minecart) && super.canRide(vehicle);
    }
    KappaDefence defence() { return defence; }
    KappaRoutine routine() { return routine; }
    // A parcel represents a reservation in the warehouse, never a second item to drop.
    public boolean carrying() { return entityData.get(CARGO); }
    public void carry(boolean value) { entityData.set(CARGO, value); }
    public boolean resting() { return entityData.get(RESTING); }
    void rest(boolean value) { entityData.set(RESTING, value); }
    @Override public Component getTypeName() { return Component.translatable(job().label()); }

    private void dress(KappaProfession job, int style) {
        entityData.set(OUTFIT, job.ordinal() * 4 + Math.floorMod(style, 4));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(job.health);
        getAttribute(Attributes.ARMOR).setBaseValue(job.armor);
        setHealth(getMaxHealth());
    }

    public void station(KappaProfession job, BlockPos station, int style) {
        dress(job, style);
        assignPost(station.immutable());
        setPersistenceRequired();
    }

    private void assignPost(@Nullable BlockPos station) {
        post = station;
        caveWorker = station != null && KappaSettlement.isCavePost(station);
        if (station != null) setHomeTo(station, caveWorker ? 4 : 22);
    }

    @Override public void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putString("Profession", job().id());
        out.putInt("KappaStyle", style());
        if (post != null) out.store("KappaPost", BlockPos.CODEC, post);
        defence.save(out);
    }

    @Override public void readAdditionalSaveData(ValueInput in) {
        dress(KappaProfession.parse(in.getStringOr("Profession", job().id())), in.getIntOr("KappaStyle", style()));
        super.readAdditionalSaveData(in);
        assignPost(in.read("KappaPost", BlockPos.CODEC).orElse(null));
        defence.load(in);
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (post != null && isDeadOrDying()) KappaSettlement.vacate(this);
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof Kappa) return false;
        if (!super.hurtServer(level, source, amount)) return false;
        if (amount > 0) {
            SettlementLife.hurt(this, source);
            defence.alert(level, source);
            routine.reveal();
            listening = 0;
            rest(false);
        }
        return true;
    }

    @Override protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (defence.tick(level)) {
            listening = 0;
            rest(false);
            routine.reveal();
        } else if (listening > 0) {
            --listening;
            navigation.stop();
        } else routine.tick(level);
    }

    static int gift(ItemStack stack) {
        if (stack.is(RDIngredientItems.CUCUMBER.asItem())) return 1;
        if (stack.is(RDCuisineItems.PICKLED_CUCUMBERS.asItem())) return 2;
        if (stack.is(RDCuisineItems.PSEUDO_JIRITAMA.asItem())) return 4;
        return 0;
    }

    public boolean canTalk(ServerPlayer player) {
        return !resting() && !defence.alarmed() && !isInvisible() && !routine.shy(player);
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (defence.alarmed() || resting() || hurtTime > 0) return message(server, "busy");
        var stack = player.getItemInHand(hand);
        int credit = gift(stack);
        if (credit > 0 && !player.isShiftKeyDown()) {
            routine.reveal();
            if (!SettlementLife.kappaGift(server, credit)) return message(server, "full");
            stack.consume(1, player);
            heal(3);
            server.level().sendParticles(ParticleTypes.HEART, getX(), getEyeY(), getZ(), 3, .22, .2, .22, .02);
            return message(server, "thanks");
        }
        if (routine.shy(server)) return message(server, "shy");
        routine.reveal();
        if (ResidentPrototype.talk(server, this, Component.translatable(job().label() + ".greet"))) {
            listening = 120;
            if (post != null && job() == KappaProfession.MERCHANT) {
                server.sendSystemMessage(Component.translatable("genbu.reverie_dreams.guide"), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult message(ServerPlayer player, String key) {
        player.sendSystemMessage(Component.translatable("entity.reverie_dreams.kappa." + key), true);
        return InteractionResult.SUCCESS;
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Kappa>("kappa", 2, state -> {
            String action = swinging && job() == KappaProfession.ENGINEER ? "extend" :
                    resting() ? "rest" : isInWater() ? "swim" :
                    walkAnimation.isMoving() ? "walk" : "idle";
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation." + action));
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}

package cc.thonly.reverie_dreams.entity.misc;

import cc.thonly.reverie_dreams.api.polymer.CommonPolymerHolderEntity;
import cc.thonly.reverie_dreams.api.polymer.callback.PolymerEntityGetterCallback;
import cc.thonly.reverie_dreams.util.PlatformContext;
import cc.thonly.reverie_dreams.util.codec.UUIDCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public abstract class AbstractRideableVehicle extends PathfinderMob {
    private final String ownerKey;
    private @Nullable UUID owner;
    private boolean returned;
    private boolean jumpHeld;
    private final Set<UUID> viewers = new HashSet<>();

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (PlatformContext.hasPolymer() && viewers.add(player.getUUID()) && viewers.size() == 1
                && PolymerEntityGetterCallback.get(this) instanceof CommonPolymerHolderEntity holder) {
            holder.onCreated();
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (viewers.remove(player.getUUID()) && viewers.isEmpty()
                && PolymerEntityGetterCallback.get(this) instanceof CommonPolymerHolderEntity holder) {
            holder.onTrackingStopped(player);
        }
    }

    protected AbstractRideableVehicle(EntityType<? extends PathfinderMob> type, Level level, String ownerKey) {
        super(type, level);
        this.ownerKey = ownerKey;
        setPersistenceRequired();
    }

    public @Nullable UUID getOwner() {
        return owner;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    private boolean permits(Entity entity) {
        return owner == null || owner.equals(entity.getUUID());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel && PlatformContext.hasPolymer() && !hasEffect(MobEffects.INVISIBILITY)) {
            addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && permits(passenger) && super.canAddPassenger(passenger);
    }

    @Override
    public @Nullable Player getControllingPassenger() {
        return getFirstPassenger() instanceof Player player && player.isAlive() && permits(player) ? player : null;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isVehicle() || player.isSecondaryUseActive()) return super.mobInteract(player, hand);
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!permits(player)) {
            onDenied(player);
            return InteractionResult.FAIL;
        }
        if (!isAlive() || !player.startRiding(this)) return InteractionResult.FAIL;
        if (player instanceof ServerPlayer rider) onMounted(rider);
        return InteractionResult.SUCCESS_SERVER;
    }

    protected void onDenied(Player player) {}
    protected void onMounted(ServerPlayer rider) {}

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        jumpHeld = false;
        setNoGravity(false);
    }

    @Override
    public boolean canSprint() {
        return true;
    }

    @Override
    public boolean isClientAuthoritative() {
        // A vanilla client only knows the Polymer proxy and cannot simulate this vehicle.
        return !PlatformContext.hasPolymer() && super.isClientAuthoritative();
    }

    @Override
    protected final Vec3 getRiddenInput(Player rider, Vec3 selfInput) {
        float strafe = rider.xxa;
        float forward = rider.zza;
        boolean jump = rider.isJumping();
        if (rider instanceof ServerPlayer serverPlayer) {
            Input keys = serverPlayer.getLastClientInput();
            strafe = (keys.left() ? 1 : 0) - (keys.right() ? 1 : 0);
            forward = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0);
            jump = keys.jump();
        }
        return new Vec3(strafe, jump ? 1 : 0, forward < 0 ? forward * 0.25 : forward);
    }

    protected final boolean boosting(Player rider) {
        return rider.isSprinting() || rider instanceof ServerPlayer server && server.getLastClientInput().sprint();
    }

    @Override
    protected final void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        setRot(rider.getYRot(), 0);
        yBodyRot = yHeadRot = getYRot();
        boolean pressed = input.y > 0 && !jumpHeld;
        jumpHeld = input.y > 0;
        onRideTick(rider, pressed);
    }

    protected abstract void onRideTick(Player rider, boolean jumpPressed);
    protected abstract ItemStack recoveryStack();

    protected final boolean recover(ServerLevel level) {
        if (!returnItem(level)) return false;
        discard();
        return true;
    }

    private boolean returnItem(ServerLevel level) {
        if (returned) return false;
        ItemStack stack = recoveryStack();
        if (stack.isEmpty()) return false;
        returned = true;
        if (level.addFreshEntity(new ItemEntity(level, getX(), getY(), getZ(), stack))) return true;
        returned = false;
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved() || returned || isDeadOrDying()) return false;
        if (source.getEntity() instanceof Player attacker) {
            if (!permits(attacker)) return false;
            if (attacker.isShiftKeyDown() && source.getDirectEntity() == attacker) {
                return recover(level);
            }
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource source) {
        if (isRemoved() || dead) return;
        super.die(source);
        if (dead && level() instanceof ServerLevel server) returnItem(server);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.storeNullable(ownerKey, UUIDCodec.CODEC, owner);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        owner = input.read(ownerKey, UUIDCodec.CODEC).orElse(null);
        setNoGravity(false);
        setPersistenceRequired();
    }
}

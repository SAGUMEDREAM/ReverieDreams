package cc.thonly.reverie_dreams.entity.misc;

import cc.thonly.reverie_dreams.advancement.JourneyEvents;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.util.PlatformContext;
import cc.thonly.reverie_dreams.util.advancements.SimpleTriggerFactory;
import cc.thonly.reverie_dreams.util.advancements.SimpleTriggerKeys;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class MagicBroom extends AbstractRideableVehicle {
    private static final EntityDataAccessor<ItemStack> STACK =
            SynchedEntityData.defineId(MagicBroom.class, EntityDataSerializers.ITEM_STACK);
    private static final DustColorTransitionOptions MAGIC_TRAIL =
            new DustColorTransitionOptions(0x8A2BE2, 0x55FFFF, 1.1f);
    private static final DustColorTransitionOptions SPRINT_TRAIL =
            new DustColorTransitionOptions(0xFFB84D, 0x55FFFF, 1.25f);
    private static final int WEAR_INTERVAL = 40;
    private int damageTick;
    private Vec3 lastTrailPosition;

    public MagicBroom(EntityType<? extends PathfinderMob> type, Level world) {
        super(type, world, "Owner");
    }

    public MagicBroom(EntityType<? extends PathfinderMob> type, Level level, float x, float y, float z, IngredientStack stack) {
        this(type, level);
        setPos(x, y, z);
        setItemStack(stack);
    }

    public MagicBroom(EntityType<? extends PathfinderMob> type, Level level, float x, float y, float z, IngredientStack stack, UUID owner) {
        this(type, level, x, y, z, stack);
        setOwner(owner);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STACK, RDItems.MAGIC_BROOM.createStack());
    }

    public void setItemStack(IngredientStack item) {
        entityData.set(STACK, item.build().copyWithCount(1));
    }

    public IngredientStack getIngredientStack() {
        return IngredientStack.of(entityData.get(STACK));
    }

    @Override
    protected ItemStack recoveryStack() {
        return entityData.get(STACK).copy();
    }

    @Override
    protected Component getTypeName() {
        ItemStack stack = entityData.get(STACK);
        return stack.isEmpty() ? super.getTypeName() : stack.getHoverName();
    }

    @Override
    public void tick() {
        Player rider = getControllingPassenger();
        setNoGravity(rider != null);
        fallDistance = 0;
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        ItemStack stack = entityData.get(STACK);
        if (stack.isEmpty() || stack.isBroken()) {
            discard();
            return;
        }
        if (rider == null || rider != getControllingPassenger()) {
            lastTrailPosition = null;
            return;
        }
        if (!rider.hasInfiniteMaterials() && stack.isDamageableItem() && ++damageTick >= WEAR_INTERVAL) {
            damageTick = 0;
            // Mutating the synchronized value in place would hide the change from tracking clients.
            ItemStack worn = stack.copy();
            worn.hurtAndBreak(1, server, null, item -> playSound(SoundEvents.ITEM_BREAK.value(), 1, 1));
            entityData.set(STACK, worn);
            if (worn.isEmpty() || worn.isBroken()) {
                discard();
                return;
            }
        }
        spawnFlightTrail(server, rider);
    }

    private void spawnFlightTrail(ServerLevel server, Player rider) {
        Vec3 here = position();
        Vec3 velocity = lastTrailPosition == null ? Vec3.ZERO : here.subtract(lastTrailPosition);
        lastTrailPosition = here;
        if (rider instanceof ServerPlayer player) JourneyEvents.flight(player, velocity.length());
        boolean sprint = boosting(rider);
        if (velocity.lengthSqr() < 0.0025) {
            if (tickCount % 5 == 0) {
                server.sendParticles(MAGIC_TRAIL, getX(), getY() + 0.4, getZ(), 2, 0.28, 0.05, 0.28, 0);
            }
            return;
        }
        if (tickCount % 2 != 0) return;
        Vec3 direction = velocity.normalize();
        Vec3 tail = here.add(0, 0.38, 0).subtract(direction.scale(0.9));
        double phase = tickCount * (sprint ? 0.7 : 0.55);
        Vec3 right = new Vec3(-direction.z, 0, direction.x).normalize();
        Vec3 point = tail.add(right.scale(Math.cos(phase) * 0.3)).add(0, Math.sin(phase) * 0.14, 0);
        server.sendParticles(sprint ? SPRINT_TRAIL : MAGIC_TRAIL, point.x, point.y, point.z,
                sprint ? 5 : 3, 0.1, 0.05, 0.1, 0);
        if (tickCount % (sprint ? 4 : 8) == 0) {
            Vec3 streak = tail.subtract(direction.scale(sprint ? 1.35 : 0.6));
            server.sendParticles(ParticleTypes.END_ROD, streak.x, streak.y, streak.z, 2, 0.08, 0.06, 0.08, 0.01);
        }
    }

    @Override
    protected void onRideTick(Player rider, boolean jumpPressed) {
        setXRot(rider.getXRot() * 0.5F);
    }

    @Override
    public void travel(Vec3 input) {
        Player rider = getControllingPassenger();
        if (rider == null) {
            super.travel(input);
            return;
        }
        Vec3 motion = getDeltaMovement().scale(0.8);
        setDeltaMovement(motion.lengthSqr() < 1.0E-6 ? Vec3.ZERO : motion);
        double lift = input.y > 0 ? 1 : -Math.max(0, input.z) * Mth.clamp(rider.getXRot() / 90F, -1F, 1F);
        float speed = (float) getAttributeValue(Attributes.FLYING_SPEED) * (boosting(rider) ? 1.8F : 1);
        moveRelative(speed, new Vec3(input.x * 0.5, lift, input.z));
        move(MoverType.SELF, getDeltaMovement());
    }

    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource source, float amount) {
        if (!source.is(DamageTypes.FALL)) super.actuallyHurt(level, source, amount);
    }

    @Override
    protected void onDenied(Player player) {
        player.sendSystemMessage(Component.translatable("message.reverie_dreams.magic_broom.not_owner"));
    }

    @Override
    protected void onMounted(ServerPlayer rider) {
        SimpleTriggerFactory.create(SimpleTriggerKeys.TOUHOU_PEOPLE_CAN_FLY).trigger(rider);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("Item", IngredientStack.CODEC, getIngredientStack());
        output.putInt("DamageTick", damageTick);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("Item", IngredientStack.CODEC).ifPresent(this::setItemStack);
        damageTick = Mth.clamp(input.getIntOr("DamageTick", 0), 0, WEAR_INTERVAL - 1);
    }

    @Override
    public Vec3 getPassengerRidingPosition(Entity passenger) {
        return super.getPassengerRidingPosition(passenger).add(0, PlatformContext.hasPolymer() ? -1 : -0.6, 0);
    }

    public static AttributeSupplier.Builder createLivingAttributes() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.15)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }
}

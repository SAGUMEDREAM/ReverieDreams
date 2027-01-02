package cc.thonly.reverie_dreams.entity.misc;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.util.PlatformContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;

public class Wheelchair extends AbstractRideableVehicle {
    public Wheelchair(EntityType<? extends PathfinderMob> type, Level world) {
        super(type, world, "OwnerUUID");
    }

    public Wheelchair(EntityType<? extends PathfinderMob> type, Level world, float x, float y, float z) {
        this(type, world);
        setPos(x, y, z);
    }

    public Wheelchair(EntityType<? extends PathfinderMob> type, Level world, float x, float y, float z, Entity owner) {
        this(type, world, x, y, z);
        if (owner != null) setOwner(owner.getUUID());
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(0.8F, 0.5F);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        // Old chairs shrank the entire mob to obtain a 0.45-block seat height.
        var scale = getAttribute(Attributes.SCALE);
        if (scale != null && scale.getBaseValue() == 0.25) scale.setBaseValue(1);
    }

    @Override
    public Vec3 getPassengerRidingPosition(Entity passenger) {
        return position().add(0, 0.45 * getScale() - (PlatformContext.hasPolymer() ? 0.5 : 0), 0);
    }

    @Override
    protected void onRideTick(Player rider, boolean jumpPressed) {
        if (jumpPressed && canSimulateMovement() && onGround()) jumpFromGround();
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (boosting(rider) ? 1.8F : 1);
    }

    @Override
    public void travel(Vec3 input) {
        // Leave gravity, friction, steps and collisions to LivingEntity.
        super.travel(getControllingPassenger() == null ? input : new Vec3(input.x, 0, input.z));
    }

    @Override
    protected ItemStack recoveryStack() {
        return RDBlocks.WHEEL_CHAIR.createStack();
    }

    public static AttributeSupplier.Builder createLivingAttributes() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }
}

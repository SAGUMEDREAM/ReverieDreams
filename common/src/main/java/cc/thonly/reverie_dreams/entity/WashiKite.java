package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import cc.thonly.reverie_dreams.world.settlement.tengu.MountainWind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The spool never leaves the hand. Only the tethered kite is transient. */
public final class WashiKite extends Entity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(WashiKite.class, EntityDataSerializers.INT);
    private Player pilot;
    private Vec3 heading;
    private int blocked;

    public WashiKite(EntityType<? extends WashiKite> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public Player owner() {
        if (pilot != null) return pilot;
        return level().getEntity(entityData.get(OWNER)) instanceof Player p ? p : null;
    }

    public boolean launch(Player player) {
        pilot = player;
        entityData.set(OWNER, player.getId());
        heading = Vec3.directionFromRotation(0, player.getYRot());
        setPos(player.getEyePosition().add(heading.scale(1.5)).add(0, .45, 0));
        return level().hasChunkAt(blockPosition()) && level().noCollision(this, getBoundingBox()) && clearLine();
    }

    private boolean clearLine() {
        return level().clip(new ClipContext(pilot.getEyePosition(), position().add(0, .45, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pilot)).getType() == HitResult.Type.MISS;
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world)) return;
        if (pilot == null || pilot.level() != world || pilot.isRemoved() || !pilot.isAlive() || pilot.isSpectator()
                || !pilot.getUseItem().is(RDTenguItems.KITE.asItem()) || distanceToSqr(pilot) > 27 * 27) {
            discard();
            return;
        }
        Vec3 hand = pilot.getEyePosition();
        boolean lift = MountainWind.updraft(world, blockPosition()) || MountainWind.updraft(world, pilot.blockPosition());
        double breeze = MountainWind.gust(world) ? 1 : .4;
        double run = Math.min(1, pilot.getKnownMovement().horizontalDistance() * 12);
        double seconds = tickCount / 20.0;
        double height = lift ? 18 : 2.5 + 3 * breeze + 5 * run;
        double reach = Math.min(1, .12 + seconds / 4);
        var cross = heading.yRot((float) (Math.sin(seconds * .9) * .22));
        var target = hand.add(cross.scale((6 + breeze * 3) * reach))
                .add(0, (height + .45 * Math.sin(seconds * 2.2)) * reach, 0);
        var velocity = getDeltaMovement().scale(.80).add(target.subtract(position()).scale(.027));
        if (velocity.lengthSqr() > .36) velocity = velocity.normalize().scale(.6);
        var next = BlockPos.containing(position().add(velocity));
        if (!world.isPositionEntityTicking(next) || world.isOutsideBuildHeight(next) || isInWater() || !clearLine()) {
            pilot.stopUsingItem();
            discard();
            return;
        }
        setDeltaMovement(velocity);
        move(MoverType.SELF, velocity);
        blocked = horizontalCollision || verticalCollision ? blocked + 1 : 0;
        if (blocked > 12) {
            pilot.stopUsingItem();
            discard();
        }
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(OWNER, -1); }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
}

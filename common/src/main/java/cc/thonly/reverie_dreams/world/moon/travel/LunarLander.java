package cc.thonly.reverie_dreams.world.moon.travel;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** One vehicle, one passenger. The origin is carried by the parked craft, not the pilot. */
public final class LunarLander extends Entity {
    private final InterpolationHandler interpolation = new InterpolationHandler(this, 2);
    private GlobalPos home;
    private BlockPos launchPad;
    private int climb;
    private boolean fueled;

    public LunarLander(EntityType<? extends LunarLander> type, Level level) {
        super(type, level);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override public InterpolationHandler getInterpolation() { return interpolation; }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity other) { return !isRemoved(); }
    @Override protected boolean canAddPassenger(Entity rider) { return !isVehicle() && rider instanceof Player; }
    @Override protected void positionRider(Entity rider, MoveFunction move) {
        // The open cockpit faces north. Leave the pilot's view free while aligning the seated body.
        if (rider instanceof Player pilot) {
            pilot.setYBodyRot(180);
            pilot.yBodyRotO = 180;
        }
        move.accept(rider, getX(), getY() + .76, getZ());
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 hit) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || isVehicle()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer pilot)) return InteractionResult.SUCCESS;
        var held = player.getMainHandItem();
        if (!fueled && held.is(Items.GUNPOWDER)) {
            held.consume(1, player);
            fueled = true;
            LunarRoutes.tell(pilot, "fueled");
        } else if (!fueled) LunarRoutes.tell(pilot, "fuel");
        else if (pilot.startRiding(this)) LunarRoutes.tell(pilot, "board");
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (isRemoved() || isVehicle() || climb != 0 || home != null
                || !(source.getDirectEntity() instanceof ServerPlayer player) || !player.mayBuild()) return false;
        if (!player.hasInfiniteMaterials()) {
            spawnAtLocation(level, RDItems.LUNAR_LANDER.asItem());
            if (fueled) spawnAtLocation(level, Items.GUNPOWDER);
        }
        discard();
        return true;
    }

    static LunarLander parked(ServerLevel level, BlockPos pad) {
        if (!level.getWorldBorder().isWithinBounds(pad) || level.isOutsideBuildHeight(pad.above(3))
                || !level.getBlockState(pad.below()).isFaceSturdy(level, pad.below(), Direction.UP)) return null;
        var craft = new LunarLander(RDEntityTypes.LUNAR_LANDER.value(), level);
        craft.setPos(Vec3.atBottomCenterOf(pad));
        var box = craft.getBoundingBox();
        return level.getWorldBorder().isWithinBounds(box) && level.noCollision(craft, box)
                && !level.containsAnyLiquid(box) && level.getEntities(craft, box, Entity::isAlive).isEmpty() ? craft : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            interpolation.interpolate();
            return;
        }
        if (fueled && getFirstPassenger() instanceof ServerPlayer pilot && pilot.isAlive()) {
            if (climb == 0 && pilot.getLastClientInput().jump()) ignite(level, pilot);
            if (climb > 0) {
                double speed = Math.min(.8, climb * .026);
                if (getY() + 4 >= level.getMaxY() || !level.noBlockCollision(this, getBoundingBox().move(0,speed,0))) {
                    abort(level, pilot);
                    return;
                }
                move(MoverType.SELF, new Vec3(0, speed, 0));
                level.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 12, .24,.25,.24,.04);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY()-.35, getZ(), 2, .2,.1,.2,.02);
                if (++climb >= 56 && !arrive(level, pilot)) abort(level, pilot);
                return;
            }
        }
        climb = 0;
        launchPad = null;
        if (!onGround() || tickCount % 10 == 0) move(MoverType.SELF, new Vec3(0,-.35,0));
    }

    // The 55-tick burn rises 32.09 blocks. Newly loaded chunks may not have skylight data yet.
    private boolean clearAscent(ServerLevel level) {
        return getBoundingBox().maxY + 33 < level.getMaxY()
                && level.noBlockCollision(this, getBoundingBox().expandTowards(0, 33, 0));
    }

    private void ignite(ServerLevel level, ServerPlayer pilot) {
        if (!clearAscent(level) || !level.getBlockState(blockPosition().below())
                .isFaceSturdy(level, blockPosition().below(), Direction.UP)) {
            LunarRoutes.tell(pilot, "sky");
            return;
        }
        launchPad = blockPosition();
        climb = 1;
        level.playSound(null, launchPad, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1, .6f);
    }

    private void abort(ServerLevel level, ServerPlayer pilot) {
        if (launchPad != null && level.noBlockCollision(this, getBoundingBox().move(
                Vec3.atBottomCenterOf(launchPad).subtract(position())))) setPos(Vec3.atBottomCenterOf(launchPad));
        climb = 0;
        launchPad = null;
        ejectPassengers();
        LunarRoutes.tell(pilot, "blocked");
    }

    private boolean arrive(ServerLevel level, ServerPlayer pilot) {
        boolean returning = level.dimension().equals(RDBuiltinLevels.THE_MOON);
        if (returning && home == null) return false;
        var target = level.getServer().getLevel(returning ? home.dimension() : RDBuiltinLevels.THE_MOON);
        if (target == null || target == level || returning && !DreamTravel.canDream(target)) return false;
        BlockPos pad;
        if (returning) pad = home.pos();
        else {
            var site = LunarRoutes.coast(target);
            if (site == null) return false;
            pad = site.arrival().relative(Direction.fromYRot(site.arrivalYaw()), 20);
        }
        if (!target.getWorldBorder().isWithinBounds(pad)) return false;
        for (var cursor : BlockPos.spiralAround(pad, 5, Direction.EAST, Direction.SOUTH)) {
            var spot = cursor.immutable();
            var next = parked(target, spot);
            if (next == null || !returning && !next.clearAscent(target)) continue;
            var landing = DreamTravel.findSafeLanding(pilot, target, spot.east(2), 2);
            if (landing.isEmpty() || next.getBoundingBox().intersects(pilot.getBoundingBox().move(
                    landing.get().subtract(pilot.position())))) continue;
            next.home = returning ? null : GlobalPos.of(level.dimension(), launchPad);
            if (!target.addFreshEntity(next)) return false;
            pilot.stopRiding();
            if (!LunarRoutes.move(pilot, target, landing.get(), pilot.getYRot())) {
                next.discard();
                return false;
            }
            discard();
            LunarRoutes.tell(pilot, "landed");
            return true;
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        home = input.read("ReturnPad", GlobalPos.CODEC).orElse(null);
        fueled = input.getBooleanOr("Fueled", false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.storeNullable("ReturnPad", GlobalPos.CODEC, home);
        output.putBoolean("Fueled", fueled);
    }
}

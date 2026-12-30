package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** Short-lived, non-blocking spirits. The type determines the form on both sides. */
public final class NetherSpirit extends Entity {
    public enum Kind { GARDEN_WISP, RETURNING_BUTTERFLY, FERRY_SPIRIT, GRAVE_LANTERN }

    private static final EntityDataAccessor<Boolean> LIT =
            SynchedEntityData.defineId(NetherSpirit.class, EntityDataSerializers.BOOLEAN);
    private final Kind kind;
    private final InterpolationHandler interpolation = new InterpolationHandler(this, 2);
    private Vec3 home;
    private Vec3 destination;
    private UUID guideFor;
    private boolean gateLight;
    private boolean boundaryMist;
    private List<Vec3> route = List.of();
    private int waypoint;
    private int linger;
    private int lifetime = 1200;
    private boolean circling;
    private double phase;
    private UUID warned;
    private int warningUntil;
    private int restUntil;

    public NetherSpirit(EntityType<NetherSpirit> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        setNoGravity(true);
    }

    public Kind kind() { return kind; }
    public boolean lit() { return entityData.get(LIT); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(LIT, false); }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
    @Override public InterpolationHandler getInterpolation() { return interpolation; }

    /** A shared light hangs above the crossing only while the torii is open. */
    public static @Nullable NetherSpirit lightTorii(ServerLevel level, BlockPos center, int duration) {
        long hour = Math.floorMod(level.getOverworldClockTime(), 24000L);
        if (hour < 11500 || hour >= 23000 || !level.getGameRules().get(GameRules.SPAWN_MOBS)
                || !level.hasChunkAt(center)) return null;
        var light = new NetherSpirit(RDEntityTypes.GARDEN_WISP.value(), level, Kind.GARDEN_WISP);
        light.gateLight = true;
        light.lifetime = duration;
        light.setPos(Vec3.atBottomCenterOf(center).add(0, 2.2, 0));
        if (!level.noBlockCollision(light, light.getBoundingBox())) return null;
        return level.addFreshEntity(light) ? light : null;
    }

    void guide(ServerPlayer player, List<Vec3> path) {
        guideFor = player.getUUID();
        route = path;
        lifetime = 3600;
    }

    void drift(Vec3 anchor, double offset, boolean orbit) {
        home = anchor;
        phase = offset;
        circling = orbit;
        if (orbit) lifetime = 140;
    }

    void bringMist() {
        boundaryMist = true;
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return (guideFor == null || guideFor.equals(player.getUUID())) && super.broadcastToPlayer(player);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            interpolation.interpolate();
            return;
        }
        if (tickCount >= lifetime) {
            discard();
            return;
        }
        if (home == null) home = position();
        switch (kind) {
            case GARDEN_WISP -> lead(level);
            case RETURNING_BUTTERFLY -> flutter(level);
            case FERRY_SPIRIT -> skim(level);
            case GRAVE_LANTERN -> watch(level);
        }
    }

    private void lead(ServerLevel level) {
        if (gateLight) return;
        var player = guideFor == null ? null : level.getPlayerByUUID(guideFor);
        if (player == null || !player.isAlive() || player.isSpectator() || distanceToSqr(player) > 48 * 48) {
            discard();
            return;
        }
        if (waypoint >= route.size()) {
            if (++linger > 100) discard();
            return;
        }
        if (distanceToSqr(player) > 49 || tickCount < 12) {
            face(player.position().subtract(position()));
            return;
        }
        Vec3 next = route.get(waypoint);
        if (position().distanceToSqr(next) < .04) waypoint++;
        else fly(level, next, .26);
    }

    private void flutter(ServerLevel level) {
        double angle = phase + tickCount * (circling ? Math.PI / 70 : .045);
        if (circling) {
            fly(level, home.add(Math.cos(angle) * 2, .42 * Math.sin(3 * angle), Math.sin(angle) * 2), .15);
            return;
        }
        boolean night = NetherworldVisit.night(level.getOverworldClockTime());
        if (tickCount % 10 == 1) {
            var guest = night && position().distanceToSqr(home) < 16 * 16
                    ? level.getNearestPlayer(getX(), getY(), getZ(), 9,
                    p -> p instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()
                            && player.isHolding(Items.PINK_PETALS)) : null;
            destination = guest == null ? home : guest.position().add(0, 1.35, 0);
        }
        if (destination == null) return;
        double reach = night ? 1.1 : .14;
        fly(level, destination.add(reach * Math.cos(angle), reach * .35 * Math.sin(2 * angle),
                reach * Math.sin(angle)), night ? .135 : .045);
    }

    private void skim(ServerLevel level) {
        double angle = phase + tickCount * .025;
        Vec3 target = home.add(Math.cos(angle) * 1.4, .10 * Math.sin(angle * 2), 0);
        var guest = level.getNearestPlayer(getX(), getY(), getZ(), 2.5, false);
        if (guest != null) {
            target = position().add(position().subtract(guest.position()).multiply(1, 0, 1).normalize().scale(2));
        }
        Vec3 step = target.subtract(position()).normalize().scale(.1);
        BlockPos below = BlockPos.containing(position().add(step)).below();
        if (level.hasChunkAt(below) && level.getFluidState(below).is(FluidTags.WATER)) fly(level, target, .095);
    }

    private void watch(ServerLevel level) {
        if (boundaryMist && tickCount % 5 == 0) {
            boundaryMist = NetherworldSpirits.mist(level, this);
        }
        if (tickCount % 5 == 1) {
            entityData.set(LIT, warningUntil > tickCount || level.getNearestPlayer(getX(), getY(), getZ(), 6, false) != null);
        }
        if (position().distanceToSqr(home) > .01) fly(level, home, .08);
    }

    private void fly(ServerLevel level, Vec3 target, double speed) {
        Vec3 delta = target.subtract(position());
        if (delta.lengthSqr() < .0001) return;
        Vec3 step = delta.normalize().scale(Math.min(speed, delta.length()));
        if (!level.hasChunkAt(BlockPos.containing(position().add(step)))) return;
        face(step);
        move(MoverType.SELF, step);
    }

    private void face(Vec3 step) {
        setYRot((float) Math.toDegrees(Math.atan2(-step.x, step.z)));
    }

    @Override public boolean isPickable() { return kind == Kind.GRAVE_LANTERN && !isRemoved(); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!isPickable() || amount <= 0 || tickCount < restUntil
                || !(source.getDirectEntity() instanceof ServerPlayer player)
                || player.isCreative() || player.isSpectator() || distanceToSqr(player) > 25
                || !NetherworldSpirits.graveAt(level, blockPosition())) {
            return false;
        }
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + .5, getZ(), 7, .23, .18, .23, .01);
        if (player.getUUID().equals(warned) && tickCount < warningUntil) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
            Vec3 away = player.position().subtract(position()).multiply(1, 0, 1).normalize().scale(.35);
            player.push(away.x, .12, away.z);
            player.hurtMarked = true;
            warningUntil = 0;
            restUntil = tickCount + 80;
        } else {
            warned = player.getUUID();
            warningUntil = tickCount + 60;
        }
        return true;
    }
}

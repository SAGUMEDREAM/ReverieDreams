package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Each walk has a stable identity on both sides, including after chunk unload. */
public final class HeavenDweller extends PathfinderMob {
    public enum Activity {
        WALK, FLOWERS, FISH, GO, PICK, EAT, CHAT;

        private static final Activity[] VALUES = values();
    }

    public static final int FISH_PERIOD = 120;
    public static final int FISH_LIFT = 20;
    public static final int PICK_TICKS = 60;
    public static final int EAT_TICKS = 32;

    private static final EntityDataAccessor<Integer> ACTIVITY =
            SynchedEntityData.defineId(HeavenDweller.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> FOCUS =
            SynchedEntityData.defineId(HeavenDweller.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(HeavenDweller.class, EntityDataSerializers.LONG);

    private static final Vec3 SUMMIT = new Vec3(26.5, 202, 218.5);
    private static final Vec3 WATER = new Vec3(72.5, HeavenTerrain.SEA + 1, 150.5);
    private static final Vec3 COURT = new Vec3(-39.5, 147, 112.5);
    private static final Vec3 ORCHARD = new Vec3(-65.5, 151, 130.5);
    private static final Vec3 PAVILION = new Vec3(40.5, 149, 136.5);

    public enum Site {
        MEADOW("meadow", 50, SUMMIT, stop(-8, 102), stop(-10, 109), stop(-14, 107), stop(-13, 99)),
        LAKE("lake", 130, WATER, stop(46, 132), stop(46, 138), stop(45, 140), stop(45, 134)),
        PLUM("plum", 85, COURT, stop(-46, 106), stop(-46, 111), stop(-47, 110), stop(-47, 105)),
        WISTERIA("wisteria", 105, ORCHARD, stop(-34, 118), stop(-34, 112), stop(-36, 113), stop(-36, 119)),
        WILLOW("willow", 60, ORCHARD, stop(-19, 116), stop(-19, 124), stop(-23, 125), stop(-22, 117)),
        CRANE("crane", 90, WATER, stop(34, 137), stop(34, 130), stop(33, 129), stop(33, 136)),
        DUSK("dusk", 115, SUMMIT, stop(19, 134), stop(19, 141), stop(23, 142), stop(22, 135)),
        DAWN("dawn", 55, PAVILION, stop(8, 99), stop(8, 107), stop(13, 106), stop(12, 100)),
        RAIN("rain", 75, PAVILION, stop(21, 115), stop(21, 123), stop(17, 122), stop(17, 116)),
        LOTUS("lotus", 95, SUMMIT, stop(-6, 141), stop(-6, 133), stop(-12, 132), stop(-11, 140));

        // Entity UUIDs already travel in the vanilla spawn packet. No extra skin sync is needed.
        private static final Map<UUID, Site> BY_ID = Arrays.stream(values())
                .collect(Collectors.toUnmodifiableMap(site -> site.id, site -> site));

        public final Identifier texture;
        final UUID id;
        final int pause;
        final Vec3 focus;
        final List<BlockPos> stops;
        final ChunkPos chunk;

        Site(String key, int pause, Vec3 focus, BlockPos... stops) {
            this.id = UUID.nameUUIDFromBytes(("reverie_dreams:heaven/" + key).getBytes(StandardCharsets.UTF_8));
            this.texture = ReverieDreams.id("entity/heaven_dweller/" + key);
            this.pause = pause;
            this.focus = focus;
            this.stops = List.of(stops);
            this.chunk = ChunkPos.containing(stops[0]);
        }

        // All routes stay on the seed-independent plateau. Actual terrain is checked again below.
        private static BlockPos stop(int x, int z) {
            return new BlockPos(x, HeavenTerrain.MEADOW + 1, z);
        }
    }

    final HeavenRoutine routine = new HeavenRoutine(this);
    private int destination = 1;
    private int waitTicks = 20;
    private int walkingTicks;

    public HeavenDweller(EntityType<? extends HeavenDweller> type, Level level) {
        super(type, level);
        setPersistenceRequired(); // Keep vanilla distance despawn off. The type itself is noSave.
        setInvulnerable(true);
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, .22).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTIVITY, Activity.WALK.ordinal());
        builder.define(FOCUS, BlockPos.ZERO);
        builder.define(START, 0L);
    }

    public Activity activity() {
        return Activity.VALUES[entityData.get(ACTIVITY)];
    }

    public BlockPos focusBlock() {
        return entityData.get(FOCUS);
    }

    public int activityTicks() {
        return Math.clamp(level().getGameTime() - entityData.get(START), 0, Integer.MAX_VALUE);
    }

    public int chatGestureOffset() {
        return activityTicks() % 100 - (site() == Site.CRANE ? 20 : 70);
    }

    public record FishingPose(float lift, Vec3 bobber) {}

    public FishingPose fishingPose(float partialTick) {
        float elapsed = activityTicks() + partialTick;
        float remaining = FISH_PERIOD - elapsed % FISH_PERIOD;
        float lift = remaining < FISH_LIFT ? (float) Math.sin(Math.PI * remaining / FISH_LIFT) : 0;
        double height = .9 + .025 * Math.sin(elapsed * .24) + .16 * lift;
        return new FishingPose(lift, Vec3.upFromBottomCenterOf(focusBlock(), height));
    }

    void beginActivity(Activity activity, BlockPos focus) {
        if (activity == Activity.FISH) {
            // Turn the whole body toward the cast before the idle look controller takes over.
            var direction = focus.getCenter().subtract(position());
            float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
        }
        entityData.set(FOCUS, focus.immutable());
        entityData.set(START, level().getGameTime());
        entityData.set(ACTIVITY, activity.ordinal());
    }

    public Site site() {
        return Site.BY_ID.getOrDefault(getUUID(), Site.MEADOW);
    }

    public boolean watchesLake() {
        return WATER.equals(site().focus);
    }

    public static void populate(MinecraftServer server) {
        if (server.getTickCount() % 40 != 0) return;
        var level = server.getLevel(RDBuiltinLevels.HEAVEN);
        if (level != null) populate(level);
    }

    static void populate(ServerLevel level) {
        if (level.players().isEmpty() || !level.dimension().equals(RDBuiltinLevels.HEAVEN)
                || !(level.getChunkSource().getGenerator() instanceof HeavenChunkGenerator)) return;
        for (var site : Site.values()) {
            var home = site.stops.getFirst();
            if (level.players().stream().anyMatch(p -> p.isAlive() && !p.isSpectator()
                    && p.distanceToSqr(home.getBottomCenter()) <= 64 * 64)) ensure(level, site);
        }
    }

    static void ensure(ServerLevel level, Site site) {
        var home = site.stops.getFirst();
        if (level.getEntity(site.id) != null || !safe(level, site, home)) return;
        var walker = RDEntityTypes.HEAVEN_DWELLER.value().create(level, EntitySpawnReason.STRUCTURE);
        if (walker == null) return;
        walker.setUUID(site.id);
        walker.snapTo(home.getBottomCenter(), walker.watchesLake() ? -55F : 0F, 0F);
        walker.setOnGround(true);
        if (level.noCollision(walker) && level.getEntitiesOfClass(LivingEntity.class,
                walker.getBoundingBox(), e -> !e.isSpectator()).isEmpty()) level.addFreshEntity(walker);
    }

    private static boolean safe(ServerLevel level, Site site, BlockPos feet) {
        if (feet.getY() != HeavenTerrain.MEADOW + 1 || !site.chunk.contains(feet)
                || !level.hasChunkAt(feet) || !level.isPositionEntityTicking(feet)
                || !level.getWorldBorder().isWithinBounds(feet)
                || !level.getBlockState(feet.below()).is(Blocks.GRASS_BLOCK)
                || !level.isEmptyBlock(feet.above()) || !level.isEmptyBlock(feet.above(2))) return false;
        return clearFeet(level, feet);
    }

    static boolean clearFeet(ServerLevel level, BlockPos feet) {
        var plant = level.getBlockState(feet);
        return plant.isAir() || plant.is(Blocks.SHORT_GRASS) || plant.is(Blocks.LILY_OF_THE_VALLEY)
                || plant.is(Blocks.OXEYE_DAISY) || plant.is(Blocks.AZURE_BLUET);
    }

    @Override protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            // Vanilla block updates can otherwise replace a vetted path with an unchecked partial path.
            @Override public void recomputePath() { stop(); }
        };
    }

    static boolean complete(Path path, BlockPos goal, Predicate<BlockPos> allowed) {
        if (path == null || !path.canReach() || path.getNodeCount() == 0
                || !goal.equals(path.getNodePos(path.getNodeCount() - 1))) return false;
        for (int i = 0; i < path.getNodeCount(); i++) {
            var step = path.getNodePos(i);
            if (!allowed.test(step)) return false;
        }
        return true;
    }

    @Override protected void customServerAiStep(ServerLevel level) {
        var site = site();
        if (!site.id.equals(getUUID()) || !level.dimension().equals(RDBuiltinLevels.HEAVEN)) {
            discard();
            return;
        }
        if (routine.tick(level)) return;
        var here = blockPosition();
        var ground = Site.stop(here.getX(), here.getZ());
        if (!safe(level, site, ground) || getY() < ground.getY() - .6 || getY() > ground.getY() + 2) {
            discard(); // Ground removed or displaced. Only repopulate at a safe original stop.
            return;
        }
        var nav = getNavigation();
        if (!nav.isDone()) {
            if (++walkingTicks <= 200 && safe(level, site, nav.getPath().getNextNodePos())) return;
            nav.stop();
        }
        if (!onGround()) return;
        var goal = site.stops.get(destination);
        boolean arrived = distanceToSqr(goal.getBottomCenter()) < .81;
        if (arrived || walkingTicks > 0) {
            destination = (destination + 1) % site.stops.size();
            walkingTicks = 0;
            waitTicks = arrived ? site.pause + random.nextInt(31) : 40;
        }
        if (waitTicks > 0) {
            waitTicks--;
            boolean lake = watchesLake();
            getLookControl().setLookAt(site.focus.x, site.focus.y, site.focus.z,
                    lake ? 12F : 10F, lake ? 8F : 6F);
            return;
        }
        // Visits start between legs. The first short walk always happens before an excursion.
        if (tickCount > 60 && routine.depart(level)) return;
        var path = safe(level, site, goal) ? nav.createPath(goal, 0) : null;
        if (!complete(path, goal, step -> safe(level, site, step)) || !nav.moveTo(path, .68)) {
            destination = (destination + 1) % site.stops.size();
            waitTicks = 40;
        } else {
            walkingTicks = 1;
        }
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean canBeSeenAsEnemy() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean doHurtTarget(ServerLevel level, Entity target) { return false; }
    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
    @Override public boolean canPickUpLoot() { return false; }
    @Override public boolean canUseSlot(EquipmentSlot slot) { return false; }
    @Override public boolean shouldDropExperience() { return false; }
    @Override protected boolean shouldDropLoot(ServerLevel level) { return false; }
    @Override protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {}
    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() {}
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override protected boolean canRide(Entity vehicle) { return false; }
    @Override protected boolean canAddPassenger(Entity passenger) { return false; }
    @Override public boolean canUsePortal(boolean passengers) { return false; }
    @Override public boolean canTeleport(Level from, Level to) { return false; }
}

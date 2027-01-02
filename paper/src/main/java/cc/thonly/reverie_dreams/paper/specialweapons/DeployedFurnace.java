package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.entity.misc.spark.MasterSparkAim;
import cc.thonly.reverie_dreams.entity.misc.spark.MasterSparkBeam;
import cc.thonly.reverie_dreams.entity.misc.spark.MasterSparkCycle;
import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuBootstrap;
import cc.thonly.reverie_dreams.paper.ofuda.OfudaModule;
import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.SoundCategory;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;

import java.util.Comparator;
import java.util.UUID;

import static org.bukkit.persistence.PersistentDataType.FLOAT;
import static org.bukkit.persistence.PersistentDataType.INTEGER;
import static org.bukkit.persistence.PersistentDataType.STRING;

/** Persistent furnace, transient target and beam. See Common's BaguaFurnaceEntity. */
final class DeployedFurnace {
    private static final NamespacedKey OWNER = Ids.namespacedKey("bagua_owner");
    private static final NamespacedKey AGE = Ids.namespacedKey("bagua_age");
    private static final NamespacedKey PITCH = Ids.namespacedKey("bagua_pitch");
    private static final NamespacedKey YAW = Ids.namespacedKey("bagua_yaw");
    private static final int LIFETIME = MasterSparkCycle.LIFETIME_TICKS;
    private static final double RANGE = MasterSparkBeam.RANGE;
    private static final double HEIGHT = MasterSparkBeam.MOUNT_HEIGHT;
    private static final double OFFSET = MasterSparkBeam.MUZZLE_OFFSET;
    private final MasterSparkCycle cycle = new MasterSparkCycle();
    private final ItemDisplay display;
    private final SparkDisplay beam;
    private final UUID ownerId;
    private final Entity mount;
    private final ServerLevel level;
    private LivingEntity owner, target;
    private int age, targetCooldown;
    private float pitch, yaw;

    private DeployedFurnace(ItemDisplay display, UUID ownerId) {
        this.display = display;
        this.ownerId = ownerId;
        this.mount = ((CraftEntity) display).getHandle();
        this.level = (ServerLevel) mount.level();
        var data = display.getPersistentDataContainer();
        age = Math.clamp(data.getOrDefault(AGE, INTEGER, LIFETIME), 0, LIFETIME);
        pitch = data.getOrDefault(PITCH, FLOAT, 0f);
        yaw = data.getOrDefault(YAW, FLOAT, 0f);
        beam = new SparkDisplay(display);
        beam.update(age, pitch, yaw, 0, 0, 0);
    }

    static DeployedFurnace restore(ItemDisplay display) {
        var raw = display.getPersistentDataContainer().get(OWNER, STRING);
        if (raw == null) return null;
        UUID owner;
        try {
            owner = UUID.fromString(raw);
        } catch (IllegalArgumentException invalid) {
            display.remove();
            return null;
        }
        return new DeployedFurnace(display, owner);
    }

    static ItemDisplay place(ServerLevel level, Player owner, ItemStack model) {
        var eye = owner.getEyePosition();
        var front = eye.add(owner.getLookAngle().scale(1.1));
        var hit = clip(level, eye, front, owner);
        if (hit.getType() != HitResult.Type.MISS)
            front = hit.getLocation().subtract(owner.getLookAngle().scale(OFFSET + .2));
        var at = new Location(level.getWorld(), front.x, front.y - HEIGHT, front.z);
        return level.getWorld().spawn(at, ItemDisplay.class, item -> {
            SparkDisplay.prepare(item);
            item.setItemStack(model);
            var data = item.getPersistentDataContainer();
            data.set(OWNER, STRING, owner.getUUID().toString());
            data.set(AGE, INTEGER, 0);
            data.set(PITCH, FLOAT, owner.getXRot());
            data.set(YAW, FLOAT, owner.getYRot());
        });
    }

    boolean tick() {
        if (!display.isValid() || mount.level() != level) return false;
        if (!display.isTicking()) return true;
        if (age++ >= LIFETIME) {
            display.remove();
            return false;
        }
        if (owner != null && (!owner.isAlive() || owner.isRemoved() || owner.level() != level)) owner = null;
        if (owner == null && age % 20 == 1 && level.getEntity(ownerId) instanceof LivingEntity living && living.isAlive())
            owner = living;
        var data = display.getPersistentDataContainer();
        data.set(AGE, INTEGER, age);
        target();
        if (target != null) {
            var delta = target.getBoundingBox().getCenter().subtract(mount.position().add(0, HEIGHT, 0));
            var next = MasterSparkAim.towards(pitch, yaw, delta);
            if (pitch != next.pitch()) data.set(PITCH, FLOAT, next.pitch());
            if (yaw != next.yaw()) data.set(YAW, FLOAT, next.yaw());
            pitch = next.pitch();
            yaw = next.yaw();
        }
        cycle.tick(owner != null);
        if (cycle.phase() == MasterSparkCycle.Phase.REST) {
            beam.update(age, pitch, yaw, 0, 0, 0);
            return true;
        }
        var direction = Vec3.directionFromRotation(pitch, yaw);
        var muzzle = muzzle(direction);
        if (cycle.elapsed() == 0) {
            display.getWorld().playSound(display.getLocation(), Ids.MOD_ID + ":bagua", SoundCategory.PLAYERS, 1.6f, .85f);
            level.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF),
                    muzzle.x, muzzle.y, muzzle.z, 1, 0, 0, 0, 0);
        }
        float strength = Math.min(1, (cycle.elapsed() + 1) / 4f);
        float length = length(muzzle, direction);
        if (cycle.damagePulse() && length > 0) damage(muzzle, direction, length, strength);
        beam.update(age, pitch, yaw, cycle.charge(), strength, length);
        return true;
    }

    void clear() { beam.clear(); }

    private Vec3 muzzle(Vec3 direction) {
        return mount.position().add(0, HEIGHT, 0).add(direction.scale(OFFSET));
    }

    private void target() {
        if (owner == null) {
            target = null;
            targetCooldown = 0;
            return;
        }
        if (target != null && (!valid(target) || target.level() != level
                || mount.distanceToSqr(target) > RANGE * RANGE || !visible(target))) {
            target = null;
            targetCooldown = 0;
        }
        if (targetCooldown > 0) targetCooldown--;
        if (target != null || targetCooldown > 0) return;
        target = level.getEntitiesOfClass(LivingEntity.class, mount.getBoundingBox().inflate(RANGE), this::valid)
                .stream().filter(entity -> mount.distanceToSqr(entity) <= RANGE * RANGE)
                .sorted(Comparator.comparingDouble(mount::distanceToSqr))
                .filter(this::visible).findFirst().orElse(null);
        targetCooldown = 4;
    }

    private boolean valid(LivingEntity victim) {
        if (!(victim instanceof Mob mob) || !mob.isAlive() || mob.isSpectator() || mob == owner
                || mob.getUUID().equals(ownerId) || mob.isAlliedTo(owner)
                || mob instanceof TamableAnimal tame && tame.isTame()) return false;
        var entity = (org.bukkit.entity.LivingEntity) mob.getBukkitEntity();
        return !ReverieDreamsPlugin.getMod().getNPC().service().isNPC(entity)
                && (mob instanceof Enemy || OfudaModule.isSupernatural(entity));
    }

    private static HitResult clip(ServerLevel level, Vec3 start, Vec3 end, Entity source) {
        return level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source));
    }

    private boolean visible(LivingEntity victim) {
        var start = muzzle(Vec3.directionFromRotation(pitch, yaw));
        return clip(level, start, victim.getBoundingBox().getCenter(), mount).getType() == HitResult.Type.MISS;
    }

    private float length(Vec3 start, Vec3 direction) {
        double limit = RANGE;
        for (double d = 0; d <= limit; d += 2) {
            if (!level.hasChunkAt(BlockPos.containing(start.add(direction.scale(d))))) {
                limit = Math.max(0, d - 2);
                break;
            }
        }
        var hit = clip(level, start, start.add(direction.scale(limit)), mount);
        return (float) (hit.getType() == HitResult.Type.MISS ? limit : start.distanceTo(hit.getLocation()));
    }

    private void damage(Vec3 start, Vec3 direction, float length, float strength) {
        var type = RegistryAccess.registryAccess().getRegistry(RegistryKey.DAMAGE_TYPE).getOrThrow(DanmakuBootstrap.GENERIC);
        var source = DamageSource.builder(type).withDirectEntity(display).withCausingEntity(owner.getBukkitEntity()).build();
        var bounds = MasterSparkBeam.bounds(start, direction, length);
        for (var victim : level.getEntitiesOfClass(LivingEntity.class, bounds, this::valid)) {
            if (MasterSparkBeam.intersects(start, direction, length, victim.getBoundingBox(), strength) && visible(victim))
                ((org.bukkit.entity.LivingEntity) victim.getBukkitEntity()).damage(MasterSparkBeam.DAMAGE, source);
        }
    }
}

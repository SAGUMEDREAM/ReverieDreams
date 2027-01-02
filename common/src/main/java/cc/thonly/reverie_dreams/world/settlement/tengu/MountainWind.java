package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import cc.thonly.reverie_dreams.entity.WashiKite;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import eu.pb4.trinkets.api.TrinketsApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MountainWind {
    private MountainWind() {}

    public static boolean wearing(Player player) {
        return TrinketsApi.getAttachment(player).isEquipped(RDTenguItems.MANTLE.asItem(), true);
    }

    public static void tick(Player actor) {
        if (!(actor instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;
        if (player.getUseItem().is(RDTenguItems.SCOPE.asItem()) && player.tickCount % 10 == 0) mark(player);
        if (player.isPassenger() || player.isInWater() || player.isInLava() || player.getAbilities().flying
                || player.isSleeping() || player.onClimbable()) return;
        boolean lift = updraft(player.level(), player.blockPosition());
        if (player.tickCount % 10 == 0) {
            var spot = player.blockPosition().offset(player.getRandom().nextInt(19) - 9, 0, player.getRandom().nextInt(19) - 9);
            if (updraft(player.level(), spot)) leaves(player.level(), spot, true);
            else if (inVillage(player.level(), spot) && gust(player.level()) && player.level().hasChunkAt(spot)
                    && player.level().canSeeSky(spot) && player.level().isEmptyBlock(spot.above(3)))
                leaves(player.level(), spot.above(3), false);
        }
        if (player.isFallFlying()) {
            if (lift && !player.isShiftKeyDown()) boost(player, Direction.UP, 0.08, 0.7);
            return;
        }
        if (player.onGround() || !player.getLastClientInput().jump() || player.isShiftKeyDown()
                || player.getItemBySlot(EquipmentSlot.CHEST).has(DataComponents.GLIDER)) return;
        var slot = TrinketsApi.getAttachment(player).findFirst(RDTenguItems.MANTLE.asItem(), true).orElse(null);
        if (slot == null || slot.get().getDamageValue() >= slot.get().getMaxDamage() - 1) return;
        Vec3 motion = player.getKnownMovement();
        if (!lift && motion.y > 0) return;
        Vec3 forward = player.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 drift = motion.multiply(.91, 0, .91).add(forward.scale(.065));
        if (drift.lengthSqr() > .36) drift = drift.normalize().scale(.6);
        player.setDeltaMovement(drift.x, lift ? .31 : -.105, drift.z);
        player.hurtMarked = true;
        player.fallDistance = 0;
        if (lift && player.tickCount % 6 == 0) leaves(player.level(), player.blockPosition(), true);
        if (player.tickCount % 40 == 0 && !player.hasInfiniteMaterials()) {
            var stack = slot.get().copy();
            stack.hurtWithoutBreaking(1, player);
            slot.set(stack);
        }
    }

    private static void mark(ServerPlayer player) {
        var start = player.getEyePosition();
        var ray = player.getLookAngle().scale(96);
        var stop = player.level().clip(new ClipContext(start, start.add(ray), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(player, start, stop, new AABB(start, stop).inflate(1),
                e -> e instanceof LivingEntity && !e.isSpectator() && e.isAlive() && !e.isInvisibleTo(player),
                start.distanceToSqr(stop));
        if (hit != null && hit.getEntity() instanceof LivingEntity target)
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, false), player);
    }

    // Sample authored terrain, not live chunks. Wind follows the lees of ridges and ravines.
    public static boolean updraft(ServerLevel level, BlockPos pos) {
        int x = pos.getX(), z = pos.getZ();
        if (!(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator gen)) return false;
        boolean settlement = x >= 4436 && x < 5436 && z >= 4774 && z < 5734;
        // Same Nine Heaven Waterfall catchment as GensokyoWaterfallTrees.
        long dx = x - 5490L, dz = z - 5100L;
        if (!settlement && dx*dx + dz*dz > 650L*650L) return false;
        var map = gen.mapData();
        if (!map.id().equals(GensokyoChunkGenerator.DEFAULT_MAP)) return false;
        if (!map.contains(x - 9, z - 9) || !map.contains(x + 9, z + 9)) return false;
        int surface = map.heightAt(x, z);
        if (pos.getY() < surface || pos.getY() > surface + 46) return false;
        int high = Math.max(Math.max(map.heightAt(x-9,z), map.heightAt(x+9,z)),
                Math.max(map.heightAt(x,z-9), map.heightAt(x,z+9)));
        return high - surface >= 6 && level.hasChunkAt(pos) && level.canSeeSky(pos);
    }

    public static boolean inVillage(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator gen
                && gen.mapData().id().equals(GensokyoChunkGenerator.DEFAULT_MAP)
                && pos.getX() >= 4436 && pos.getX() < 5436 && pos.getZ() >= 4774 && pos.getZ() < 5734
                && gen.mapData().contains(pos.getX(), pos.getZ())
                && Math.abs(pos.getY() - gen.mapData().heightAt(pos.getX(), pos.getZ())) < 48;
    }

    public static boolean gust(ServerLevel level) {
        long t = level.getGameTime();
        return level.isThundering() || Math.sin(t / 67.0) + .45 * Math.sin(t / 29.0) > (level.isRaining() ? -.4 : .25);
    }

    private static void leaves(ServerLevel level, BlockPos p, boolean rising) {
        double angle = level.getGameTime() / 570.0;
        for (int i = 0; i < (rising ? 3 : 1); i++) {
            double speed = .045 + level.getRandom().nextDouble() * .06;
            int color = level.getRandom().nextBoolean() ? 0xFEC74B26 : 0xFEEA9231;
            level.sendParticles(ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, color),
                    p.getX() + level.getRandom().nextDouble(), p.getY() + i, p.getZ() + level.getRandom().nextDouble(),
                    0, Math.cos(angle) * speed, rising ? .16 : -.018, Math.sin(angle) * speed, 1);
        }
    }

    public static void jet(ServerLevel level, BlockPos origin, Direction face) {
        BlockPos end = origin;
        for (int i = 1; i <= 9; i++) {
            var next = origin.relative(face, i);
            if (!level.hasChunkAt(next) || !level.getBlockState(next).getCollisionShape(level, next).isEmpty()) break;
            end = next;
        }
        if (end.equals(origin)) return;
        var box = new AABB(origin.relative(face)).minmax(new AABB(end));
        for (var e : level.getEntities((Entity) null, box, e -> (e instanceof LivingEntity || e instanceof ItemEntity || e instanceof WashiKite)
                && !e.isSpectator() && !e.isPassenger() && !e.isShiftKeyDown())) {
            boost(e, face, .26, e instanceof ItemEntity ? .85 : .65);
        }
        if (level.getGameTime() % 4 == 0) {
            var c = Vec3.atCenterOf(origin.relative(face));
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 0, face.getStepX(), face.getStepY(), face.getStepZ(), .32);
        }
    }

    private static void boost(Entity e, Direction face, double acceleration, double limit) {
        Vec3 unit = Vec3.atLowerCornerOf(face.getUnitVec3i());
        Vec3 motion = e instanceof ServerPlayer ? e.getKnownMovement() : e.getDeltaMovement();
        double speed = motion.dot(unit);
        if (speed < limit) {
            e.setDeltaMovement(motion.add(unit.scale(Math.min(limit - speed, acceleration))));
            e.hurtMarked = true;
        }
        if (face == Direction.UP) e.fallDistance = 0;
    }
}

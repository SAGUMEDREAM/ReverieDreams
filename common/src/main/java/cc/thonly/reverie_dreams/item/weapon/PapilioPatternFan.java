package cc.thonly.reverie_dreams.item.weapon;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.item.base.SwordItem;
import cc.thonly.reverie_dreams.registry.tag.RDBlockTags;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuMath;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotion;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.MotionSegment;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.entity.npc.AbstractNPCEntity;
import cc.thonly.reverie_dreams.registry.content.ItemColor;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;

public class PapilioPatternFan extends SwordItem {
    private static final double RANGE = 32;
    private static final String TRAIL_MARKER = "reverie_dreams:papilio_trail";
    private static final double ASSIST_SLOPE = Math.tan(Math.toRadians(5));
    private static final ItemColor[] COLORS = {ItemColor.LIGHT_BLUE, ItemColor.PURPLE, ItemColor.PINK,
            ItemColor.WHITE, ItemColor.MAGENTA, ItemColor.ORANGE, ItemColor.YELLOW};
    public static final ToolMaterial PAPILIO_PATTERN_FAN = new ToolMaterial(RDBlockTags.EMPTY, 370, 8.0f, 5f, 10, ItemTags.WOOL);

    public PapilioPatternFan(float attackDamage, float attackSpeed, Properties settings) {
        super(PAPILIO_PATTERN_FAN, attackDamage, attackSpeed, settings);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel world) || !(player instanceof ServerPlayer caster)) return InteractionResult.SUCCESS;
        ItemStack fan = caster.getItemInHand(hand);
        if (caster.getCooldowns().isOnCooldown(fan)) return InteractionResult.FAIL;
        Vec3 start = caster.getEyePosition();
        Vec3 target = aim(world, caster, start);
        Vec3 flight = target.subtract(start);
        if (flight.lengthSqr() < 0.01) return InteractionResult.FAIL;
        Vec3 forward = flight.normalize();
        Vec3 right = forward.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1.0E-6) right = Vec3.directionFromRotation(0, caster.getYRot() + 90);
        right = right.normalize();
        Vec3 up = right.cross(forward).normalize();
        int ticks = Math.clamp((int)Math.ceil(flight.length() / 1.45), 6, 23);
        double width = Math.min(3.8, flight.length() * 0.17);
        boolean fired = false;
        for (int i = 0; i < COLORS.length; i++) {
            double lane = (i - 3) / 3.0;
            Vec3 arch = right.scale(width * lane).add(up.scale(width * (0.14 + 0.52 * Math.sin(Math.PI * Math.abs(lane)))));
            DanmakuMotion motion = wingMotion(start, flight, arch, ticks);
            ItemStack sprite = DanmakuTypes.withColor(DanmakuTypes.BUTTERFLY, COLORS[i]).create();
            CustomData.update(DataComponents.CUSTOM_DATA, sprite, tag -> tag.putBoolean(TRAIL_MARKER, true));
            var butterfly = new DanmakuEntity(caster, start.x, start.y, start.z, world, sprite);
            butterfly.setPlayerTrajectoryFlight(null);
            butterfly.setImpactFilter(entity -> canStrike(caster, entity));
            butterfly.setDanmakuProperties(butterfly.getDanmakuProperties().withDamage(4f));
            butterfly.setDuration(ticks);
            butterfly.setNoGravity(true);
            float[] angles = DanmakuMath.pitchYaw(Vec3.ZERO, motion.velocity());
            butterfly.shootFromRotation(angles[0], angles[1], 0, (float)motion.velocity().length(), 0);
            butterfly.setDanmakuMotion(motion);
            if (world.addFreshEntity(butterfly)) fired = true;
        }
        if (!fired) return InteractionResult.FAIL;
        caster.getCooldowns().addCooldown(fan, 60);
        world.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.35f);
        return InteractionResult.SUCCESS_SERVER;
    }

    public static boolean hasTrail(ItemStack sprite) {
        var data = sprite.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBooleanOr(TRAIL_MARKER, false);
    }

    // Constant acceleration traces a parabola whose midpoint is offset by arch and whose ends coincide.
    static DanmakuMotion wingMotion(Vec3 start, Vec3 flight, Vec3 arch, int ticks) {
        double inertia = 0.99F; // ThrowableProjectile applies air drag before each displacement.
        Vec3 a = arch.scale(-8.0 / (ticks * ticks * inertia));
        Vec3 v = flight.scale(1.0 / (ticks * inertia)).subtract(a.scale((ticks + 1) * 0.5));
        return DanmakuMotion.of(v, 0, 0, List.of(MotionSegment.accelerateVector(0, a, ticks))).withOrigin(start);
    }

    static Vec3 aim(ServerLevel level, ServerPlayer caster, Vec3 start) {
        var locked = DanmakuCombat.target(caster);
        if (locked != null && start.distanceToSqr(locked.getBoundingBox().getCenter()) <= RANGE * RANGE) {
            return locked.getBoundingBox().getCenter();
        }
        Vec3 look = caster.getLookAngle();
        Vec3 end = level.clip(new ClipContext(start, start.add(look.scale(RANGE)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, caster)).getLocation();
        double range = start.distanceTo(end);
        double directDistance = Double.POSITIVE_INFINITY;
        double bestSlope = ASSIST_SLOPE * ASSIST_SLOPE;
        Vec3 direct = null;
        Vec3 assisted = end;
        AABB search = new AABB(start, end).inflate(range * ASSIST_SLOPE);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, search, e -> canStrike(caster, e))) {
            var box = entity.getBoundingBox();
            Vec3 hit = box.contains(start) ? start : box.clip(start, end).orElse(null);
            if (hit != null && start.distanceToSqr(hit) < directDistance) {
                directDistance = start.distanceToSqr(hit);
                direct = start.add(look.scale(Math.min(range, Math.sqrt(directDistance) + 0.18)));
            }
            if (direct != null || !(entity instanceof Enemy)) continue;
            Vec3 center = box.getCenter();
            Vec3 offset = center.subtract(start);
            double depth = offset.dot(look);
            if (depth <= 0 || offset.lengthSqr() > range * range) continue;
            double slope = offset.subtract(look.scale(depth)).lengthSqr() / (depth * depth);
            if (slope >= bestSlope || level.clip(new ClipContext(start, center, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, caster)).getType() != HitResult.Type.MISS) continue;
            bestSlope = slope;
            assisted = center;
        }
        return direct != null ? direct : assisted;
    }

    private static boolean canStrike(ServerPlayer caster, Entity target) {
        if (!(target instanceof LivingEntity) || !target.isAlive() || !target.isPickable() || target.isSpectator()
                || target == caster || caster.isAlliedTo(target)) return false;
        if (target instanceof Player other && (other.isCreative() || !caster.canHarmPlayer(other))) return false;
        Entity owner = target instanceof TamableAnimal pet ? pet.getOwner()
                : target instanceof AbstractNPCEntity npc ? npc.getOwner() : null;
        return owner == null || owner != caster && !caster.isAlliedTo(owner);
    }
}

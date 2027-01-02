package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.entity.CrowTengu;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidents;
import cc.thonly.reverie_dreams.world.settlement.TenguSecurity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

/** The parcel stays in the outbox until touchdown. No chunk tickets, inventory snapshots
 * for delivery, or item-bearing entities that can be duplicated on unload. */
public final class TenguPost extends Goal {
    private static final int RANGE = 64;
    private static final Map<ServerPlayer, Address> LINKS = new WeakHashMap<>();
    private record Address(BlockPos pos, long expires, ResourceKey<Level> level) {}
    private final CrowTengu crow;
    private TenguStationEntity from, to;
    private ItemStack sample = ItemStack.EMPTY;
    private int slot, leg;
    private NewspaperDelivery subscription;
    private long deadline;
    private Vec3 home;
    private double cruise;
    private boolean flying;

    public TenguPost(CrowTengu crow) {
        this.crow = crow;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }
    public boolean inFlight() { return flying; }

    public static void link(ServerPlayer player, TenguStationEntity box) {
        var level = player.level();
        String message = "denied";
        if (player.getUUID().equals(box.owner())) {
            var first = LINKS.remove(player);
            var pos = box.getBlockPos();
            if (first == null || first.expires < level.getGameTime() || !first.level.equals(level.dimension())) {
                LINKS.put(player, new Address(pos, level.getGameTime() + 1200, level.dimension()));
                message = "first";
            } else if (first.pos.distSqr(pos) <= RANGE * RANGE && level.hasChunkAt(first.pos)
                    && level.getBlockEntity(first.pos) instanceof TenguStationEntity sender && sender.job == TenguStation.Job.POST
                    && player.getUUID().equals(sender.owner())) {
                sender.address(sender == box ? null : pos);
                message = sender == box ? "clear" : "linked";
            }
        }
        player.sendOverlayMessage(Component.translatable("tengu.reverie_dreams." + message));
    }

    static void dispatch(ServerLevel level, TenguStationEntity source) {
        var pos = source.getBlockPos();
        var dest = source.destination();
        int reach = source.owner() == null ? 128 : RANGE;
        if (dest == null || dest.equals(pos) || dest.distSqr(pos) > reach * reach || !level.isPositionEntityTicking(dest)
                || !(level.getBlockEntity(dest) instanceof TenguStationEntity target) || target.job != TenguStation.Job.POST
                || !Objects.equals(source.owner(), target.owner())) return;
        int i = source.find(false, s -> !source.subscribed || !NewspaperDelivery.coin(s));
        if (i < 0) return;
        send(level, source, target, i, null);
    }

    static boolean send(ServerLevel level, TenguStationEntity source, TenguStationEntity target,
                        int i, NewspaperDelivery subscription) {
        if (source.reserved(level.getGameTime()) || subscription != null && target.reserved(level.getGameTime())) return false;
        var pos = source.getBlockPos();
        var nearby = level.getEntitiesOfClass(CrowTengu.class, new AABB(pos).inflate(source.owner() == null ? 26 : 10));
        nearby.sort(Comparator.comparingDouble(c -> c.blockPosition().distSqr(pos)));
        for (CrowTengu mob : nearby) {
            var task = mob.postFlight();
            if (task.from != null || !task.available() || !level.isPositionEntityTicking(mob.blockPosition())) continue;
            var local = TenguResidents.resident(mob);
            if (mob.isTame() ? mob.getOwner() == null || !mob.getOwner().getUUID().equals(source.owner())
                    : local == null || local.slot().role().merchant()
                    || source.owner() == null && local.slot().role() != TenguResidentData.Role.RESIDENT) continue;
            source.reserve(mob.getUUID(), level.getGameTime());
            task.from = source;
            task.to = target;
            task.slot = i;
            task.subscription = subscription;
            if (subscription != null) target.reserve(mob.getUUID(), level.getGameTime());
            else task.sample = source.getItem(i).copyWithCount(1);
            task.deadline = level.getGameTime() + 80;
            return true;
        }
        return false;
    }

    private boolean available() {
        return crow.isAlive() && !crow.isLeashed() && !crow.isOrderedToSit() && !crow.isPassenger()
                && !crow.isSleeping() && !crow.isInWater() && !crow.isOnFire() && crow.getTarget() == null
                && !crow.settlementTradeSession().isActive() && !TenguSecurity.nearbyAlert(crow);
    }
    private boolean valid() {
        return from != null && from.assigned(crow.getUUID()) && crow.level() instanceof ServerLevel level && level.getGameTime() < deadline
                && !from.isRemoved() && !to.isRemoved() && level.isPositionEntityTicking(from.getBlockPos())
                && level.isPositionEntityTicking(to.getBlockPos()) && level.getBlockEntity(from.getBlockPos()) == from
                && level.getBlockEntity(to.getBlockPos()) == to && available()
                && (subscription == null ? to.getBlockPos().equals(from.destination())
                : to.assigned(crow.getUUID()) && subscription.valid(to) && from.owner() == null);
    }
    @Override public boolean canUse() {
        if (from == null) return false;
        if (!valid()) { stop(); return false; }
        return true;
    }
    @Override public boolean canContinueToUse() {
        return flying && crow.level().getGameTime() < deadline && (leg >= 4 ? available() : valid());
    }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void start() {
        home = crow.position();
        cruise = Math.max(Math.max(home.y, from.getBlockPos().getY()), to.getBlockPos().getY()) + 4;
        if (from.owner() == null) {
            var level = (ServerLevel) crow.level();
            var a = Vec3.atCenterOf(from.getBlockPos());
            var b = Vec3.atCenterOf(to.getBlockPos());
            if (!clearance(level, home, a) || !clearance(level, a, b)) { deadline = 0; return; }
        }
        // A grounded courier approaching diagonally clips the front lip of the box.
        // Rise in the launch column and line up over the box before descending.
        Vec3 pickup = Vec3.atBottomCenterOf(from.getBlockPos().above());
        leg = home.distanceToSqr(pickup) < .04 ? 0 : -2;
        deadline = crow.level().getGameTime() + 1100;
        flying = true;
        crow.getNavigation().stop();
    }
    // Scan the actual flight corridor, including eaves at the edges of the crow's hitbox.
    private boolean clearance(ServerLevel level, Vec3 a, Vec3 b) {
        int n = Math.max(1, (int)Math.ceil(a.distanceTo(b) * 2));
        double margin = crow.getBbWidth() / 2.0 + .2;
        for (int i = 0; i <= n; i++) {
            var p = a.lerp(b, (double)i / n);
            for (var column : BlockPos.betweenClosed(BlockPos.containing(p.x-margin,p.y,p.z-margin),
                    BlockPos.containing(p.x+margin,p.y,p.z+margin))) {
                if (!level.hasChunkAt(column)) return false;
                var roof = level.getHeight(Heightmap.Types.MOTION_BLOCKING,
                        column.getX(), column.getZ());
                cruise = Math.max(cruise, roof + 2);
            }
        }
        return true;
    }

    @Override public void tick() {
        if (!flying) return;
        var level = (ServerLevel) crow.level();
        Vec3 pickup = Vec3.atBottomCenterOf(from.getBlockPos().above());
        Vec3 landing = Vec3.atBottomCenterOf(to.getBlockPos().above());
        var target = switch (leg) {
            case -2 -> home.with(Direction.Axis.Y, cruise);
            case -1 -> pickup.with(Direction.Axis.Y, cruise);
            case 0 -> pickup;
            case 1 -> pickup.with(Direction.Axis.Y, cruise);
            case 2 -> landing.with(Direction.Axis.Y, cruise);
            case 3 -> landing;
            case 4 -> landing.with(Direction.Axis.Y, cruise);
            case 5 -> home.with(Direction.Axis.Y, cruise);
            default -> home;
        };
        var delta = target.subtract(crow.position());
        if (delta.lengthSqr() < .04) {
            crow.setDeltaMovement(Vec3.ZERO);
            crow.setNoGravity(true);
            int count = leg != 3 ? 0 : subscription != null ? 1 : Math.min(8, from.getItem(slot).getCount());
            if (leg == 3 && valid() && (subscription != null ? subscription.deliver(level, to)
                    : (!from.subscribed || !NewspaperDelivery.coin(sample))
                    && ItemStack.isSameItemSameComponents(from.getItem(slot), sample)
                    && from.transfer(slot, count, to, true))) {
                if (to.owner() == null) Newsroom.record(level, to.getBlockPos(), Newsroom.Event.DELIVERY, count);
                level.playSound(null, to.getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, .7f, .9f);
                TenguWork.supply(level, to);
            }
            if (++leg > 6) deadline = 0;
            return;
        }
        Vec3 step = delta.normalize().scale(Math.min(delta.length(),
                MountainWind.updraft(level, crow.blockPosition()) ? .52 : .39));
        if (!level.isPositionEntityTicking(BlockPos.containing(crow.position().add(step.scale(3))))
                || !level.noCollision(crow, crow.getBoundingBox().move(step))) {
            if (leg < 0) deadline = 0;
            else if (leg < 4) leg = 5;
            else deadline = 0;
            return;
        }
        crow.setNoGravity(true);
        crow.getLookControl().setLookAt(target.x, target.y, target.z);
        crow.setDeltaMovement(step);
        crow.fallDistance = 0;
        if (leg >= 1 && leg <= 3 && crow.tickCount % 6 == 0)
            level.sendParticles(ParticleTypes.CLOUD, crow.getX(), crow.getY(), crow.getZ(), 1, .08,.05,.08,.01);
    }
    @Override public void stop() {
        if (flying) {
            crow.setNoGravity(crow.isTame() && !crow.isOrderedToSit());
            crow.setDeltaMovement(Vec3.ZERO);
        }
        flying = false;
        if (from != null) from.release(crow.getUUID());
        if (subscription != null && to != null) to.release(crow.getUUID());
        subscription = null;
        from = to = null;
        sample = ItemStack.EMPTY;
    }
}

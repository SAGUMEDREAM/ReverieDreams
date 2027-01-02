package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.momirealms.craftengine.bukkit.api.BukkitAdaptor;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.util.BlockStateUtils;
import net.momirealms.craftengine.bukkit.util.LocationUtils;
import net.momirealms.craftengine.core.block.ImmutableBlockState;
import net.momirealms.craftengine.core.block.entity.BlockEntity;
import net.momirealms.craftengine.core.block.entity.BlockEntityController;
import net.momirealms.craftengine.core.block.entity.tick.BlockEntityTicker;
import net.momirealms.craftengine.core.world.BlockPos;
import net.momirealms.craftengine.core.world.CEWorld;
import net.momirealms.craftengine.libraries.nbt.CompoundTag;
import net.momirealms.craftengine.proxy.minecraft.world.level.LevelProxy;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One marker per CE block entity. Game time continues while the chunk is unloaded. */
public final class OfudaController extends BlockEntityController {
    private static final String KEY = Ids.MOD_ID + ":ofuda";
    private static int loadedWards;
    private static final int WARD_RADIUS = 8;
    private static final int ALARM_RADIUS = 6;
    private final OfudaBlock definition;
    private UUID owner;
    private UUID channel;
    private long placedAt;
    private long expiresAt;
    private long alarmEndsAt;
    private boolean loaded;
    private CompoundTag unknown;

    OfudaController(BlockEntity entity, OfudaBlock definition) {
        super(entity);
        this.definition = definition;
    }

    public static OfudaController at(Block block) {
        if (!block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) return null;
        var entity = BukkitAdaptor.adapt(block.getWorld()).storageWorld().getBlockEntityAtIfLoaded(
                new BlockPos(block.getX(), block.getY(), block.getZ()));
        return entity == null ? null : entity.controller.get(OfudaController.class, 0);
    }

    private World world() { return (World) blockEntity.world.world().platformWorld(); }
    private Location center() {
        var pos = blockEntity.pos;
        return new Location(world(), pos.x() + .5, pos.y() + .5, pos.z() + .5);
    }

    public String kind() { return definition.kind.path; }
    public UUID owner() { return owner; }
    public UUID channel() { return channel; }
    public long placedAt() { return placedAt; }
    public long expiresAt() { return expiresAt; }
    public long alarmEndsAt() { return alarmEndsAt; }
    public boolean active() {
        return loaded && owner != null && unknown == null && world().getGameTime() < expiresAt;
    }

    void initialize(UUID owner, UUID channel) {
        if (this.owner != null || unknown != null) throw new IllegalStateException("Already initialized ofuda");
        this.owner = owner;
        this.channel = channel;
        placedAt = world().getGameTime();
        expiresAt = placedAt + definition.kind.lifetime();
        blockEntity.world.blockEntityChanged(blockEntity.pos);
    }

    /** Read loaded chunk storage only. Neither mob targeting nor route searches may load chunks. */
    private static List<OfudaController> nearby(Location at, Ofuda kind, int radius) {
        int cx = at.getBlockX(), cz = at.getBlockZ();
        var storage = BukkitAdaptor.adapt(at.getWorld()).storageWorld();
        var result = new ArrayList<OfudaController>();
        for (int x = (cx - radius) >> 4; x <= (cx + radius) >> 4; x++) {
            for (int z = (cz - radius) >> 4; z <= (cz + radius) >> 4; z++) {
                var chunk = storage.getChunkAtIfLoaded(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.blockEntities()) {
                    var paper = entity.controller.get(OfudaController.class, 0);
                    if (paper != null && paper.definition.kind == kind && paper.active()) result.add(paper);
                }
            }
        }
        return result;
    }

    static boolean protects(Location target) {
        for (var marker : nearby(target, Ofuda.WARD, WARD_RADIUS)) {
            if (marker.center().distanceSquared(target) <= WARD_RADIUS * WARD_RADIUS) return true;
        }
        return false;
    }

    static List<OfudaRoute.Marker> markers(Location at, UUID route) {
        var result = new ArrayList<OfudaRoute.Marker>();
        int radius = OfudaRoute.RADIUS;
        for (var marker : nearby(at, Ofuda.GUIDANCE, radius)) {
            if (!route.equals(marker.channel)) continue;
            var pos = marker.blockEntity.pos;
            var point = new OfudaRoute.Marker(pos.x(), pos.y(), pos.z(), marker.placedAt);
            if (point.near(at.getBlockX(), at.getBlockY(), at.getBlockZ()))
                result.add(point);
        }
        return result;
    }

    static boolean hasWards() { return loadedWards > 0; }

    @Override public void onLoad() {
        if (!loaded && definition.kind == Ofuda.WARD) loadedWards++;
        loaded = true;
    }

    @Override public void onUnload() {
        if (loaded && definition.kind == Ofuda.WARD) loadedWards--;
        loaded = false;
    }

    @Override public void onRemove() { onUnload(); }

    @Override public <C extends BlockEntityController> BlockEntityTicker<C> createBlockEntityTicker(
            CEWorld world, ImmutableBlockState state) {
        return createTickerHelper((BlockEntityTicker<OfudaController>) (w, pos, current, controller) -> controller.tick());
    }

    private void tick() {
        if (!loaded || unknown != null || !OfudaModule.enabled()) return;
        long now = world().getGameTime();
        if (owner == null || now >= expiresAt || alarmEndsAt > 0 && now >= alarmEndsAt) {
            var block = center().getBlock();
            if (at(block) == this) {
                var state = blockEntity.blockState();
                if (CraftEngineBlocks.remove(block) && alarmEndsAt > 0) notifySupport(state);
            }
            return;
        }
        if (definition.kind == Ofuda.GUIDANCE || alarmEndsAt > 0 || Math.floorMod(now + blockEntity.pos.asLong(), 10) != 0)
            return;
        var center = center();
        var source = world().getEntity(owner) instanceof LivingEntity living ? living : null;
        int radius = definition.kind == Ofuda.WARD ? WARD_RADIUS : ALARM_RADIUS;
        for (var mob : world().getNearbyEntitiesByType(Mob.class, center, radius + .5)) {
            if (mob.getLocation().distanceSquared(center) > radius * radius || !OfudaEffects.hostile(mob, source)) continue;
            if (definition.kind == Ofuda.ALARM) {
                trigger(center, now);
                return;
            }
            if (OfudaEffects.boss(mob)) continue;
            mob.setTarget(null);
            flee(mob, center);
        }
    }

    private static void flee(Mob mob, Location center) {
        var delta = mob.getLocation().subtract(center).toVector().setY(0);
        if (delta.lengthSquared() < 1.e-8) delta.setX(1);
        delta.normalize().multiply(12);
        for (double radians : new double[]{0, .75, -.75}) {
            var goal = mob.getLocation().add(delta.clone().rotateAroundY(radians));
            if (!goal.isChunkLoaded()) continue;
            var path = mob.getPathfinder().findPath(goal);
            if (path != null && path.getFinalPoint() != null
                    && path.getFinalPoint().distanceSquared(center) > mob.getLocation().distanceSquared(center)
                    && mob.getPathfinder().moveTo(path, 1.25)) break;
        }
    }

    private void trigger(Location center, long now) {
        var state = blockEntity.blockState();
        var block = center.getBlock();
        if (at(block) != this) return;
        alarmEndsAt = now + 20;
        blockEntity.world.blockEntityChanged(blockEntity.pos);
        block.setBlockData(CraftEngineBlocks.getBukkitBlockData(state.with(definition.powered, true)), true);
        notifySupport(state);
        center.getWorld().playSound(center, Sound.BLOCK_BELL_USE, SoundCategory.BLOCKS, 1.5f, 1.5f);
        center.getWorld().spawnParticle(Particle.FLAME, center, 8, .15, .15, .15, .01);
    }

    private void notifySupport(ImmutableBlockState state) {
        var support = blockEntity.pos.relative(state.get(definition.facing).opposite());
        LevelProxy.INSTANCE.updateNeighborsAt(blockEntity.world.world().minecraftWorld(), LocationUtils.toBlockPos(support),
                BlockStateUtils.getBlockOwner(state.customBlockState().minecraftState()));
    }

    @Override public void saveCustomData(CompoundTag outer) {
        if (unknown != null) { outer.put(KEY, unknown.copy()); return; }
        if (owner == null) return;
        var data = new CompoundTag();
        data.putInt("schema", 1);
        data.putString("owner", owner.toString());
        data.putString("channel", channel.toString());
        data.putLong("placed", placedAt);
        data.putLong("expires", expiresAt);
        data.putLong("alarmEnds", alarmEndsAt);
        outer.put(KEY, data);
    }

    @Override public void loadCustomData(CompoundTag outer) {
        var data = outer.getCompound(KEY);
        if (data == null || data.isEmpty()) return;
        try {
            if (data.getInt("schema", -1) != 1) throw new IllegalArgumentException();
            owner = UUID.fromString(data.getString("owner", ""));
            channel = UUID.fromString(data.getString("channel", ""));
            placedAt = data.getLong("placed", -1);
            expiresAt = data.getLong("expires", -1);
            alarmEndsAt = data.getLong("alarmEnds", 0);
            if (placedAt < 0 || expiresAt <= placedAt || alarmEndsAt < 0) throw new IllegalArgumentException();
            unknown = null;
        } catch (IllegalArgumentException invalid) {
            unknown = data.copy();
            owner = null;
            LoggerFactory.getLogger(OfudaController.class).warn("Preserving unknown ofuda data at {}", blockEntity.pos);
        }
    }
}

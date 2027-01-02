package cc.thonly.reverie_dreams.block.entity;

import cc.thonly.reverie_dreams.block.props.PlacedOfudaBlock;
import cc.thonly.reverie_dreams.item.prop.ExorcismPaperItem;
import cc.thonly.reverie_dreams.item.prop.OfudaEffects;
import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

public final class PlacedOfudaBlockEntity extends BlockEntity {
    public static final int WARD_RADIUS = 8;
    public static final int ALARM_RADIUS = 6;
    private UUID owner;
    private UUID channel;
    private long placedAt;
    private long expiresAt;
    private long alarmEndsAt;

    public PlacedOfudaBlockEntity(BlockPos pos, BlockState state) { super(RDBlockEntityTypes.PLACED_OFUDA.get(), pos, state); }
    public void initialize(UUID owner, UUID channel) {
        this.owner = owner;
        this.channel = channel;
        placedAt = level.getGameTime();
        expiresAt = placedAt + (kind() == PlacedOfudaBlock.Kind.GUIDANCE ? 48000 : 24000);
        setChanged();
    }
    public PlacedOfudaBlock.Kind kind() { return ((PlacedOfudaBlock) getBlockState().getBlock()).kind(); }
    public UUID channel() { return channel; }
    public long placedAt() { return placedAt; }
    public long expiresAt() { return expiresAt; }
    public boolean active() { return owner != null && level != null && expiresAt > level.getGameTime() && !isRemoved(); }

    public static boolean protects(Mob mob, LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level) || ExorcismPaperItem.isBoss(mob)
                || !OfudaEffects.hostile(mob, target)) return false;
        BlockPos center = target.blockPosition();
        for (int x = (center.getX() - WARD_RADIUS) >> 4; x <= (center.getX() + WARD_RADIUS) >> 4; x++)
            for (int z = (center.getZ() - WARD_RADIUS) >> 4; z <= (center.getZ() + WARD_RADIUS) >> 4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values())
                    if (entity instanceof PlacedOfudaBlockEntity paper && paper.kind() == PlacedOfudaBlock.Kind.WARD
                            && paper.active() && Vec3.atCenterOf(paper.getBlockPos()).distanceToSqr(target.position()) <= WARD_RADIUS * WARD_RADIUS) return true;
            }
        return false;
    }

    public static void tick(Level world, BlockPos pos, BlockState state, PlacedOfudaBlockEntity ofuda) {
        if (!(world instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (!ofuda.active() || ofuda.alarmEndsAt > 0 && now >= ofuda.alarmEndsAt) {
            level.removeBlock(pos, false);
            return;
        }
        // Spread scans across ticks; no marker forces its chunk or neighboring chunks to load.
        if (Math.floorMod(now + pos.asLong(), 10) != 0 || ofuda.kind() == PlacedOfudaBlock.Kind.GUIDANCE || ofuda.alarmEndsAt > 0) return;
        LivingEntity owner = level.getEntity(ofuda.owner) instanceof LivingEntity living ? living : null;
        Vec3 center = Vec3.atCenterOf(pos);
        int radius = ofuda.kind() == PlacedOfudaBlock.Kind.WARD ? WARD_RADIUS : ALARM_RADIUS;
        var targets = level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(radius),
                mob -> OfudaEffects.hostile(mob, owner) && mob.distanceToSqr(center) <= radius * radius
                        && (ofuda.kind() != PlacedOfudaBlock.Kind.WARD || !ExorcismPaperItem.isBoss(mob)));
        if (targets.isEmpty()) return;
        if (ofuda.kind() == PlacedOfudaBlock.Kind.ALARM) {
            ofuda.alarmEndsAt = now + 20;
            ofuda.setChanged();
            level.setBlock(pos, state.setValue(PlacedOfudaBlock.POWERED, true), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.5F, 1.5F);
            level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 8, 0.15, 0.15, 0.15, 0.01);
        } else for (Mob mob : targets) {
            mob.setTarget(null);
            Vec3 escape = mob instanceof PathfinderMob walker
                    ? DefaultRandomPos.getPosAway(walker, 12, 5, center) : null;
            if (escape != null) mob.getNavigation().moveTo(escape.x, escape.y, escape.z, 1.25);
        }
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (owner != null) output.putString("Owner", owner.toString());
        if (channel != null) output.putString("Channel", channel.toString());
        output.putLong("PlacedAt", placedAt);
        output.putLong("ExpiresAt", expiresAt);
        output.putLong("AlarmEndsAt", alarmEndsAt);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        owner = uuid(input.getStringOr("Owner", ""));
        channel = uuid(input.getStringOr("Channel", ""));
        placedAt = input.getLongOr("PlacedAt", 0);
        expiresAt = input.getLongOr("ExpiresAt", 0);
        alarmEndsAt = input.getLongOr("AlarmEndsAt", 0);
    }
    public static UUID uuid(String text) {
        try { return UUID.fromString(text); } catch (IllegalArgumentException ignored) { return null; }
    }
}

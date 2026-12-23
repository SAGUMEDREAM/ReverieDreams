package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.block.base.SeatBlock;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

@SuppressWarnings({"resource", "RedundantMethodOverride"})
public class SeatEntity extends Entity {
    private int liveTick = 3;
    private int checkTick = 5;
    private BlockPos seatBlockPos;

    /** Lowered cushions can have their riding origin in the supporting block below. */
    public BlockPos seatBlockPos() {
        return seatBlockPos == null ? blockPosition() : seatBlockPos;
    }

    public void setSeatBlockPos(BlockPos pos) {
        this.seatBlockPos = pos.immutable();
    }

    public SeatEntity(Level level) {
        super(RDEntityTypes.SEAT.value(), level);
    }

    public SeatEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(Vec3.ZERO);
        tickSeatLifecycle();
    }

    /** The server owns seat lifetime; client passenger/host packets may arrive later. */
    private void tickSeatLifecycle() {
        if (this.level().isClientSide()) return;
        if (this.liveTick >= 0) {
            this.liveTick--;
        }

        if (this.liveTick < 0 && this.getPassengers().isEmpty()) {
            this.discard();
            return;
        }

        if (--this.checkTick <= 0) {
            this.checkTick = 5;

            BlockPos pos = this.seatBlockPos();
            if (!(this.level().getBlockState(pos).getBlock() instanceof SeatBlock)) {
                this.discard();
                return;
            }
        }

    }

    @Override
    public void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (this.level().isClientSide()) return;

        BlockPos pos = this.seatBlockPos();
        BlockState state = this.level().getBlockState(pos);

        if (state.getBlock() instanceof SeatBlock && state.hasProperty(SeatBlock.OCCUPIED)) {
            this.level().setBlock(
                    pos,
                    state.setValue(SeatBlock.OCCUPIED, false),
                    Block.UPDATE_ALL
            );
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {

    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        seatBlockPos = input.read("seat_block_pos", BlockPos.CODEC).orElse(null);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        if (seatBlockPos != null) output.store("seat_block_pos", BlockPos.CODEC, seatBlockPos);
    }
}

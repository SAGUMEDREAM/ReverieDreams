package cc.thonly.reverie_dreams.block.entity;

import cc.thonly.reverie_dreams.proxy.ByModsPlatformProxy;
import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import com.mojang.logging.LogUtils;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

@Getter
public class GensokyoAltarBlockEntity extends BlockEntity {
    public static final int WING_RITUAL = 1;
    public static final int RITUAL_DURATION = 80;
    // Only clients that witnessed a successful craft play it. Never save or replay on chunk load.
    private @Nullable WingAccessory ritualWing;
    private long ritualStart;

    @Override
    public boolean triggerEvent(int event, int data) {
        if (event != WING_RITUAL) {
            return super.triggerEvent(event, data);
        }
        var wing = WingAccessory.fromRitualId(data);
        if (level == null || wing == null) {
            return false;
        }
        if (level.isClientSide()) {
            ritualWing = wing;
            ritualStart = level.getGameTime();
        }
        return true;
    }

    public int getWingRitualTicks() {
        if (ritualWing == null || level == null) return -1;
        long elapsed = level.getGameTime() - ritualStart;
        return elapsed >= 0 && elapsed < RITUAL_DURATION ? (int) elapsed : -1;
    }

    private SimpleContainer inventory = new SimpleContainer(9) {
        @Override
        public void setChanged() {
            super.setChanged();
            GensokyoAltarBlockEntity.this.setChanged();

            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    };
    public int tick = 0;

    public GensokyoAltarBlockEntity(BlockPos pos, BlockState state) {
        super(RDBlockEntityTypes.GENSOKYO_ALTAR.value(), pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, GensokyoAltarBlockEntity blockEntity) {
        ByModsPlatformProxy.GENSOKYO_ALTAR_BLOCK_ENTITY_TICKER.map(method -> {
            method.handle(world, pos, state, blockEntity);
            return null;
        });
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        ContainerHelper.saveAllItems(view, this.inventory.getItems());
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        SimpleContainer inventory = new SimpleContainer(9) {
            @Override
            public void setChanged() {
                super.setChanged();
                GensokyoAltarBlockEntity.this.setChanged();

                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                }
            }
        };
        ContainerHelper.loadAllItems(view, inventory.getItems());
        this.inventory = inventory;
    }

    @SuppressWarnings("DuplicatedCode")
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        try (ProblemReporter.ScopedCollector logging = new ProblemReporter.ScopedCollector(this::toString, LogUtils.getLogger())) {
            TagValueOutput tagValue = TagValueOutput.createWithContext(logging, registries);
            this.saveAdditional(tagValue);
            return tagValue.buildResult();
        } catch (Exception any) {
            return super.getUpdateTag(registries);
        }
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

}

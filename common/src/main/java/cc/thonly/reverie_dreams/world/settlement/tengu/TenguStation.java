package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.block.decor.living.LivingStorageBlock;
import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import java.util.Locale;

public final class TenguStation extends LivingStorageBlock {
    public enum Job implements StringRepresentable {
        PULP, DRY, PRINT, POST, SHOGI, NEWSSTAND;
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
    public static final MapCodec<TenguStation> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            StringRepresentable.fromEnum(Job::values).fieldOf("job").forGetter(b -> b.job),
            propertiesCodec()).apply(i, TenguStation::new));
    public final Job job;
    public TenguStation(Job job, Properties p) { super(p); this.job = job; }
    @Override public MapCodec<TenguStation> codec() { return CODEC; }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new TenguStationEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != RDBlockEntityTypes.TENGU_STATION.get() || job == Job.SHOGI) return null;
        return (world, pos, current, entity) -> {
            if (entity instanceof TenguStationEntity station && world instanceof ServerLevel server
                    && Math.floorMod(world.getGameTime() + pos.hashCode(), 20) == 0) station.work(server);
        };
    }

    @Override public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        super.setPlacedBy(world, pos, state, by, stack);
        if (by instanceof ServerPlayer player && world.getBlockEntity(pos) instanceof TenguStationEntity station)
            station.setOwner(player.getUUID());
    }

    @Override public InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player,
                                                     InteractionHand hand, BlockHitResult hit) {
        if (job == Job.NEWSSTAND && stack.is(RDTenguItems.NEWSPAPER.asItem())) {
            if (player instanceof ServerPlayer server && world.getBlockEntity(pos) instanceof TenguStationEntity stand)
                Newsstand.post(stand, server, stack);
            return InteractionResult.SUCCESS;
        }
        if (job == Job.POST && stack.is(Items.PAPER)) {
            if (player instanceof ServerPlayer server && world.getBlockEntity(pos) instanceof TenguStationEntity box) {
                String message = "denied";
                if (server.mayBuild() && !server.isSpectator() && server.getUUID().equals(box.owner())) {
                    box.subscribed = !box.subscribed;
                    box.setChanged();
                    message = box.subscribed ? "subscribe" : "cancel";
                }
                server.sendOverlayMessage(Component.translatable("tengu.reverie_dreams." + message));
            }
            return InteractionResult.SUCCESS;
        }
        if (job == Job.POST && stack.is(Items.FEATHER)) {
            if (player instanceof ServerPlayer server && player.mayBuild() && !player.isSpectator()
                    && world.getBlockEntity(pos) instanceof TenguStationEntity station) TenguPost.link(server, station);
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, world, pos, player, hand, hit);
    }

    @Override public InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (job == Job.NEWSSTAND) {
            if (player instanceof ServerPlayer server && world.getBlockEntity(pos) instanceof TenguStationEntity stand)
                Newsstand.open(stand, server);
            return InteractionResult.SUCCESS;
        }
        if (job == Job.SHOGI) {
            if (player instanceof ServerPlayer server && world.getBlockEntity(pos) instanceof TenguStationEntity station)
                ShogiTable.open(server, station);
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer server)
            server.sendOverlayMessage(Component.translatable("tengu.reverie_dreams." + job.getSerializedName()));
        return super.useWithoutItem(state, world, pos, player, hit);
    }
}

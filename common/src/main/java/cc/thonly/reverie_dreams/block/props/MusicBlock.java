package cc.thonly.reverie_dreams.block.props;

import cc.thonly.reverie_dreams.block.entity.MusicBlockEntity;
import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import cc.thonly.reverie_dreams.server.dialog.music.MusicSelectionDialog;
import cc.thonly.reverie_dreams.util.nbs.NotaUtils;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class MusicBlock extends BaseEntityBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public MusicBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (!world.isClientSide() && world instanceof ServerLevel serverWorld && player instanceof ServerPlayer serverPlayer) {
            MusicBlockEntity blockEntity = (MusicBlockEntity) serverWorld.getBlockEntity(pos);
            if (blockEntity == null) {
                return InteractionResult.FAIL;
            }

            // 潜行右键打开 NBS 选择界面；普通右键仍然快速切换上一首
            if (player.isShiftKeyDown()) {
                MusicSelectionDialog.openForBlock(serverPlayer, pos, 0);
                return InteractionResult.SUCCESS_SERVER;
            }

            if (blockEntity.upgraded() && blockEntity.playingBossTrack()) {
                MusicSelectionDialog.previousBossTrack(serverPlayer, pos);
                return InteractionResult.SUCCESS_SERVER;
            }

            int index = blockEntity.prev();
            if (blockEntity.getFilenames().isEmpty()) {
                serverPlayer.sendSystemMessage(Component.translatable("item.reverie_dreams.music.no_files"), false);
                return InteractionResult.PASS;
            }
            if (index == -1) {
                serverPlayer.sendSystemMessage(Component.translatable("item.reverie_dreams.music.no_music_selected"), false);
                return InteractionResult.PASS;
            } else if (world.hasNeighborSignal(pos)) {
                blockEntity.startPlayback();
            }
            serverPlayer.sendSystemMessage(Component.translatable("item.reverie_dreams.music.switch_music", blockEntity.getSelect()), false);
            return InteractionResult.SUCCESS_SERVER;
        }
        return super.useWithoutItem(state, world, pos, player, hit);
    }

    @Override
    protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, @Nullable Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);

        boolean hasPower = world.hasNeighborSignal(pos);
        boolean wasPowered = state.getValue(POWERED);

        if (hasPower != wasPowered) {
            world.setBlock(pos, state.setValue(POWERED, hasPower), Block.UPDATE_ALL);
        }
        if (world instanceof ServerLevel && world.getBlockEntity(pos) instanceof MusicBlockEntity music) {
            if (music.playingBossTrack() && !music.upgraded()) music.setSelect("");
            else if (!hasPower) NotaUtils.stopAt(world, pos);
            else if (!wasPowered && music.getSelfPlayer() == null) music.startPlayback();
        }
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, RDBlockEntityTypes.MUSIC_BLOCK.value(), MusicBlockEntity::tick);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(MusicBlock::new);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MusicBlockEntity(pos, state);
    }
}

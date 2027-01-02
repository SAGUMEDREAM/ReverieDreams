package cc.thonly.reverie_dreams.data.accessory;

import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.block.Blocks;

import java.util.Optional;

public final class KeepsakeTravel {
    private KeepsakeTravel() {}

    public static InteractionResult use(Player player, InteractionHand hand, BlockPos pos, Direction face) {
        if (hand != InteractionHand.MAIN_HAND || face != Direction.UP || !player.isShiftKeyDown()
                || !player.getMainHandItem().isEmpty() || !player.isAlive() || player.isSpectator()
                || player.isPassenger() || player.isSleeping() || ArenaProtection.isArena(player.level())) {
            return InteractionResult.PASS;
        }
        ItemStack back = Keepsake.Slot.BACK.equipped(player);
        boolean door = back.is(Keepsake.OKINA.item.asItem());
        if (!door && !back.is(Keepsake.DOREMY.item.asItem())) return InteractionResult.PASS;
        var state = player.level().getBlockState(pos);
        if (!state.isFaceSturdy(player.level(), pos, Direction.UP) || state.hasBlockEntity()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (!server.mayInteract(server.level(), pos) || !server.isWithinBlockInteractionRange(pos, 0)) return InteractionResult.FAIL;
        if (door && state.is(Blocks.LODESTONE)) {
            back.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(
                    Optional.of(GlobalPos.of(server.level().dimension(), pos.immutable())), false));
            server.sendOverlayMessage(Component.translatable("keepsake.reverie_dreams.bound"));
            return InteractionResult.SUCCESS_SERVER;
        }
        var last = AccessoryEffects.state(server).lastFight;
        if (!server.onGround() || server.tickCount - last < 200 || !(door ? returnHome(server, back) : sleep(server))) {
            server.sendOverlayMessage(Component.translatable("keepsake.reverie_dreams.blocked"));
            return InteractionResult.FAIL;
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    private static boolean returnHome(ServerPlayer player, ItemStack back) {
        var level = player.level();
        var tracker = back.get(DataComponents.LODESTONE_TRACKER);
        if (tracker == null || tracker.target().isEmpty()) return false;
        var target = tracker.target().get();
        var timers = KeepsakeTimers.of(player);
        if (target.dimension() != level.dimension() || level.getGameTime() < timers.doorReady
                || !level.getWorldBorder().isWithinBounds(target.pos()) || level.isOutsideBuildHeight(target.pos())
                || !level.getBlockState(target.pos()).is(Blocks.LODESTONE)) return false;
        var landing = DreamTravel.findSafeLanding(player, level, target.pos().above(), 2);
        if (landing.isEmpty()) return false;
        var point = landing.get();
        player.teleportTo(point.x, point.y, point.z);
        player.resetFallDistance();
        timers.doorReady = level.getGameTime() + 6000;
        return true;
    }

    private static boolean sleep(ServerPlayer player) {
        if (player.level().dimension() == RDBuiltinLevels.DREAM_WORLD) return DreamTravel.wake(player);
        return DreamTravel.enterFromCushion(player);
    }
}

package cc.thonly.reverie_dreams.world.gensokyo;

import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;

/** An explicit project guide between two existing supply chests, never a terrain edit. */
public final class AsanagiPassage {
    private static final Map<ServerPlayer, Long> READY = new WeakHashMap<>();

    private AsanagiPassage() {}

    public static void initialize() {
        InteractionEvent.RIGHT_CLICK_BLOCK.register(AsanagiPassage::use);
        TickEvent.PLAYER_POST.register(AsanagiPassage::hint);
        LifecycleEvent.SERVER_STOPPED.register(server -> READY.clear());
    }

    private static GensokyoMapData.Anchor anchor(Player user) {
        if (!(user.level() instanceof ServerLevel level) || !GensokyoWorlds.isGensokyo(level)
                || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator gen)
                || !gen.mapId().equals(GensokyoChunkGenerator.DEFAULT_MAP)) return null;
        return AsanagiMeetings.anchor(gen.mapData()).orElse(null);
    }

    static InteractionResult use(Player user, InteractionHand hand, BlockPos pos, Direction side) {
        if (hand != InteractionHand.MAIN_HAND || !user.isAlive() || user.isSpectator() || user.isPassenger()
                || user.isVehicle() || user.isSleeping() || !user.isShiftKeyDown() || !user.getMainHandItem().isEmpty()
                || !user.isWithinBlockInteractionRange(pos, 0)) return InteractionResult.PASS;
        var frame = anchor(user);
        if (frame == null) return InteractionResult.PASS;
        boolean down = pos.equals(AsanagiMeetings.world(frame, AsanagiMeetings.SURFACE_CHEST));
        if (!down && !pos.equals(AsanagiMeetings.world(frame, AsanagiMeetings.CAVERN_CHEST))) return InteractionResult.PASS;
        if (!(user instanceof ServerPlayer player) || !user.level().getBlockState(pos).is(Blocks.CHEST)) return InteractionResult.PASS;
        var level = (ServerLevel) player.level();
        if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (level.getGameTime() < READY.getOrDefault(player, Long.MIN_VALUE)) return InteractionResult.FAIL;
        var gen = (GensokyoChunkGenerator) level.getChunkSource().getGenerator();
        var buildings = gen.prepareAuthoredStructures(level).getNow(null);
        var target = AsanagiMeetings.world(frame, down ? AsanagiMeetings.CAVERN_LANDING : AsanagiMeetings.SURFACE_LANDING);
        // Only this explicit player action may request a small destination area. NPC installation never does.
        if (!level.getWorldBorder().isWithinBounds(target) || level.isOutsideBuildHeight(target)) return InteractionResult.FAIL;
        level.getChunkAt(target);
        if (buildings == null || !buildings.readyForAdventure(target, false) || !travel(player, frame, down)) {
            player.sendOverlayMessage(Component.literal("引路未能抵达安全落点。请待山中区域就绪，或清理被堵住的入口；原建筑不会被改写。"));
            return InteractionResult.FAIL;
        }
        READY.put(player, level.getGameTime() + 20);
        player.sendOverlayMessage(Component.literal(down
                ? "已到地下祭坛外侧。潜行空手右击附近的净化补给箱，可沿引路返回地表。"
                : "已回到地表参道。引路只连接山中入口，不改变原作人物的职责。"));
        return InteractionResult.SUCCESS_SERVER;
    }

    static boolean travel(ServerPlayer player, GensokyoMapData.Anchor frame, boolean down) {
        var level = (ServerLevel) player.level();
        var target = AsanagiMeetings.world(frame, down ? AsanagiMeetings.CAVERN_LANDING : AsanagiMeetings.SURFACE_LANDING);
        var landing = DreamTravel.findSafeLanding(player, level, target, 2);
        if (landing.isEmpty()) return false;
        Vec3 at = landing.get();
        if (!player.teleportTo(level, at.x, at.y, at.z, EnumSet.noneOf(Relative.class), player.getYRot(), player.getXRot(), true)) return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        return true;
    }

    private static void hint(Player actor) {
        if (!(actor instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator() || player.tickCount % 60 != 0) return;
        var frame = anchor(player);
        if (frame == null) return;
        for (var local : new BlockPos[]{AsanagiMeetings.SURFACE_CHEST, AsanagiMeetings.CAVERN_CHEST}) {
            var pos = AsanagiMeetings.world(frame, local);
            if (player.blockPosition().distSqr(pos) <= 25 && player.level().getBlockState(pos).is(Blocks.CHEST)) {
                player.sendOverlayMessage(Component.literal("参道引路：潜行并空手右击这只补给箱，可往返地下祭坛与地表。普通右击仍打开箱子。"));
                return;
            }
        }
    }
}

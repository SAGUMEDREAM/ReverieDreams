package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.util.sound.SoundEventPlayUtils;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.RopewayEngineHouse;
import cc.thonly.reverie_dreams.world.gensokyo.gen.RopewayWorks;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** Passenger-facing endpoints. Positions are in the default authored map, never in arbitrary dimensions. */
public final class RopewayStations {
    private static final BlockPos VILLAGE = new BlockPos(6405, 685, 5099);
    private static final BlockPos SHRINE = new BlockPos(5619, 820, 4847);
    public static final BlockPos STALL = new BlockPos(6407, 684, 5104);
    private static final String PILGRIM = "reverie_dreams.moriya_pilgrim";

    private RopewayStations() {}

    public static void initialize() {
        TickEvent.SERVER_POST.register(RopewayService::tick);
        TickEvent.SERVER_POST.register(RopewayMarket::staff);
        PlayerEvent.PLAYER_JOIN.register(RopewayService::join);
        PlayerEvent.PLAYER_QUIT.register(RopewayService::quit);
        PlayerEvent.CHANGE_DIMENSION.register((player, from, to) -> RopewayService.changedLevel(player));
        LifecycleEvent.SERVER_STOPPING.register(RopewayService::stop);
        InteractionEvent.RIGHT_CLICK_BLOCK.register(RopewayStations::use);
        InteractionEvent.INTERACT_ENTITY.register(RopewayMarket::talk);
        CommandRegistrationEvent.EVENT.register((dispatcher, context, selection) ->
                dispatcher.register(Commands.literal("ropeway").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("refit")
                                .then(Commands.literal("preview").executes(command ->
                                        RopewayEngineHouse.refit(command.getSource().getPlayerOrException(), false)))
                                .then(Commands.literal("apply").executes(command ->
                                        RopewayEngineHouse.refit(command.getSource().getPlayerOrException(), true))))));
    }

    public static BlockPos button(boolean upper) {
        return upper ? SHRINE : VILLAGE;
    }

    public static BlockPos exit(boolean upper, int lane) {
        // Both tracks unload onto a shared, level landing. Spread the two arrivals along it.
        return button(upper).offset(lane == 0 ? 0 : 1, -1, 2);
    }

    private static final class Inspection {
        static final List<BlockPos> POINTS = points();

        private static List<BlockPos> points() {
            var stops = new ArrayList<BlockPos>();
            stops.add(VILLAGE);
            stops.addAll(RopewayWorks.checkpoints());
            stops.add(SHRINE);
            return List.copyOf(stops);
        }
    }

    public static List<BlockPos> checkpoints() {
        return Inspection.POINTS;
    }

    public static boolean present(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return false;
        if (pos.equals(VILLAGE) || pos.equals(SHRINE)) return level.getBlockState(pos).is(Blocks.WAXED_CHISELED_COPPER);
        return RopewayWorks.present(level, pos);
    }

    public static boolean hasButton(Level level, boolean upper) {
        BlockPos pos = button(upper);
        return level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.WAXED_CHISELED_COPPER);
    }

    public static boolean installed(ServerLevel level, boolean upper) {
        return GensokyoWorlds.isGensokyo(level)
                && level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator
                && GensokyoChunkGenerator.DEFAULT_MAP.equals(generator.mapId())
                && hasButton(level, upper);
    }

    static InteractionResult use(Player user, InteractionHand hand, BlockPos pos, Direction face) {
        boolean upper = SHRINE.equals(pos);
        boolean market = STALL.equals(pos);
        if (!user.isAlive() || user.isSpectator()
                || user.isPassenger() || !GensokyoWorlds.isGensokyo(user.level())) return InteractionResult.PASS;
        if (!upper && !market && !VILLAGE.equals(pos)) {
            return useAnchor(user, hand, pos);
        }
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!user.level().getBlockState(pos).is(market ? Blocks.WAXED_CUT_COPPER : Blocks.WAXED_CHISELED_COPPER))
            return InteractionResult.PASS;
        if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        if (!pos.closerToCenterThan(player.position(), 6) || !installed(player.level(), upper)
                || !player.level().mayInteract(player, pos) || player.containerMenu != player.inventoryMenu)
            return InteractionResult.FAIL;
        if (market) return RopewayMarket.open(player) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
        if (player.isShiftKeyDown() || !RopewayService.board(player, upper)) RopewayService.call(player, upper);
        return InteractionResult.SUCCESS_SERVER;
    }

    private static InteractionResult useAnchor(Player user, InteractionHand hand, BlockPos pos) {
        var stack = user.getMainHandItem();
        boolean tool = stack.is(Items.LEAD) || stack.is(Items.SHEARS) || stack.is(Items.MINECART);
        if (!tool && !stack.isEmpty()) return InteractionResult.PASS;
        var state = user.level().getBlockState(pos);
        boolean wheel = RopewaySurvey.isSupport(state);
        if (!wheel && !RopewaySurvey.isPlatform(state)) return InteractionResult.PASS;
        if (!tool) {
            if (wheel || !(user instanceof ServerPlayer player)) return InteractionResult.PASS;
            // The vanilla client can already have sent its second use before the server
            // consumes the last minecart. Never place the offhand block over a live stop.
            if (RopewayService.useStation(player, pos, hand == InteractionHand.OFF_HAND))
                return InteractionResult.SUCCESS_SERVER;
            if (hand == InteractionHand.OFF_HAND) return InteractionResult.PASS;
            if (player.isShiftKeyDown() && player.mayBuild()) {
                player.sendSystemMessage(Component.literal("索道站台 · 面向车道，手持拴绳右击开始架线。"), true);
                return InteractionResult.SUCCESS_SERVER;
            }
            return InteractionResult.PASS;
        }
        // Vanilla clients may try their off hand when the main-hand item normally passes.
        // Only a server with an active survey intercepts the grindstone's usual menu.
        if (!(user instanceof ServerPlayer player)) return wheel ? InteractionResult.PASS : InteractionResult.SUCCESS;
        var builder = RopewayService.builder(player);
        if (builder == null || wheel && (stack.is(Items.MINECART) || !builder.surveying(player))) return InteractionResult.PASS;
        if (hand == InteractionHand.MAIN_HAND) builder.use(player, pos, wheel);
        return InteractionResult.SUCCESS_SERVER;
    }

    static MutableComponent text(String key, Object... args) {
        return Component.translatable("message.reverie_dreams.ropeway." + key, args);
    }

    public static void boarded(ServerPlayer player, boolean upper) {
        if (upper || player.entityTags().contains(PILGRIM)) return;
        player.sendSystemMessage(text("wind").withStyle(ChatFormatting.AQUA));
        var pos = player.position();
        player.level().sendParticles(ParticleTypes.CLOUD, pos.x - 3, pos.y + 2, pos.z, 24, 0.6, 1.2, 1, 0.05);
        SoundEventPlayUtils.playUISound(player, SoundEvents.WIND_CHARGE_THROW, 0.6f, 0.65f);
    }

    public static void departing(ServerPlayer player, boolean upper) {
        if (!upper && !player.entityTags().contains(PILGRIM)) {
            player.sendSystemMessage(text("escort").withStyle(ChatFormatting.GOLD));
            var pos = player.position();
            player.level().sendParticles(ParticleTypes.END_ROD, pos.x - 2, pos.y + 1, pos.z, 32, 1, 1, 1, 0.08);
        }
        SoundEventPlayUtils.playUISound(player, SoundEvents.BELL_BLOCK, 0.7f, 1.2f);
        player.sendSystemMessage(Component.literal("行驶中按潜行起身，右击车厢复座。起身后潜行并空手右击车厢，可紧急返站。")
                .withStyle(ChatFormatting.YELLOW));
    }

    public static void arrived(ServerPlayer player, boolean upper) {
        if (!upper) return;
        if (!player.entityTags().contains(PILGRIM) && player.addTag(PILGRIM)) {
            player.sendSystemMessage(text("pilgrim").withStyle(ChatFormatting.GREEN));
            RopewayMarket.souvenir(player);
        }
        long dayTime = Math.floorMod(player.level().getOverworldClockTime(), 24000L);
        if (dayTime >= 23000 || dayTime < 1000) player.sendSystemMessage(text("dawn").withStyle(ChatFormatting.GOLD));
    }
}

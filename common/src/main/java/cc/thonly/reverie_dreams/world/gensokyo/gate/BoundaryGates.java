package cc.thonly.reverie_dreams.world.gensokyo.gate;

import cc.thonly.reverie_dreams.block.decor.shrine.BoundaryStatueBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseShrineBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoFeature;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.netherworld.NetherSpirit;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BoundaryGates {
    private static final int DURATION = 30 * 20;
    private static final Map<ServerLevel, Map<Torii, Opening>> OPEN = new HashMap<>();

    private record Opening(BlockPos source, long expires, Map<UUID, Vec3> previous, @Nullable NetherSpirit light) {
        void extinguish() {
            if (light != null && !light.isRemoved()) light.discard();
        }
    }

    private BoundaryGates() {}

    public static void initialize() {
        PlayerEvent.PLAYER_JOIN.register(player -> ShrineTravel.of(player).visit(player, player.level().dimension()));
        PlayerEvent.CHANGE_DIMENSION.register((player, from, to) -> {
            var travel = ShrineTravel.of(player);
            travel.visit(player, from);
            travel.visit(player, to);
        });
        InteractionEvent.RIGHT_CLICK_BLOCK.register(BoundaryGates::interact);
        TickEvent.SERVER_POST.register(BoundaryGates::tick);
        LifecycleEvent.SERVER_STOPPED.register(server -> OPEN.keySet().removeIf(l -> l.getServer() == server));
    }

    static InteractionResult interact(Player user, InteractionHand hand, BlockPos clicked, Direction face) {
        if (hand != InteractionHand.MAIN_HAND || user.isSpectator() || user.isShiftKeyDown()) return InteractionResult.PASS;
        Level world = user.level();
        var state = world.getBlockState(clicked);
        boolean statue = state.is(RDJapaneseShrineBlocks.BOUNDARY_STATUE.asBlock());
        // An empty-hand tap on either pillar is an emergency exit if the return statue was mined.
        if (!statue && !(state.is(Blocks.STRIPPED_MANGROVE_LOG) && user.getMainHandItem().isEmpty()
                && GensokyoWorlds.isGensokyo(world))) return InteractionResult.PASS;
        if (!(user instanceof ServerPlayer player) || !(world instanceof ServerLevel level))
            return statue ? InteractionResult.SUCCESS : InteractionResult.PASS;
        if (player.blockPosition().distSqr(clicked) > 64 || !level.mayInteract(player, clicked)) return InteractionResult.PASS;
        MinecraftServer server = level.getServer();
        if (!GensokyoFeature.isEnabled() || GensokyoWorlds.isOverworld(server))
            return message(player, "unavailable");
        var land = GensokyoWorlds.getLevel(server);
        if (land == null || level != server.overworld() && level != land) return message(player, "unavailable");
        Torii gate;
        if (level == land) {
            gate = Torii.hakurei(level);
            if (gate == null) return message(player, "unavailable");
            if (statue) {
                if (!gate.shrineStatue().equals(clicked)) return message(player, "shrine");
            } else {
                int height = clicked.getY() - gate.center().getY();
                if (height < 1 || height > 5 || !(clicked.below(height).equals(gate.across(-3))
                        || clicked.below(height).equals(gate.across(3)))
                        || level.getBlockState(gate.shrineStatue()).is(RDJapaneseShrineBlocks.BOUNDARY_STATUE.asBlock()))
                    return InteractionResult.PASS;
            }
            if (!gate.intact(level)) return message(player, "frame");
        } else {
            gate = Torii.near(level, clicked);
            if (gate == null) return message(player, "frame");
            if (!state.getValue(BoundaryStatueBlock.LIT)) {
                var stack = player.getMainHandItem();
                if (!stack.is(Items.COPPER_INGOT) && !stack.is(RDItems.COPPER_COIN.asItem()))
                    return message(player, "offering");
                if (!level.setBlock(clicked, state.setValue(BoundaryStatueBlock.LIT, true), Block.UPDATE_ALL))
                    return message(player, "blocked");
                stack.consume(1, player);
            }
        }
        var gates = OPEN.computeIfAbsent(level, ignored -> new HashMap<>());
        var previous = gates.get(gate);
        if (previous != null) previous.extinguish();
        gates.put(gate, new Opening(clicked.immutable(), level.getGameTime() + DURATION, new HashMap<>(),
                NetherSpirit.lightTorii(level, gate.center(), DURATION)));
        level.playSound(null, gate.center(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1, 1.35f);
        shimmer(level, gate);
        return message(player, "open");
    }

    private static InteractionResult message(ServerPlayer player, String key) {
        player.sendSystemMessage(Component.translatable("gate.reverie_dreams." + key), true);
        return InteractionResult.SUCCESS_SERVER;
    }

    static void tick(MinecraftServer server) {
        if (OPEN.isEmpty()) return;
        for (var entry : OPEN.entrySet()) {
            ServerLevel level = entry.getKey();
            if (level.getServer() != server) continue;
            entry.getValue().entrySet().removeIf(e -> {
                if (update(server, level, e.getKey(), e.getValue())) return false;
                e.getValue().extinguish();
                return true;
            });
        }
        OPEN.values().removeIf(Map::isEmpty);
    }

    private static boolean update(MinecraftServer server, ServerLevel level, Torii gate, Opening opening) {
        if (level.getGameTime() >= opening.expires || !level.hasChunkAt(opening.source) || !gate.loaded(level)) return false;
        var source = level.getBlockState(opening.source);
        if (!gate.shrine() && (!source.is(RDJapaneseShrineBlocks.BOUNDARY_STATUE.asBlock())
                || !source.getValue(BoundaryStatueBlock.LIT))) return false;
        if (!gate.intact(level)) return false;
        if (level.getGameTime() % 5 == 0) shimmer(level, gate);
        var nearby = level.getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isPassenger() && !p.isVehicle()
                && p.position().distanceToSqr(Vec3.atCenterOf(gate.center())) <= 64);
        Map<UUID, Vec3> next = new HashMap<>();
        for (var player : nearby) {
            var current = player.position();
            var previous = opening.previous.get(player.getUUID());
            if (!gate.crossed(previous, current)) {
                next.put(player.getUUID(), current);
                continue;
            }
            var home = server.overworld();
            var travel = home.getDataStorage().computeIfAbsent(ShrineTravel.TYPE);
            var land = GensokyoWorlds.getLevel(server);
            boolean success = gate.shrine() ? travel.leave(player, home)
                    : land != null && travel.enter(player, land, gate, opening.source, previous);
            if (!success) message(player, "blocked");
        }
        opening.previous.clear();
        opening.previous.putAll(next);
        return true;
    }

    private static void shimmer(ServerLevel level, Torii gate) {
        var center = Vec3.atBottomCenterOf(gate.center());
        double half = gate.shrine() ? 2.2 : 1.2;
        boolean alongX = gate.normal().getAxis() == Direction.Axis.Z;
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 1.4, center.z,
                14, alongX ? half * .5 : .05, .8, alongX ? .05 : half * .5, .01);
    }
}

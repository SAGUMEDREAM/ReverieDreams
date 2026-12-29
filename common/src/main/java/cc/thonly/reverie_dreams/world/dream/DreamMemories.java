package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.block.decor.ChabudaiBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Short, per-visitor encounters. A replay gives a temporary benefit, never another chest drop. */
public final class DreamMemories {
    private static final String KEY = "message.reverie_dreams.dream.";
    private static final Map<ServerPlayer, Visit> VISITS = new WeakHashMap<>();

    private DreamMemories() {}

    public static void initialize() {
        InteractionEvent.RIGHT_CLICK_BLOCK.register(DreamMemories::touch);
        TickEvent.SERVER_POST.register(DreamMemories::tick);
        LifecycleEvent.SERVER_STOPPED.register(server -> VISITS.clear());
    }

    // Keep only coordinates and orientation. Retaining Module here would pin large scene maps.
    private record Island(String id, BlockPos origin, Rotation rotation) {
        Island(DreamArchipelagoLayout.Module module) {
            this(module.scene().id(), module.origin(), DreamLandmarks.rotation(module));
        }

        BlockPos at(int x, int y, int z) {
            return origin.offset(new BlockPos(x, y, z).rotate(rotation));
        }

        boolean nearby(BlockPos pos) {
            int dx = origin.getX() - pos.getX(), dz = origin.getZ() - pos.getZ();
            return Math.abs(origin.getY() - pos.getY()) <= 9 && dx * dx + dz * dz <= 27 * 27;
        }
    }

    private static final class Visit {
        int x, z;
        List<Island> islands;
        Island current;
        Encounter encounter;

        Encounter find(ServerLevel level, BlockPos pos) {
            int cx = DreamLandmarks.cell(pos.getX()), cz = DreamLandmarks.cell(pos.getZ());
            if (islands == null || cx != x || cz != z) {
                x = cx;
                z = cz;
                islands = DreamArchipelagoLayout.modules(level.getSeed(), x, z).stream().map(Island::new).toList();
            }
            if (current != null && current.nearby(pos)) return encounter;
            current = null;
            encounter = null;
            for (Island island : islands) {
                if (!island.nearby(pos)) continue;
                current = island;
                encounter = new Encounter(island);
                break;
            }
            return encounter;
        }
    }

    private static final class Encounter {
        final Island island;
        final List<BlockPos> echoes = new ArrayList<>();
        boolean greeted, complete;
        int touched, echoIndex, petals;
        long nextEcho, started;
        BlockPos waitingAt;

        Encounter(Island island) {
            this.island = island;
        }

        void arrive(ServerPlayer player) {
            if (greeted) return;
            greeted = true;
            switch (island.id()) {
                case "bamboo_memory" -> tell(player, "bamboo");
                case "tea_garden_memory" -> tell(player, "tea");
                case "mirror_pond_memory" -> tell(player, "mirror");
                case "cherry_isle_memory" -> tell(player, "cherry");
                case "archive_ruin_memory" -> tell(player, "archive");
                case "suspended_sanctuary" -> tell(player, "sanctuary");
                case "crystal_reef_memory" -> tell(player, "reef_order");
            }
        }

        void step(ServerLevel level, ServerPlayer player, long now) {
            arrive(player);
            if (complete) return;
            switch (island.id()) {
                case "tea_garden_memory" -> {
                    if (waitingAt == null) return;
                    if (!close(player, waitingAt, 3) || !hasTea(level, waitingAt)) {
                        waitingAt = null;
                        tell(player, "tea_lost");
                    } else if (now - started >= 60) {
                        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 15));
                        finish(level, player, waitingAt, "tea_done");
                    } else if (now % 10 == 0) {
                        sparkle(level, player, waitingAt);
                    }
                }
                case "mirror_pond_memory" -> mirror(level, player, now);
                case "cherry_isle_memory" -> blossom(level, player, now);
            }
        }

        private void blossom(ServerLevel level, ServerPlayer player, long now) {
            BlockPos first = island.at(8, 1, -10), second = island.at(-12, 1, 9);
            BlockPos tree = close(player, first, 4) ? first : close(player, second, 4) ? second : null;
            if (petals == 3) {
                if (now % 20 == 0) sparkle(level, player, island.at(14, 1, 9));
                return;
            }
            if (tree == null || !player.onGround() || !level.getBlockState(tree).is(Blocks.CHERRY_LOG)) {
                waitingAt = null;
                return;
            }
            int side = tree.equals(first) ? 1 : 2;
            if ((petals & side) != 0) return;
            if (!tree.equals(waitingAt)) {
                waitingAt = tree;
                started = now;
            }
            level.sendParticles(player, ParticleTypes.CHERRY_LEAVES, false, false,
                    player.getX(), player.getY() + 2.5, player.getZ(), 3, .5, .2, .5, .02);
            if (now - started < 20) return;
            petals |= side;
            tell(player, petals == 3 ? "cherry_lamp" : "cherry_other");
            sparkle(level, player, petals == 3 ? island.at(14, 1, 9) : side == 1 ? second : first);
        }

        private void mirror(ServerLevel level, ServerPlayer player, long now) {
            if (touched != 7 && player.onGround()) {
                BlockPos feet = player.blockPosition();
                if (level.getBlockState(feet).is(RDBlocks.FOOTSTEP_MOSS.asBlock())) {
                    recordStep(feet, 5, 9, 1, now, player);
                    recordStep(feet, 6, 9, 2, now, player);
                    recordStep(feet, 6, 10, 4, now, player);
                }
            }
            if (echoIndex < echoes.size() && now >= nextEcho) {
                BlockPos trace = echoes.get(echoIndex++);
                sparkle(level, player, trace);
                nextEcho = now + 6;
                if (echoIndex == echoes.size() && touched == 7) tell(player, "mirror_lamp");
            } else if (touched == 7 && echoIndex == echoes.size() && now % 20 == 0) {
                sparkle(level, player, island.at(-10, 1, -9));
            }
        }

        private void recordStep(BlockPos feet, int x, int z, int bit, long now, ServerPlayer player) {
            if ((touched & bit) != 0 || !feet.equals(island.at(x, 1, z))) return;
            if (echoes.size() == echoIndex) nextEcho = now + 12;
            touched |= bit;
            echoes.add(island.at(x, 1, -z));
            tell(player, "mirror_steps", Integer.bitCount(touched));
            if (touched == 7) {
                for (int along = 4; along >= -10; along -= 2) echoes.add(island.at(along, 1, -9));
            }
        }

        boolean use(ServerLevel level, ServerPlayer player, BlockPos pos) {
            var state = level.getBlockState(pos);
            if (island.id().equals("suspended_sanctuary") && state.is(Blocks.CHEST)
                    && pos.equals(island.at(0, 7, -8))) {
                directions(level, player, pos);
                return false; // Keep normal looting and the personal reward interaction.
            }
            if (player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return false;
            if (state.is(Blocks.LECTERN) && !state.getValue(LecternBlock.HAS_BOOK)) {
                if (island.id().equals("huaian_station") && pos.equals(island.at(5, 1, -9))) {
                    player.sendSystemMessage(Component.translatable(KEY + "west"));
                    directions(level, player, pos);
                    return true;
                }
                if (island.id().equals("archive_ruin_memory")) {
                    int page = pos.equals(island.at(-1, 2, -11)) ? 1 : pos.equals(island.at(3, 1, 4)) ? 2 : 0;
                    if (page == 0) return false;
                    touched |= page;
                    player.sendSystemMessage(Component.translatable(KEY + (page == 1 ? "archive_upper" : "archive_lower")));
                    if (touched == 3) {
                        directions(level, player, pos);
                        if (!complete) {
                            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 90));
                            finish(level, player, pos, "archive_done");
                        }
                    } else sparkle(level, player, page == 1 ? island.at(3, 1, 4) : island.at(-1, 2, -11));
                    return true;
                }
            }
            if (complete) return false;
            if (island.id().equals("tea_garden_memory") && hasTea(level, pos)
                    && (pos.equals(island.at(-6, 1, -2)) || pos.equals(island.at(5, 1, 3)))) {
                waitingAt = pos.immutable();
                started = level.getGameTime();
                tell(player, "tea_wait");
                return true;
            }
            if (!state.is(RDBlocks.STONE_LANTERN.asBlock())) return false;
            switch (island.id()) {
                case "bamboo_memory" -> {
                    BlockPos a = island.at(-8, 1, -5), b = island.at(-8, 1, 5);
                    if (!a.equals(pos) && !b.equals(pos)) return false;
                    if (waitingAt != null && !waitingAt.equals(pos) && level.getGameTime() - started <= 240) {
                        player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 20 * 60));
                        finish(level, player, pos, "bamboo_done");
                    } else {
                        waitingAt = pos.immutable();
                        started = level.getGameTime();
                        sparkle(level, player, a.equals(pos) ? b : a);
                        tell(player, "bamboo_other");
                    }
                    return true;
                }
                case "mirror_pond_memory" -> {
                    if (!pos.equals(island.at(-10, 1, -9))) return false;
                    if (touched == 7) {
                        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 120));
                        finish(level, player, pos, "mirror_done");
                    } else tell(player, "mirror");
                    return true;
                }
                case "cherry_isle_memory" -> {
                    if (!pos.equals(island.at(14, 1, 9))) return false;
                    if (petals == 3) {
                        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 60));
                        finish(level, player, pos, "cherry_done");
                    } else tell(player, "cherry");
                    return true;
                }
                default -> { return false; }
            }
        }

        private void finish(ServerLevel level, ServerPlayer player, BlockPos pos, String key) {
            complete = true;
            sparkle(level, player, pos);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .6f, 1.4f);
            tell(player, key);
        }
    }

    private static boolean hasTea(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(RDBlocks.CHABUDAI.asBlock()) && state.getValue(ChabudaiBlock.HAS_TEA_SET);
    }

    private static void directions(ServerLevel level, ServerPlayer player, BlockPos pos) {
        BlockPos reef = DreamLandmarks.reef(level.getSeed(), pos);
        player.sendSystemMessage(Component.translatable(KEY + "reef", reef.getX(), reef.getY(), reef.getZ()));
    }

    private static boolean close(ServerPlayer player, BlockPos pos, int radius) {
        return player.position().distanceToSqr(Vec3.atBottomCenterOf(pos)) <= radius * radius;
    }

    private static void sparkle(ServerLevel level, ServerPlayer player, BlockPos pos) {
        level.sendParticles(player, ParticleTypes.END_ROD, false, false,
                pos.getX() + .5, pos.getY() + .85, pos.getZ() + .5, 8, .15, .22, .15, .012);
    }

    private static void tell(ServerPlayer player, String suffix, Object... args) {
        player.sendOverlayMessage(Component.translatable(KEY + suffix, args));
    }

    public static InteractionResult touch(Player user, InteractionHand hand, BlockPos pos, Direction face) {
        if (hand != InteractionHand.MAIN_HAND || !(user instanceof ServerPlayer player)
                || !user.level().dimension().equals(RDBuiltinLevels.DREAM_WORLD)
                || !user.isAlive() || user.isSpectator() || !close(player, pos, 7)) return InteractionResult.PASS;
        ServerLevel level = (ServerLevel) player.level();
        if (!player.mayInteract(level, pos)) return InteractionResult.PASS;
        var encounter = VISITS.computeIfAbsent(player, ignored -> new Visit()).find(level, pos);
        return encounter != null && encounter.use(level, player, pos)
                ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 2 != 0) return;
        for (var player : server.getPlayerList().getPlayers()) {
            visit(player, player.level().getGameTime());
        }
    }

    public static void visit(ServerPlayer player, long now) {
        if (!player.level().dimension().equals(RDBuiltinLevels.DREAM_WORLD) || player.isSpectator() || !player.isAlive()) {
            VISITS.remove(player);
            return;
        }
        var level = (ServerLevel) player.level();
        var encounter = VISITS.computeIfAbsent(player, ignored -> new Visit()).find(level, player.blockPosition());
        if (encounter != null) encounter.step(level, player, now);
    }
}
